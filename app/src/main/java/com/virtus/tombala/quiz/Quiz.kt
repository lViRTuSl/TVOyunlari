package com.virtus.tombala.quiz

import com.virtus.tombala.poly.*
import java.io.File
import java.net.InetAddress
import kotlin.concurrent.thread
import kotlin.random.Random

const val QUIZ_PORT = 8790
const val MAX_PLAYERS = 20

enum class Step { LOBBY, READY, ASK, SHOW, OVER }

/** [dev]: telefonun gizli numarası; kopan oyuncu bununla kendi yerine döner. [pick]: bu soruda seçtiği şık. */
class Player(val id: Int, var name: String, var color: Int, var dev: String) {
    var score = 0; var right = 0; var ms = 0L; var pick = -1; var pickMs = 0L; var gain = 0
    fun clear() { pick = -1; pickMs = 0; gain = 0 }
    fun reset() { clear(); score = 0; right = 0; ms = 0 }
}

/**
 * Çok Bilmiş: soruyu gösteren ekran (televizyon) oyunu da yürütür, telefonlar yerel ağdan sayfasına bağlanıp cevap verir.
 * Doğru cevap, süre bitmeden hiçbir telefona gönderilmez. [now] milisaniyedir, denemede elle ilerletilir.
 */
class Quiz(private val dir: File, private val load: () -> Bank, private val now: () -> Long = { System.nanoTime() / 1_000_000 }, private val rnd: Random = Random, private val clock: Boolean = true) {
    class Link(val ws: Ws?, val out: (String) -> Unit) { var board = false; var dev = ""; var seen = false }

    val lock = Any()
    val links = LinkedHashSet<Link>()
    val players = ArrayList<Player>()
    var step = Step.LOBBY; private set
    var no = 0; private set
    var total = 15; private set
    var topics = TOPICS.indices.toSet(); private set
    var q: Question? = null; private set
    var left = 0L; private set
    var held = false; private set
    /** Oynanan adres; bekleme ekranındaki QR bunu gösterir. */
    @Volatile var url: String? = null; set(v) { if (field != v) { field = v; tell() } }
    @Volatile private var bank: Bank? = null
    @Volatile private var failed = false
    @Volatile private var stop = false
    private var last = now(); private var paused = false; private var lastTopic = -1; private var saved = ""
    private val seen = LinkedHashMap<Int, Int>(); private val bad = HashSet<Int>()
    private val seenFile = File(dir, "gorulen.txt"); private val badFile = File(dir, "hatali.txt"); private val gameFile = File(dir, "oyun.json")

    init {
        dir.mkdirs()
        runCatching { val l = seenFile.readLines(); l.forEachIndexed { i, s -> s.toIntOrNull()?.let { seen[it] = i } }; if (l.size > 40_000) seenFile.writeText(seen.entries.sortedBy { it.value }.joinToString("") { "${it.key}\n" }) }
        runCatching { badFile.readLines().forEach { s -> s.toIntOrNull()?.let { bad += it } } }
        runCatching { restore(Json.obj(gameFile.readText())) }
        if (clock) {
            thread(isDaemon = true, name = "bilgi-soru") { open() }
            thread(isDaemon = true, name = "bilgi-saat") { var n = 0; while (!stop) { runCatching { tick(); if (++n % 30 == 0) synchronized(lock) { links.forEach { it.ws?.ping(); it.out("{\"t\":\"p\"}") } } }.onFailure { it.printStackTrace() }; Thread.sleep(100) } }
        } else open()
    }

    private fun open() { try { bank = load() } catch (e: Throwable) { e.printStackTrace(); failed = true }; tell() }
    fun close() { stop = true; synchronized(lock) { links.forEach { it.ws?.close() }; links.clear() } }

    // Bağlantılar

    fun online(p: Player) = links.any { it.seen && !it.board && it.dev == p.dev }
    private fun of(dev: String) = if (dev.isEmpty()) null else players.firstOrNull { it.dev == dev }
    /** Bağlı ilk oyuncu telefonundan da başlatabilir ve ilerletebilir. */
    private fun boss() = players.firstOrNull { online(it) }

