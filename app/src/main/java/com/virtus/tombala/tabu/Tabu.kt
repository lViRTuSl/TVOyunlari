package com.virtus.tombala.tabu

import com.virtus.tombala.poly.*
import java.io.File
import kotlin.concurrent.thread
import kotlin.random.Random

const val TABU_PORT = 8820
const val MAX_PLAYERS = 20

enum class Step { LOBBY, READY, PLAY, SUM, OVER }

/** [team] bekleme ekranında seçilen takım, [side] başlayan oyundaki yeri ([Side]); oyun sürerken takımsız oyuna katılan -1 kalır ve izler. */
class Player(val id: Int, var name: String, var color: Int, var dev: String) {
    /** Seçilen avatar, -1 ise baş harfi. */
    var av = -1
    var team = 0; var side = -1; var tells = 0; var right = 0; var buzz = 0; var best = 0; var gone = -1_000_000L; var emo = 0L
    fun reset() { side = -1; tells = 0; right = 0; buzz = 0; best = 0 }
}

/** Puanı tutulan taraf: takım, takımsız oyunda tek oyuncu. */
class Side(val id: Int, val name: String, val color: Int) { var score = 0 }

/** Kapanan kart. [r]: y bilindi, t tabu, p pas, x düdük geri alındı, u süre bitti. [pts]: kime kaç puan yazdırdığı, geri almak için. */
class Entry(val no: Int, val card: Card, var r: Char, var by: Int = -1, var why: String = "", var pts: Map<Int, Int> = emptyMap())

/** [pass] -1 sınırsız. [goal]: 1-2 herkes o kadar kez anlatır, daha büyüğü hedef puan. [teams] 0 takımsız (3 kişi). */
data class Rules(val secs: Int = 60, val pass: Int = 3, val ban: Int = 5, val level: Int = 1, val goal: Int = 2, val teams: Int = 2, val wheel: Boolean = false, val gold: Boolean = true, val joke: Boolean = true, val rival: Boolean = false) {
    fun toMap(): Obj = mapOf("secs" to secs, "pass" to pass, "ban" to ban, "level" to level, "goal" to goal, "teams" to teams, "wheel" to wheel, "gold" to gold, "joke" to joke, "rival" to rival)
    fun with(m: Obj): Rules {
        if (m["mode"] != null) return MODES.getOrNull(m.i("mode"))?.let { copy(secs = it.secs, pass = it.pass, ban = it.ban, level = it.level, wheel = it.wheel) } ?: this
        fun pick(k: String, d: Int, vararg ok: Int) = m.i(k, d).let { if (it in ok) it else d }
        return Rules(pick("secs", secs, 30, 45, 60, 90), pick("pass", pass, 0, 3, 5, -1), pick("ban", ban, 4, 5, 7), pick("level", level, 0, 1, 2), pick("goal", goal, 1, 2, 30, 50), pick("teams", teams, 0, 2, 3, 4),
            m.b("wheel", wheel), m.b("gold", gold), m.b("joke", joke), m.b("rival", rival))
    }
    val mode get() = MODES.indexOfFirst { it.secs == secs && it.pass == pass && it.ban == ban && it.level == level && it.wheel == wheel }
    companion object { val MODES = listOf(Rules(), Rules(secs = 30, pass = 0, ban = 4, level = 0), Rules(secs = 45, ban = 7, level = 2), Rules(wheel = true)) }
}

/** Çılgın oyunun çarkı; sıra sayfadaki WHEEL listesiyle aynı. [speech]: rakibin denetlediği konuşma kuralı. */
enum class Spin(val title: String, val speech: Boolean) {
    CIFT("Bu tur iki kat puan", false), FISILTI("Fısıldayarak anlat", true), TEK("Tek tek kelime söyle", true), ROBOT("Robot gibi konuş", true),
    SARKI("Şarkı söyler gibi anlat", true), SURE("15 saniye fazla süre", false), PAS("Bu tur pas sınırsız", false), SPIKER("Maç spikeri gibi anlat", true), DONUK("Hiç kıpırdamadan anlat", true)
}

