package com.virtus.tombala.kart

import com.virtus.tombala.poly.*
import java.io.File
import java.net.InetAddress
import kotlin.concurrent.thread
import kotlin.random.Random

const val BATAK_PORT = 8850
const val PIS_PORT = 8860
const val MAX_PLAYERS = 10
private const val GRACE = 120_000L

enum class Step { LOBBY, PLAY, ROUND, OVER }

/** [dev]: telefonun gizli numarası; kopan oyuncu bununla kendi yerine döner. [at]: masadaki sırası, bekleyende -1. */
class Player(val id: Int, var name: String, var color: Int, var dev: String, val bot: Boolean = false) { /** Kalkan birinin yerine oturan robot. */ var sub = false; var av = -1; var score = 0; var at = -1; var wins = 0; var last = 0; var gone = -GRACE }

/**
 * Batak ve Pis Yedili masası: TVuno masasının düzeni, kurallar [kind]'ın [Engine]'inde. Bir oyuncunun kartları yalnız onun telefonuna gider.
 * Masa doluysa fazla gelen bekler; kuran bekleyeni bir robotun yerine oturtabilir.
 */
class Table(private val kind: Kind, private val dir: File, private val now: () -> Long = { System.nanoTime() / 1_000_000 }, private val rnd: Random = Random, clock: Boolean = true) : PartyGame {
    val lock = Any()
    val links = LinkedHashSet<PartyLink>()
    val players = ArrayList<Player>()
    var step = Step.LOBBY; private set
    var rules = Rules(kind); private set
    var game: Engine? = null; private set
    var id = ""; private set
    private var round = 0; private var first = 0
    private var left = 0L; private var key = -1; private val fast = HashSet<Int>()
    private val hosts = HashSet<String>()
    private var seen = 0; private var shown = 0
    private var held = false; private var paused = false; private var last = now(); private var saved = ""
    @Volatile override var url: String? = null; set(v) { if (field != v) { field = v; tell() } }
    @Volatile private var stop = false

    init {
        dir.mkdirs(); runCatching { val s = File(dir, "acik.txt").readText().trim(); if (s.isNotEmpty()) open(s) }
        if (id.isEmpty()) runCatching { rules = Rules(kind, Json.obj(File(dir, "kurallar.json").readText())) }
        if (clock) thread(isDaemon = true, name = "${kind.key}-saat") { var n = 0; while (!stop) { runCatching { tick(); if (++n % 30 == 0) synchronized(lock) { links.forEach { it.ws?.ping(); it.out("{\"t\":\"p\"}") } } }.onFailure { it.printStackTrace() }; Thread.sleep(100) } }
    }
    override fun close() { stop = true; synchronized(lock) { links.forEach { it.ws?.close() }; links.clear() } }

    // Kişiler

