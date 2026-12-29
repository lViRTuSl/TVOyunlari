package com.virtus.tombala.scrub

import com.virtus.tombala.poly.*
import kotlin.random.Random

const val N = 15
const val CELLS = N * N
const val CENTER = CELLS / 2
const val RACK = 7
const val ALL_SEVEN = 50
const val MISS = 10

/** Tahtanın çarpanları; dizilişi bize özgüdür. 0 boş, 1 harf×2, 2 harf×3, 3 kelime×2, 4 kelime×3. */
val BONUS = IntArray(CELLS).also { b ->
    fun put(r: Int, c: Int, k: Int) { for ((x, y) in listOf(r to c, c to r)) for (a in intArrayOf(x, N - 1 - x)) for (d in intArrayOf(y, N - 1 - y)) b[a * N + d] = k }
    put(0, 3, 4); put(7, 0, 4); put(1, 1, 3); put(2, 5, 3); put(4, 4, 3); put(3, 7, 3); put(5, 5, 2); put(1, 6, 2); put(4, 1, 2); put(6, 6, 1); put(0, 6, 1); put(2, 3, 1); put(3, 5, 1); put(6, 4, 1)
    b[CENTER] = 3
}

/** Ayarlar. Seçenekleri [spec] ile sayfaya gider; [preset] 0 Kolay, 1 Klasik, 2 Usta, -1 kendi ayarı. */
class Rules(m: Obj = emptyMap(), private val tr: Boolean = true) {
    private val v = HashMap<String, Any?>().apply { putAll(PRESETS[1]); put("theme", 0); put("teams", 0); put("size", 2); put("minitest", !tr); put("say", !tr); put("joke", false); put("gift", false); putAll(m.filterKeys { it in KEYS }) }
    operator fun get(k: String) = v[k] as? Boolean ?: false
    private fun n(k: String, l: List<Int>) = ((v[k] as? Number)?.toInt() ?: l[0]).let { if (it in l) it else l[0] }
    val theme get() = n("theme", (0 until THEMES.size).toList())
    val level get() = n("level", listOf(1, 0, 2)); val limit get() = n("limit", LIMITS); val length get() = n("length", listOf(0, 1, 2)); val teams get() = n("teams", listOf(0, 2, 3, 4)); val size get() = n("size", listOf(2, 3, 4))
    /** Oturacak bilgisayar sayısı; -1 ise eski ayar olan [size] kişiye tamamlanır. */
    val botn get() = n("botn", listOf(-1, 0, 1, 2, 3))
    fun total(h: Int) = if (!this["bots"] || h > 4) h else if (botn < 0) maxOf(h, size) else minOf(4, h + botn)
    /** Masanın İngilizce seviyesi: kurulumda seçilir, herkes kendi telefonunda değiştirebilir. */
    val cefr get() = n("cefr", listOf(1, 0, 2, 3, 4, 5))
    val preset get() = PRESETS.indices.firstOrNull { i -> PRESETS[i].all { (k, x) -> if (x is Boolean) this[k] == x else (v[k] as? Number)?.toInt() == x } } ?: -1
    fun with(m: Obj): Rules { val x = HashMap(v); m["preset"]?.let { p -> PRESETS.getOrNull((p as? Number)?.toInt() ?: -1)?.let { x.putAll(it) } }; x.putAll(m.filterKeys { it in KEYS }); return Rules(x, tr) }
    fun toMap(): Obj = mapOf("theme" to theme, "level" to level, "limit" to limit, "length" to length, "teams" to teams, "size" to size, "botn" to botn, "cefr" to cefr, "preset" to preset) + SWITCHES.associate { it.k to this[it.k] }