/**
 * TabuTV masası: televizyon oyunu yürütür, telefonlar yerel ağdan katılır. Açık kart yalnız anlatana ve denetleyenlere gönderilir;
 * tahmin edenin telefonu ve televizyon kartı ancak kapanınca alır. Yarım oyun cihazda saklanır, açılınca kaldığı yerden sürer.
 */
class Table(private val dir: File, private val cards: Cards, private val now: () -> Long = { System.nanoTime() / 1_000_000 }, private val rnd: Random = Random, clock: Boolean = true) : PartyGame {
    val lock = Any()
    val links = LinkedHashSet<PartyLink>()
    val players = ArrayList<Player>()
    val sides = ArrayList<Side>()
    val log = ArrayList<Entry>()
    var step = Step.LOBBY; private set
    var rules = Rules(); private set
    var card: Card? = null; private set
    var no = 0; private set
    var teller = -1; private set
    var mate = -1; private set
    var left = 0L; private set
    var golden = 0; private set
    private var names = TEAMS.toMutableList(); private var off = HashSet<String>()
    private var order = emptyList<Int>(); private var turn = 0; private var need = 0; private var passes = 0; private var spin: Spin? = null; private var dur = 0L; private var keep = false
    private var held = false; private var why = ""; private var away = AWAY; private var last = now(); private var shut = 0L; private var saved = ""; private var q = 0
    private val events = ArrayList<Obj>(); private val seen = LinkedHashMap<String, Int>(); private var tick = 0; private var record = 0; private var holder = ""; private var fresh = false
    private val seenFile = File(dir, "gorulen.txt"); private val gameFile = File(dir, "oyun.json"); private val setFile = File(dir, "kurallar.json"); private val recFile = File(dir, "rekor.json")
    @Volatile override var url: String? = null; set(v) { if (field != v) { field = v; tell() } }
    @Volatile private var stop = false

    init {
        dir.mkdirs()
        runCatching { seenFile.readLines().forEach { mark(it) } }
        runCatching { val m = Json.obj(setFile.readText()); rules = Rules().with(m); m.l("off").forEach { off += it.toString() }; m.l("names").forEachIndexed { i, s -> if (i < names.size) names[i] = s.toString() } }
        runCatching { val m = Json.obj(recFile.readText()); record = m.i("n"); holder = m.s("name") }
        runCatching { restore(Json.obj(gameFile.readText())) }
        if (clock) {
            thread(isDaemon = true, name = "tabu-saat") { var n = 0; while (!stop) { runCatching { tick(); if (++n % 30 == 0) synchronized(lock) { links.forEach { it.ws?.ping(); it.out("{\"t\":\"p\"}") } } }.onFailure { it.printStackTrace() }; Thread.sleep(100) } }
            thread(isDaemon = true, name = "tabu-kart") { while (!stop) { news(); var n = 0; while (!stop && n++ < 6 * 60) Thread.sleep(60_000) } }
        }
    }
    override fun close() { stop = true; synchronized(lock) { links.forEach { it.ws?.close() }; links.clear() } }

    /** GitHub'daki kart dosyasına bakar; oyun sürerken gelen kartlar sıradaki karttan başlayarak kullanılır. */
    fun news() { val n = runCatching { cards.refresh() }.getOrNull() ?: return; synchronized(lock) { tell(); if (step == Step.LOBBY && n > 0) note("$n yeni kart geldi") } }

    // Kişiler