    fun online(p: Player) = p.bot || links.any { it.seen && !it.board && it.dev == p.dev }
    private fun of(dev: String) = if (dev.isEmpty()) null else players.firstOrNull { it.dev == dev && !it.bot }
    private fun left(p: Player) = !online(p) && now() - p.gone > GRACE
    private fun boss() = players.firstOrNull { !it.bot && it.dev in hosts && near(it) } ?: players.firstOrNull { !it.bot && near(it) }
    private fun hosting(l: PartyLink) = !l.guest && (l.board || l.dev in hosts)
    private fun near(p: Player) = links.any { it.seen && !it.board && !it.guest && it.dev == p.dev }
    override fun face(l: PartyLink): Obj? = synchronized(lock) { if (l.board) null else of(l.dev)?.let { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av) } }
    override fun knows(dev: String) = synchronized(lock) { of(dev) != null }
    override fun devOf(id: Int) = synchronized(lock) { players.firstOrNull { it.id == id && !it.bot }?.dev }
    override fun leads(l: PartyLink) = synchronized(lock) { !l.board && l.seen && boss()?.dev == l.dev }
    override fun host() = synchronized(lock) { boss()?.name.orEmpty() }
    override fun info() = synchronized(lock) { players.count { !it.bot && online(it) } to step.name }
    private fun humans() = players.count { !it.bot }
    private fun add(name: String, dev: String, bot: Boolean): Player { val i = (players.maxOfOrNull { it.id } ?: 0) + 1; val used = players.map { it.color }; return Player(i, free(name.ifEmpty { "Oyuncu $i" }), (0..30).first { it !in used }, dev, bot).also { players += it } }
    private fun clean(s: String) = s.filter { it >= ' ' && it != '<' }.trim().replace(Regex("\\s+"), " ").take(14)
    private fun free(n: String): String { var k = n; var i = 2; while (players.any { it.name.equals(k, true) }) k = "${n.take(11)} ${i++}"; return k }
    private fun say(l: PartyLink, x: String) = l.out(Json.write(mapOf("t" to "err", "x" to x)))
    private fun note(x: String) { val t = Json.write(mapOf("t" to "note", "x" to x)); links.forEach { if (it.seen) it.out(t) } }
    private fun who(l: PartyLink, err: String? = null, left: Boolean = false) = l.out(Json.write(mapOf("t" to "who", "err" to err, "left" to left, "gone" to players.filter { !online(it) }.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av) })))
    private fun remove(p: Player, err: String?) { players -= p; links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, err) }; save(); tell() }

    // Masa yönetimi: kalkanın yerine, eli ve puanı aynı kalarak robot oturur; gelen de robotun yerini öyle alır

    private val running get() = step == Step.PLAY || step == Step.ROUND
    private fun rise(p: Player, err: String) {
        val used = players.map { it.name }; val b = Player(players.maxOf { it.id } + 1, BOTS.firstOrNull { it !in used } ?: free("Robot"), p.color, "", true)
        b.score = p.score; b.at = p.at; b.wins = p.wins; b.last = p.last; b.sub = true; players[players.indexOf(p)] = b; fast -= b.at; key = -1; seen = 0
        links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, err, true) }; note("${p.name} masadan kalktı, yerine ${b.name} oturdu"); save(); tell()
    }
    private fun empty(): Player? = players.filter { it.bot && it.at >= 0 }.let { l -> l.firstOrNull { it.sub } ?: l.firstOrNull() }
    private fun sit(x: Player) {
        val b = empty() ?: return; x.at = b.at; x.color = b.color; x.score = b.score; x.wins = b.wins; x.last = b.last; players -= x; players[players.indexOf(b)] = x; fast -= x.at; key = -1; seen = 0
        note("${x.name}, ${b.name} yerine oturdu")
    }

    override fun drop(l: PartyLink): Unit = synchronized(lock) { if (links.remove(l)) { if (!l.board) of(l.dev)?.gone = now(); tell() } }

    override fun handle(l: PartyLink, m: Obj): Unit = synchronized(lock) {
        val p = if (l.board) null else of(l.dev)
        when (m.s("t")) {
            "hello" -> { links += l; l.board = m.b("board"); l.dev = m.s("dev"); if (m.b("host")) hosts += l.dev else hosts -= l.dev; if (l.board || of(l.dev) != null) { l.seen = true; tell() } else who(l) }
            "join" -> if (!l.board && l in links && of(l.dev) == null) {
                if (humans() >= MAX_PLAYERS) return who(l, "Masa dolu, en çok $MAX_PLAYERS kişi girebilir")
                val x = add(clean(m.s("name")), l.dev, false); x.av = Door.av(m); l.seen = true; if (running) sit(x); save(); tell()
            }
            "claim" -> if (!l.board && l in links && of(l.dev) == null) {
                val x = players.firstOrNull { it.id == m.i("id") && !it.bot } ?: return who(l)
                if (online(x)) return who(l, "${x.name} şu an bağlı")
                x.dev = l.dev; l.seen = true; save(); tell()
            }
            "me" -> if (p != null) { val n = clean(m.s("name")); if (n.isNotEmpty() && !n.equals(p.name, true)) p.name = free(n); if (m["av"] != null) p.av = Door.av(m); save(); tell() }
            "leave" -> if (p != null && (step != Step.PLAY || p.at < 0)) remove(p, null)
            "quit" -> if (p != null && running) { if (p.at < 0) remove(p, null) else if (players.none { it !== p && !it.bot && it.at >= 0 }) say(l, ALONE) else rise(p, "Masadan kalktın") }
            "help" -> { val g = game; if (p != null && g != null && step == Step.PLAY && p.at >= 0 && rules.on("hint")) g.tip(p.at)?.let { l.out(Json.write(mapOf("t" to "tip", "v" to it))) } }
            "act" -> { val g = game; val a = m.o("a")
                if (p != null && l.seen && g != null && a != null && step == Step.PLAY && !paused && p.at >= 0) { val e = g.act(p.at, a); if (e == null) { fast -= p.at; after() } else { if (e.isNotEmpty()) say(l, e); tell() } } }
            else -> if (!l.guest && (l.board || l.seen && p != null && boss() === p)) command(l, m)
        }
    }

    private fun keep(r: Rules) { rules = r; runCatching { File(dir, "kurallar.json").writeText(Json.write(rules.toMap())) }; tell() }
    private fun command(l: PartyLink, m: Obj) {
        when (m.s("t")) {
            "rules" -> if (step == Step.LOBBY) keep(rules.with(m.o("v") ?: return))
            "bots" -> if (step == Step.LOBBY) keep(rules.with(mapOf("bots" to m.i("n").coerceIn(0, 9))))
            "start" -> if (step == Step.LOBBY) { players.removeAll { it.bot || left(it) }; if (humans() == 0) return say(l, "En az bir oyuncu gerekiyor"); id = newId(); round = 0; players.forEach { it.at = -1; it.score = 0; it.wins = 0; it.last = 0 }; fill(); first = rnd.nextInt(seats()); begin() }
            "next" -> if (step == Step.ROUND) begin()
            "again" -> if (step == Step.OVER) lobby(true)
            "park" -> if (running) { save(); lobby(false); note("Oyun kaydedildi") }
            "finish" -> if (running) { step = Step.OVER; save(); tell() }
            "hold" -> if (step == Step.PLAY) { held = m.b("on"); tick(); tell() }
            "kick" -> players.firstOrNull { it.id == m.i("id") && !it.bot }?.let { if (running && it.at >= 0) rise(it, "Masadan kaldırıldın") else remove(it, "Masadan çıkarıldın") }
            "sit" -> { val x = players.firstOrNull { it.id == m.i("id") && !it.bot && it.at < 0 }; if (x != null && running) { if (empty() == null) say(l, "Boş yer yok, önce birini masadan kaldır") else { sit(x); save(); tell() } } }
            "open" -> if (step == Step.LOBBY && hosting(l)) { val here = players.toList(); if (runCatching { open(m.s("id")) }.getOrDefault(false)) { links.forEach { if (!it.board) { it.seen = of(it.dev) != null; if (!it.seen) who(it, if (here.any { p -> p.dev == it.dev }) "Kayıtlı oyun açıldı, adını seç ya da katıl" else null) } }; save(); tell() } else say(l, "Bu oyun açılamadı") }
            "del" -> if (step == Step.LOBBY && hosting(l)) { m.s("id").takeIf { x -> x.all { it.isLetterOrDigit() } }?.let { File(dir, "masa-$it.json").delete() }; tell() }
        }
    }

    // Oyunun akışı

    private fun newId() = String(CharArray(10) { "abcdefghjkmnpqrstuvwxyz23456789"[rnd.nextInt(31)] })
    private fun seats() = if (step == Step.LOBBY) rules.total(humans()) else players.count { it.at >= 0 }
    /** Eşli türde ilk oyuncunun karşısına seçilen eşi oturur. */
    private fun <T> paired(l: List<T>): List<T> = if (!rules.info.teams || l.size != 4) l else { val r = l.drop(1).toMutableList(); val e = r.removeAt(rules.pair); listOf(l[0], r[0], e, r[1]) }

    /** Yerler dolar: önce gelenler, sonra robotlar. Yer kalmazsa fazlası bekler, boşalan robot yerine oturur. */
    private fun fill() {
        val n = seats()
        if (step == Step.LOBBY) {
            val l = players.take(n).toMutableList(); val names = BOTS.filter { b -> players.none { it.name == b } }.shuffled(rnd).iterator(); while (l.size < n) l += add(names.next(), "", true)
            paired(l).forEachIndexed { i, p -> p.at = i }
        } else for (p in players.filter { !it.bot && it.at < 0 && online(it) }) {
            if (empty() != null) { sit(p); continue }
            // Kişi sayısı esnek oyunda yeni gelene yer açılır; ortalama puanla başlar
            val l = players.filter { it.at >= 0 }; if (l.size >= rules.info.max) break
            p.at = l.size; p.score = l.sumOf { it.score } / l.size
        }
        players.sortBy { if (it.at < 0) 99 else it.at }
    }
    private fun begin() {
        fill(); val n = players.count { it.at >= 0 }
        players.forEach { it.last = 0 }; round++; fast.clear(); held = false; key = -1; seen = 0; shown = 0
        game = kind.deal(rules, n, rnd, (first + round - 1) % n); step = Step.PLAY; after()
    }
    private fun lobby(erase: Boolean) { if (erase && id.isNotEmpty()) File(dir, "masa-$id.json").delete(); id = ""; game = null; step = Step.LOBBY; held = false; players.removeAll { it.bot || left(it) }; players.forEach { it.at = -1; it.score = 0 }; runCatching { File(dir, "acik.txt").writeText("") }; saved = ""; tell() }

    private fun after() {
        val g = game ?: return
        if (g.over && step == Step.PLAY) {
            val x = g.gains(); for (p in players) if (p.at >= 0) { p.last = x[p.at]; p.score += p.last; if (g.won(p.at)) p.wins++ }
            step = if (kind.done(rules, round, players.maxOf { it.score })) Step.OVER else Step.ROUND; left = 30_000
        }
        save(); tell()
    }

    /** Sırası gelen telefon yoksa ya da süresi dolarsa yerine oynanır; yokken ilk hamle beklenir, sonrakiler çabuk geçer. */
    fun tick(): Unit = synchronized(lock) {
        val t = now(); val dt = (t - last).coerceIn(0, 1000); last = t
        if (!running) return
        val p = held || links.none { it.seen && hosting(it) } || players.none { !it.bot && online(it) }
        if (p != paused) { paused = p; tell() }
        if (p) return
        if (step == Step.ROUND) { left -= dt; if (left <= 0) begin(); return }
        val g = game ?: return; val w = g.waiting().firstOrNull() ?: return; val q = players.firstOrNull { it.at == w } ?: return
        if (g is Pis && g.open >= 0) spy(g, dt)
        if (g.over || g.waiting().firstOrNull() != w) return
        if (q.bot) {
            if (seen != g.rev + 1) { seen = g.rev + 1; key = -1; left = show(g) + (if (players.none { !it.bot && it.at >= 0 }) 450L else 750L + rnd.nextInt(800)); if (g is Pis && g.open >= 0 && players.any { it.at == g.open && !it.bot }) left += 1500; tell() }
            left -= dt; if (left > 0) return
            val m = g.move(w, rules.level); if (g is Pis && g.hands[w].size == 2 && m.s("t") == "play" && g.calls(rules.level)) g.act(w, mapOf("t" to "call"))
            if (g.act(w, m) != null) g.auto(w)
            return after()
        }
        val on = online(q); val k = g.rev * 2 + if (on) 0 else 1
        if (k != key) { key = k; seen = 0; left = if (!on) (if (w in fast) AWAY_NEXT else AWAY_FIRST) else if (rules.limit == 0 || humans() == 1) Long.MAX_VALUE else rules.limit * 1000L + show(g) + LEAD; tell(); return }
        if (left == Long.MAX_VALUE) return
        left -= dt; if (left > 0) return
        if (!on) fast += w; g.auto(w); after()
    }
    private var spyRev = -1; private var spyIn = 0L
    /** Tek kartını haber vermeyeni robotlar da yakalar, ama önce ona bir an tanırlar. */
    private fun spy(g: Pis, dt: Long) {
        if (spyRev != g.seq) { spyRev = g.seq; val b = players.filter { it.bot && it.at >= 0 && it.at != g.open }; spyIn = if (b.isNotEmpty() && g.catches(rules.level)) 2200L + rnd.nextInt(1200) else Long.MAX_VALUE }
        if (spyIn == Long.MAX_VALUE) return
        spyIn -= dt; if (spyIn > 0) return
        spyIn = Long.MAX_VALUE; val b = players.filter { it.bot && it.at >= 0 && it.at != g.open }.randomOrNull(rnd) ?: return; if (g.act(b.at, mapOf("t" to "catch")) == null) after()
    }
    /** Son hamlenin ekranda süreceği süre. */
    private fun show(g: Engine): Long { if (shown > g.seq) shown = 0; val l = g.events.filter { it.i("q") > shown }; shown = g.seq; return l.sumOf(kind::show).coerceAtMost(4500) }

    // Görünüm ve kayıt

    private fun ranked(): List<Player> { val s = if (kind.low) 1 else -1; return players.sortedWith(compareBy<Player> { if (it.at < 0) 1 else 0 }.thenBy { it.score * s }.thenByDescending { it.wins }.thenBy { it.id }) }
    private var list: List<Obj> = emptyList()
    private fun shelf() { list = dir.listFiles().orEmpty().filter { it.name.startsWith("masa-") && it.name.endsWith(".json") }.sortedByDescending { it.lastModified() }.take(8).mapNotNull { f -> runCatching { val m = Json.obj(f.readText()); mapOf("id" to m.s("id"), "at" to f.lastModified(), "mode" to (m.o("rules")?.i("mode") ?: 0), "round" to m.i("round"), "over" to (m.s("step") == "OVER"), "names" to m.objs("players").map { it.s("name") }) }.getOrNull() } }

    private fun tell(): Unit = synchronized(lock) {
        val g = if (step == Step.LOBBY) null else game; val boss = boss()?.id; if (step == Step.LOBBY) shelf()
        val base = linkedMapOf<String, Any?>("t" to "view", "step" to step.name, "round" to round, "rules" to rules.toMap(), "mode" to rules.info.title, "teams" to rules.info.teams, "goal" to rules["hands"], "boss" to boss, "mt" to running, "tv" to links.any { it.board && it.seen }, "url" to url, "paused" to (paused && running), "held" to held, "left" to if (left == Long.MAX_VALUE) -1 else left.coerceAtLeast(0),
            "id" to id, "players" to ranked().mapIndexed { i, p -> linkedMapOf<String, Any?>("id" to p.id, "name" to p.name, "color" to p.color, "av" to p.av, "bot" to p.bot, "on" to online(p), "score" to p.score, "last" to p.last, "wins" to p.wins, "rank" to i + 1, "at" to p.at).also { x -> if (g != null && p.at >= 0) x.putAll(g.seat(p.at)) } })
        if (step == Step.LOBBY) { val h = humans(); val n = rules.total(h); base["spec"] = kind.spec; base["saved"] = list; base["blocked"] = if (h == 0) "Oyuncu bekleniyor" else null; base["bots"] = (n - h).coerceAtLeast(0); if (rules.info.min != rules.info.max) base["botMax"] = (rules.info.max - h).coerceAtLeast(0); base["extra"] = (h - n).coerceAtLeast(0)
            if (rules.info.teams && h > 0) base["pairs"] = paired((players.filter { !it.bot }.map { it.name } + List(4) { "Robot" }).take(4)) }
        if (g != null) base["g"] = g.view() + mapOf("cur" to g.cur, "wait" to g.waiting(), "over" to g.over, "rev" to g.rev, "ev" to g.events.toList())
        for (l in links) if (l.seen) { val me = if (l.board) null else of(l.dev); l.out(Json.write(if (me == null) base else base + (if (g == null || me.at < 0) mapOf("me" to me.id) else mapOf("me" to me.id) + g.mine(me.at)))) }
    }

    private fun save() {
        if (id.isEmpty() || step == Step.LOBBY) return
        val t = Json.write(mapOf("id" to id, "step" to step.name, "round" to round, "first" to first, "rules" to rules.toMap(), "game" to game?.save(), "players" to players.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av, "dev" to it.dev, "bot" to it.bot, "sub" to it.sub, "score" to it.score, "at" to it.at, "wins" to it.wins, "last" to it.last) }))
        if (t == saved) return; saved = t
        runCatching { val f = File(dir, "masa-$id.json"); val n = File(dir, "masa.yeni"); n.writeText(t); if (!n.renameTo(f)) { f.delete(); n.renameTo(f) }; File(dir, "acik.txt").writeText(id) }
    }

    private fun open(s: String): Boolean {
        val m = Json.obj(File(dir, "masa-${s.filter { it.isLetterOrDigit() }}.json").readText()); val r = Rules(kind, m.o("rules")!!); val e = kind.load(r, m.o("game")!!, rnd)
        players.clear(); m.objs("players").forEach { o -> players += Player(o.i("id"), o.s("name"), o.i("color"), o.s("dev"), o.b("bot")).apply { sub = o.b("sub"); av = o.i("av", -1); score = o.i("score"); at = o.i("at", -1); wins = o.i("wins"); last = o.i("last") } }
        id = m.s("id"); round = m.i("round"); first = m.i("first"); rules = r; game = e; step = Step.valueOf(m.s("step")); left = 30_000; key = -1; seen = 0; shown = 0; fast.clear(); held = false; return true
    }

    companion object { const val AWAY_FIRST = 15_000L; const val AWAY_NEXT = 2_500L; private const val LEAD = 1_500L; val BOTS = listOf("Rıza", "Sevim", "Cemal", "Nuri", "Pakize", "Kazım", "Neriman", "Hikmet", "Şaban", "Müzeyyen", "Bedia", "Cevat") }
}
