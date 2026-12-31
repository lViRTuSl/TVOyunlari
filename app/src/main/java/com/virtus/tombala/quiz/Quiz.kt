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
class Player(val id: Int, var name: String, var color: Int, var dev: String, /** Bilgisayar oyuncusu. */ val bot: Boolean = false) {
    /** Bilgisayarın bu soruya cevabı ve vereceği an (kalan süre). */
    var plan = -1; var planAt = 0L
    /** Seçilen avatar, -1 ise baş harfi. */
    var av = -1
    var score = 0; var right = 0; var ms = 0L; var pick = -1; var pickMs = 0L; var gain = 0
    fun clear() { pick = -1; pickMs = 0; gain = 0 }
    fun reset() { clear(); score = 0; right = 0; ms = 0 }
}

/**
 * Çok Bilmiş: soruyu gösteren ekran (televizyon) oyunu da yürütür, telefonlar yerel ağdan sayfasına bağlanıp cevap verir.
 * Televizyonsuz oyunda ([hosts]) bir telefon hem oyunu yürütür hem oynar; soru zaten her telefonda da yazar.
 * Doğru cevap, süre bitmeden hiçbir telefona gönderilmez. [now] milisaniyedir, denemede elle ilerletilir.
 */
class Quiz(private val dir: File, private val load: () -> Bank, private val now: () -> Long = { System.nanoTime() / 1_000_000 }, private val rnd: Random = Random, private val clock: Boolean = true) : PartyGame {

    val lock = Any()
    val links = LinkedHashSet<PartyLink>()
    val players = ArrayList<Player>()
    private val hosts = HashSet<String>()
    var step = Step.LOBBY; private set
    var no = 0; private set
    var total = 15; private set
    var topics = TOPICS.indices.toSet(); private set
    /** Yarışa katılacak bilgisayar sayısı ve gücü (0 kolay, 2 zor). Kurulumda yalnız sayısı durur, oyun başlayınca otururlar. */
    var bots = 0; private set
    var level = 1; private set
    var q: Question? = null; private set
    var left = 0L; private set
    var held = false; private set
    /** Oynanan adres; bekleme ekranındaki QR bunu gösterir. */
    @Volatile override var url: String? = null; set(v) { if (field != v) { field = v; tell() } }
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
    override fun close() { stop = true; synchronized(lock) { links.forEach { it.ws?.close() }; links.clear() } }

    // Bağlantılar