    class Switch(val k: String, val t: String, val x: String, val only: String = "")
    companion object {
        val THEMES = listOf("Neon", "Ahşap", "Boğaz", "Uzay", "Şeker", "Kutup"); val LIMITS = listOf(0, 60, 90, 120, 180); val BOTS = listOf("Kolay", "Orta", "Zor")
        val SWITCHES = listOf(
            Switch("help", "Kolay oyun", "İpuçları bedava, \"Yerleştir\" hamleyi yapar"), Switch("bots", "Bilgisayar oyuncusu", "Boş yerlere bilgisayar oturur"),
            Switch("suffix", "Ekli kelimeler", "\"Evlerde\", \"geldim\" gibi kelimeler geçer", "tr"), Switch("minitest", "Oyun sonu mini test", "Çıkan kelimelerden, doğru başına 5 puan", "en"),
            Switch("dispute", "İtiraz", "Kelimeyi oyun değil oyuncular denetler"), Switch("gift", "Sürpriz kareler", "Üstüne gelene 5-25 puan verir"),
            Switch("say", "Kelimeyi seslendir", "Oynanan kelime sesli okunur"), Switch("joke", "Şakacı mod", "Masaya kısa espriler gelir"),
        )
        private val PRESETS = listOf<Obj>(
            mapOf("help" to true, "bots" to true, "suffix" to false, "dispute" to false, "level" to 0, "limit" to 0, "length" to 1),
            mapOf("help" to false, "bots" to true, "suffix" to false, "dispute" to false, "level" to 1, "limit" to 120, "length" to 0),
            mapOf("help" to false, "bots" to true, "suffix" to false, "dispute" to true, "level" to 2, "limit" to 90, "length" to 0),
        )
        private val KEYS = SWITCHES.map { it.k } + listOf("theme", "level", "limit", "length", "teams", "size", "botn", "cefr")
        fun spec(tr: Boolean): Obj = mapOf("themes" to THEMES, "limits" to LIMITS, "levels" to BOTS, "cefr" to LEVELS, "lengths" to listOf("Tam", "Orta", "Kısa"), "teams" to listOf(0, 2, 3, 4), "sizes" to listOf(2, 3, 4), "sw" to SWITCHES.filter { it.only.isEmpty() || it.only == if (tr) "tr" else "en" }.map { mapOf("k" to it.k, "t" to it.t, "x" to it.x) })
    }
}

/** Tahtaya konan taş; boş taşta [letter] seçilen harftir. */
class Put(val cell: Int, val tile: Int, val letter: Int)
/** Oluşan kelime, hücreleri ve kendi puanı. */
class Made(val text: String, val bytes: ByteArray, val cells: List<Int>, val points: Int)
/** Hamlenin değerlendirmesi; [err] doluysa kural dışıdır, [bad] sözlükte olmayan kelimelerdir. */
class Look(val err: String?, val words: List<Made> = emptyList(), val points: Int = 0, val seven: Boolean = false)
/** Oynanmış hamle. [extra] seviye, sürpriz gibi ek puanlar, [cost] ipucu bedeli. */
class Done(val seat: Int, val puts: List<Put>, val words: List<String>, val points: Int, val seven: Boolean, val extra: Int, val cost: Int) { val total get() = maxOf(0, points + extra - cost) }

/**
 * scrubTV kuralları (saf Kotlin). Koltuk sayısı [n], taş numaraları [Lang.tiles] sırasıdır. [known] sözlük denetimi, [reward] kelimeye verilecek ek puan.
 * Denetim oyundaysa geçersiz kelime oynanamaz; itirazlı oyunda hamle [pending]'de bekler, süre dolunca ya da itirazla kesinleşir.
 */
class Engine(val lang: Lang, val rules: Rules, val n: Int, private val rnd: Random, saved: Obj?, firstSeat: Int, private val known: (ByteArray) -> Boolean, private val reward: (Int, List<Made>) -> Int = { _, _ -> 0 }) {
    val board = IntArray(CELLS) { -1 }
    /** Boş taşların seçilen harfi. */
    private val blank = HashMap<Int, Int>()
    val racks = List(n) { ArrayList<Int>() }
    val bag = ArrayList<Int>()
    val score = IntArray(n); val gifts = HashMap<Int, Int>(); val history = ArrayList<Done>(); val debt = IntArray(n)
    var cur = firstSeat; private set
    var idle = 0; private set
    var over = false; private set
    var rev = 0; private set
    var pending: Done? = null; private set
    /** Oyun sonunda elde kalanların puanı: eksi düşülen, artı kazanılan. */
    val rest = IntArray(n)
    val events = ArrayList<Obj>(); private var q = 0