    fun online(p: Player) = links.any { it.seen && !it.board && it.dev == p.dev }
    private fun of(dev: String) = if (dev.isEmpty()) null else players.firstOrNull { it.dev == dev }
    private fun by(id: Int) = players.firstOrNull { it.id == id }
    private fun boss() = players.firstOrNull { online(it) }
    private fun free(n: String): String { var k = n; var i = 2; while (players.any { it.name.equals(k, true) }) k = "${n.take(11)} ${i++}"; return k }
    private fun say(l: PartyLink, x: String) = l.out(Json.write(mapOf("t" to "err", "x" to x)))
    private fun note(x: String) { val t = Json.write(mapOf("t" to "note", "x" to x)); links.forEach { if (it.seen) it.out(t) } }
    private fun who(l: PartyLink, err: String? = null, left: Boolean = false) = l.out(Json.write(mapOf("t" to "who", "err" to err, "left" to left, "gone" to players.filter { !online(it) }.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av) })))
    private fun remove(p: Player, err: String?) { players -= p; links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, err) }; save(); tell() }
    /** Robot kelime anlatamaz: kalkanın sırasını takım arkadaşı alır. Takım boşalırsa ya da oyun takımsızsa oyun biter. */
    private fun rise(p: Player, err: String) {
        val told = p.id == teller && step != Step.SUM; players -= p; links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, err, true) }
        if (p.side >= 0 && (rules.teams == 0 || order.any { s -> players.none { it.side == s } })) { note("${p.name} ayrıldı, oyun bitti"); return over() }
        note("${p.name} oyundan ayrıldı"); val n = if (told) choose() else null
        if (n != null) { keep = step == Step.PLAY || keep; teller = n.id; card = null; step = Step.READY; why = ""; away = AWAY; event("ready") }
        save(); tell()
    }
    private fun smallest() = (0 until rules.teams.coerceAtLeast(2)).minByOrNull { t -> players.count { it.team == t } } ?: 0
    private val running get() = step == Step.READY || step == Step.PLAY || step == Step.SUM

    /** Bu turda ne yapar: tell anlatır, guess tahmin eder, check denetler, watch izler. */
    fun role(p: Player): String = when {
        !running || p.side < 0 -> "watch"; p.id == teller -> "tell"
        rules.teams == 0 -> if (p.id == mate) "guess" else "check"
        p.side == cur() -> "guess"; else -> "check"
    }
    fun cur() = if (order.isEmpty()) -1 else order[turn % order.size]

    override fun face(l: PartyLink): Obj? = synchronized(lock) { if (l.board) null else of(l.dev)?.let { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av) } }
    override fun knows(dev: String) = synchronized(lock) { of(dev) != null }
    override fun devOf(id: Int) = synchronized(lock) { players.firstOrNull { it.id == id }?.dev }
    override fun leads(l: PartyLink) = synchronized(lock) { !l.board && l.seen && boss()?.dev == l.dev }
    override fun host() = synchronized(lock) { boss()?.name.orEmpty() }
    override fun info() = synchronized(lock) { players.count { online(it) } to step.name }

    override fun drop(l: PartyLink): Unit = synchronized(lock) { if (links.remove(l)) { if (!l.board) of(l.dev)?.gone = now(); tell() } }

    override fun handle(l: PartyLink, m: Obj): Unit = synchronized(lock) {
        val p = if (l.board) null else of(l.dev)
        when (m.s("t")) {
            "hello" -> { links += l; l.board = m.b("board"); l.dev = m.s("dev"); if (l.board || of(l.dev) != null) { l.seen = true; tell() } else who(l) }
            "join" -> if (!l.board && l in links && p == null) {
                if (players.size >= MAX_PLAYERS) return who(l, "Oyun dolu, en çok $MAX_PLAYERS kişi oynayabilir")
                val i = (players.maxOfOrNull { it.id } ?: 0) + 1; val used = players.map { it.color }
                val n = Player(i, free(Deck.clean(m.s("name"), 14).ifEmpty { "Oyuncu $i" }), (0 until MAX_PLAYERS).first { it !in used }, l.dev); n.team = smallest(); n.av = Door.av(m)
                // Süren takım oyununa en az kişili takımdan girer
                if (step != Step.LOBBY && rules.teams > 0) n.side = sides.minByOrNull { s -> players.count { it.side == s.id } }?.id ?: -1
                players += n; l.seen = true; save(); tell()
            }
            "claim" -> if (!l.board && l in links && p == null) {
                val x = by(m.i("id")) ?: return who(l)
                if (online(x)) return who(l, "${x.name} şu an bağlı")
                x.dev = l.dev; l.seen = true; save(); tell()
            }
            "me" -> if (p != null) { val n = Deck.clean(m.s("name"), 14); if (n.isNotEmpty() && !n.equals(p.name, true)) p.name = free(n); if (m["av"] != null) p.av = Door.av(m); save(); tell() }
            "leave" -> if (p != null && !running) remove(p, null)
            "quit" -> if (p != null && running) rise(p, "Oyundan ayrıldın")
            "team" -> { val x = if (m["id"] == null || !(l.board || boss() === p)) p else by(m.i("id")); val k = m.i("to", -1); if (x != null && step == Step.LOBBY && k in 0 until rules.teams) { x.team = k; save(); tell() } }
            "tname" -> { val k = m.i("k", p?.team ?: -1); val s = Deck.clean(m.s("x"), 14); if (step == Step.LOBBY && k in names.indices && s.isNotEmpty() && (l.board || p != null && (p.team == k || boss() === p))) { names[k] = s; keepRules(); tell() } }
            "word" -> if (l.board || p != null) { val e = cards.add(m.s("w"), m.s("ban")); if (e != null) say(l, e) else { l.out(Json.write(mapOf("t" to "note", "x" to "Kelime eklendi"))); tell() } }
            "unword" -> if (l.board || p != null) { cards.remove(m.s("w")); tell() }
            "emo" -> if (p != null && running && now() - p.emo > 350) { p.emo = now(); event("emo", "e" to m.i("k").coerceIn(0, 3), "p" to p.id); tell() }
            "ready" -> if (p != null && p.id == teller && step == Step.READY && why.isEmpty()) play()
            "yes", "pass", "oops" -> if (p != null && p.id == teller && open(m)) when (m.s("t")) {
                "yes" -> close('y', p); "pass" -> if (passes != 0) { if (passes > 0) passes--; close('p', p) } else say(l, "Pas hakkın kalmadı"); else -> close('t', p, "self") }
            "buzz" -> if (p != null && role(p) == "check") {
                val k = m.i("i", -1); val c = if (m.i("no") == no) card else log.lastOrNull()?.card
                val w = if (k >= 0) c?.ban?.take(rules.ban)?.getOrNull(k) ?: "" else m.s("k").takeIf { it in FOULS } ?: ""
                if (open(m)) close('t', p, w)
                // Anlatan "Bildi"ye rakip düdüğünden az önce bastıysa düdük yine geçerlidir
                else log.lastOrNull()?.takeIf { step == Step.PLAY && it.no == m.i("no") && it.r == 'y' && now() - shut < LATE }?.let { e -> by(teller)?.let { it.right-- }; mark(e, 't', p, w); event("tabu", "no" to e.no, "by" to p.id); p.buzz++; save(); tell() }
            }
            "undo" -> if (p != null && (role(p) == "check" || boss() === p) || l.board) log.firstOrNull { it.no == m.i("no") && it.r == 't' }?.takeIf { step == Step.PLAY || step == Step.SUM }?.let { e -> by(e.by)?.let { if (e.why != "self") it.buzz-- }; mark(e, 'x', by(e.by), e.why); event("undo", "no" to e.no); save(); tell() }
            else -> if (l.board || l.seen && p != null && boss() === p) command(l, m)
        }
    }

    private fun command(l: PartyLink, m: Obj) {
        when (m.s("t")) {
            "rules" -> if (step == Step.LOBBY) { rules = rules.with(m.o("v") ?: return); if (rules.teams > 0) for (p in players) if (p.team >= rules.teams) p.team = -1; players.filter { it.team < 0 }.forEach { it.team = smallest() }; keepRules(); tell() }
            "topic" -> if (step == Step.LOBBY) { val n = m.s("n"); val all = cards.topics; if (n.isEmpty()) off.clear() else if (n in off) off -= n else if (all.count { it !in off } > 1 && n in all) off += n; keepRules(); tell() }
            "shuffle" -> if (step == Step.LOBBY && rules.teams > 0) { players.shuffled(rnd).forEachIndexed { i, p -> p.team = i % rules.teams }; save(); tell() }
            "start" -> if (step == Step.LOBBY) { players.removeAll { !online(it) && now() - it.gone > GRACE }; blocked()?.let { tell(); return say(l, it) }; begin() }
            "next" -> if (step == Step.SUM) advance()
            "skip" -> if (step == Step.READY || step == Step.PLAY) { if (log.isNotEmpty() || step == Step.PLAY) sum() else advance() }
            "hold" -> if (running) { held = m.b("on"); tick(); tell() }
            "finish" -> if (running) over()
            "again" -> if (step == Step.OVER) { step = Step.LOBBY; players.removeAll { !online(it) }; players.forEach { it.reset() }; sides.clear(); log.clear(); events.clear(); order = emptyList(); teller = -1; save(); tell() }
            "kick" -> by(m.i("id"))?.let { if (running) rise(it, "Oyundan çıkarıldın") else remove(it, "Oyundan çıkarıldın") }
        }
    }

    // Oyunun akışı

    fun blocked(): String? = when {
        players.size < 2 -> "En az 2 telefon katılmalı"
        rules.teams == 0 && players.size != 3 -> "Takımsız oyun tam 3 kişiyle oynanır"
        rules.teams > 0 && players.map { it.team }.distinct().size < 2 -> "En az iki takımda oyuncu olmalı"
        else -> null
    }
    /** Başlatmayı engellemeyen uyarı: tek telefonlu takımda tahmin edecek biri de olmalı. */
    private fun hint(): String? { if (rules.teams == 0 || players.size < 2) return null; val one = (0 until rules.teams).filter { t -> players.count { it.team == t } == 1 }; return if (one.isEmpty()) null else "${names[one[0]]} takımında tek telefon var, yanında telefonsuz tahmin edecek biri olmalı" }

    private fun begin() {
        players.forEach { it.reset() }; sides.clear(); log.clear(); events.clear(); golden = 0; turn = 0; held = false
        if (rules.teams == 0) players.shuffled(rnd).forEachIndexed { i, p -> p.side = i; sides += Side(i, p.name, p.color) }
        else for (t in 0 until rules.teams) { val l = players.filter { it.team == t }; if (l.isNotEmpty()) { sides += Side(sides.size, names[t], t); l.forEach { it.side = sides.size - 1 } } }
        order = sides.map { it.id }.shuffled(rnd); need = if (rules.goal <= 2) rules.goal * sides.maxOf { s -> players.count { it.side == s.id } } else 0
        prepare()
    }

    private fun choose(not: Int = -1): Player? = players.filter { it.side == cur() && it.id != not }.let { l -> (l.filter { online(it) }.ifEmpty { if (not < 0) l else emptyList() }).minWithOrNull(compareBy({ it.tells }, { it.id })) }

    private fun prepare() {
        log.clear(); no = 0; card = null; keep = false; away = AWAY; why = ""
        val p = choose(); if (p == null) return over()
        teller = p.id
        // Takımsızda tahmin eden her üç turda bir değişir, herkes herkesle eşleşir
        mate = if (rules.teams == 0) players.filter { it.side >= 0 && it.id != teller }.sortedBy { (it.side - p.side + 3) % 3 }.let { if (it.isEmpty()) -1 else it[(turn / 3) % it.size].id } else -1
        spin = if (rules.wheel && golden == 0) Spin.entries.random(rnd) else null
        dur = (if (golden > 0) GOLD else rules.secs * 1000L) + if (spin == Spin.SURE) 15_000 else 0; left = dur
        passes = if (golden > 0) 0 else if (spin == Spin.PAS) -1 else rules.pass
        step = Step.READY; event("ready"); save(); tell()
    }

    private fun play() { if (!keep) by(teller)!!.tells++; keep = false; step = Step.PLAY; deal(); event("go"); save(); tell() }

    private fun mark(k: String) { seen.remove(k); seen[k] = tick++ }
    private fun deal() {
        no++; val used = log.mapTo(HashSet()) { it.card.key }; card?.let { used += it.key }
        val base = cards.all.filter { it.topic !in off && it.key !in used }.ifEmpty { cards.all }
        val l = base.filter { it.topic == OWN || rules.level == 1 || (if (rules.level == 0) it.level == 1 else it.level >= 2) }.let { if (it.size < 15) base else it }
        if (l.isEmpty()) return over()
        // Görülmemiş kart bitince en eski görülenler döner
        val c = l.filter { it.key !in seen }.ifEmpty { l.sortedBy { seen[it.key] }.take(maxOf(5, l.size / 4)) }.random(rnd)
        card = c; mark(c.key); runCatching { seenFile.appendText(c.key + "\n") }
    }

    private fun open(m: Obj) = step == Step.PLAY && why.isEmpty() && left > 0 && card != null && m.i("no") == no
    private fun close(r: Char, p: Player, w: String = "") {
        val e = Entry(no, card!!, r); log += e; mark(e, r, p, w)
        if (r == 'y') p.right++; if (r == 't' && w != "self") p.buzz++
        shut = now(); event(when (r) { 'y' -> "yes"; 'p' -> "pass"; else -> "tabu" }, "no" to e.no, "by" to p.id); deal(); save(); tell()
    }
    /** Kartın sonucunu yazar; önceki sonucun puanını geri alır. */
    private fun mark(e: Entry, r: Char, p: Player?, w: String) {
        e.pts.forEach { (s, n) -> sides.firstOrNull { it.id == s }?.let { it.score -= n } }
        val ours = if (rules.teams == 0) listOfNotNull(by(teller)?.side, by(mate)?.side) else listOf(cur()); val k = if (spin == Spin.CIFT) 2 else 1
        e.r = r; e.by = p?.id ?: -1; e.why = w
        e.pts = when (r) { 'y' -> ours.associateWith { k }; 't' -> if (rules.rival) order.filter { it !in ours }.associateWith { 1 } else ours.associateWith { -1 }; else -> emptyMap() }
        e.pts.forEach { (s, n) -> sides.firstOrNull { it.id == s }?.let { it.score += n } }
    }

    private fun sum() {
        card?.let { if (step == Step.PLAY) log += Entry(no, it, 'u') }; card = null; step = Step.SUM; left = SUM_MS; why = ""
        val n = log.count { it.r == 'y' }; by(teller)?.let { p -> p.best = maxOf(p.best, n); if (n > record) { fresh = record > 0; record = n; holder = p.name; runCatching { recFile.writeText(Json.write(mapOf("n" to n, "name" to p.name))) } } else fresh = false }
        event("sum", "rec" to fresh); save(); tell()
    }

    private fun advance() {
        turn++
        if (turn % order.size == 0) {
            val r = turn / order.size; val top = order.maxOf { id -> sides[id].score }; val best = order.filter { sides[it].score == top }
            if (golden > 0 || (if (need > 0) r >= need else top >= rules.goal)) {
                if (best.size == 1 || !rules.gold || golden >= 5) return over()
                golden++; order = best; turn = 0; event("gold")
            }
        }
        prepare()
    }
    private fun over() { step = Step.OVER; card = null; held = false; why = ""; left = 0; event("over"); save(); tell() }

    private fun stuck(): String = when {
        held -> "held"; links.none { it.board && it.seen } -> "board"; players.none { online(it) } -> "none"
        step == Step.SUM -> ""; by(teller)?.let { online(it) } != true -> "teller"
        step == Step.PLAY && players.none { role(it) == "check" && online(it) } -> "check"; else -> ""
    }

    fun tick(): Unit = synchronized(lock) {
        val t = now(); val dt = (t - last).coerceIn(0, 1000); last = t
        if (!running) return
        val w = stuck(); if (w != why) { why = w; if (w == "teller") away = AWAY; tell() }
        if (w == "teller") {
            away -= dt; if (away > 0) return
            // Anlatan dönmedi: kalan süreyle takım arkadaşı anlatır, kimse yoksa sıra geçer
            val p = if (rules.teams == 0) null else choose(teller); away = AWAY
            if (p == null) { if (step == Step.PLAY || log.isNotEmpty()) sum() else if (players.any { role(it) != "tell" && online(it) }) advance(); return }
            keep = step == Step.PLAY || keep; teller = p.id; card = null; step = Step.READY; why = ""; event("ready"); save(); tell(); return
        }
        if (w.isNotEmpty() || step == Step.READY) return
        left -= dt; if (left > 0) return
        if (step == Step.PLAY) sum() else advance()
    }

    // Görünüm ve kayıt

    private fun event(k: String, vararg v: Pair<String, Any?>) { events += mapOf("q" to ++q, "k" to k) + v; while (events.size > 8) events.removeAt(0) }
    private fun json(c: Card, ban: Boolean = true): Obj = linkedMapOf<String, Any?>("w" to c.word, "c" to c.topic, "l" to c.level).also { if (ban) it["b"] = c.ban.take(rules.ban) }
    private fun json(e: Entry): Obj = linkedMapOf("no" to e.no, "r" to e.r.toString(), "by" to e.by, "why" to e.why, "pts" to (e.pts.values.firstOrNull() ?: 0), "card" to json(e.card))

    private fun tell(): Unit = synchronized(lock) {
        val boss = boss()?.id; val all = cards.topics
        val base = linkedMapOf<String, Any?>("t" to "view", "step" to step.name, "rules" to rules.toMap(), "mode" to rules.mode, "boss" to boss, "mt" to running, "url" to url, "topics" to all.map { t -> mapOf("n" to t, "on" to (t !in off)) },
            "players" to players.map { p -> linkedMapOf("id" to p.id, "name" to p.name, "color" to p.color, "av" to p.av, "on" to online(p), "team" to p.team, "side" to p.side, "role" to role(p), "tells" to p.tells, "right" to p.right, "buzz" to p.buzz, "best" to p.best) }, "names" to names, "rec" to record, "recBy" to holder, "ev" to events.toList())
        if (step == Step.LOBBY) { base["cards"] = cards.all.size; base["own"] = cards.own.map { it.word }; base["blocked"] = blocked(); base["hint"] = hint() }
        else { base += mapOf("sides" to sides.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "score" to it.score) }, "cur" to cur(), "teller" to teller, "mate" to mate, "left" to left.coerceAtLeast(0), "dur" to dur, "why" to why, "paused" to why.isNotEmpty(), "held" to held,
            "spin" to spin?.ordinal, "spinText" to spin?.title, "speech" to (spin?.speech == true), "pass" to passes, "no" to no, "log" to log.map { json(it) }, "round" to (if (order.isEmpty()) 0 else turn / order.size + 1), "need" to need, "gold" to golden, "then" to after()) }
        for (l in links) if (l.seen) {
            val p = if (l.board) null else of(l.dev); if (p == null) { l.out(Json.write(base)); continue }
            val r = role(p); val c = card; l.out(Json.write(base + mapOf("me" to p.id, "role" to r, "card" to if (c != null && step == Step.PLAY && why.isEmpty() && (r == "tell" || r == "check")) json(c) else null)))
        }
    }
    /** Sıradaki anlatanın adı (tur bitiminde gösterilir). */
    private fun after(): Obj? { if (order.isEmpty()) return null; val s = order[(turn + 1) % order.size]; val p = players.filter { it.side == s }.minWithOrNull(compareBy({ if (online(it)) 0 else 1 }, { it.tells + if (it.id == teller && step == Step.READY) 1 else 0 }, { it.id })); return mapOf("side" to s, "p" to p?.id) }

    private fun keepRules() { runCatching { setFile.writeText(Json.write(rules.toMap() + mapOf("off" to off.toList(), "names" to names))) }; save() }

    private fun full(c: Card): Obj = mapOf("w" to c.word, "c" to c.topic, "l" to c.level, "b" to c.ban)
    private fun card(m: Obj) = Card(m.s("w"), m.s("c"), m.i("l", 2), m.l("b").map { it.toString() })
    private fun save() {
        val t = Json.write(mapOf("step" to step.name, "rules" to rules.toMap(), "order" to order, "turn" to turn, "need" to need, "gold" to golden, "teller" to teller, "mate" to mate, "no" to no, "pass" to passes, "spin" to (spin?.ordinal ?: -1), "dur" to dur, "left" to left, "keep" to keep,
            "card" to card?.let { full(it) }, "log" to log.map { e -> mapOf("no" to e.no, "r" to e.r.toString(), "by" to e.by, "why" to e.why, "pts" to e.pts.flatMap { listOf(it.key, it.value) }, "card" to full(e.card)) },
            "sides" to sides.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "score" to it.score) },
            "players" to players.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av, "dev" to it.dev, "team" to it.team, "side" to it.side, "tells" to it.tells, "right" to it.right, "buzz" to it.buzz, "best" to it.best) }))
        if (t == saved) return; saved = t
        runCatching { val n = File(dir, "oyun.yeni"); n.writeText(t); if (!n.renameTo(gameFile)) { gameFile.delete(); n.renameTo(gameFile) } }
    }

    private fun restore(m: Obj) {
        val s = Step.valueOf(m.s("step"))
        m.objs("players").forEach { o -> players += Player(o.i("id"), o.s("name"), o.i("color"), o.s("dev")).apply { av = o.i("av", -1); team = o.i("team"); side = o.i("side", -1); tells = o.i("tells"); right = o.i("right"); buzz = o.i("buzz"); best = o.i("best") } }
        if (s == Step.LOBBY) return
        rules = Rules().with(m.o("rules")!!); m.objs("sides").forEach { o -> sides += Side(o.i("id"), o.s("name"), o.i("color")).apply { score = o.i("score") } }
        order = m.ints("order"); turn = m.i("turn"); need = m.i("need"); golden = m.i("gold"); teller = m.i("teller", -1); mate = m.i("mate", -1); no = m.i("no"); passes = m.i("pass"); spin = Spin.entries.getOrNull(m.i("spin", -1)); dur = m.n("dur"); left = m.n("left"); keep = m.b("keep")
        card = m.o("card")?.let { card(it) }; m.objs("log").forEach { o -> log += Entry(o.i("no"), card(o.o("card")!!), o.s("r")[0], o.i("by", -1), o.s("why"), o.ints("pts").chunked(2).associate { it[0] to it[1] }) }
        step = s
    }

    companion object {
        val TEAMS = listOf("Ateşler", "Dalgalar", "Yıldızlar", "Kaktüsler"); val FOULS = setOf("hand", "part", "wheel")
        const val AWAY = 15_000L; const val SUM_MS = 20_000L; const val GOLD = 30_000L; const val LATE = 3_000L; private const val GRACE = 120_000L
    }
}