    fun online(p: Player) = p.bot || links.any { it.seen && !it.board && it.dev == p.dev }
    private fun of(dev: String) = if (dev.isEmpty()) null else players.firstOrNull { it.dev == dev && !it.bot }
    /** Bağlı ilk oyuncu telefonundan da başlatabilir ve ilerletebilir. */
    private fun boss() = players.firstOrNull { it.dev in hosts && near(it) } ?: players.firstOrNull { near(it) }
    /** Kuran evden bağlı mı? Uzaktan katılan oyunu yönetemez. */
    private fun near(p: Player) = !p.bot && links.any { it.seen && !it.board && !it.guest && it.dev == p.dev }
    override fun face(l: PartyLink): Obj? = synchronized(lock) { if (l.board) null else of(l.dev)?.let { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av) } }
    override fun knows(dev: String) = synchronized(lock) { of(dev) != null }
    override fun devOf(id: Int) = synchronized(lock) { players.firstOrNull { it.id == id && !it.bot }?.dev }
    override fun leads(l: PartyLink) = synchronized(lock) { !l.board && l.seen && boss()?.dev == l.dev }
    override fun host() = synchronized(lock) { boss()?.name.orEmpty() }
    override fun info() = synchronized(lock) { players.count { !it.bot && online(it) } to step.name }

    override fun drop(l: PartyLink): Unit = synchronized(lock) { if (links.remove(l)) tell() }

    override fun handle(l: PartyLink, m: Obj): Unit = synchronized(lock) {
        val p = if (l.board) null else of(l.dev)
        when (m.s("t")) {
            "hello" -> { links += l; l.board = m.b("board"); l.dev = m.s("dev"); if (m.b("host")) hosts += l.dev else hosts -= l.dev; if (l.board || of(l.dev) != null) { l.seen = true; tell() } else who(l) }
            "join" -> if (!l.board && l in links && of(l.dev) == null) {
                if (players.count { !it.bot } >= MAX_PLAYERS) return who(l, "Oyun dolu, en çok $MAX_PLAYERS kişi oynayabilir")
                val id = (players.maxOfOrNull { it.id } ?: 0) + 1
                // Oyun sürerken gelen, bir bilgisayarın yerini puanıyla alır
                val b = players.firstOrNull { it.bot }; if (b != null) players -= b
                players += Player(id, free(clean(m.s("name")).ifEmpty { "Oyuncu $id" }), b?.color ?: color(m.i("color", -1)), l.dev).apply { av = Door.av(m); if (b != null) { score = b.score; right = b.right; ms = b.ms; note("$name, ${b.name} yerine geçti") } }; l.seen = true; save(); tell()
            }
            "claim" -> if (!l.board && l in links && of(l.dev) == null) {
                val p = players.firstOrNull { it.id == m.i("id") && !it.bot } ?: return who(l)
                if (online(p)) return who(l, "${p.name} şu an bağlı")
                p.dev = l.dev; l.seen = true; save(); tell()
            }
            "pick" -> { val p = of(l.dev); val c = m.i("c", -1)
                if (p != null && !l.board && step == Step.ASK && !paused && p.pick < 0 && c in 0..3 && m.i("no") == no && left > 0) { p.pick = c; p.pickMs = ASK_MS - left; if (players.all { it.bot || it.pick >= 0 || !online(it) }) players.forEachIndexed { i, b -> if (b.bot && b.pick < 0) b.planAt = maxOf(b.planAt, left - 500 - i % 4 * 350) }; if (allDone()) left = minOf(left, 500); tell() } }
            "me" -> if (p != null) { val n = clean(m.s("name")); if (n.isNotEmpty() && !n.equals(p.name, true)) p.name = free(n); if (m["av"] != null) p.av = Door.av(m); save(); tell() }
            "leave" -> of(l.dev)?.let { p -> if (step == Step.LOBBY || step == Step.OVER) { players -= p; links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it) }; save(); tell() } }
            // Yarıştan çekilme: puanıyla yerine robot geçer
            "quit" -> of(l.dev)?.let { p -> if (step in PLAYING) { if (players.none { it !== p && !it.bot }) say(l, ALONE) else rise(p, "Yarıştan çekildin") } }
            else -> if (!l.guest && (l.board || l.seen && boss()?.dev == l.dev)) command(l, m)
        }
    }

    private fun command(l: PartyLink, m: Obj) {
        when (m.s("t")) {
            "set" -> if (step == Step.LOBBY || step == Step.OVER) {
                if (m["total"] != null) total = m.i("total").coerceIn(5, 50)
                if (m["topic"] != null) { val k = m.i("topic"); if (k in TOPICS.indices) topics = if (k !in topics) topics + k else if (topics.size > 1) topics - k else topics }
                if (m["level"] != null) level = m.i("level").coerceIn(0, 2)
                if (m.b("all")) topics = TOPICS.indices.toSet()
                save(); tell()
            }
            "bots" -> if (step == Step.LOBBY) { bots = m.i("n").coerceIn(0, MAX_BOTS); save(); tell() }
            "start" -> if (step == Step.LOBBY) when { failed -> say(l, "Sorular açılamadı, uygulamayı yeniden kur"); bank == null -> say(l, "Sorular hazırlanıyor"); players.isEmpty() -> say(l, "Önce bir telefon katılmalı")
                else -> { seat(); players.forEach { it.reset() }; no = 0; next() } }
            "next" -> if (step == Step.SHOW) next()
            "bad" -> if (step == Step.ASK || step == Step.SHOW) q?.let { x ->
                bad += x.id; runCatching { badFile.appendText("${x.id}\n") }
                for (p in players) { p.score -= p.gain; if (step == Step.SHOW && p.pick == x.answer) { p.right--; p.ms -= p.pickMs } }
                no--; next(); note("Soru çıkarıldı, yerine yenisi geliyor")
            }
            "hold" -> if (step in PLAYING) { held = m.b("on"); tick(); tell() }
            "finish" -> if (step in PLAYING) { if (step != Step.SHOW) players.forEach { it.clear() }; over() }
            "again" -> if (step == Step.OVER) { step = Step.LOBBY; q = null; no = 0; players.removeAll { it.bot || !online(it) }; players.forEach { it.reset() }; save(); tell() }
            "kick" -> players.firstOrNull { it.id == m.i("id") }?.let { p -> if (step in PLAYING && !p.bot) return rise(p, "Oyundan çıkarıldın"); players -= p; links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, "Oyundan çıkarıldın") }; save(); tell() }
        }
    }

    /** [p] oyundan ayrılır, yerine puanı aynı kalarak robot geçer. */
    private fun rise(p: Player, err: String) {
        val used = players.map { it.name }; val b = Player(players.maxOf { it.id } + 1, Room.BOTS.firstOrNull { it !in used } ?: free("Robot"), p.color, "", true)
        b.score = p.score; b.right = p.right; b.ms = p.ms; b.pick = p.pick; b.pickMs = p.pickMs; b.gain = p.gain; players[players.indexOf(p)] = b
        if (step == Step.ASK && b.pick < 0) q?.let { think(b, it); b.planAt = minOf(b.planAt, left - 1200) }
        links.filter { it.dev == p.dev && !it.board }.forEach { it.seen = false; who(it, err, true) }; note("${p.name} ayrıldı, yerine ${b.name} geçti"); save(); tell()
    }
    private fun clean(s: String) = s.filter { it >= ' ' && it != '<' }.trim().replace(Regex("\\s+"), " ").take(14)
    private fun free(n: String): String { var k = n; var i = 2; while (players.any { it.name.equals(k, true) }) k = "${n.take(11)} ${i++}"; return k }
    private fun color(want: Int): Int { val used = players.map { it.color }; return if (want in 0 until MAX_PLAYERS && want !in used) want else (0 until MAX_PLAYERS).first { it !in used } }
    private fun say(l: PartyLink, x: String) = l.out(Json.write(mapOf("t" to "err", "x" to x)))
    private fun note(x: String) { val t = Json.write(mapOf("t" to "note", "x" to x)); links.forEach { if (it.seen) it.out(t) } }
    private fun who(l: PartyLink, err: String? = null, left: Boolean = false) = l.out(Json.write(mapOf("t" to "who", "err" to err, "left" to left, "used" to players.map { it.color }, "gone" to players.filter { !online(it) }.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av) })))

    // Oyunun akışı

    private fun seat() { players.removeAll { it.bot }; val names = Room.BOTS.filter { n -> players.none { it.name == n } }.shuffled(rnd); for (i in 0 until minOf(bots, MAX_PLAYERS - players.size)) players += Player((players.maxOfOrNull { it.id } ?: 0) + 1, names[i], color(-1), "", true) }
    /** Bilgisayar soruyu gücüne ve sorunun zorluğuna göre bilir; güçlü olan daha çabuk cevaplar. */
    private fun think(x: Question) { for (p in players) if (p.bot) think(p, x) }
    private fun think(p: Player, x: Question) {
        val know = rnd.nextInt(100) < listOf(52, 70, 88)[level] - x.level * listOf(4, 4, 3)[level]
        p.plan = if (know) x.answer else (0..3).filter { it != x.answer }.random(rnd); p.planAt = ASK_MS - (listOf(6000, 4500, 3000)[level] + rnd.nextInt(listOf(9000, 7500, 6000)[level]))
    }
    private fun answers() { var hit = false; for (p in players) if (p.bot && p.pick < 0 && left <= p.planAt) { p.pick = p.plan; p.pickMs = ASK_MS - left; hit = true }; if (hit) { if (allDone()) left = minOf(left, 700); tell() } }
    private fun allDone() = players.any { !it.bot && online(it) } && players.all { it.pick >= 0 || !online(it) }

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
        val x = q ?: return; step = Step.ASK; left = ASK_MS; think(x)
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
        val p = held || links.none { it.seen && !it.guest && (it.board || it.dev in hosts) } || players.none { !it.bot && online(it) }
        if (p != paused) { paused = p; tell() }
        if (p) return
        left -= dt; if (step == Step.ASK && left > 0) answers(); if (left > 0) return
        when (step) { Step.READY -> ask(); Step.ASK -> show(); else -> next() }
    }

    // Görünüm ve kayıt

    private fun ranked() = players.sortedWith(compareByDescending<Player> { it.score }.thenByDescending { it.right }.thenBy { it.ms }.thenBy { it.id })

    private fun tell(): Unit = synchronized(lock) {
        val x = q; val boss = boss()?.id; val open = step == Step.SHOW; val rank = ranked()
        val base = linkedMapOf<String, Any?>("t" to "view", "step" to step.name, "no" to no, "total" to total, "left" to left.coerceAtLeast(0), "dur" to ASK_MS, "paused" to (paused && step in PLAYING), "held" to held, "topics" to topics.toList(), "names" to TOPICS,
            "counts" to bank?.counts, "failed" to failed, "url" to url, "boss" to boss, "mt" to (step in PLAYING), "bots" to if (step == Step.LOBBY) minOf(bots, MAX_PLAYERS - players.size) else 0, "botMax" to minOf(MAX_BOTS, MAX_PLAYERS - players.size), "power" to level, "tv" to links.any { it.board && it.seen }, "topic" to x?.topic, "level" to x?.level,
            "players" to rank.mapIndexed { i, p -> mapOf("id" to p.id, "name" to p.name, "color" to p.color, "av" to p.av, "bot" to p.bot, "on" to online(p), "done" to (p.pick >= 0), "score" to p.score, "right" to p.right, "ms" to if (p.right > 0) p.ms / p.right else 0, "rank" to i + 1) + if (open) mapOf("pick" to p.pick, "gain" to p.gain) else emptyMap() })
        if (x != null && (step == Step.ASK || open)) { base["q"] = x.text; base["c"] = x.choices; if (open) base["a"] = x.answer }
        for (l in links) if (l.seen) { val me = if (l.board) null else of(l.dev); l.out(Json.write(if (me == null) base else base + mapOf("me" to me.id, "mine" to me.pick))) }
    }

    private fun save() {
        val t = Json.write(mapOf("step" to step.name, "no" to no, "total" to total, "topics" to topics.toList(), "bots" to bots, "power" to level, "q" to q?.let { mapOf("id" to it.id, "topic" to it.topic, "level" to it.level, "q" to it.text, "c" to it.choices, "a" to it.answer) },
            "players" to players.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "av" to it.av, "dev" to it.dev, "bot" to it.bot, "score" to it.score, "right" to it.right, "ms" to it.ms) }))
        if (t == saved) return; saved = t
        runCatching { val n = File(dir, "oyun.yeni"); n.writeText(t); if (!n.renameTo(gameFile)) { gameFile.delete(); n.renameTo(gameFile) } }
    }

    private fun restore(m: Obj) {
        total = m.i("total", 15); bots = m.i("bots").coerceIn(0, MAX_BOTS); level = m.i("power", 1).coerceIn(0, 2); m.ints("topics").filter { it in TOPICS.indices }.toSet().let { if (it.isNotEmpty()) topics = it }
        m.objs("players").forEach { o -> players += Player(o.i("id"), o.s("name"), o.i("color"), o.s("dev"), o.b("bot")).apply { av = o.i("av", -1); score = o.i("score"); right = o.i("right"); ms = o.n("ms") } }
        q = m.o("q")?.let { Question(it.i("id"), it.i("topic"), it.i("level"), it.s("q"), it.l("c").map { c -> c.toString() }, it.i("a")) }; no = m.i("no")
        // Yarım kalan soru baştan sorulur, cevabı gösterilen soru sayılmıştır ve sıradakine geçilir
        step = when (val s = Step.valueOf(m.s("step"))) { Step.ASK, Step.READY -> { left = 3500; Step.READY } Step.SHOW -> { left = 1500; s } else -> s }
    }

    companion object {
        const val ASK_MS = 20_000L; const val SHOW_MS = 8_000L; const val MAX_BOTS = 9
        private val PLAYING = setOf(Step.READY, Step.ASK, Step.SHOW)
        /** Doğru cevap 400 ile 1000 arası; ne kadar hızlıysa o kadar çok. */
        fun points(ms: Long) = 400 + ((ASK_MS - ms).coerceIn(0, ASK_MS) * 60 / ASK_MS).toInt() * 10
    }
}

/** Yazı tipi MultiPoly'ninkidir. */
class QuizServer(quiz: Quiz, asset: (String) -> ByteArray?, bind: InetAddress? = null, port: Int = QUIZ_PORT, keep: File? = null, address: () -> String? = { Node.lanAddress() }) : PartyServer(quiz, asset, bind, port, "bilgi", keep, address)