    init {
        if (saved == null) {
            bag += lang.tiles.indices.shuffled(rnd); for (r in racks) repeat(RACK) { r += bag.removeAt(bag.size - 1) }
            val keep = when (rules.length) { 1 -> 70; 2 -> 45; else -> 200 } - n * RACK; while (bag.size > maxOf(keep, RACK)) bag.removeAt(rnd.nextInt(bag.size))
            if (rules["gift"]) (0 until CELLS).filter { BONUS[it] == 0 && (it / N - 7) * (it / N - 7) + (it % N - 7) * (it % N - 7) > 5 }.shuffled(rnd).take(8).forEach { gifts[it] = 5 * (1 + rnd.nextInt(5)) }
        } else {
            saved.ints("board").forEachIndexed { i, t -> board[i] = t }; saved.l("blank").chunked(2).forEach { blank[(it[0] as Number).toInt()] = (it[1] as Number).toInt() }
            saved.l("racks").forEachIndexed { i, r -> (r as List<*>).forEach { racks[i] += (it as Number).toInt() } }; bag += saved.ints("bag"); saved.ints("score").forEachIndexed { i, x -> score[i] = x }; saved.ints("debt").forEachIndexed { i, x -> debt[i] = x }; saved.ints("rest").forEachIndexed { i, x -> rest[i] = x }
            saved.l("gifts").chunked(2).forEach { gifts[(it[0] as Number).toInt()] = (it[1] as Number).toInt() }; saved.objs("history").forEach { history += done(it) }; saved.o("pending")?.let { pending = done(it) }
            cur = saved.i("cur"); idle = saved.i("idle"); over = saved.b("over"); rev = saved.i("rev")
        }
    }
    private fun done(m: Obj) = Done(m.i("p"), m.ints("puts").chunked(3).map { Put(it[0], it[1], it[2]) }, m.l("w").map { it.toString() }, m.i("s"), m.b("seven"), m.i("x"), m.i("c"))
    private fun map(d: Done): Obj = mapOf("p" to d.seat, "puts" to d.puts.flatMap { listOf(it.cell, it.tile, it.letter) }, "w" to d.words, "s" to d.points, "seven" to d.seven, "x" to d.extra, "c" to d.cost)
    fun save(): Obj = mapOf("board" to board, "blank" to blank.flatMap { listOf(it.key, it.value) }, "racks" to racks.map { it.toList() }, "bag" to bag.toList(), "score" to score, "debt" to debt, "rest" to rest, "gifts" to gifts.flatMap { listOf(it.key, it.value) }, "history" to history.map(::map), "pending" to pending?.let(::map), "cur" to cur, "idle" to idle, "over" to over, "rev" to rev)

    private fun event(vararg p: Pair<String, Any?>) { events += mapOf("q" to q++, *p); while (events.size > 12) events.removeAt(0) }
    fun isBlank(tile: Int) = lang.tiles[tile] == Lang.BLANK
    fun letter(tile: Int) = if (isBlank(tile)) blank[tile] ?: 0 else lang.tiles[tile]
    fun value(tile: Int) = if (isBlank(tile)) 0 else lang.value[lang.tiles[tile]]
    val empty get() = board[CENTER] < 0

    /** Hamleyi kurallara göre tartar; sözlüğe bakmaz. */
    fun look(p: Int, puts: List<Put>): Look {
        if (puts.isEmpty()) return Look("Tahtaya taş koy")
        if (puts.map { it.tile }.toSet().size != puts.size || puts.map { it.cell }.toSet().size != puts.size || puts.any { it.tile !in racks[p] || it.cell !in 0 until CELLS || board[it.cell] >= 0 }) return Look("Bu hamle geçmez")
        if (puts.any { isBlank(it.tile) && it.letter !in lang.letters.indices }) return Look("Boş taşın harfini seç")
        val row = puts.map { it.cell / N }.toSet(); val col = puts.map { it.cell % N }.toSet(); if (row.size > 1 && col.size > 1) return Look("Taşlar tek sırada olmalı")
        val new = puts.associateBy { it.cell }; fun at(c: Int) = new[c]?.tile ?: board[c]
        fun let(c: Int) = new[c]?.let { if (isBlank(it.tile)) it.letter else lang.tiles[it.tile] } ?: letter(board[c])
        fun span(c: Int, d: Int): List<Int> { var a = c; while ((if (d == 1) a % N > 0 else a >= N) && at(a - d) >= 0) a -= d; val l = arrayListOf(a); while ((if (d == 1) a % N < N - 1 else a < CELLS - N) && at(a + d) >= 0) { a += d; l += a }; return l }
        val d = if (puts.size > 1) if (row.size == 1) 1 else N else if (span(puts[0].cell, 1).size > 1) 1 else N
        val main = span(puts[0].cell, d); if (puts.any { it.cell !in main }) return Look("Taşların arasında boşluk kalmasın")
        if (empty) { if (CENTER !in new) return Look("İlk kelime ortadaki yıldızdan geçmeli"); if (puts.size < 2) return Look("En az iki harfli kelime kur") }
        val words = ArrayList<Made>()
        fun made(l: List<Int>) { var s = 0; var m = 1; for (c in l) { var x = value(at(c)); if (c in new) when (BONUS[c]) { 1 -> x *= 2; 2 -> x *= 3; 3 -> m *= 2; 4 -> m *= 3 }; s += x }; val b = ByteArray(l.size) { let(l[it]).toByte() }; words += Made(lang.text(b), b, l, s * m) }
        if (main.size > 1) made(main); for (x in puts) { val s = span(x.cell, if (d == 1) N else 1); if (s.size > 1) made(s) }
        if (!empty && words.none { w -> w.cells.any { board[it] >= 0 } }) return Look("Tahtadaki bir kelimeye değmeli")
        val seven = puts.size == RACK; return Look(null, words, words.sumOf { it.points } + if (seven) ALL_SEVEN else 0, seven)
    }
    fun unknown(l: Look) = l.words.filter { !known(it.bytes) }.map { it.text }

