package com.virtus.tombala.poly

import kotlin.random.Random

const val MAX_SEATS = 8
const val PIECES = 8

/** Oturumda bir yer. [dev]: o yere oturan cihazın gizli numarası; telefon değişince yenisi yazılır. [bot]: bilgisayar oyuncusu. */
class Seat(val id: Int, var name: String, var color: Int, var piece: Int, var dev: String, val bot: Boolean = false, /** Seçilen avatar, -1 ise yok. */ var av: Int = -1)

/** Bağlı bir ekran. Aynı kişinin sayfası ve uygulamasının arka plan bağlantısı ayrı ayrı sayılır. */
class Conn(val ws: Ws?, /** Başka evden, internet üzerinden bağlı. */ val guest: Boolean = false, val out: (String) -> Unit) {
    /** Bu ekrana en son gönderilen fiyat düzeni; değişmedikçe yeniden gönderilmez. */
    var market = ""
    var role = ""; var dev = ""; var url = ""; var seen = false; var local = false
    /** Kapıda: şifre ya da kuranın onayını bekliyor. */
    var gate = false
    val page get() = role == "play" || role == "board"
}

/**
 * Bir oyun oturumu: kadro, kurallar, oyunun kendisi ve bağlı ekranlar. Kuran kapatana kadar yaşar.
 * Bütün erişim [lock] altındadır. [now] milisaniye verir; denemede elle ilerletilir.
 */
class Room(val id: String, var name: String, var pin: String, var owner: String, private val now: () -> Long, private val changed: (Room) -> Unit) {
    val lock = Any()
    var created = 0L; var updated = 0L
    /** Oyunu yürüten cihaz her değiştiğinde artar; iki cihaz aynı oturumu açarsa büyük olan geçerlidir. */
    var epoch = 1; var rev = 0
    var rules = Rules()
    val seats = ArrayList<Seat>()
    var game: Engine? = null
    var playedMs = 0L
    /** Yarım kalan oyun yeniden açıldı, herkes toplanıyor. */
    var gathering = false
    val conns = LinkedHashSet<Conn>()
    var closed = false

    private var waitKey = ""; private var waitAt = now(); private var auctionEnd = 0L; private var auctionKey = ""
    /** Yarım oyuna ilk dönenin geldiği an; bundan [GATHER_MS] sonra eksikler beklenmeden sürer. */
    private var gatherAt = 0L
    private var emptyAt = now(); private var lastTick = now()
    /** Yokken yerine oynanan oyuncu: ilk hamleden sonrakiler bekletilmez. */
    private var autoFor = -1
    private var dirtyTime = 0L

    /** Oyunun kapısı: şifre ve onay. */
    val door = Door(now) { spread() }
    /** Kapı ya da kadro değişince ekranların kod ve davet bilgisi yenilenir. */
    var doorChanged: () -> Unit = {}
    /** "Arkadaş çağır"a basıldı ya da oyunda en az iki kişi oldu: oyun listede görünür. */
    var invited = false; private var crowd = false
    val hidden: Boolean get() { if (onlineCount > 1) crowd = true else if (game == null) crowd = false; return game != null && !crowd && !invited }
    val host get() = (seatOf(owner) ?: seats.firstOrNull { s -> !s.bot && conns.any { !it.guest && it.dev == s.dev } })?.name.orEmpty()
    fun judge(c: Conn) = c.page && c.seen && (c.local || !c.guest && manager(c.dev))
    private fun spread() { val t = door.list(); for (c in conns) if (c.page && c.seen) c.out(if (judge(c)) t else "{\"t\":\"knock\",\"l\":[]}"); doorChanged() }

    fun seatOf(dev: String) = if (dev.isEmpty()) null else seats.firstOrNull { it.dev == dev && !it.bot }
    fun online(s: Seat) = s.bot || conns.any { it.role == "play" && it.seen && it.dev == s.dev }
    fun away(s: Seat) = conns.any { it.role == "replica" && it.dev == s.dev }
    val onlineCount get() = seats.count { !it.bot && online(it) }
    private val playing get() = game?.let { !it.over } == true
    private fun living() = seats.filter { s -> game?.players?.firstOrNull { it.id == s.id }?.out != true }

