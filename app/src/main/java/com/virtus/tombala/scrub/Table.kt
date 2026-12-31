package com.virtus.tombala.scrub

import com.virtus.tombala.poly.*
import java.io.File
import kotlin.concurrent.thread
import kotlin.random.Random

const val SCRUB_PORT = 8830
const val SCRUB_EN_PORT = 8840
const val MAX_PLAY = 8
const val MAX_SCRUB = 12
private const val GRACE = 120_000L

enum class Step { LOBBY, PLAY, QUIZ, OVER }

/** [dev]: telefonun gizli numarası, kopan oyuncu bununla yerine döner. [at]: koltuğu ya da takımı, -1 ise izler. [level]: İngilizce seviyesi (0 = A1). */
class Player(val id: Int, var name: String, var color: Int, var dev: String, val bot: Boolean = false) { /** Kalkan birinin yerine oturan robot. */ var sub = false; var av = -1; var at = -1; var level = 1; var help = false; var gone = -GRACE }

/** Mini test sorusu. [kind] 0 İngilizcesi verilir, 1 Türkçesi verilir, 2 cümledeki boşluk. */
class Ask(val card: Card, val kind: Int, val opts: List<String>, val right: Int)
class Exam(val asks: List<Ask>) { val given = ArrayList<Int>(); val good get() = given.withIndex().count { (i, x) -> asks[i].right == x } }

/**
 * scrubTV masası: televizyon (ya da kuran telefon) oyunu yürütür, telefonlar yerel ağdan katılır. Taşlar yalnız o koltuğun telefonlarına gider.
 * Yarım oyun cihazda saklanır. Her oyuncunun bilemediği kelimeler de saklanır ve sonraki oyunda ipucu olarak döner.
 */
class Table(private val dir: File, private val dict: Dict, private val own: Own, private val now: () -> Long = { System.nanoTime() / 1_000_000 }, private val rnd: Random = Random, clock: Boolean = true) : PartyGame {
    private val lang = dict.lang
    val lock = Any()
    val links = LinkedHashSet<PartyLink>()
    val players = ArrayList<Player>()
    var step = Step.LOBBY; private set
    var rules = Rules(tr = lang.tr); private set
    var game: Engine? = null; private set
    var id = ""; private set
    private var teams = false
    private var left = 0L; private var key = ""; private val fast = HashSet<Int>()
    private val hosts = HashSet<String>()
    private var held = false; private var paused = false; private var last = now(); private var saved = ""
    @Volatile override var url: String? = null; set(v) { if (field != v) { field = v; tell() } }
    @Volatile private var stop = false

    /** Masaya sorulan kelime: çoğunluk evet derse sözlüğe girer. */
    private class Vote(val by: Player, val puts: List<Put>, val words: List<String>, var left: Long) { val yes = HashSet<Int>(); val no = HashSet<Int>() }
    private var vote: Vote? = null
    /** İtiraz süresi. [ok] kabul edenler, [bot] itiraz edecek rakibin koltuğu ve bekleyeceği süre. */
    private class Check(var left: Long, val bad: List<String>, val bot: Int, var botIn: Long) { val ok = HashSet<Int>() }
    private var check: Check? = null
    private class Job(val rev: Int) { @Volatile var done = false; @Volatile var move: Move? = null }
    private var job: Job? = null
    private class Hint(val rev: Int, val move: Move, var step: Int)
    private val hints = HashMap<Int, Hint>(); private var seeking = -1
    private val drafts = HashMap<Int, List<Put>>()
    private var exams = HashMap<Int, Exam>(); private var gains = IntArray(0)

    /** Kişinin kelime defteri: [miss] bilemedikleri, [known] öğrendikleri. */
    private class Book { val miss = LinkedHashSet<String>(); val known = LinkedHashSet<String>() }
    private val books = HashMap<String, Book>(); private var record: Obj = emptyMap()

