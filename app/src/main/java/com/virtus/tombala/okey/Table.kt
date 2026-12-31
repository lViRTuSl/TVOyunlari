package com.virtus.tombala.okey

import com.virtus.tombala.poly.*
import java.io.File
import kotlin.concurrent.thread
import kotlin.random.Random

const val OKEY_PORT = 8810
const val SEATS = 4
const val MAX_OKEY = 8
private const val GRACE = 120_000L

enum class Step { LOBBY, PLAY, ROUND, OVER }

/** [dev]: telefonun gizli numarası; kopan oyuncu bununla kendi yerine döner. [bot]: bilgisayar oyuncusu. [at]: koltuğu, masaya sığmayan -1 ile izler. [help]: önerileri açık. */
class Player(val id: Int, var name: String, var color: Int, var dev: String, val bot: Boolean = false) { /** Kalkan birinin yerine oturan robot. */ var sub = false; var av = -1; var score = 0; var at = -1; var wins = 0; var last = 0; var help = false; var gone = -GRACE }

/**
 * Okey masası: televizyon oyunu yürütür, telefonlar yerel ağdan katılır. Istaka ve öneri yalnız sahibinin telefonuna gider,
 * televizyon ve ötekiler taş sayısını görür. Yarım oyunlar cihazda saklanır, bekleme ekranından sürdürülür ya da silinir.
 */
class Table(private val dir: File, private val now: () -> Long = { System.nanoTime() / 1_000_000 }, private val rnd: Random = Random, clock: Boolean = true) : PartyGame {
    val lock = Any()
    val links = LinkedHashSet<PartyLink>()
    val players = ArrayList<Player>()
    var step = Step.LOBBY; private set
    var rules = Rules(); private set
    var game: Engine? = null; private set
    var id = ""; private set
    private var round = 0; private var first = 0
    private var left = 0L; private var key = ""; private var fast = HashSet<Int>(); private var steps = 0
    /** Televizyonsuz oyunda masayı kuran ve kendisi de oynayan telefon. */
    private val hosts = HashSet<String>()
    private var held = false; private var paused = false; private var last = now(); private var saved = ""
    @Volatile override var url: String? = null; set(v) { if (field != v) { field = v; tell() } }
    @Volatile private var stop = false

    init {
        dir.mkdirs(); runCatching { val s = File(dir, "acik.txt").readText().trim(); if (s.isNotEmpty()) open(s) }
        if (id.isEmpty()) runCatching { rules = Rules(Json.obj(File(dir, "kurallar.json").readText())) }
        if (clock) thread(isDaemon = true, name = "okey-saat") { var n = 0; while (!stop) { runCatching { tick(); if (++n % 30 == 0) synchronized(lock) { links.forEach { it.ws?.ping(); it.out("{\"t\":\"p\"}") } } }.onFailure { it.printStackTrace() }; Thread.sleep(100) } }
    }
    override fun close() { stop = true; synchronized(lock) { links.forEach { it.ws?.close() }; links.clear() } }

    // Kişiler

