package com.virtus.tombala.uno

import com.virtus.tombala.poly.*
import java.io.File
import java.net.InetAddress
import kotlin.concurrent.thread
import kotlin.random.Random

const val UNO_PORT = 8800
const val MAX_PLAYERS = 10
private const val GRACE = 120_000L

enum class Step { LOBBY, PLAY, ROUND, OVER }

/** [dev]: telefonun gizli numarası; kopan oyuncu bununla kendi yerine döner. [at]: bu eldeki sırası, sonradan katılan sonraki ele kadar -1. */
class Player(val id: Int, var name: String, var color: Int, var dev: String) { var score = 0; var at = -1; var wins = 0; var last = 0; var gone = -GRACE }

/**
 * TVuno masası: televizyon oyunu yürütür, telefonlar yerel ağdan katılır. Bir oyuncunun kartları yalnız onun telefonuna gider;
 * televizyon ve ötekiler kart sayısını görür. Yarım oyunlar cihazda saklanır, bekleme ekranından sürdürülür ya da silinir.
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
    private var left = 0L; private var key = -1; private var fast = HashSet<Int>()
    private var held = false; private var paused = false; private var last = now(); private var saved = ""
    @Volatile override var url: String? = null; set(v) { if (field != v) { field = v; tell() } }
    @Volatile private var stop = false

    init {
        dir.mkdirs(); runCatching { val s = File(dir, "acik.txt").readText().trim(); if (s.isNotEmpty()) open(s) }
        if (id.isEmpty()) runCatching { rules = Rules(Json.obj(File(dir, "kurallar.json").readText())) }
        if (clock) thread(isDaemon = true, name = "tvuno-saat") { var n = 0; while (!stop) { runCatching { tick(); if (++n % 30 == 0) synchronized(lock) { links.forEach { it.ws?.ping(); it.out("{\"t\":\"p\"}") } } }.onFailure { it.printStackTrace() }; Thread.sleep(100) } }
    }
    override fun close() { stop = true; synchronized(lock) { links.forEach { it.ws?.close() }; links.clear() } }

    // Kişiler

    fun online(p: Player) = links.any { it.seen && !it.board && it.dev == p.dev }
    private fun of(dev: String) = if (dev.isEmpty()) null else players.firstOrNull { it.dev == dev }
    /** Telefonunun ekranı kısa süre kapanan masadan düşmez. */
    private fun left(p: Player) = !online(p) && now() - p.gone > GRACE
    /** Bağlı ilk oyuncu telefonundan da başlatabilir ve ilerletebilir. */
    private fun boss() = players.firstOrNull { online(it) }
    private fun clean(s: String) = s.filter { it >= ' ' && it != '<' }.trim().replace(Regex("\\s+"), " ").take(14)
    private fun free(n: String): String { var k = n; var i = 2; while (players.any { it.name.equals(k, true) }) k = "${n.take(11)} ${i++}"; return k }
    private fun say(l: PartyLink, x: String) = l.out(Json.write(mapOf("t" to "err", "x" to x)))
    private fun note(x: String) { val t = Json.write(mapOf("t" to "note", "x" to x)); links.forEach { it.out(t) } }
    private fun who(l: PartyLink, err: String? = null) = l.out(Json.write(mapOf("t" to "who", "err" to err, "gone" to players.filter { !online(it) }.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color) })))
    private fun remove(p: Player, err: String?) { players -= p; links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, err) }; save(); tell() }

    override fun drop(l: PartyLink): Unit = synchronized(lock) { if (links.remove(l)) { if (!l.board) of(l.dev)?.gone = now(); tell() } }

    override fun handle(l: PartyLink, m: Obj): Unit = synchronized(lock) {
        val p = if (l.board) null else of(l.dev)
        when (m.s("t")) {
            "hello" -> { links += l; l.board = m.b("board"); l.dev = m.s("dev"); if (l.board || of(l.dev) != null) { l.seen = true; tell() } else who(l) }
            "join" -> if (!l.board && l in links && of(l.dev) == null) {
                if (players.size >= MAX_PLAYERS) return who(l, "Masa dolu, en çok $MAX_PLAYERS kişi oynayabilir")
                val i = (players.maxOfOrNull { it.id } ?: 0) + 1; val used = players.map { it.color }
                players += Player(i, free(clean(m.s("name")).ifEmpty { "Oyuncu $i" }), (0 until MAX_PLAYERS).first { it !in used }, l.dev); l.seen = true; save(); tell()
            }
            "claim" -> if (!l.board && l in links && of(l.dev) == null) {
                val x = players.firstOrNull { it.id == m.i("id") } ?: return who(l)
                if (online(x)) return who(l, "${x.name} şu an bağlı")
                x.dev = l.dev; l.seen = true; save(); tell()
            }
            "leave" -> if (p != null && (step != Step.PLAY || p.at < 0)) remove(p, null)
            "act" -> { val g = game; val a = m.o("a")
                if (p != null && l.seen && g != null && a != null && step == Step.PLAY && !paused && p.at >= 0) {
                    val e = g.act(p.at, if (a["who"] != null) a + ("who" to (players.firstOrNull { it.id == a.i("who") }?.at ?: -1)) else a)
                    if (e == null) { fast -= p.at; after() } else { if (e.isNotEmpty()) say(l, e); tell() }
                } }
            else -> if (l.board || l.seen && p != null && boss() === p) command(l, m)
        }
    }

    private fun command(l: PartyLink, m: Obj) {
        when (m.s("t")) {
            "rules" -> if (step == Step.LOBBY) { rules = rules.with(m.o("v") ?: return); runCatching { File(dir, "kurallar.json").writeText(Json.write(rules.toMap())) }; tell() }
            "start" -> if (step == Step.LOBBY) { players.removeAll(::left); blocked()?.let { return say(l, it) }; id = newId(); round = 0; players.forEach { it.score = 0; it.wins = 0; it.last = 0 }; first = rnd.nextInt(players.size); begin() }
            "next" -> if (step == Step.ROUND) { blocked()?.let { return say(l, it) }; begin() }
            "again" -> if (step == Step.OVER) lobby(true)
            // Masa kaydedilir, sonra bekleme ekranından sürdürülür
            "park" -> if (step == Step.PLAY || step == Step.ROUND) { save(); lobby(false); note("Oyun kaydedildi") }
            "finish" -> if (step == Step.PLAY || step == Step.ROUND) { step = Step.OVER; save(); tell() }
            "hold" -> if (step == Step.PLAY) { held = m.b("on"); tell() }
            "kick" -> players.firstOrNull { it.id == m.i("id") }?.let { if (step != Step.PLAY || it.at < 0) remove(it, "Masadan çıkarıldın") }
            "open" -> if (step == Step.LOBBY && l.board) { val here = players.toList(); if (runCatching { open(m.s("id")) }.getOrDefault(false)) { links.forEach { if (!it.board) { it.seen = of(it.dev) != null; if (!it.seen) who(it, if (here.any { p -> p.dev == it.dev }) "Kayıtlı oyun açıldı, adını seç ya da katıl" else null) } }; save(); tell() } else say(l, "Bu oyun açılamadı") }
            "del" -> if (step == Step.LOBBY && l.board) { m.s("id").takeIf { x -> x.all { it.isLetterOrDigit() } }?.let { File(dir, "masa-$it.json").delete() }; tell() }
        }
    }

    // Oyunun akışı

    private fun blocked(): String? { val k = players.size; val m = rules.mode; return when { k < m.min -> if (m.min == 2) "En az 2 oyuncu gerekiyor" else "${m.title} için en az ${m.min} oyuncu gerekiyor"; k > m.max -> "${m.title} en çok ${m.max} kişiyle oynanır"; m == Mode.TAKIM && k % 2 == 1 -> "Takım için çift sayıda oyuncu gerekiyor"; else -> null } }
    private fun newId() = String(CharArray(10) { "abcdefghjkmnpqrstuvwxyz23456789"[rnd.nextInt(31)] })

    private fun begin() {
        players.forEachIndexed { i, p -> p.at = i; p.last = 0 }; round++; fast.clear(); held = false; key = -1
        game = Engine(rules, players.size, rnd, null, (first + round - 1) % players.size); step = Step.PLAY; after()
    }
    private fun lobby(erase: Boolean) { if (erase && id.isNotEmpty()) File(dir, "masa-$id.json").delete(); id = ""; game = null; step = Step.LOBBY; held = false; players.removeAll(::left); players.forEach { it.at = -1; it.score = 0 }; runCatching { File(dir, "acik.txt").writeText("") }; saved = ""; tell() }

    private fun after() {
        val g = game ?: return
        if (g.over && step == Step.PLAY) {
            for (p in players) if (p.at >= 0) { val win = g.team(p.at) == g.team(g.winner); p.last = if (win) g.gained else 0; p.score += p.last; if (win) p.wins++ }
            step = if (rules.goal == 0 || players.any { it.score >= rules.goal }) Step.OVER else Step.ROUND; left = 30_000
        }
        save(); tell()
    }

    /** Sırası gelen telefon yoksa ya da süresi dolarsa yerine oynanır; yokken ilk hamle beklenir, sonrakiler çabuk geçer. */
    fun tick(): Unit = synchronized(lock) {
        val t = now(); val dt = (t - last).coerceIn(0, 1000); last = t
        if (step != Step.PLAY && step != Step.ROUND) return
        val p = held || links.none { it.board && it.seen } || players.none { online(it) }
        if (p != paused) { paused = p; tell() }
        if (p) return
        if (step == Step.ROUND) { left -= dt; if (left <= 0) { if (blocked() == null) begin() else left = 30_000 }; return }
        val g = game ?: return; val w = g.waiting(); if (w.isEmpty()) return
        val gone = w.filter { i -> players.none { it.at == i && online(it) } }
        val k = g.rev * 2 + if (gone.isEmpty()) 0 else 1
        if (k != key) { key = k; left = if (gone.isNotEmpty()) (if (gone.all { it in fast }) AWAY_NEXT else AWAY_FIRST) else if (rules.limit == 0) Long.MAX_VALUE else rules.limit * 1000L + LEAD; tell(); return }
        if (left == Long.MAX_VALUE) return
        left -= dt; if (left > 0) return
        for (i in gone.ifEmpty { w }) { if (i in gone) fast += i; g.auto(i) }
        after()
    }

    // Görünüm ve kayıt

    private fun ranked(): List<Player> { val g = game; return players.sortedWith(compareByDescending<Player> { it.score }.thenByDescending { it.wins }.thenBy { p -> if (g == null || p.at < 0) 9999 else if (p.at in g.out) 5000 else g.points(p.at) }.thenBy { it.id }) }

    private var list: List<Obj> = emptyList()
    private fun shelf() { list = dir.listFiles().orEmpty().filter { it.name.startsWith("masa-") && it.name.endsWith(".json") }.sortedByDescending { it.lastModified() }.take(8).mapNotNull { f -> runCatching { val m = Json.obj(f.readText()); mapOf("id" to m.s("id"), "at" to f.lastModified(), "mode" to (m.o("rules")?.i("mode") ?: 0), "round" to m.i("round"), "over" to (m.s("step") == "OVER"), "names" to m.objs("players").map { it.s("name") }) }.getOrNull() } }

    private fun tell(): Unit = synchronized(lock) {
        val g = if (step == Step.LOBBY) null else game; val boss = boss()?.id; if (step == Step.LOBBY) shelf()
        val base = linkedMapOf<String, Any?>("t" to "view", "step" to step.name, "round" to round, "rules" to rules.toMap(), "goal" to rules.goal, "boss" to boss, "url" to url, "paused" to (paused && step != Step.LOBBY && step != Step.OVER), "held" to held, "left" to if (left == Long.MAX_VALUE) -1 else left.coerceAtLeast(0),
            "players" to ranked().mapIndexed { i, p -> linkedMapOf<String, Any?>("id" to p.id, "name" to p.name, "color" to p.color, "on" to online(p), "score" to p.score, "last" to p.last, "wins" to p.wins, "rank" to i + 1, "at" to p.at).also { x -> if (g != null && p.at >= 0) { x["cards"] = g.hands[p.at].size; x["out"] = p.at in g.out; x["said"] = p.at in g.said; x["power"] = g.power[p.at]; x["team"] = g.team(p.at); if (g.over) x["points"] = g.points(p.at) } } })
        if (step == Step.LOBBY) { base["spec"] = Rules.spec; base["saved"] = list; base["blocked"] = blocked() }
        if (g != null) base["g"] = linkedMapOf<String, Any?>("cur" to g.cur, "wait" to g.waiting(), "dir" to g.dir, "pen" to g.pen, "penColor" to g.penColor, "doubt" to g.doubt, "ask" to g.ask, "dark" to g.dark, "open" to g.open, "over" to g.over, "winner" to g.winner, "gained" to g.gained, "deck" to g.draw.size, "rev" to g.rev,
            "piles" to g.piles.map { mapOf("f" to g.json(it.face, it.cards.last()), "c" to it.color, "lit" to it.lit, "heat" to (if (it.cap == 0) 0 else if (it.load >= 4) 2 else if (it.load >= 2) 1 else 0), "n" to it.cards.size) }, "ev" to g.events.toList())
        for (l in links) if (l.seen) { val me = if (l.board) null else of(l.dev); l.out(Json.write(if (me == null) base else base + mine(me, g))) }
    }

    /** Yalnız sahibine giden bölüm: eli ve yapabilecekleri. */
    private fun mine(p: Player, g: Engine?): Obj {
        if (g == null || p.at < 0) return mapOf("me" to p.id)
        val i = p.at; val my = i in g.waiting(); val turn = !g.over && i == g.cur; val o = if (turn) g.options(i) else emptyList()
        return mapOf("me" to p.id, "hand" to g.hands[i].map { c -> linkedMapOf<String, Any?>("id" to c.id, "f" to g.json(g.face(c), c)).also { x ->
            if (rules.mode == Mode.GUC && c.b != null) x["b"] = g.json(c.b)
            if (rules.mode == Mode.IKIYUZ) x["b"] = g.json(if (g.dark) c.a else c.b!!)
            val a = o.filter { it.first === c }; a.filter { !it.second }.map { it.third }.let { if (it.isNotEmpty()) x["can"] = it }; if (a.any { it.second }) x["flex"] = true; if (g.canJump(i, c)) x["jump"] = true
        } }, "my" to mapOf("turn" to turn, "wait" to my, "draw" to g.canDraw(i), "pass" to g.canPass(i), "take" to (turn && (g.pen > 0 || g.penColor >= 0)), "doubt" to (turn && g.doubt >= 0), "ask" to (turn && g.ask > 0), "give" to (g.give.isNotEmpty() && i in g.waiting()), "drawn" to g.drawn, "pair" to (turn && g.pair >= 0),
            "call" to (!g.over && (g.hands[i].size == 2 && i !in g.said || g.open >= 0 && g.team(g.open) == g.team(i))), "catch" to if (g.open >= 0 && g.team(g.open) != g.team(i) && i !in g.out) g.open else null),
            "peek" to g.peek?.takeIf { it.first == i }?.let { x -> mapOf("p" to x.second, "l" to x.third.map { g.json(g.face(it), it) }) })
    }

    private fun save() {
        if (id.isEmpty() || step == Step.LOBBY) return
        val t = Json.write(mapOf("id" to id, "step" to step.name, "round" to round, "first" to first, "rules" to rules.toMap(), "game" to game?.save(), "players" to players.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "dev" to it.dev, "score" to it.score, "at" to it.at, "wins" to it.wins, "last" to it.last) }))
        if (t == saved) return; saved = t
        runCatching { val f = File(dir, "masa-$id.json"); val n = File(dir, "masa.yeni"); n.writeText(t); if (!n.renameTo(f)) { f.delete(); n.renameTo(f) }; File(dir, "acik.txt").writeText(id) }
    }

    private fun open(s: String): Boolean {
        val m = Json.obj(File(dir, "masa-${s.filter { it.isLetterOrDigit() }}.json").readText()); val r = Rules(m.o("rules")!!); val g = m.o("game")!!; val e = Engine(r, g.i("n"), rnd, g)
        players.clear(); m.objs("players").forEach { o -> players += Player(o.i("id"), o.s("name"), o.i("color"), o.s("dev")).apply { score = o.i("score"); at = o.i("at", -1); wins = o.i("wins"); last = o.i("last") } }
        id = m.s("id"); round = m.i("round"); first = m.i("first"); rules = r; game = e; step = Step.valueOf(m.s("step")); left = 30_000; key = -1; fast.clear(); held = false; return true
    }

    companion object { const val AWAY_FIRST = 15_000L; const val AWAY_NEXT = 2_500L; private const val LEAD = 1_500L }
}