    /** Hamle yapılır; hata varsa metni döner. */
    fun play(p: Int, puts: List<Put>): String? {
        if (over || p != cur || pending != null) return ""
        val l = look(p, puts); if (l.err != null) return l.err
        if (!rules["dispute"]) unknown(l).let { if (it.isNotEmpty()) return "Sözlükte yok: ${it.joinToString(", ")}" }
        for (x in puts) { board[x.cell] = x.tile; racks[p].remove(x.tile); if (isBlank(x.tile)) blank[x.tile] = x.letter }
        val g = puts.sumOf { gifts[it.cell] ?: 0 }; val x = Done(p, puts, l.words.map { it.text }, l.points, l.seven, reward(p, l.words) + g, debt[p]); rev++
        event("k" to "play", "p" to p, "puts" to puts.flatMap { listOf(it.cell, it.tile, it.letter) }, "w" to x.words, "cells" to l.words.map { it.cells }, "s" to x.total, "seven" to l.seven, "x" to x.extra - g, "g" to g, "c" to x.cost, "n" to l.words.map { it.points })
        pending = x; if (!rules["dispute"]) settle(); return null
    }

    /** Bekleyen hamle kesinleşir: puan yazılır, taş çekilir. */
    fun settle() {
        val x = pending ?: return; val p = x.seat; pending = null; for (c in x.puts) gifts.remove(c.cell); score[p] += x.total; debt[p] = 0; idle = 0; history += x; draw(p); rev++
        if (racks[p].isEmpty()) finish(p) else turn()
    }
    private fun draw(p: Int) { while (racks[p].size < RACK && bag.isNotEmpty()) racks[p] += bag.removeAt(bag.size - 1) }
    private fun turn() { cur = (cur + 1) % n }

    /** İtiraz: kelimelerden biri sözlükte yoksa hamle geri alınır, yoksa itiraz eden [MISS] puan kaybeder. */
    fun dispute(by: Int, bad: List<String>): Boolean {
        val x = pending ?: return false
        if (bad.isEmpty()) { score[by] -= MISS; event("k" to "fine", "p" to by, "of" to x.seat, "n" to MISS); settle(); return true }
        for (c in x.puts) { board[c.cell] = -1; racks[x.seat] += c.tile; blank.remove(c.tile) }
        pending = null; debt[x.seat] = 0; rev++; event("k" to "undo", "p" to x.seat, "by" to by, "w" to bad, "puts" to x.puts.flatMap { listOf(it.cell, it.tile, it.letter) }); idle++; turn(); stale(); return true
    }
    fun swap(p: Int, l: List<Int>): String? {
        if (over || p != cur || pending != null) return ""; if (l.isEmpty() || l.toSet().size != l.size || l.any { it !in racks[p] }) return "Değişecek taşları seç"; if (bag.size < RACK) return "Torbada $RACK taştan az kaldı, değişim olmaz"
        racks[p].removeAll(l); draw(p); for (t in l) bag.add(rnd.nextInt(bag.size + 1), t); rev++; event("k" to "swap", "p" to p, "n" to l.size); skip(p); return null
    }
    fun pass(p: Int, late: Boolean = false): String? { if (over || p != cur || pending != null) return ""; rev++; event("k" to "pass", "p" to p, "late" to late); skip(p); return null }
    private fun skip(p: Int) { score[p] = maxOf(score[p] - debt[p], minOf(0, score[p])); debt[p] = 0; idle++; turn(); stale() }
    /** Herkes arka arkaya iki tur kelime kuramazsa oyun biter. */
    private fun stale() { if (idle >= 2 * n) finish(-1) }
    private fun finish(out: Int) {
        over = true; for (i in 0 until n) { val s = racks[i].sumOf(::value); rest[i] -= s; if (out >= 0 && i != out) rest[out] += s }
        for (i in 0 until n) score[i] += rest[i]; rev++; event("k" to "end", "p" to out)
    }
    fun gone() { over = true; rev++ }
}