    fun online(p: Player) = p.bot || links.any { it.seen && !it.board && it.dev == p.dev }
    private fun of(dev: String) = if (dev.isEmpty()) null else players.firstOrNull { it.dev == dev && !it.bot }
    private fun left(p: Player) = !online(p) && now() - p.gone > GRACE
    private fun hosting(l: PartyLink) = !l.guest && (l.board || l.dev in hosts)
    /** Kuran evden bağlı mı? Uzaktan katılan oyunu yönetemez. */
    private fun near(p: Player) = links.any { it.seen && !it.board && !it.guest && it.dev == p.dev }
    override fun face(l: PartyLink): Obj? = synchronized(lock) { if (l.board) null else of(l.dev)?.let { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av) } }
    override fun knows(dev: String) = synchronized(lock) { of(dev) != null }
    override fun devOf(id: Int) = synchronized(lock) { players.firstOrNull { it.id == id && !it.bot }?.dev }
    override fun leads(l: PartyLink) = synchronized(lock) { !l.board && l.seen && boss()?.dev == l.dev }
    override fun host() = synchronized(lock) { boss()?.name.orEmpty() }
    override fun info() = synchronized(lock) { players.count { !it.bot && online(it) } to step.name }
    private fun boss() = players.firstOrNull { !it.bot && it.dev in hosts && near(it) } ?: players.firstOrNull { !it.bot && near(it) }
    private fun clean(s: String) = s.filter { it >= ' ' && it != '<' }.trim().replace(Regex("\\s+"), " ").take(14)
    private fun free(n: String): String { var k = n; var i = 2; while (players.any { it.name.equals(k, true) }) k = "${n.take(11)} ${i++}"; return k }
    private fun say(l: PartyLink, x: String) = l.out(Json.write(mapOf("t" to "err", "x" to x)))
    private fun note(x: String) { val t = Json.write(mapOf("t" to "note", "x" to x)); links.forEach { if (it.seen) it.out(t) } }
    private fun who(l: PartyLink, err: String? = null, left: Boolean = false) = l.out(Json.write(mapOf("t" to "who", "err" to err, "left" to left, "gone" to players.filter { !online(it) }.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av) })))
    private fun remove(p: Player, err: String?) { players -= p; links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, err) }; save(); tell() }
    private fun add(name: String, dev: String, bot: Boolean): Player { val i = (players.maxOfOrNull { it.id } ?: 0) + 1; val used = players.map { it.color }; return Player(i, free(name.ifEmpty { "Oyuncu $i" }), (0..20).first { it !in used }, dev, bot).also { players += it } }

    // Masa yönetimi: kalkanın yerine, eli ve puanı aynı kalarak robot oturur; gelen de robotun yerini öyle alır

    private val running get() = step == Step.PLAY || step == Step.ROUND
    private fun rise(p: Player, err: String) {
        val used = players.map { it.name }; val b = Player(players.maxOf { it.id } + 1, BOTS.firstOrNull { it !in used } ?: free("Robot"), p.color, "", true)
        b.score = p.score; b.at = p.at; b.wins = p.wins; b.last = p.last; b.sub = true; players[players.indexOf(p)] = b; fast -= b.at; key = ""; steps = 0
        links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, err, true) }; note("${p.name} masadan kalktı, yerine ${b.name} oturdu"); save(); tell()
    }
    /** Yeni gelene verilecek yer: önce kalkan birinin yeri, sonra öteki robotlar. */
    private fun empty(): Player? = players.filter { it.bot && it.at >= 0 }.let { l -> l.firstOrNull { it.sub } ?: l.firstOrNull() }
    private fun sit(x: Player) {
        val b = empty() ?: return; x.at = b.at; x.color = b.color; x.score = b.score; x.wins = b.wins; x.last = b.last; players -= x; players[players.indexOf(b)] = x; fast -= x.at; key = ""; steps = 0
        note("${x.name}, ${b.name} yerine oturdu")
    }

    override fun drop(l: PartyLink): Unit = synchronized(lock) { if (links.remove(l)) { if (!l.board) of(l.dev)?.gone = now(); tell() } }

    override fun handle(l: PartyLink, m: Obj): Unit = synchronized(lock) {
        val p = if (l.board) null else of(l.dev)
        when (m.s("t")) {
            "hello" -> { links += l; l.board = m.b("board"); l.dev = m.s("dev"); if (m.b("host")) hosts += l.dev else hosts -= l.dev; if (l.board || of(l.dev) != null) { l.seen = true; tell() } else who(l) }
            "join" -> if (!l.board && l in links && of(l.dev) == null) {
                if (players.count { !it.bot } >= MAX_OKEY) return who(l, "Masa dolu")
                val x = add(clean(m.s("name")), l.dev, false); x.help = rules["help"]; x.av = Door.av(m); l.seen = true; if (running) sit(x); save(); tell()
            }
            "claim" -> if (!l.board && l in links && of(l.dev) == null) {
                val x = players.firstOrNull { it.id == m.i("id") && !it.bot } ?: return who(l)
                if (online(x)) return who(l, "${x.name} şu an bağlı")
                x.dev = l.dev; l.seen = true; save(); tell()
            }
            "me" -> if (p != null) { val n = clean(m.s("name")); if (n.isNotEmpty() && !n.equals(p.name, true)) p.name = free(n); if (m["av"] != null) p.av = Door.av(m); save(); tell() }
            "leave" -> if (p != null && (step != Step.PLAY || p.at < 0)) remove(p, null)
            // Masadan kalkma: oyun sürer, yerine robot oturur
            "quit" -> if (p != null && running) { if (p.at < 0) remove(p, null) else if (players.none { it !== p && !it.bot && it.at >= 0 }) say(l, ALONE) else rise(p, "Masadan kalktın") }
            "help" -> if (p != null && rules["help"]) { p.help = m.b("on"); tell() }
            "act" -> { val g = game; val a = m.o("a"); if (p != null && l.seen && g != null && a != null && step == Step.PLAY && !paused && p.at >= 0) { val e = g.act(p.at, a); if (e == null) { fast -= p.at; after() } else { if (e.isNotEmpty()) say(l, e); tell() } } }
            else -> if (!l.guest && (l.board || l.seen && p != null && boss() === p)) command(l, m)
        }
    }

    private fun command(l: PartyLink, m: Obj) {
        when (m.s("t")) {
            "rules" -> if (step == Step.LOBBY) { val h = rules["help"]; rules = rules.with(m.o("v") ?: return); if (rules["help"] != h) players.forEach { it.help = rules["help"] }; runCatching { File(dir, "kurallar.json").writeText(Json.write(rules.toMap())) }; tell() }
            "bots" -> if (step == Step.LOBBY) { val n = m.i("n").coerceIn(0, SEATS - 1); rules = rules.with(mapOf("bots" to (n > 0), "botn" to n)); runCatching { File(dir, "kurallar.json").writeText(Json.write(rules.toMap())) }; tell() }
            // Masanın rengi oyun sürerken de değişir
            "theme" -> { rules = rules.with(mapOf("theme" to m.i("v"))); save(); tell() }
            // Oturma sırası: seçilen oyuncu bir sağa geçer
            "move" -> if (step == Step.LOBBY) { val i = players.indexOfFirst { it.id == m.i("id") }; if (i >= 0 && players.size > 1) { val p = players.removeAt(i); players.add((i + 1) % (players.size + 1), p); tell() } }
            "start" -> if (step == Step.LOBBY) { players.removeAll { it.bot || left(it) }; blocked()?.let { return say(l, it) }; id = newId(); round = 0; players.forEach { it.at = -1 }; seat(); players.forEach { it.score = if (rules.yuzbir) 0 else rules.start; it.wins = 0; it.last = 0 }; first = rnd.nextInt(seated().size); begin() }
            "next" -> if (step == Step.ROUND) begin()
            "again" -> if (step == Step.OVER) lobby(true)
            // Masa kaydedilir, sonra bekleme ekranından sürdürülür
            "park" -> if (step == Step.PLAY || step == Step.ROUND) { save(); lobby(false); note("Oyun kaydedildi") }
            "finish" -> if (step == Step.PLAY || step == Step.ROUND) { step = Step.OVER; save(); tell() }
            // Duraklama hemen işlenir: onay penceresini kapatan hamle bekleme sırasında gelip kaybolmasın
            "hold" -> if (step == Step.PLAY) { held = m.b("on"); tick(); tell() }
            "kick" -> players.firstOrNull { it.id == m.i("id") && !it.bot }?.let { if (running && it.at >= 0) rise(it, "Masadan kaldırıldın") else remove(it, "Masadan çıkarıldın") }
            // Bekleyen, robotun oturduğu yere geçer
            "sit" -> { val x = players.firstOrNull { it.id == m.i("id") && !it.bot && it.at < 0 }; if (x != null && running) { if (empty() == null) say(l, "Boş yer yok, önce birini masadan kaldır") else { sit(x); save(); tell() } } }
            "open" -> if (step == Step.LOBBY && hosting(l)) { val here = players.toList(); if (runCatching { open(m.s("id")) }.getOrDefault(false)) { links.forEach { if (!it.board) { it.seen = of(it.dev) != null; if (!it.seen) who(it, if (here.any { p -> p.dev == it.dev }) "Kayıtlı oyun açıldı, adını seç ya da katıl" else null) } }; save(); tell() } else say(l, "Bu oyun açılamadı") }
            "del" -> if (step == Step.LOBBY && hosting(l)) { m.s("id").takeIf { x -> x.all { it.isLetterOrDigit() } }?.let { File(dir, "masa-$it.json").delete() }; tell() }
        }
    }

    // Oyunun akışı

    private fun seated() = players.filter { it.at >= 0 }.sortedBy { it.at }
    private fun blocked(): String? { val k = players.count { !it.bot }; return if (k == 0) "En az bir oyuncu gerekiyor" else if (k + rules.fill(k) < 2) "En az 2 oyuncu gerekiyor" else if (rules.team && k + rules.fill(k) < 4) "Eşli oyun 4 kişiyle oynanır" else null }
    private fun newId() = String(CharArray(10) { "abcdefghjkmnpqrstuvwxyz23456789"[rnd.nextInt(31)] })

    /** Koltuklar: katılma sırasıyla ilk dört kişi, boş kalan yere bilgisayar. Sonradan gelen, bilgisayarın yerini puanıyla alır. */
    private fun seat() {
        if (seated().isEmpty()) { players.filter { !it.bot }.take(SEATS).forEachIndexed { i, p -> p.at = i }; run { val names = BOTS.shuffled(rnd); val h = seated().size; for (i in h until h + rules.fill(h)) add(names[i], "", true).at = i } }
        else for (p in players.filter { !it.bot && it.at < 0 && online(it) }) { val b = players.firstOrNull { it.bot } ?: break; p.at = b.at; p.score = b.score; p.wins = b.wins; players -= b }
    }
    private fun begin() {
        seat(); players.forEach { it.last = 0 }; round++; fast.clear(); held = false; key = ""; steps = 0; val n = seated().size
        game = Engine(rules, n, rnd, null, (first + round - 1) % n); step = Step.PLAY; after()
    }
    private fun lobby(erase: Boolean) { if (erase && id.isNotEmpty()) File(dir, "masa-$id.json").delete(); id = ""; game = null; step = Step.LOBBY; held = false; players.removeAll { it.bot || left(it) }; players.forEach { it.at = -1; it.score = 0 }; runCatching { File(dir, "acik.txt").writeText("") }; saved = ""; tell() }

    private fun after() {
        val g = game ?: return
        if (g.over && step == Step.PLAY) {
            for (p in seated()) { p.last = g.gain[p.at]; p.score += p.last; if (!rules.yuzbir && g.winner != p.at && p.score < 0) p.score = 0; if (g.winner == p.at || g.winner >= 0 && g.mate(p.at) == g.winner) p.wins++ }
            // Göstergeyle kimse sıfırlanmaz: el bitmeden biten oyun olmaz
            if (!rules.yuzbir && g.winner < 0) seated().forEach { if (it.score <= 0) it.score = 1 }
            step = if (if (rules.yuzbir) rules.rounds in 1..round else seated().any { it.score <= 0 }) Step.OVER else Step.ROUND; left = 45_000
        }
        save(); tell()
    }

    /** Bilgisayar düşünür gibi bekleyip oynar. Telefonu kopanın ya da süresi dolanın yerine de oynanır; yokken ilk hamle beklenir, sonrakiler çabuk geçer. */
    fun tick(): Unit = synchronized(lock) {
        val t = now(); val dt = (t - last).coerceIn(0, 1000); last = t
        if (step != Step.PLAY && step != Step.ROUND) return
        val p = held || links.none { it.seen && hosting(it) } || players.none { !it.bot && online(it) }
        if (p != paused) { paused = p; tell() }
        if (p) return
        if (step == Step.ROUND) { left -= dt; if (left <= 0) begin(); return }
        val g = game ?: return; if (g.over) return; val who = players.firstOrNull { it.at == g.cur } ?: return; val gone = !online(who); val slow = who.bot || gone && g.cur in fast
        // İnsanın süresi bütün sırası içindir, tek başına oynayanda süre işlemez; kendi adına oynananınki hamle hamledir
        val k = "${g.cur}/${g.turns.sum()}/$gone" + if (slow) "/${g.rev}" else ""
        if (k != key) { if (!k.startsWith("${g.cur}/${g.turns.sum()}/")) steps = 0; if (key.substringBeforeLast('/') != k.substringBeforeLast('/') && !slow) steps = 0; key = k
            left = if (who.bot) if (g.phase == Phase.DRAW) 900L + rnd.nextInt(900) else 1000L + rnd.nextInt(1100) else if (gone) (if (g.cur in fast) 1200 else AWAY) else if (rules.limit == 0 || seated().count { !it.bot } == 1) Long.MAX_VALUE else rules.limit * 1000L + LEAD; tell(); return }
        if (left == Long.MAX_VALUE) return
        left -= dt; if (left > 0) return
        if (!who.bot) fast += g.cur; auto(g, if (who.bot) rules.level else 1)
        after()
    }

    /** Tek adım: çek, aç, işle ya da at. Aynı sırada çok uzarsa hamle zorla bitirilir. */
    private fun auto(g: Engine, level: Int) {
        val p = g.cur; val b = Brain(g, p, level, rnd); val e = if (++steps > 14) "" else g.act(p, b.move()); if (e != null) g.force(if (g.phase == Phase.PLAY) b.worst(false) else -1); if (g.cur != p) steps = 0; if (g.over) steps = 0
        // Süresi dolan insanın sırası uzamaz: kalan adımlar arka arkaya oynanır
        if (players.none { it.at == p && it.bot } && !g.over && g.cur == p && steps < 40) auto(g, level)
    }

    // Görünüm ve kayıt

    private fun ranked(): List<Player> = players.sortedWith(compareBy<Player> { it.at < 0 }.thenBy { if (rules.yuzbir) it.score else -it.score }.thenByDescending { it.wins }.thenBy { it.at })

    private var list: List<Obj> = emptyList()
    private fun shelf() { list = dir.listFiles().orEmpty().filter { it.name.startsWith("masa-") && it.name.endsWith(".json") }.sortedByDescending { it.lastModified() }.take(8).mapNotNull { f -> runCatching { val m = Json.obj(f.readText()); mapOf("id" to m.s("id"), "at" to f.lastModified(), "yuzbir" to (m.o("rules")?.b("yuzbir") == true), "round" to m.i("round"), "over" to (m.s("step") == "OVER"), "names" to m.objs("players").map { it.s("name") }) }.getOrNull() } }

    private fun tell(): Unit = synchronized(lock) {
        val g = if (step == Step.LOBBY) null else game; val boss = boss()?.id; if (step == Step.LOBBY) shelf()
        val base = linkedMapOf<String, Any?>("t" to "view", "step" to step.name, "id" to id, "round" to round, "rules" to rules.toMap(), "boss" to boss, "mt" to running, "url" to url, "paused" to (paused && step != Step.LOBBY && step != Step.OVER), "held" to held, "left" to if (left == Long.MAX_VALUE) -1 else left.coerceAtLeast(0),
            "players" to (if (step == Step.LOBBY) players.toList() else ranked()).mapIndexed { i, p -> linkedMapOf<String, Any?>("id" to p.id, "name" to p.name, "color" to p.color, "av" to p.av, "bot" to p.bot, "on" to online(p), "score" to p.score, "last" to p.last, "wins" to p.wins, "rank" to i + 1, "at" to p.at).also { x -> if (g != null && p.at >= 0) { x["n"] = g.hands[p.at].size; x["open"] = g.opened[p.at]; x["pts"] = g.opening[p.at]; x["pen"] = g.penalty[p.at]; x["vow"] = g.vowed[p.at]; x["mate"] = g.mate(p.at) } } })
        if (step == Step.LOBBY) { base["spec"] = Rules.spec; base["preset"] = rules.preset; base["saved"] = list; base["blocked"] = blocked(); val h = players.count { !it.bot }; base["bots"] = rules.fill(h); base["botMax"] = (SEATS - h).coerceIn(0, SEATS - 1) }
        if (g != null) base["g"] = linkedMapOf<String, Any?>("n" to g.n, "cur" to g.cur, "phase" to g.phase.name, "ind" to g.indicator, "okey" to g.w.joker, "deck" to g.deck.size, "over" to g.over, "winner" to g.winner, "by" to listOf(g.byOkey, g.byPairs, g.byHand), "rev" to g.rev, "taken" to (g.taken >= 0),
            "tossed" to g.tossed.map { it.lastOrNull() ?: -1 }, "melds" to g.melds.map { mapOf("id" to it.id, "o" to it.owner, "s" to it.shape.ordinal, "l" to it.ids, "k" to it.kinds) }, "ev" to g.events.toList()).also { if (g.over) it["hands"] = g.hands.map { h -> val s = sorted(h, g); s.first.flatten() + s.second } }
        for (l in links) if (l.seen) { val me = if (l.board) null else of(l.dev); l.out(Json.write(if (me == null) base else base + mine(me, g))) }
    }

    /** Eli serilerine dizer; aynı el için bir kez hesaplanır. */
    private val memo = LinkedHashMap<String, Any>()
    private fun <T : Any> once(k: String, f: () -> T): T { @Suppress("UNCHECKED_CAST") return (memo[k] ?: f().also { if (memo.size > 24) memo.remove(memo.keys.first()); memo[k] = it }) as T }
    private fun sorted(h: List<Int>, g: Engine): Pair<List<List<Int>>, List<Int>> = once("s${g.w.joker}/${g.big}/${h.sorted()}") { val r = Solver(g.w, !g.big, g.big).solve(h); r.groups.sortedByDescending { it.points }.map { it.ids } to r.rest.sortedBy { if (g.w.isJoker(it)) 99 else g.w.real(it) } }

    /** Yalnız sahibine giden bölüm: ıstakası, yapabilecekleri ve istediyse önerisi. */
    private fun mine(p: Player, g: Engine?): Obj {
        if (g == null || p.at < 0) return mapOf("me" to p.id, "help" to p.help)
        val i = p.at; val h = g.hands[i]; val turn = !g.over && i == g.cur; val s = sorted(h, g); val c = pairsOf(h, g.w)
        val tip = if (turn && p.help && rules["help"] && !g.over) once("h${id}/$round/${g.rev}/$i") { Brain(g, i).hint() ?: Unit } as? Hint else null
        return mapOf("me" to p.id, "help" to p.help, "hand" to h.toList(), "runs" to listOf(s.first, s.second), "pairs" to listOf(c.first.map { it.ids }, c.second.sortedBy { if (g.w.isJoker(it)) 99 else g.w.real(it) }),
            "my" to linkedMapOf("turn" to turn, "draw" to (turn && g.phase == Phase.DRAW), "deck" to g.deck.size, "take" to (turn && g.phase == Phase.DRAW && g.side() >= 0), "end" to (turn && g.phase == Phase.DRAW && g.deck.isEmpty()), "back" to (turn && g.canBack()), "taken" to (if (turn) g.taken else -1), "drawn" to (if (turn) g.drawn else -1), "show" to g.canShow(i), "vow" to (rules["vow"] && !g.big && !g.vowed[i] && !g.over), "open" to g.opened[i], "need" to g.need(i, false), "needc" to g.need(i, true),
                // Atılınca eli bitiren taşlar
                "wins" to (if (turn && !g.big && g.phase == Phase.PLAY) once("f$id/$round/${g.rev}/$i") { val k = h.distinctBy { kindOf(it) }.filter { g.wins(h - it) != 0 }.map { kindOf(it) }; h.filter { kindOf(it) in k } } else emptyList<Int>()),
                "lay" to (if (g.big && turn) h.filter { g.spots(it).isNotEmpty() }.associate { it.toString() to g.spots(it).map { m -> m.id } } else emptyMap<String, Any>()), "tip" to tip?.let { mapOf("t" to it.title, "x" to it.text, "l" to it.tiles, "a" to it.act) }))
    }

    private fun save() {
        if (id.isEmpty() || step == Step.LOBBY) return
        val t = Json.write(mapOf("id" to id, "step" to step.name, "round" to round, "first" to first, "rules" to rules.toMap(), "game" to game?.save(), "players" to players.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av, "dev" to it.dev, "bot" to it.bot, "score" to it.score, "at" to it.at, "wins" to it.wins, "last" to it.last, "help" to it.help) }))
        if (t == saved) return; saved = t
        runCatching { val f = File(dir, "masa-$id.json"); val n = File(dir, "masa.yeni"); n.writeText(t); if (!n.renameTo(f)) { f.delete(); n.renameTo(f) }; File(dir, "acik.txt").writeText(id) }
    }

    private fun open(s: String): Boolean {
        val m = Json.obj(File(dir, "masa-${s.filter { it.isLetterOrDigit() }}.json").readText()); val r = Rules(m.o("rules")!!); val g = m.o("game")!!; val e = Engine(r, g.i("n"), rnd, g, g.i("first"))
        players.clear(); m.objs("players").forEach { o -> players += Player(o.i("id"), o.s("name"), o.i("color"), o.s("dev"), o.b("bot")).apply { av = o.i("av", -1); score = o.i("score"); at = o.i("at", -1); wins = o.i("wins"); last = o.i("last"); help = o.b("help") } }
        id = m.s("id"); round = m.i("round"); first = m.i("first"); rules = r; game = e; step = Step.valueOf(m.s("step")); left = 45_000; key = ""; steps = 0; fast.clear(); held = false; return true
    }

    companion object { const val AWAY = 15_000L; private const val LEAD = 1_500L; val BOTS = listOf("Rıza", "Sevim", "Cemal", "Nuri", "Pakize", "Kazım") }
}