    fun drop(l: Link): Unit = synchronized(lock) { if (links.remove(l)) tell() }

    fun handle(l: Link, m: Obj): Unit = synchronized(lock) {
        when (m.s("t")) {
            "hello" -> { links += l; l.board = m.b("board"); l.dev = m.s("dev"); if (l.board || of(l.dev) != null) { l.seen = true; tell() } else who(l) }
            "join" -> if (!l.board && l in links && of(l.dev) == null) {
                if (players.size >= MAX_PLAYERS) return who(l, "Oyun dolu, en çok $MAX_PLAYERS kişi oynayabilir")
                val id = (players.maxOfOrNull { it.id } ?: 0) + 1
                players += Player(id, free(clean(m.s("name")).ifEmpty { "Oyuncu $id" }), color(m.i("color", -1)), l.dev); l.seen = true; save(); tell()
            }
            "claim" -> if (!l.board && l in links && of(l.dev) == null) {
                val p = players.firstOrNull { it.id == m.i("id") } ?: return who(l)
                if (online(p)) return who(l, "${p.name} şu an bağlı")
                p.dev = l.dev; l.seen = true; save(); tell()
            }
            "pick" -> { val p = of(l.dev); val c = m.i("c", -1)
                if (p != null && !l.board && step == Step.ASK && !paused && p.pick < 0 && c in 0..3 && m.i("no") == no && left > 0) { p.pick = c; p.pickMs = ASK_MS - left; if (allDone()) left = minOf(left, 500); tell() } }
            "leave" -> of(l.dev)?.let { p -> if (step == Step.LOBBY || step == Step.OVER) { players -= p; links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it) }; save(); tell() } }
            else -> if (l.board || l.seen && boss()?.dev == l.dev) command(l, m)
        }
    }

    private fun command(l: Link, m: Obj) {
        when (m.s("t")) {
            "set" -> if (step == Step.LOBBY || step == Step.OVER) {
                if (m["total"] != null) total = m.i("total").coerceIn(5, 50)
                if (m["topic"] != null) { val k = m.i("topic"); if (k in TOPICS.indices) topics = if (k !in topics) topics + k else if (topics.size > 1) topics - k else topics }
                if (m.b("all")) topics = TOPICS.indices.toSet()
                save(); tell()
            }
            "start" -> if (step == Step.LOBBY) when { failed -> say(l, "Sorular açılamadı, uygulamayı yeniden kur"); bank == null -> say(l, "Sorular hazırlanıyor"); players.isEmpty() -> say(l, "Önce bir telefon katılmalı")
                else -> { players.forEach { it.reset() }; no = 0; next() } }
            "next" -> if (step == Step.SHOW) next()
            "bad" -> if (step == Step.ASK || step == Step.SHOW) q?.let { x ->
                bad += x.id; runCatching { badFile.appendText("${x.id}\n") }
                for (p in players) { p.score -= p.gain; if (step == Step.SHOW && p.pick == x.answer) { p.right--; p.ms -= p.pickMs } }
                no--; next(); note("Soru çıkarıldı, yerine yenisi geliyor")
            }
            "hold" -> if (step in PLAYING) { held = m.b("on"); tell() }
            "finish" -> if (step in PLAYING) { if (step != Step.SHOW) players.forEach { it.clear() }; over() }
            "again" -> if (step == Step.OVER) { step = Step.LOBBY; q = null; no = 0; players.removeAll { !online(it) }; players.forEach { it.reset() }; save(); tell() }
            "kick" -> players.firstOrNull { it.id == m.i("id") }?.let { p -> players -= p; links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, "Oyundan çıkarıldın") }; save(); tell() }
        }
    }

    private fun clean(s: String) = s.filter { it >= ' ' && it != '<' }.trim().replace(Regex("\\s+"), " ").take(14)
    private fun free(n: String): String { var k = n; var i = 2; while (players.any { it.name.equals(k, true) }) k = "${n.take(11)} ${i++}"; return k }
    private fun color(want: Int): Int { val used = players.map { it.color }; return if (want in 0 until MAX_PLAYERS && want !in used) want else (0 until MAX_PLAYERS).first { it !in used } }
    private fun say(l: Link, x: String) = l.out(Json.write(mapOf("t" to "err", "x" to x)))
    private fun note(x: String) { val t = Json.write(mapOf("t" to "note", "x" to x)); links.forEach { it.out(t) } }
    private fun who(l: Link, err: String? = null) = l.out(Json.write(mapOf("t" to "who", "err" to err, "used" to players.map { it.color }, "gone" to players.filter { !online(it) }.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color) })))

    // Oyunun akışı

    private fun allDone() = players.any { online(it) } && players.all { it.pick >= 0 || !online(it) }

    private fun next() {
        if (no >= total) return over()
        val b = bank ?: return
        // Kolaydan zora: ilk soru 1, son soru 9 düzeyinde; konular dönüşümlü gelir
        val level = 1 + if (total > 1) no * 8 / (total - 1) else 0
        val order = topics.shuffled(rnd).sortedBy { if (it == lastTopic) 1 else 0 }
        val x = order.firstNotNullOfOrNull { b.pick(it, level, seen, bad, rnd) } ?: return over()
        lastTopic = x.topic; q = x; no++; held = false; players.forEach { it.clear() }
        step = Step.READY; left = if (no == 1) 3500 else 1600; save(); tell()
    }

    private fun ask() {
        val x = q ?: return; step = Step.ASK; left = ASK_MS
        seen.remove(x.id); seen[x.id] = (seen.values.lastOrNull() ?: 0) + 1; runCatching { seenFile.appendText("${x.id}\n") }
        save(); tell()
    }

    private fun show() {
        val x = q ?: return; step = Step.SHOW; left = SHOW_MS
        for (p in players) { p.gain = if (p.pick == x.answer) points(p.pickMs) else 0; p.score += p.gain; if (p.pick == x.answer) { p.right++; p.ms += p.pickMs } }
        save(); tell()
    }

    private fun over() { step = Step.OVER; held = false; left = 0; save(); tell() }

    fun tick(): Unit = synchronized(lock) {
        val t = now(); val dt = (t - last).coerceIn(0, 1000); last = t
        if (step !in PLAYING) return
        // Televizyon ekranı kapalıyken ya da kimse bağlı değilken süre işlemez
        val p = held || links.none { it.board && it.seen } || players.none { online(it) }
        if (p != paused) { paused = p; tell() }
        if (p) return
        left -= dt; if (left > 0) return
        when (step) { Step.READY -> ask(); Step.ASK -> show(); else -> next() }
    }

    // Görünüm ve kayıt

    private fun ranked() = players.sortedWith(compareByDescending<Player> { it.score }.thenByDescending { it.right }.thenBy { it.ms }.thenBy { it.id })

    private fun tell(): Unit = synchronized(lock) {
        val x = q; val boss = boss()?.id; val open = step == Step.SHOW; val rank = ranked()
        val base = linkedMapOf<String, Any?>("t" to "view", "step" to step.name, "no" to no, "total" to total, "left" to left.coerceAtLeast(0), "dur" to ASK_MS, "paused" to (paused && step in PLAYING), "held" to held, "topics" to topics.toList(), "names" to TOPICS,
            "counts" to bank?.counts, "failed" to failed, "url" to url, "boss" to boss, "topic" to x?.topic, "level" to x?.level,
            "players" to rank.mapIndexed { i, p -> mapOf("id" to p.id, "name" to p.name, "color" to p.color, "on" to online(p), "done" to (p.pick >= 0), "score" to p.score, "right" to p.right, "ms" to if (p.right > 0) p.ms / p.right else 0, "rank" to i + 1) + if (open) mapOf("pick" to p.pick, "gain" to p.gain) else emptyMap() })
        if (x != null && (step == Step.ASK || open)) { base["q"] = x.text; base["c"] = x.choices; if (open) base["a"] = x.answer }
        for (l in links) if (l.seen) { val me = if (l.board) null else of(l.dev); l.out(Json.write(if (me == null) base else base + mapOf("me" to me.id, "mine" to me.pick))) }
    }

    private fun save() {
        val t = Json.write(mapOf("step" to step.name, "no" to no, "total" to total, "topics" to topics.toList(), "q" to q?.let { mapOf("id" to it.id, "topic" to it.topic, "level" to it.level, "q" to it.text, "c" to it.choices, "a" to it.answer) },
            "players" to players.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "dev" to it.dev, "score" to it.score, "right" to it.right, "ms" to it.ms) }))
        if (t == saved) return; saved = t
        runCatching { val n = File(dir, "oyun.yeni"); n.writeText(t); if (!n.renameTo(gameFile)) { gameFile.delete(); n.renameTo(gameFile) } }
    }

    private fun restore(m: Obj) {
        total = m.i("total", 15); m.ints("topics").filter { it in TOPICS.indices }.toSet().let { if (it.isNotEmpty()) topics = it }
        m.objs("players").forEach { o -> players += Player(o.i("id"), o.s("name"), o.i("color"), o.s("dev")).apply { score = o.i("score"); right = o.i("right"); ms = o.n("ms") } }
        q = m.o("q")?.let { Question(it.i("id"), it.i("topic"), it.i("level"), it.s("q"), it.l("c").map { c -> c.toString() }, it.i("a")) }; no = m.i("no")
        // Yarım kalan soru baştan sorulur, cevabı gösterilen soru sayılmıştır ve sıradakine geçilir
        step = when (val s = Step.valueOf(m.s("step"))) { Step.ASK, Step.READY -> { left = 3500; Step.READY } Step.SHOW -> { left = 1500; s } else -> s }
    }

    companion object {
        const val ASK_MS = 20_000L; const val SHOW_MS = 8_000L
        private val PLAYING = setOf(Step.READY, Step.ASK, Step.SHOW)
        /** Doğru cevap 400 ile 1000 arası; ne kadar hızlıysa o kadar çok. */
        fun points(ms: Long) = 400 + ((ASK_MS - ms).coerceIn(0, ASK_MS) * 60 / ASK_MS).toInt() * 10
    }
}