    /** Oturumu kuran ya da kuran cihaz yalnız tahtaysa evdeki ilk oyuncu, oyunu başlatıp kuralları değiştirebilir. */
    fun manager(dev: String) = dev == owner || (seatOf(owner) == null && seats.firstOrNull { s -> !s.bot && conns.none { it.guest && it.dev == s.dev } }?.dev == dev)

    // Mesajlar

    fun handle(c: Conn, m: Obj): Unit = synchronized(lock) {
        if (closed) return
        when (m.s("t")) {
            "hello" -> hello(c, m)
            "join", "claim" -> if (c.role == "play" && c in conns) {
                val go = { c.gate = false; if (m.s("t") == "join") join(c, m) else claim(c, m.i("seat", -1)) }
                val name = if (m.s("t") == "join") m.s("name") else seats.firstOrNull { it.id == m.i("seat", -1) }?.name.orEmpty()
                if (!c.gate) go() else if (name.isNotBlank()) door.knock(c, c.dev, name, Door.av(m), false, c.guest, c.out, go)
            }
            "let" -> if (judge(c)) door.answer(m.i("id"), m.b("ok"))
            "lock" -> if (judge(c) && !door.setLock(m.s("v"))) c.out(Json.write(mapOf("t" to "err", "x" to "Şifre 4 ile 8 rakam arasında olmalı")))
            "invite" -> if (judge(c)) invited = true
            else -> if (c.seen) command(c, m)
        }
    }

    private fun hello(c: Conn, m: Obj) {
        c.role = m.s("role").ifEmpty { "play" }; c.dev = m.s("dev"); c.url = m.s("url"); conns += c
        // Tarayıcıdan uygulamaya geçen aynı kişi: eski numarasını bildiği için yeri yeni numaraya geçer
        val was = m.s("was"); if (was.isNotEmpty() && was != c.dev && seatOf(c.dev) == null) seatOf(was)?.let { it.dev = c.dev; if (owner == was) owner = c.dev; changed(this) }
        val known = seatOf(c.dev) != null || c.dev == owner && owner.isNotEmpty() || m.b("local")
        door.gone(c); c.gate = false
        // Yedek tutan uygulama oturumun iç numarasını bilir; oyuncu ve tahta ekranları kapıdan geçer
        if (c.role != "replica" && !known && !c.local && !door.known(if (c.role == "board") "tv:" + c.dev else c.dev)) {
            c.gate = true; if (!door.open(m.s("lock"), c.out)) return
            if (c.role == "board") return door.knock(c, c.dev, "", -1, true, c.guest, c.out) { c.gate = false; c.seen = true; touch(false); doorChanged() }
            return who(c)
        }
        if (c.role == "replica" && !known && m.s("pin") != pin) { conns -= c; c.role = ""; return c.out(Json.write(mapOf("t" to "pin", "name" to name, "bad" to m.s("pin").isNotEmpty()))) }
        if (c.role == "replica") { c.seen = true; c.out(snap()); return touch(false) }
        if (c.role == "board") { c.seen = true; return touch(false) }
        if (seatOf(c.dev) == null) return who(c)
        enter(c)
    }

    /** Aynı oyuncunun eski sekmesi bırakılır, yenisi geçer. */
    private fun enter(c: Conn) {
        val back = game != null && seats.first { it.dev == c.dev }.let { !online(it) }
        for (o in conns.filter { it !== c && it.role == "play" && it.dev == c.dev }) { o.out("{\"t\":\"other\"}"); conns -= o; o.ws?.finish() }
        c.seen = true; if (back) note("back", "${seatOf(c.dev)!!.name} oyunda")
        touch(false)
    }