    init {
        dir.mkdirs()
        runCatching { val m = Json.obj(File(dir, "defter.json").readText()); for ((k, v) in m) { @Suppress("UNCHECKED_CAST") val o = v as Obj; books[k] = Book().apply { o.l("miss").forEach { miss += it.toString() }; o.l("known").forEach { known += it.toString() } } } }
        runCatching { record = Json.obj(File(dir, "rekor.json").readText()) }
        runCatching { val s = File(dir, "acik.txt").readText().trim(); if (s.isNotEmpty()) open(s) }
        if (id.isEmpty()) runCatching { rules = Rules(Json.obj(File(dir, "kurallar.json").readText()), lang.tr) }
        if (clock) thread(isDaemon = true, name = "scrub-saat") { var n = 0; while (!stop) { runCatching { tick(); if (++n % 30 == 0) synchronized(lock) { links.forEach { it.ws?.ping(); it.out("{\"t\":\"p\"}") } } }.onFailure { it.printStackTrace() }; Thread.sleep(100) } }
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
    private fun who(l: PartyLink, err: String? = null, left: Boolean = false) = l.out(Json.write(mapOf("t" to "who", "err" to err, "left" to left, "level" to rules.cefr, "gone" to players.filter { !online(it) }.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av) })))
    private fun remove(p: Player, err: String?) { players -= p; links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, err) }; save(); tell() }
    private fun add(name: String, dev: String, bot: Boolean): Player { val i = (players.maxOfOrNull { it.id } ?: 0) + 1; val used = players.map { it.color }; return Player(i, free(name.ifEmpty { "Oyuncu $i" }), (0..20).first { it !in used }, dev, bot).also { players += it } }
    private fun crew(at: Int) = players.filter { it.at == at }
    private fun botSeat(at: Int) = crew(at).let { it.isEmpty() || it.all { p -> p.bot } }

    // Masa yönetimi

    private val running get() = step == Step.PLAY || step == Step.QUIZ
    private fun rise(p: Player, err: String) {
        val at = p.at; players -= p; exams.remove(p.id); hints.remove(at); drafts.remove(at); if (vote?.by === p) vote = null; key = ""; fast -= at; var x = "${p.name} masadan kalktı"
        if (crew(at).isEmpty()) { val used = players.map { it.name }; val b = add(NAMES.firstOrNull { it !in used } ?: "Robot", "", true); b.at = at; if (!teams) b.color = p.color; b.sub = true; if (game?.cur == at) job = null; x += ", yerine ${b.name} oturdu" }
        links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, err, true) }; note(x); save(); tell()
    }
    private fun sit(x: Player): Boolean {
        val l = players.filter { it.bot && it.at >= 0 }; val b = l.firstOrNull { it.sub } ?: l.firstOrNull() ?: return false
        x.at = b.at; players -= b; if (!teams) x.color = b.color; if (game?.cur == x.at) job = null; key = ""; note("${x.name}, ${b.name} yerine oturdu"); return true
    }

    override fun drop(l: PartyLink): Unit = synchronized(lock) { if (links.remove(l)) { if (!l.board) of(l.dev)?.gone = now(); tell() } }

    override fun handle(l: PartyLink, m: Obj): Unit = synchronized(lock) {
        val p = if (l.board) null else of(l.dev)
        when (m.s("t")) {
            "hello" -> { links += l; l.board = m.b("board"); l.dev = m.s("dev"); if (m.b("host")) hosts += l.dev else hosts -= l.dev; if (l.board || of(l.dev) != null) { l.seen = true; tell() } else who(l) }
            "join" -> if (!l.board && l in links && of(l.dev) == null) {
                if (players.count { !it.bot } >= MAX_SCRUB) return who(l, "Masa dolu")
                val x = add(clean(m.s("name")), l.dev, false); x.av = Door.av(m); x.help = rules["help"]; x.level = m.i("level", rules.cefr).coerceIn(0, 5); l.seen = true
                if (hosting(l) && step == Step.LOBBY) { rules = rules.with(mapOf("cefr" to x.level)); keep() }
                // Oyun sürerken gelen, bilgisayarın yerini puanıyla ve taşlarıyla alır
                if (step == Step.PLAY) sit(x)
                save(); tell()
            }
            "claim" -> if (!l.board && l in links && of(l.dev) == null) {
                val x = players.firstOrNull { it.id == m.i("id") && !it.bot } ?: return who(l)
                if (online(x)) return who(l, "${x.name} şu an bağlı")
                books[x.dev]?.let { if (l.dev !in books) books[l.dev] = it }; x.dev = l.dev; l.seen = true; save(); tell()
            }
            "me" -> if (p != null) { val n = clean(m.s("name")); if (n.isNotEmpty() && !n.equals(p.name, true)) p.name = free(n); if (m["av"] != null) p.av = Door.av(m); save(); tell() }
            "leave" -> if (p != null && (step != Step.PLAY || p.at < 0)) remove(p, null)
            // Masadan kalkma: oyun sürer, takım arkadaşı yoksa yerine robot oturur
            "quit" -> if (p != null && running) { if (p.at < 0) remove(p, null) else if (players.none { it !== p && !it.bot && it.at >= 0 }) say(l, ALONE) else rise(p, "Masadan kalktın") }
            "help" -> if (p != null && rules["help"]) { p.help = m.b("on"); hints.remove(p.at); tell() }
            "level" -> if (p != null) { p.level = m.i("v").coerceIn(0, 5); hints.remove(p.at); save(); tell() }
            "act" -> { val g = game; val a = m.o("a"); if (p != null && l.seen && g != null && a != null && step == Step.PLAY && !paused && p.at >= 0) act(l, p, g, a) }
            "dr" -> { val g = game; if (p != null && g != null && step == Step.PLAY && p.at >= 0) draft(l, p, g, m) }
            "ans" -> if (p != null && step == Step.QUIZ) { val e = exams[p.id]; if (e != null && e.given.size < e.asks.size && m.i("i") == e.given.size) { e.given += m.i("v").coerceIn(0, 3); learn(p, e.asks[e.given.size - 1].card, e.given.last() == e.asks[e.given.size - 1].right); save(); tell() } }
            "card" -> { val w = lang.word(m.s("w")); val t = w?.let(lang::text) ?: m.s("w").take(15); val open = !(rules["dispute"] && step == Step.PLAY && m.b("look")); l.out(Json.write(mapOf("t" to "card", "w" to t, "look" to m.b("look"), "ok" to if (!open) null else w != null && dict.has(w, rules["suffix"]), "card" to dict.card(t)?.toMap()))) }
            "forget" -> if (p != null) { books[p.dev]?.miss?.clear(); note2(); tell() }
            else -> if (!l.guest && (l.board || l.seen && p != null && boss() === p)) command(l, m)
        }
    }

    private fun command(l: PartyLink, m: Obj) {
        when (m.s("t")) {
            "rules" -> if (step == Step.LOBBY) { val h = rules["help"]; val v = m.o("v") ?: return; rules = rules.with(v); if ("cefr" in v) players.forEach { it.level = rules.cefr }; if (rules["help"] != h) players.forEach { it.help = rules["help"] }; keep(); tell() }
            "bots" -> if (step == Step.LOBBY) { val n = m.i("n").coerceIn(0, 3); rules = rules.with(mapOf("bots" to (n > 0), "botn" to n)); keep(); tell() }
            "theme" -> { rules = rules.with(mapOf("theme" to m.i("v"))); if (step == Step.LOBBY) keep(); save(); tell() }
            "move" -> if (step == Step.LOBBY) { val i = players.indexOfFirst { it.id == m.i("id") }; if (i >= 0 && players.size > 1) { val p = players.removeAt(i); players.add((i + 1) % (players.size + 1), p); tell() } }
            "start" -> if (step == Step.LOBBY) { players.removeAll { it.bot || left(it) }; blocked()?.let { return say(l, it) }; begin() }
            "again" -> if (step == Step.OVER) lobby(true)
            "park" -> if (step == Step.PLAY || step == Step.QUIZ) { save(); lobby(false); note("Oyun kaydedildi") }
            "finish" -> if (step == Step.PLAY) { game?.gone(); vote = null; check = null; over() } else if (step == Step.QUIZ) graded()
            "hold" -> if (step == Step.PLAY || step == Step.QUIZ) { held = m.b("on"); tick(); tell() }
            "kick" -> players.firstOrNull { it.id == m.i("id") }?.let { if (running && it.at >= 0 && !it.bot) rise(it, "Masadan kaldırıldın") else if (!running || it.at < 0) remove(it, "Masadan çıkarıldın") }
            "sit" -> { val x = players.firstOrNull { it.id == m.i("id") && !it.bot && it.at < 0 }; if (x != null && step == Step.PLAY) { if (!sit(x)) say(l, "Boş yer yok, önce birini masadan kaldır") else { save(); tell() } } }
            "open" -> if (step == Step.LOBBY && hosting(l)) { val here = players.toList(); if (runCatching { open(m.s("id")) }.getOrDefault(false)) { links.forEach { if (!it.board) { it.seen = of(it.dev) != null; if (!it.seen) who(it, if (here.any { p -> p.dev == it.dev }) "Kayıtlı oyun açıldı, adını seç ya da katıl" else null) } }; save(); tell() } else say(l, "Bu oyun açılamadı") }
            "del" -> if (step == Step.LOBBY && hosting(l)) { m.s("id").takeIf { x -> x.all { it.isLetterOrDigit() } }?.let { File(dir, "masa-$it.json").delete() }; tell() }
        }
    }
    private fun keep() { runCatching { File(dir, "kurallar.json").writeText(Json.write(rules.toMap())) } }

    // Hamleler

    private fun puts(g: Engine, m: Obj) = m.ints("p").chunked(3).filter { it.size == 3 && it[1] in lang.tiles.indices }.map { Put(it[0], it[1], if (g.isBlank(it[1])) it[2] else lang.tiles[it[1]]) }

    private fun act(l: PartyLink, p: Player, g: Engine, a: Obj) {
        val t = a.s("t"); val c = check; val v = vote
        if (v != null) { if (t == "vote" && p.at != v.by.at) { (if (a.b("yes")) v.yes else v.no) += p.id; (if (a.b("yes")) v.no else v.yes) -= p.id; if (voters(v).all { it.id in v.yes || it.id in v.no }) count() else tell() }; return }
        if (c != null) { if (p.at != g.pending?.seat) { if (t == "dispute") { check = null; g.dispute(p.at, c.bad); after() } else if (t == "okay") { c.ok += p.id; if (players.none { !it.bot && it.at >= 0 && it.at != g.pending?.seat && online(it) && it.id !in c.ok } && c.bot < 0) { check = null; g.settle(); after() } else tell() } }; return }
        if (p.at != g.cur) return
        actor = p
        val e = when (t) {
            "play" -> { val x = puts(g, a); g.play(p.at, x) }
            "ask" -> { val x = puts(g, a); val k = g.look(p.at, x); val bad = if (k.err == null) g.unknown(k) else emptyList()
                if (rules["dispute"]) "" else if (k.err != null) k.err else if (bad.isEmpty()) g.play(p.at, x) else { val w = Vote(p, x, bad, 25_000); if (voters(w).isEmpty()) { bad.forEach(own::add); g.play(p.at, x) } else { vote = w; tell(); return } } }
            "swap" -> g.swap(p.at, a.ints("l")); "pass" -> g.pass(p.at)
            "hint" -> { hint(p, g); return }
            else -> ""
        }
        if (e == null) { fast -= p.at; after() } else { if (e.isNotEmpty()) say(l, e); tell() }
    }
    private var actor: Player? = null
    private fun voters(v: Vote) = players.filter { !it.bot && it.at != v.by.at && online(it) }
    private fun count() {
        val v = vote ?: return; val g = game ?: return; vote = null
        if (v.yes.size > v.no.size) { v.words.forEach(own::add); actor = v.by; note("Masa kabul etti: ${v.words.joinToString(", ")}"); if (g.play(v.by.at, v.puts) == null) return after() } else note("Masa kabul etmedi: ${v.words.joinToString(", ")}")
        tell()
    }

    /** Telefonda dizilen ama oynanmamış taşlar: puanı sahibine, yerleri ötekilere gider; harfleri yalnız takım arkadaşı görür. */
    private fun draft(l: PartyLink, p: Player, g: Engine, m: Obj) {
        val x = puts(g, m); if (p.at == g.cur) drafts[p.at] = x
        if (x.isNotEmpty()) { val k = g.look(p.at, x); l.out(Json.write(mapOf("t" to "pv", "k" to m.i("k"), "err" to k.err, "s" to k.points, "seven" to k.seven, "w" to k.words.map { mapOf("w" to it.text, "s" to it.points, "ok" to if (rules["dispute"]) null else g.unknown(Look(null, listOf(it))).isEmpty()) }, "x" to reward(p, k.words) + x.sumOf { g.gifts[it.cell] ?: 0 }))) }
        if (p.at != g.cur) return
        val a = Json.write(mapOf("t" to "dr", "p" to p.at, "c" to x.map { it.cell })); val b = Json.write(mapOf("t" to "dr", "p" to p.at, "c" to x.map { it.cell }, "m" to x.flatMap { listOf(it.cell, it.tile, it.letter) }))
        for (o in links) if (o !== l && o.seen) o.out(if (!o.board && of(o.dev)?.at == p.at) b else a)
    }

    /** İngilizcede kendi seviyendeki kelime 5, üstündeki 10, defterdeki (önce bilemediğin) kelime 10 puan daha getirir. */
    private fun reward(p: Player?, l: List<Made>): Int {
        if (lang.tr || p == null || p.bot) return 0; val b = books[p.dev]; var s = 0
        for (w in l) { val c = dict.card(w.text) ?: continue; val k = c.base.ifEmpty { c.word }; if (c.level - 1 == p.level) s += 5 else if (c.level - 1 > p.level) s += 10; if (b != null && k in b.miss) s += 10 }
        return s
    }

    // İpucu

    private fun wish(p: Player): (Move) -> Int = { m ->
        val c = dict.card(m.word); val b = books[p.dev]; var s = minOf(m.points, 40) - maxOf(0, m.word.length - 6) * 3
        if (c == null) s -= 40 else if (!lang.tr) { val k = c.base.ifEmpty { c.word }; if (b != null && k in b.miss) s += 60; if (c.level == 0 || c.level - 1 > p.level) s -= 50 else if (c.level - 1 == p.level) s += 10 }; s }
    private fun hint(p: Player, g: Engine) {
        val h = hints[p.at]?.takeIf { it.rev == g.rev }
        if (h != null) { if (h.step < 3) { h.step = if (p.help) 3 else h.step + 1; if (!p.help) g.debt[p.at] += COST[h.step - 1] }; return tell() }
        seek(p, g, !p.help)
    }
    /** Hamle aramak uzun sürebilir, kilidin dışında yapılır. [pay] ise ilk ipucunun bedeli yazılır. */
    private fun seek(p: Player, g: Engine, pay: Boolean) {
        if (seeking == g.rev) return; val rev = g.rev; seeking = rev; val b = brain(g, p.at, false)
        thread(isDaemon = true, name = "scrub-ipucu") {
            val w = wish(p); val best = runCatching { b.find(3000).moves.maxByOrNull(w) }.getOrNull()
            synchronized(lock) { seeking = -1; if (game === g && g.rev == rev && step == Step.PLAY) { if (best == null) links.filter { it.dev == p.dev && !it.board }.forEach { say(it, "Bu taşlarla bildiğim bir kelime yok, taş değiştir") } else { hints[p.at] = Hint(rev, best, 1); if (pay) g.debt[p.at] += COST[0] }; tell() } }
        }
    }
    private fun brain(g: Engine, at: Int, full: Boolean) = Brain(g, g.racks[at].toList(), if (full) dict.full else dict.easy) { dict.has(it, rules["suffix"]) }

    // Oyunun akışı

    private fun blocked(): String? { val k = players.count { !it.bot }; return if (k == 0) "En az bir oyuncu gerekiyor" else if (seats(k) < 2) "En az 2 oyuncu gerekiyor" else null }
    /** [h] kişiyle kurulan masadaki koltuk ya da takım sayısı. */
    private fun seats(h: Int): Int { val t = if (rules.teams > 0) rules.teams else if (h > 4) 4 else 0; return if (t > 0 && h > 1) if (rules["bots"]) t else minOf(t, h) else rules.total(h) }
    private fun newId() = String(CharArray(10) { "abcdefghjkmnpqrstuvwxyz23456789"[rnd.nextInt(31)] })

    private fun begin() {
        val h = players.take(MAX_PLAY); players.forEach { it.at = -1 }; val t = if (rules.teams > 0) rules.teams else if (h.size > 4) 4 else 0; teams = t > 0 && h.size > 1
        val n = seats(h.size)
        h.forEachIndexed { i, p -> p.at = i % n }; val names = NAMES.shuffled(rnd); for (i in 0 until n) if (crew(i).isEmpty()) add(names[i], "", true).at = i
        id = newId(); game = engine(n, null, rnd.nextInt(n)); step = Step.PLAY; exams = HashMap(); gains = IntArray(n); held = false; vote = null; check = null; fast.clear(); hints.clear(); drafts.clear(); key = ""; job = null; after()
    }
    private fun engine(n: Int, s: Obj?, first: Int) = Engine(lang, rules, n, rnd, s, first, { dict.has(it, rules["suffix"]) }) { _, l -> reward(actor, l) }
    private fun lobby(erase: Boolean) { if (erase && id.isNotEmpty()) File(dir, "masa-$id.json").delete(); id = ""; game = null; step = Step.LOBBY; held = false; vote = null; check = null; job = null; players.removeAll { it.bot || left(it) }; players.forEach { it.at = -1 }; runCatching { File(dir, "acik.txt").writeText("") }; saved = ""; tell() }

    private fun after() {
        val g = game ?: return; drafts.clear()
        val x = g.pending
        if (x != null && check == null) { val bad = x.words.filter { w -> lang.word(w)?.let { !dict.has(it, rules["suffix"]) } != false }; val b = (0 until g.n).filter { it != x.seat && botSeat(it) }; check = Check(12_000, bad, if (bad.isNotEmpty() && b.isNotEmpty() && rnd.nextInt(100) < listOf(25, 60, 92)[rules.level]) b.random(rnd) else -1, 2500L + rnd.nextInt(3500)) }
        if (x == null) { g.history.lastOrNull()?.let { d -> if (d !== marked) { marked = d; mark(d) } }; if (g.over && step == Step.PLAY) return over() }
        save(); tell()
    }
    private var marked: Done? = null
    /** Kesinleşen hamle: defterdeki kelime öğrenilmiş sayılır, rekor yazılır. */
    private fun mark(d: Done) {
        actor?.takeIf { it.at == d.seat && !it.bot }?.let { p -> val b = books[p.dev]; if (b != null) { for (w in d.words) dict.card(w)?.let { c -> val k = c.base.ifEmpty { c.word }; if (b.miss.remove(k)) { b.known += k; note("${p.name} \"$k\" kelimesini öğrendi") } }; note2() } }
        if (!botSeat(d.seat) && d.points > record.i("s")) { record = mapOf("w" to d.words[0], "s" to d.points, "who" to title(d.seat)); fresh = true; runCatching { File(dir, "rekor.json").writeText(Json.write(record)) } }
    }
    private var fresh = false
    private fun learn(p: Player, c: Card, ok: Boolean) { val b = books.getOrPut(p.dev) { Book() }; if (ok) { if (b.miss.remove(c.word) || true) b.known += c.word } else { b.known -= c.word; b.miss += c.word; while (b.miss.size > 60) b.miss.remove(b.miss.first()) }; note2() }
    private fun note2() { runCatching { File(dir, "defter.json").writeText(Json.write(books.mapValues { mapOf("miss" to it.value.miss.toList(), "known" to it.value.known.toList().takeLast(400)) })) } }

    private fun over() {
        val g = game ?: return; check = null; vote = null; job = null
        val pool = if (rules["minitest"]) g.history.flatMap { it.words }.mapNotNull(dict::card).map { c -> if (c.base.isEmpty()) c else dict.card(c.base) ?: c }.filter { it.mean.isNotEmpty() }.distinctBy { it.word } else emptyList()
        val h = players.filter { !it.bot && it.at >= 0 && online(it) }
        if (pool.size >= 3 && h.isNotEmpty()) { exams = HashMap(); val wrong = decoys(); for (p in h) exams[p.id] = exam(p, pool, wrong); step = Step.QUIZ; left = 120_000 } else step = Step.OVER
        save(); tell()
    }
    private fun decoys(): List<Card> { val l = ArrayList<Card>(); var k = 0; while (l.size < 60 && k++ < 3000) dict.some(rnd)?.let { if (it.mean.isNotEmpty() && (lang.tr || it.level in 1..4)) l += it }; return l }
    /** Oynanan kelimelerden altı soru, varsa defterden iki soru daha. Önce kişinin seviyesine yakın kelimeler. */
    private fun exam(p: Player, pool: List<Card>, wrong: List<Card>): Exam {
        val near = pool.shuffled(rnd).sortedBy { if (it.level == 0) 3 else kotlin.math.abs(it.level - 1 - p.level) }.take(6); val old = (books[p.dev]?.miss ?: emptySet()).filter { w -> near.none { it.word == w } }.shuffled(rnd).take(2).mapNotNull(dict::card)
        return Exam((near + old).shuffled(rnd).map { c ->
            val gap = c.ex.isNotEmpty() && Regex("\\b${c.word}\\b", RegexOption.IGNORE_CASE).containsMatchIn(c.ex); val kind = if (lang.tr) 0 else rnd.nextInt(if (gap) 3 else 2); fun face(x: Card) = if (kind == 0) x.mean else x.word
            val no = (wrong + pool).shuffled(rnd).filter { it.word != c.word && it.mean.split(", ").none { m -> m in c.mean.split(", ") } }.map(::face).distinct().filter { it != face(c) }.take(3); val o = (no + face(c)).shuffled(rnd); Ask(c, kind, o, o.indexOf(face(c))) })
    }
    private fun graded() {
        val g = game ?: return; if (step != Step.QUIZ) return
        for (i in 0 until g.n) { val e = crew(i).mapNotNull { exams[it.id] }; if (e.isNotEmpty()) { gains[i] = 5 * Math.round(e.sumOf { it.good }.toFloat() / e.size); g.score[i] += gains[i] } }
        step = Step.OVER; save(); tell()
    }

    /** Saat: rakip düşünür gibi bekleyip oynar, süresi dolan pas geçer, telefonu kopanın yerine 15 saniye sonra kolay rakip oynar. */
    fun tick(): Unit = synchronized(lock) {
        val t = now(); val dt = (t - last).coerceIn(0, 1000); last = t
        if (step != Step.PLAY && step != Step.QUIZ) return
        val p = held || links.none { it.seen && hosting(it) } || players.none { !it.bot && online(it) }
        if (p != paused) { paused = p; tell() }
        if (p) return
        if (step == Step.QUIZ) { left -= dt; if (left <= 0 || players.none { q -> exams[q.id]?.let { it.given.size < it.asks.size } == true && online(q) }) { if (left > 1600) left = 1600 else if (left <= 0) graded() }; return }
        val g = game ?: return; if (g.over) return
        vote?.let { it.left -= dt; if (it.left <= 0) count(); return }
        check?.let { c -> c.left -= dt; c.botIn -= dt; if (c.bot >= 0 && c.botIn <= 0) { check = null; g.dispute(c.bot, c.bad); after() } else if (c.left <= 0) { check = null; g.settle(); after() }; return }
        val at = g.cur; val bot = botSeat(at); val gone = !bot && crew(at).none(::online); val auto = bot || gone && at in fast
        val k = "$at/${g.rev}/$gone"
        if (k != key) {
            key = k; left = if (bot) 1800L + rnd.nextInt(2600) else if (gone) if (at in fast) 1500 else AWAY else if (rules.limit == 0 || players.count { !it.bot && it.at >= 0 } == 1 && g.n > 1 && rules["help"]) Long.MAX_VALUE else rules.limit * 1000L + 1500
            job = null; if (auto) think(g, at, bot); if (!bot && !gone) crew(at).firstOrNull { it.help && online(it) }?.let { if (rules["help"] && hints[at]?.rev != g.rev) seek(it, g, false) }
            tell(); return
        }
        if (left == Long.MAX_VALUE) return
        left -= dt; if (left > 0) return
        if (gone && at !in fast) { fast += at; key = ""; return }
        if (!auto) { g.pass(at, true); after(); return }
        val j = job ?: return think(g, at, bot); if (!j.done) return; job = null; actor = crew(at).firstOrNull { it.bot }
        val m = j.move; if (m == null || g.play(at, m.puts) != null) { val r = g.racks[at]; if (g.bag.size >= RACK) g.swap(at, r.shuffled(rnd).take(1 + r.size / 2)) else g.pass(at) }
        after()
    }
    private fun think(g: Engine, at: Int, bot: Boolean) {
        val j = Job(g.rev); job = j; val lv = if (bot) rules.level else 0; val b = brain(g, at, lv == 2); val rack = g.racks[at].toList(); val top = if (lang.tr) 9 else (players.filter { !it.bot && it.at >= 0 }.maxOfOrNull { it.level } ?: 1) + 1 + lv
        thread(isDaemon = true, name = "scrub-rakip") {
            j.move = runCatching { val l = b.find().moves; val seen = HashMap<String, Boolean>(); val k = if (lang.tr || lv == 2) l else l.filter { m -> seen.getOrPut(m.word) { (dict.card(m.word)?.level ?: 9) in 1..top } }; choose(k.ifEmpty { l }, lv, g, rack, rnd) }.onFailure { it.printStackTrace() }.getOrNull(); j.done = true
        }
    }

    // Görünüm ve kayıt

    fun title(at: Int) = if (teams) TEAMS[at] else crew(at).firstOrNull()?.name ?: "?"
    private var list: List<Obj> = emptyList()
    private fun shelf() { list = dir.listFiles().orEmpty().filter { it.name.startsWith("masa-") && it.name.endsWith(".json") }.sortedByDescending { it.lastModified() }.take(8).mapNotNull { f -> runCatching { val m = Json.obj(f.readText()); mapOf("id" to m.s("id"), "at" to f.lastModified(), "n" to (m.o("game")?.objs("history")?.size ?: 0), "over" to (m.s("step") == "OVER"), "names" to m.objs("players").map { it.s("name") }) }.getOrNull() } }

    private fun seats(g: Engine): List<Obj> { val order = (0 until g.n).sortedByDescending { g.score[it] }; return (0 until g.n).map { i -> val c = crew(i); linkedMapOf("at" to i, "name" to title(i), "color" to if (teams) i else c.firstOrNull()?.color ?: 0, "bot" to botSeat(i), "on" to c.any(::online), "score" to g.score[i], "n" to g.racks[i].size, "crew" to if (teams) c.map { mapOf("name" to it.name, "color" to it.color, "av" to it.av, "bot" to it.bot, "on" to online(it)) } else null, "rank" to 1 + order.count { g.score[it] > g.score[i] }, "rest" to if (g.over) g.rest[i] else 0, "gain" to if (step == Step.OVER) gains.getOrElse(i) { 0 } else 0) } }

    private fun tell(): Unit = synchronized(lock) {
        val g = if (step == Step.LOBBY) null else game; if (step == Step.LOBBY) shelf()
        val base = linkedMapOf<String, Any?>("t" to "view", "step" to step.name, "id" to id, "lang" to lang.code, "rules" to rules.toMap(), "boss" to boss()?.id, "mt" to running, "url" to url, "paused" to (paused && (step == Step.PLAY || step == Step.QUIZ)), "held" to held, "teams" to teams, "record" to record,
            "left" to if (vote != null) vote!!.left else if (check != null) check!!.left else if (left == Long.MAX_VALUE) -1 else left.coerceAtLeast(0),
            "players" to players.map { p -> linkedMapOf("id" to p.id, "name" to p.name, "color" to p.color, "av" to p.av, "bot" to p.bot, "on" to online(p), "at" to p.at, "level" to p.level) })
        if (step == Step.LOBBY) { base["spec"] = Rules.spec(lang.tr); base["saved"] = list; base["blocked"] = blocked(); val h = players.count { !it.bot }; base["bots"] = (seats(minOf(h, MAX_PLAY)) - h).coerceAtLeast(0); base["botMax"] = if (rules.teams > 0) 0 else (4 - h).coerceIn(0, 3) }
        if (g != null) {
            base["abc"] = mapOf("l" to lang.letters, "v" to lang.value, "b" to BONUS)
            val d = g.pending ?: g.history.lastOrNull(); val played = d?.words.orEmpty().mapNotNull(dict::card).map { it.toMap() }
            base["g"] = linkedMapOf<String, Any?>("n" to g.n, "cur" to g.cur, "rev" to g.rev, "over" to g.over, "bag" to g.bag.size, "board" to (0 until CELLS).filter { g.board[it] >= 0 }.flatMap { listOf(it, g.board[it], g.letter(g.board[it])) }, "gifts" to g.gifts.flatMap { listOf(it.key, it.value) }, "seats" to seats(g), "ev" to g.events.toList(), "last" to d?.let { mapOf("p" to it.seat, "w" to it.words, "s" to it.total, "c" to it.puts.map { q -> q.cell }) }, "cards" to played, "log" to g.history.takeLast(14).map { mapOf("p" to it.seat, "w" to it.words[0], "s" to it.total) }, "draft" to drafts[g.cur]?.map { it.cell })
            check?.let { base["check"] = mapOf("p" to g.pending?.seat, "w" to g.pending?.words, "ok" to it.ok.toList()) }
            vote?.let { base["vote"] = mapOf("p" to it.by.at, "who" to it.by.name, "w" to it.words, "yes" to it.yes.toList(), "no" to it.no.toList(), "of" to voters(it).size) }
            if (step == Step.QUIZ) base["quiz"] = players.filter { it.id in exams }.map { mapOf("id" to it.id, "n" to exams[it.id]!!.given.size, "of" to exams[it.id]!!.asks.size, "good" to exams[it.id]!!.good) }
            if (step == Step.OVER) base["sum"] = sum(g)
        }
        for (l in links) if (l.seen) { val me = if (l.board) null else of(l.dev); l.out(Json.write(if (me == null) base else base + mine(me, g))) }
        fresh = false
    }
    private fun sum(g: Engine): Obj { val h = g.history; val b = h.maxByOrNull { it.points }; val long = h.flatMap { d -> d.words.map { it to d.seat } }.maxByOrNull { it.first.length }
        return mapOf("moves" to h.size, "best" to b?.let { mapOf("w" to it.words[0], "s" to it.points, "p" to it.seat) }, "long" to long?.let { mapOf("w" to it.first, "p" to it.second) }, "sevens" to h.count { it.seven }, "avg" to (0 until g.n).map { i -> h.filter { it.seat == i }.let { l -> if (l.isEmpty()) 0 else l.sumOf { it.points } / l.size } }, "record" to (b != null && !botSeat(b.seat) && b.points == record.i("s") && b.words[0] == record.s("w")), "words" to h.flatMap { it.words }.distinct().mapNotNull(dict::card).filter { it.mean.isNotEmpty() }.sortedByDescending { it.level }.take(40).map { mapOf("w" to it.word, "m" to it.mean, "l" to it.level, "s" to it.say) }) }

    /** Yalnız sahibine giden bölüm: taşları, ipucu, kelime defteri ve mini test sorusu. */
    private fun mine(p: Player, g: Engine?): Obj {
        val b = books[p.dev]; val m = linkedMapOf<String, Any?>("me" to p.id, "at" to p.at, "help" to p.help, "level" to p.level, "book" to mapOf("miss" to (b?.miss?.toList()?.takeLast(60)?.map { w -> dict.card(w)?.let { mapOf("w" to w, "m" to it.mean, "s" to it.say, "l" to it.level) } ?: mapOf("w" to w) } ?: emptyList<Any>()), "known" to (b?.known?.size ?: 0)))
        if (g == null || p.at < 0) return m
        m["hand"] = g.racks[p.at].toList(); m["tiles"] = g.racks[p.at].map { if (g.isBlank(it)) -1 else lang.tiles[it] }; m["turn"] = step == Step.PLAY && !g.over && g.cur == p.at && g.pending == null && vote == null; m["swap"] = g.bag.size >= RACK; m["debt"] = g.debt[p.at]; m["cost"] = COST
        val h = hints[p.at]?.takeIf { it.rev == g.rev && step == Step.PLAY }
        if (h != null) { val c = dict.card(h.move.word); m["tip"] = linkedMapOf<String, Any?>("step" to h.step, "n" to h.move.word.length, "m" to c?.mean, "s" to h.move.points, "l" to c?.level, "back" to (c != null && b != null && c.base.ifEmpty { c.word } in b.miss)).also { if (h.step > 1) { it["a"] = h.move.word.take(1); it["c"] = h.move.puts.map { x -> x.cell } }; if (h.step > 2) { it["w"] = h.move.word; it["p"] = h.move.puts.flatMap { x -> listOf(x.cell, x.tile, x.letter) } } } }
        if (step == Step.QUIZ) exams[p.id]?.let { e -> val i = e.given.size; fun q(a: Ask) = mapOf("w" to a.card.word, "s" to a.card.say, "i" to a.card.ipa, "l" to a.card.level, "m" to a.card.mean, "x" to if (a.kind == 2) a.card.ex.replace(Regex("\\b${a.card.word}\\b", RegexOption.IGNORE_CASE), "_____") else a.card.ex, "y" to a.card.exTr, "k" to a.kind, "o" to a.opts)
            // Doğru cevap yalnız cevap verildikten sonra gider
            m["exam"] = mapOf("i" to i, "of" to e.asks.size, "good" to e.good, "q" to e.asks.getOrNull(i)?.let { a -> q(a) - (when (a.kind) { 0 -> listOf("m", "y"); 1 -> listOf("w", "s", "i", "x", "y"); else -> listOf("w", "s", "i", "m") }).toSet() }, "was" to if (i > 0) q(e.asks[i - 1]) + mapOf("right" to e.asks[i - 1].right, "v" to e.given[i - 1]) else null) }
        if (step == Step.OVER) exams[p.id]?.takeIf { it.given.isNotEmpty() }?.let { e -> m["graded"] = mapOf("good" to e.good, "of" to e.asks.size, "miss" to e.asks.filterIndexed { i, a -> i < e.given.size && e.given[i] != a.right }.map { mapOf("w" to it.card.word, "m" to it.card.mean, "s" to it.card.say) }) }
        return m
    }

    private fun save() {
        if (id.isEmpty() || step == Step.LOBBY) return
        // Mini test yarım kalırsa sürdürülünce oyun sonu gösterilir, cevaplar deftere zaten yazılmıştır
        val t = Json.write(mapOf("id" to id, "step" to (if (step == Step.QUIZ) Step.OVER else step).name, "teams" to teams, "gains" to gains, "rules" to rules.toMap(), "n" to game?.n, "game" to game?.save(), "players" to players.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av, "dev" to it.dev, "bot" to it.bot, "at" to it.at, "level" to it.level, "help" to it.help) }))
        if (t == saved) return; saved = t
        runCatching { val f = File(dir, "masa-$id.json"); val n = File(dir, "masa.yeni"); n.writeText(t); if (!n.renameTo(f)) { f.delete(); n.renameTo(f) }; File(dir, "acik.txt").writeText(id) }
    }

    private fun open(s: String): Boolean {
        val m = Json.obj(File(dir, "masa-${s.filter { it.isLetterOrDigit() }}.json").readText()); rules = Rules(m.o("rules")!!, lang.tr); val e = engine(m.i("n"), m.o("game")!!, 0)
        players.clear(); m.objs("players").forEach { o -> players += Player(o.i("id"), o.s("name"), o.i("color"), o.s("dev"), o.b("bot")).apply { av = o.i("av", -1); at = o.i("at", -1); level = o.i("level", 1); help = o.b("help") } }
        id = m.s("id"); teams = m.b("teams"); gains = m.ints("gains").toIntArray().copyOf(e.n); game = e; step = Step.valueOf(m.s("step")); key = ""; job = null; vote = null; check = null; fast.clear(); hints.clear(); drafts.clear(); held = false; marked = e.history.lastOrNull(); if (e.pending != null) check = Check(8000, e.pending!!.words.filter { w -> lang.word(w)?.let { !dict.has(it, rules["suffix"]) } != false }, -1, 0); return true
    }

    companion object { const val AWAY = 15_000L; val COST = listOf(2, 3, 5); val NAMES = listOf("Rıza", "Sevim", "Cemal", "Nuri", "Pakize", "Kazım"); val TEAMS = listOf("Ateş", "Dalga", "Yaprak", "Güneş") }
}