/** Oyunun yerel ağdaki sayfası. Yazı tipi MultiPoly'ninkidir. */
class QuizServer(val quiz: Quiz, private val asset: (String) -> ByteArray?, bind: InetAddress? = null, port: Int = QUIZ_PORT, private val address: () -> String? = { Node.lanAddress() }) {
    private val http = HttpServer(bind, port, ::page, ::socket)
    val port get() = http.port
    @Volatile private var stop = false
    init { thread(isDaemon = true, name = "bilgi-ag") { while (!stop) { runCatching { refresh() }; Thread.sleep(3000) } } }
    /** Ağ sonradan bağlanmış ya da adres değişmiş olabilir. */
    fun refresh() { quiz.url = address()?.let { "http://$it:$port/" } }
    fun close() { stop = true; http.close(); quiz.close() }

    private fun page(r: Request): Response {
        val name = when (r.path) { "/", "/index.html" -> "index.html"; else -> r.path.removePrefix("/") }
        val b = (if (".." in name || name.endsWith(".bin")) null else asset(name)) ?: return Response(404, "text/plain; charset=utf-8", "Bulunamadı".toByteArray())
        val type = when (name.substringAfterLast('.')) { "html" -> "text/html; charset=utf-8"; "js" -> "text/javascript; charset=utf-8"; "css" -> "text/css; charset=utf-8"; "ttf" -> "font/ttf"; else -> "application/octet-stream" }
        val h = arrayListOf("Cache-Control" to if (name.endsWith("ttf")) "max-age=86400" else "no-cache")
        if (name == "index.html") h += "Set-Cookie" to "mpdev=${r.cookie("mpdev")?.takeIf { it.length in 16..64 && it.all { c -> c.isLetterOrDigit() } } ?: Node.newDev()}; Path=/; Max-Age=63072000; SameSite=Lax"
        return Response(200, type, b, h)
    }

    private fun socket(ws: Ws, r: Request) {
        val l = Quiz.Link(ws) { ws.send(it) }
        try { ws.loop { t -> runCatching { val m = Json.obj(t); if (m.s("t") != "p") quiz.handle(l, m) }.onFailure { it.printStackTrace() } } } finally { quiz.drop(l) }
    }
}