    private fun who(c: Conn, err: String? = null, left: Boolean = false) = c.out(Json.write(mapOf("t" to "who", "name" to name, "err" to err, "left" to left, "started" to (game != null), "room" to room(), "full" to (seats.count { !it.bot } >= MAX_SEATS),
        "bots" to seats.count { it.bot }, "seats" to seats.filter { !it.bot }.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "piece" to it.piece, "av" to it.av, "on" to online(it)) })))

    private fun cleanName(s: String) = s.filter { it >= ' ' && it != '<' }.trim().replace(Regex("\\s+"), " ").take(14)
    private fun freeName(n: String, self: Seat?): String { var k = n; var i = 2; while (seats.any { it !== self && it.name.equals(k, true) }) k = "${n.take(12)} ${i++}"; return k }
    private fun pick(want: Int, used: List<Int>, size: Int) = if (want in 0 until size && want !in used) want else (0 until size).first { it !in used }

    private fun join(c: Conn, m: Obj) {
        if (c !in conns) return
        if (seatOf(c.dev) != null) return enter(c)
        val g = game
        if (g != null) {
            // Oyun sürerken gelen, bir bilgisayarın yerini parası ve tapularıyla alır
            val i = seats.indexOfFirst { s -> s.bot && !g.p(s.id).out }; if (i < 0) return who(c, "Oyun başladı, boş yer yok")
            val b = seats[i]; val s = Seat(b.id, freeName(cleanName(m.s("name")).ifEmpty { "Oyuncu ${b.id}" }, b), b.color, b.piece, c.dev, false, Door.av(m)); seats[i] = s; g.p(b.id).name = s.name
            note("back", "${s.name}, ${b.name} yerine geçti"); enter(c); return touch(true)
        }
        if (seats.size >= MAX_SEATS && !seats.remove(seats.lastOrNull { it.bot })) return who(c, "Oturum dolu")
        val id = (seats.maxOfOrNull { it.id } ?: 0) + 1
        seats += Seat(id, freeName(cleanName(m.s("name")).ifEmpty { "Oyuncu $id" }, null), pick(m.i("color", -1), seats.map { it.color }, MAX_SEATS), pick(m.i("piece", -1), seats.map { it.piece }, PIECES), c.dev, false, Door.av(m))
        enter(c); touch(true)
    }

    /** Yeni oyuncuya yer var mı? */
    private fun room() = game?.let { g -> !g.over && seats.any { it.bot && !g.p(it.id).out } } ?: (seats.count { !it.bot } < MAX_SEATS)

    private fun claim(c: Conn, id: Int) {
        if (c !in conns) return
        val s = seats.firstOrNull { it.id == id && !it.bot } ?: return who(c)
        if (online(s)) return who(c, "${s.name} şu an bağlı")
        if (owner == s.dev) owner = c.dev
        s.dev = c.dev; enter(c); touch(true)
    }

    private fun command(c: Conn, m: Obj) {
        val seat = seatOf(c.dev); val g = game; val boss = manager(c.dev) || c.role == "board" && c.dev == owner
        fun no(s: String) = c.out(Json.write(mapOf("t" to "err", "x" to s)))
        when (m.s("t")) {
            "act" -> {
                if (seat == null || g == null || c.role != "play") return
                if (gathering) return no("Herkes toplanınca oyun sürecek")
                val e = g.act(seat.id, m)
                if (e == null) touch(true) else { if (e.isNotEmpty()) no(e); c.out(view(c)) }
            }
            "edit" -> if (seat != null) {
                if (g == null) { seat.color = pick(m.i("color", seat.color), seats.filter { it !== seat }.map { it.color }, MAX_SEATS); seat.piece = pick(m.i("piece", seat.piece), seats.filter { it !== seat }.map { it.piece }, PIECES) }
                if (m["av"] != null) seat.av = Door.av(m)
                val n = cleanName(m.s("name")); if (n.isNotEmpty()) { seat.name = freeName(n, seat); g?.p(seat.id)?.name = seat.name }
                touch(true)
            }
            "rules" -> if (g != null) no("Kurallar oyun başlayınca kilitlenir") else if (boss) { rules = if (m.b("classic")) Rules() else rules.with(m.o("v") ?: emptyMap()); touch(true) }
            "bots" -> if (g == null && boss) { setBots(m.i("n")); touch(true) }
            "start" -> if (g == null && boss) { if (m["bots"] != null) setBots(m.i("bots")); if (seats.none { !it.bot }) no("Önce bir oyuncu katılmalı") else if (seats.size < 2) no("En az 2 oyuncu gerekiyor") else { begin(); touch(true) } }
            "leave" -> if (seat != null && g == null) { seats -= seat; conns -= c; who(c); touch(true) }
            // Masadan kalkma: oyun sürer, parası ve tapularıyla yerine robot oturur
            "quit" -> if (seat != null && g != null && !g.over) { if (seats.none { it !== seat && !it.bot && !g.p(it.id).out }) no(ALONE) else rise(seat, "Masadan kalktın") }
            "kick" -> if (g != null && !g.over && boss) { seats.firstOrNull { it.id == m.i("seat") }?.let { if (!it.bot && it !== seat) rise(it, "Masadan kaldırıldın") } } else if (g == null && boss) { val s = seats.firstOrNull { it.id == m.i("seat") }; if (s != null && s !== seat) { seats -= s
                door.forget(s.dev); conns.filter { it.dev == s.dev && it.role == "play" }.forEach { it.seen = false; it.gate = !it.local; who(it, "Oturumdan çıkarıldın") }; touch(true) } }
            "go" -> if (gathering) { gathering = false; resetWait(); note("go", "Oyun devam ediyor"); touch(true) }
            "nudge" -> if (seat != null && g != null && !gathering) { val w = g.waiting(); if (w != null && w != seat.id && now() - waitAt > NUDGE_MS) { note("auto", "${g.p(w).name} yerine oyun oynadı"); g.auto(w); touch(true) } }
            "again" -> if (g?.over == true && boss) { game = null; playedMs = 0; gathering = false; touch(true) }
            "rename" -> if (boss) { cleanName(m.s("name")).ifEmpty { null }?.let { name = it }; m.s("pin").filter { it in '0'..'9' }.takeIf { it.length == 4 }?.let { pin = it }; touch(true) }
            "close" -> if (c.dev == owner) close() else no("Oturumu yalnız kuran kapatabilir")
        }
    }

    private fun rise(s: Seat, err: String) {
        val g = game ?: return; val name = BOTS.firstOrNull { n -> seats.none { it.name == n } } ?: freeName("Robot", s)
        seats[seats.indexOf(s)] = Seat(s.id, name, s.color, s.piece, "bot-${s.id}", true); g.p(s.id).name = name; door.forget(s.dev); resetWait(); botKey = ""
        conns.filter { it.dev == s.dev && it.role == "play" }.forEach { it.seen = false; it.gate = !it.local; who(it, err, true) }
        // Yer açıldı: girişte bekleyenler ad yazabilir
        conns.filter { it.role == "play" && it.dev != s.dev && seatOf(it.dev) == null && !door.holds(it) }.forEach { who(it) }
        note("gone", "${s.name} masadan kalktı, yerine $name oturdu"); touch(true)
    }

    /** Kadrodaki bilgisayar sayısını ayarlar; yer kalmazsa eklenmez. */
    fun setBots(n: Int) {
        while (seats.count { it.bot } > n.coerceAtLeast(0)) seats.removeAt(seats.indexOfLast { it.bot })
        while (seats.count { it.bot } < n && seats.size < MAX_SEATS) {
            val id = (seats.maxOfOrNull { it.id } ?: 0) + 1; val names = BOTS.filter { n1 -> seats.none { it.name == n1 } }
            seats += Seat(id, names.random(), (MAX_SEATS - 1 downTo 0).first { c -> seats.none { it.color == c } }, (PIECES - 1 downTo 0).first { c -> seats.none { it.piece == c } }, "bot-$id", true)
        }
    }

    private fun begin() {
        botLog = 0; botAt = 0; botKey = ""; asked.clear(); shut.clear(); tried = -1
        game = Engine(rules, seats.map { Pl(it.id, it.name, it.color, it.piece) }).also { it.begin() }
        playedMs = 0; gathering = false; resetWait()
    }

    fun close() { closed = true; send { "{\"t\":\"closed\"}" }; conns.forEach { it.ws?.finish() }; conns.clear(); changed(this) }

    /** Oyun başka cihaza geçti: bağlı herkes yeni adrese yönlendirilir. */
    fun moved(url: String): Unit = synchronized(lock) { closed = true; send { Json.write(mapOf("t" to "moved", "url" to url)) }; conns.forEach { it.ws?.finish() }; conns.clear() }

    fun drop(c: Conn): Unit = synchronized(lock) {
        door.gone(c); if (!conns.remove(c)) return
        val s = seatOf(c.dev)
        if (c.role == "play" && c.seen && s != null && !online(s) && playing) note("gone", "${s.name} bağlantısı koptu, yeri duruyor")
        touch(false)
    }

    private val notes = ArrayList<Obj>(); private var noteId = 0
    /** Oyunun kendi günlüğüne girmeyen kısa ekran uyarısı. */
    private fun note(kind: String, text: String) { notes += mapOf("n" to ++noteId, "t" to kind, "x" to text); if (notes.size > 8) notes.removeAt(0) }

    private fun send(f: (Conn) -> String) { for (c in conns) if (c.seen) c.out(f(c)) }

    private var lobbyMarket: Pair<Rules, Market>? = null
    /** Oyunun fiyat düzeni; oyun başlamadıysa seçili kurallara göre. */
    fun market(): Market = game?.mk ?: (lobbyMarket?.takeIf { it.first === rules } ?: (rules to Market(rules)).also { lobbyMarket = it }).second

    private fun touch(state: Boolean) {
        if (state) { rev++; updated = System.currentTimeMillis(); val s = snap(); for (c in conns) if (c.role == "replica") c.out(s) }
        val boards = HashMap<String, String>()
        send { c -> if (c.role == "replica") "{\"t\":\"p\"}" else if (seatOf(c.dev) == null) boards.getOrPut(c.dev + (c.market == market().key)) { view(c) } else view(c) }
        if (state) changed(this)
    }

    // Zaman

    private fun resetWait() { waitAt = now(); waitKey = ""; autoFor = -1; auctionKey = "" }

    fun tick(): Unit = synchronized(lock) {
        val t = now(); val dt = (t - lastTick).coerceIn(0, 5000); lastTick = t
        for (c in conns.toList()) c.ws?.let { w -> if (System.nanoTime() / 1_000_000 - w.lastHeard > DEAD_MS) { w.close(); drop(c) } }
        val g = game ?: return
        if (g.over) return
        val on = onlineCount
        if (on > 0) emptyAt = t else if (!gathering && t - emptyAt > EMPTY_MS) { gathering = true; touch(false) }
        if (gathering) { if (on > 0 && living().all { online(it) }) { gathering = false; resetWait(); note("go", "Herkes geldi, oyun devam ediyor"); touch(true) }
            else if (on == 0) { gatherAt = 0; waitAt += dt }
            else if (gatherAt == 0L) { gatherAt = t; touch(false) }
            else if (t - gatherAt > GATHER_MS) { gathering = false; resetWait(); note("go", "Oyun devam ediyor, gelmeyenler yerine döndüğünde oynar"); touch(true) }
            else waitAt += dt
            return }
        gatherAt = 0
        if (on == 0) { waitAt += dt; auctionEnd += dt; return }
        playedMs += dt
        val limit = rules["minutes"] * 60_000L
        if (limit > 0 && playedMs >= limit && !g.timeUp) { g.timeUp = true; note("time", "Süre doldu, bu turdan sonra oyun bitiyor"); touch(true) }
        dirtyTime += dt; if (dirtyTime > 30_000) { dirtyTime = 0; changed(this) }
        if (seats.any { it.bot } && bots(g, t)) return
        val au = g.auction
        if (au != null && g.debts.isEmpty()) {
            val k = "${au.prop}/${au.high}"
            if (k != auctionKey) { auctionKey = k; auctionEnd = t + if (au.by < 0) 20_000 else 10_000; touch(false) }
            else if (t >= auctionEnd) { auctionKey = ""; g.closeAuction(); touch(true) }
            return
        }
        val w = g.waiting() ?: return
        val key = "$w/${g.step}/${g.debts.size}/${g.log.lastOrNull { it.type == "dice" || it.type == "turn" }?.n}"
        if (key != waitKey) { waitKey = key; waitAt = t; if (autoFor != w) autoFor = -1; nudged = false }
        val s = seats.first { it.id == w }; if (s.bot) return; val spent = t - waitAt
        val here = online(s)
        if (here && autoFor == w) { autoFor = -1; waitAt = t }
        val max = when {
            here -> rules["turnSec"] * 1000L
            autoFor == w -> 2500L
            g.debts.isNotEmpty() -> 90_000L
            away(s) -> AWAY_MS
            else -> GONE_MS
        }
        if (max > 0 && spent >= max) {
            if (!here && autoFor != w) { autoFor = w; note("auto", "${s.name} yok, zorunlu hamleleri oyun yapıyor") }
            if (here) note("auto", "${s.name} için süre doldu")
            g.auto(w); touch(true)
        } else if (here && !nudged && spent > NUDGE_MS) { nudged = true; touch(false) }
    }
    private var nudged = false

    // Bilgisayar oyuncular

    /** Ekranda gösterilmiş son olay, sıradaki hamlenin anı ve hangi durum için beklendiği. */
    private var botLog = 0; private var botAt = 0L; private var botKey = ""
    /** Cevap bekleyen teklifler ve cevap anı; geri çevrilen takaslar ve ne zaman yeniden denenebileceği. */
    private val asked = HashMap<Int, Long>(); private val shut = HashMap<String, Int>(); private val sentBy = HashMap<Int, String>()
    private var tried = -1; private var turns = 0; private var lastTurn = -1

    /** Son olayların ekranda sürdüğü zaman: bilgisayar canlandırma bitmeden oynamaz. */
    private fun show(g: Engine): Long {
        val l = g.log.filter { it.n > botLog }; botLog = g.log.lastOrNull()?.n ?: 0
        return l.sumOf { e -> when (e.type) { "dice" -> 1300L; "move" -> minOf(12, kotlin.math.abs(e.data.i("k"))) * 200L + 260; "pay", "salary", "own", "jail" -> 1000L; "broke" -> 900L; "card" -> 2200L; "gain", "pot" -> 600L; "buy", "sold", "turn", "start" -> 500L; "build", "auction" -> 350L; else -> 0L } }.coerceAtMost(7000)
    }

    /** Bir bilgisayar hamlesi yapıldıysa doğru döner. */
    private fun bots(g: Engine, t: Long): Boolean {
        val lv = rules["botLevel"]; fun brain(id: Int) = Brain(g, id, lv, Random)
        val l = seats.filter { s -> s.bot && !g.p(s.id).out }
        if (seats.none { !it.bot && !g.p(it.id).out }) { note("bots", "Oynayan kişi kalmadı, oyun bitti"); g.stop(); touch(true); return true }
        // Teklifler: gelene düşünüp cevap verir, kendi teklifini bir sonraki sırasında geri çeker
        for (o in g.offers.toList()) if (l.any { it.id == o.to }) {
            val at = asked.getOrPut(o.id) { t + 1800 + Random.nextInt(1700) }; if (t < at || g.auction != null) continue; asked -= o.id
            val b = brain(o.to); val human = seats.none { it.bot && it.id == o.from }; val e = if (g.offerProblem(o) == null && b.accepts(o)) g.act(o.to, mapOf("a" to "accept", "id" to o.id)) else ""
            if (e != null) { val c = if (human && g.offerProblem(o) == null) b.counter(o) else null; if (c == null || g.act(o.to, c) != null) g.act(o.to, mapOf("a" to "reject", "id" to o.id)) }
            touch(true); return true
        }
        val au = g.auction; val w = g.waiting()
        val key = if (g.debts.isEmpty() && au != null) "a${au.prop}/${au.high}/${au.passed.size}" else if (l.any { it.id == w }) "w$w/${g.step}/${g.phase}/${g.debts.size}/${g.log.lastOrNull()?.n}" else ""
        if (key != botKey) { botKey = key; val busy = show(g); botAt = t + busy + when { key.startsWith("a") -> 900L + Random.nextInt(1300); g.phase == Engine.Phase.BUY || g.phase == Engine.Phase.CARD -> 900L; else -> 600L + Random.nextInt(400) }; if (key.isNotEmpty() && key[0] == 'w') return true }
        if (key.isEmpty()) return false
        if (key[0] == 'w') { nudged = false; waitKey = "" }
        if (key[0] == 'a') {
            if (t < botAt) return false
            val f = l.filter { it.id != au!!.by && it.id !in au.passed }; if (f.isEmpty()) return false
            val x = f.shuffled().firstNotNullOfOrNull { s -> brain(s.id).bid(au!!).takeIf { it > 0 }?.let { s.id to it } }
            if (x == null || g.act(x.first, mapOf("a" to "bid", "v" to x.second)) != null) for (s in f) if (g.auction === au) g.act(s.id, mapOf("a" to "pass"))
            touch(true); return true
        }
        if (t < botAt) return true
        val id = w!!; val b = brain(id)
        if (g.debts.isNotEmpty()) { var n = 0; while (g.waiting() == id && g.debts.isNotEmpty() && n++ < 80) { val m = b.move(); if (m == null || g.act(id, m) != null) break }; if (g.waiting() == id && g.debts.isNotEmpty()) g.auto(id); touch(true); return true }
        (g.log.lastOrNull { it.type == "turn" || it.type == "start" }?.n ?: 0).let { if (it != lastTurn) { lastTurn = it; turns++ } }
        if (g.phase == Engine.Phase.END && tried != turns) {
            tried = turns; g.offers.filter { it.from == id }.forEach { o -> sentBy.remove(o.id)?.let { shut[it] = turns + 10 * seats.size }; g.act(id, mapOf("a" to "cancel", "id" to o.id)) }
            if (Random.nextInt(100) < 45 + lv * 20) b.propose(shut.filterValues { it > turns }.keys)?.let { (k, o) -> if (g.act(id, o) == null) { shut[k] = turns + 6 * seats.size; g.offers.lastOrNull { it.from == id }?.let { sentBy[it.id] = k }; touch(true); return true } }
        }
        val m = b.move(); if (m == null || g.act(id, m) != null) g.auto(id)
        touch(true); return true
    }

    // Görünümler

    /** Bir ekranın göreceği her şey. Para yalnız sahibine gider; oyun bitince servetler açılır. */
    fun view(c: Conn): String {
        val g = game; val me = seatOf(c.dev)?.takeIf { c.role == "play" }; val t = now()
        val m = LinkedHashMap<String, Any?>()
        m["t"] = "view"; m["id"] = id; m["name"] = name; m["pin"] = pin; m["me"] = me?.id; m["boss"] = manager(c.dev); m["own"] = c.dev == owner; m["gather"] = gathering; m["mt"] = playing; m["gatherLeft"] = if (gathering && gatherAt > 0) (GATHER_MS - (now() - gatherAt)).coerceAtLeast(0) else null
        market().let { if (c.market != it.key) { c.market = it.key; m["market"] = it.toMap() } }
        m["rules"] = rules.toMap(); m["notes"] = notes; m["hosts"] = conns.filter { it.role == "replica" && it.url.isNotEmpty() }.map { it.url }; m["ms"] = playedMs
        m["seats"] = seats.map { s ->
            val q = g?.players?.firstOrNull { it.id == s.id }
            mapOf("id" to s.id, "name" to s.name, "color" to s.color, "piece" to s.piece, "av" to s.av, "bot" to s.bot, "on" to online(s), "away" to away(s)) + if (q == null || g == null) emptyMap() else
                mapOf("pos" to q.pos, "jail" to q.jail, "out" to q.out, "free" to q.free.size) + (if (q.id == me?.id) mapOf("cash" to q.cash) else emptyMap()) + (if (q.id == me?.id || g.over) mapOf("worth" to g.worth(q.id)) else emptyMap())
        }
        if (g != null) m["g"] = mapOf(
            "owner" to g.owner, "level" to g.level, "mort" to g.mort, "turn" to g.current.id, "wait" to g.waiting(), "phase" to g.phase.name, "step" to g.step, "dice" to g.dice, "pot" to g.pot,
            "card" to if (g.card >= 0) mapOf("deck" to g.card / 16, "id" to g.card, "x" to g.mk.cardText(g.card)) else null,
            "debt" to g.debts.firstOrNull()?.let { mapOf("who" to it.who, "amt" to it.amt, "to" to it.to, "why" to it.why) },
            "au" to g.auction?.let { mapOf("sq" to it.prop, "high" to it.high, "by" to it.by, "passed" to it.passed, "house" to it.house, "left" to (auctionEnd - t).coerceIn(0, 20_000)) },
            "offers" to if (me == null) emptyList() else g.offers.filter { it.from == me.id || it.to == me.id }.map { g.offerMap(it) },
            "houses" to g.housesLeft(), "hotels" to g.hotelsLeft(), "log" to g.log.takeLast(30).map { g.evMap(it) }, "over" to g.over, "rank" to g.ranking,
            "idle" to (nudged && !gathering && g.waiting() != null), "turnLeft" to if (rules["turnSec"] > 0 && g.auction == null) (rules["turnSec"] * 1000L - (t - waitAt)).coerceAtLeast(0) else null,
        )
        return Json.write(m)
    }

    fun info(): Obj = synchronized(lock) { mapOf("id" to id, "name" to name, "epoch" to epoch, "rev" to rev, "on" to onlineCount, "names" to seats.map { it.name }, "started" to (game != null), "over" to (game?.over == true), "at" to updated, "own" to owner.hashCode()) }

    fun save(): Obj = mapOf("id" to id, "name" to name, "pin" to pin, "owner" to owner, "created" to created, "updated" to updated, "epoch" to epoch, "rev" to rev, "rules" to rules.toMap(), "ms" to playedMs,
        "seats" to seats.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "piece" to it.piece, "dev" to it.dev, "bot" to it.bot, "av" to it.av) }, "game" to game?.save())

    private fun snap() = Json.write(mapOf("t" to "snap", "room" to save(), "hosts" to conns.filter { it.role == "replica" }.map { it.dev }))

    companion object {
        const val GATHER_MS = 45_000L; const val NUDGE_MS = 45_000L; const val GONE_MS = 30_000L; const val AWAY_MS = 60_000L; const val EMPTY_MS = 20_000L; const val DEAD_MS = 9_000L
        val BOTS = listOf("Rıza", "Sevim", "Cemal", "Nuri", "Pakize", "Kazım", "Neriman", "Hikmet", "Şaban", "Müzeyyen")
        private const val ID = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        fun newId() = String(CharArray(6) { ID[Random.nextInt(ID.length)] })
        fun newPin() = Random.nextInt(1000, 10000).toString()

        fun load(m: Obj, now: () -> Long, changed: (Room) -> Unit): Room = Room(m.s("id"), m.s("name"), m.s("pin"), m.s("owner"), now, changed).apply {
            created = m.n("created"); updated = m.n("updated"); epoch = m.i("epoch", 1); rev = m.i("rev"); rules = Rules(m.o("rules") ?: emptyMap()); playedMs = m.n("ms")
            m.objs("seats").forEach { seats += Seat(it.i("id"), it.s("name"), it.i("color"), it.i("piece"), it.s("dev"), it.b("bot"), it.i("av", -1)) }
            game = m.o("game")?.let { Engine.load(it) }
            // Eski sürümün kaydı: tutarlar yeni ölçekte yazılır, eski ölçekli olay satırları karışmasın diye silinir
            if (m.o("rules")?.containsKey("money") == false) game?.log?.clear(); gathering = playing
        }
    }
}
