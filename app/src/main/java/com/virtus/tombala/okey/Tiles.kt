package com.virtus.tombala.okey

import com.virtus.tombala.poly.*

/**
 * Taşlar 0..105 numaralıdır: 0..103 renk ve sayı (her birinden iki tane), 104 ve 105 sahte okey. Tür 0..51 = renk * 13 + sayı - 1.
 * Renkler: 0 kırmızı, 1 sarı, 2 mavi, 3 siyah.
 */
const val TILES = 106
const val FAKE = 52
fun kindOf(id: Int) = if (id >= 104) FAKE else id / 2
fun colorOf(kind: Int) = kind / 13
fun numOf(kind: Int) = kind % 13 + 1
val COLOR_NAMES = listOf("kırmızı", "sarı", "mavi", "siyah")
fun nameOf(kind: Int) = "${COLOR_NAMES[colorOf(kind)]} ${numOf(kind)}"
/** Göstergenin aynı renkteki bir üstü; 13'ün üstü 1'dir. */
fun okeyOf(indicator: Int) = colorOf(indicator) * 13 + numOf(indicator) % 13

/** Elin okeyi [joker] türündedir. Sahte okey o taşın kendisi sayılır, joker değildir. */
class Wild(val joker: Int) {
    fun isJoker(id: Int) = kindOf(id) == joker
    fun real(id: Int) = kindOf(id).let { if (it == FAKE) joker else it }
}

enum class Shape { RUN, SET, PAIR }
/** Yerdeki ya da eldeki bir grup: taş numaraları ve her taşın yerine geçtiği tür. Seri küçükten büyüğe dizilir. */
class Group(val shape: Shape, val ids: List<Int>, val kinds: List<Int>) { val points get() = kinds.sumOf { numOf(it) } }

/** [ids] geçerli bir grupsa düzenlenmiş hâli. [wrap]: 12-13-1 sayılır (düz okey). */
fun groupOf(ids: List<Int>, w: Wild, wrap: Boolean, pair: Boolean = false): Group? {
    val jokers = ids.filter(w::isJoker); val real = ids.filterNot(w::isJoker)
    if (pair) { if (ids.size != 2) return null; val k = real.map(w::real); if (k.toSet().size > 1) return null; val kind = k.firstOrNull() ?: w.joker; return Group(Shape.PAIR, ids, listOf(kind, kind)) }
    if (ids.size < 3 || real.isEmpty()) return null
    val kinds = real.map(w::real)
    if (kinds.map(::numOf).toSet().size == 1 && kinds.toSet().size == kinds.size && ids.size <= 4) {
        val free = (0..3).map { it * 13 + numOf(kinds[0]) - 1 }.filter { it !in kinds }
        // Tek gerçek taş varsa hem per hem seri olabilir; per sayılır
        return Group(Shape.SET, real + jokers, kinds + free.take(jokers.size))
    }
    if (kinds.map(::colorOf).toSet().size != 1) return null
    val c = colorOf(kinds[0])
    for (high in if (wrap) listOf(false, true) else listOf(false)) {
        val pos = kinds.map { numOf(it).let { n -> if (high && n == 1) 14 else n } }; if (pos.toSet().size != pos.size) continue
        val top = if (wrap && (high || 1 !in pos)) 14 else 13; val lo = pos.min(); val hi = pos.max(); val need = hi - lo + 1 - pos.size; if (need > jokers.size) continue
        // Artan okeyler önce üste, sonra alta eklenir: puanı en yüksek hâli
        var a = lo; var b = hi; repeat(jokers.size - need) { if (b < top) b++ else a-- }; if (a < 1 || b - a + 1 > 13) continue
        val js = jokers.iterator(); val out = (a..b).map { p -> pos.indexOf(p).let { if (it >= 0) real[it] else js.next() } }
        return Group(Shape.RUN, out, (a..b).map { p -> c * 13 + (p - 1) % 13 })
    }
    return null
}

/**
 * Eli gruplara en iyi ayıran arama. En küçük taş ya dışarıda kalır ya da içinde olduğu bütün gruplarda denenir; görülen kalan taşlar saklanır.
 * [points]: toplam sayı değerini büyütür (101), değilse gruba giren taş sayısını (düz okey). [extra]: elde olmayan sanal okeyler.
 */
class Solver(private val w: Wild, private val wrap: Boolean, private val points: Boolean) {
    private class Pick(val meld: List<Int>?, val jokers: Int, val next: Pick?, val score: Int)
    private var kinds = IntArray(0); private var at = IntArray(53)
    private val memo = HashMap<Long, Pick>()
    private var steps = 0

    class Result(val groups: List<Group>, val rest: List<Int>, val covered: Int, val points: Int, val extra: Int)

    fun solve(ids: List<Int>, extra: Int = 0): Result {
        val jokers = ids.filter(w::isJoker); val real = ids.filterNot(w::isJoker)
        kinds = real.map(w::real).distinct().sorted().toIntArray(); at.fill(-1); kinds.forEachIndexed { i, k -> at[k] = i }; memo.clear(); steps = 0
        var key = (jokers.size + extra).toLong(); for (id in real) key += 1L shl (3 + 2 * at[w.real(id)])
        var p: Pick? = best(key); val left = real.groupByTo(HashMap()) { w.real(it) }; val js = ArrayList(jokers); val out = ArrayList<Group>(); var ex = 0; var cov = 0
        while (p != null) {
            val m = p.meld
            if (m != null) { val l = ArrayList<Int>(); val ks = ArrayList<Int>(); for (k in m) { val real1 = k and 64 == 0; val kind = k and 63; cov++
                    if (real1) { l += left[kind]!!.removeAt(0); ks += kind } else if (js.isNotEmpty()) { l += js.removeAt(0); ks += kind } else { ex++; ks += kind; l += -1 } }
                val sameNum = ks.map(::numOf).toSet().size == 1; out += Group(if (sameNum) Shape.SET else Shape.RUN, l, ks) }
            p = p.next
        }
        return Result(join(out), left.values.flatten() + js, cov, out.sumOf { it.points }, ex)
    }

    /** Ardışık iki seri tek seri olur: 3-4-5 ile 6-7-8. */
    private fun join(l: List<Group>): List<Group> {
        val o = ArrayList(l); var again = true
        while (again) { again = false
            loop@ for (a in o) for (b in o) if (a !== b && a.shape == Shape.RUN && b.shape == Shape.RUN && colorOf(a.kinds[0]) == colorOf(b.kinds[0]) && numOf(a.kinds.last()) + 1 == numOf(b.kinds.first()) && a.kinds.size + b.kinds.size <= 13 && !(numOf(a.kinds.first()) == 1 && numOf(b.kinds.last()) == 1) && numOf(a.kinds.last()) != 1) {
                o -= a; o -= b; o += Group(Shape.RUN, a.ids + b.ids, a.kinds + b.kinds); again = true; break@loop } }
        return o
    }

    private fun best(key: Long): Pick {
        memo[key]?.let { return it }
        val rest = key shr 3; if (rest == 0L) return Pick(null, 0, null, 0)
        val i = java.lang.Long.numberOfTrailingZeros(rest) / 2; val one = 1L shl (3 + 2 * i); val k = kinds[i]; val j = (key and 7).toInt()
        val out = best(key - one); var top = Pick(null, 0, out, out.score)
        if (++steps > 60_000) return top
        val c = colorOf(k); val n = numOf(k)
        fun attempt(m: List<Int>, used: Int, nk: Long) { val r = best(nk); var s = r.score; for (x in m) s += if (points) numOf(x and 63) * 16 + 1 else if (x and 64 == 0) 17 else 16; if (s > top.score) top = Pick(m, used, r, s) }
        // Per: aynı sayı, ayrı renk
        for (mask in 0..7) { var nk = key - one; val m = arrayListOf(k); var used = 0; var q = 0; var fits = true
            for (cc in 0..3) { if (cc == c) continue; val on = mask shr q++ and 1 == 1; if (!on) continue; val kk = cc * 13 + n - 1; val a = at[kk]
                if (a >= 0 && nk shr (3 + 2 * a) and 3 > 0) { m += kk; nk -= 1L shl (3 + 2 * a) } else { m += kk or 64; used++ } }
            if (m.size < 3 || used > j) fits = false
            if (fits) attempt(m, used, nk - used) }
        // Seri: k'yi içeren 3, 4 ve 5'lik bütün pencereler
        for (p in if (wrap && n == 1) intArrayOf(1, 14) else intArrayOf(n)) for (len in 3..5) for (a in maxOf(1, p - len + 1)..p) {
            val b = a + len - 1; if (b > (if (wrap) 14 else 13)) continue
            var nk = key; val m = ArrayList<Int>(len); var used = 0
            for (x in a..b) { val kk = c * 13 + (x - 1) % 13; val q = at[kk]; if (q >= 0 && nk shr (3 + 2 * q) and 3 > 0) { m += kk; nk -= 1L shl (3 + 2 * q) } else { m += kk or 64; used++ } }
            if (used <= j) attempt(m, used, nk - used)
        }
        memo[key] = top; return top
    }
}

/** Çiftler: aynı taştan iki tane; okey tek kalan bir taşla ([high]: en büyüğüyle) çift olur. */
fun pairsOf(ids: List<Int>, w: Wild): Pair<List<Group>, List<Int>> {
    val js = ArrayList(ids.filter(w::isJoker)); val o = ArrayList<Group>(); val single = ArrayList<Int>()
    for ((k, l) in ids.filterNot(w::isJoker).groupBy(w::real).toSortedMap()) { var i = 0; while (i + 1 < l.size) { o += Group(Shape.PAIR, listOf(l[i], l[i + 1]), listOf(k, k)); i += 2 }; if (i < l.size) single += l[i] }
    single.sortByDescending { numOf(w.real(it)) }
    while (js.isNotEmpty() && single.isNotEmpty()) { val t = single.removeAt(0); val k = w.real(t); o += Group(Shape.PAIR, listOf(t, js.removeAt(0)), listOf(k, k)) }
    if (js.size == 2) { o += Group(Shape.PAIR, js.toList(), listOf(w.joker, w.joker)); js.clear() }
    return o to single + js
}

/** Kurulumdaki seçimler. Hazır ayar ayrıca saklanmaz, seçimlerden anlaşılır. */
class Rules(m: Obj = emptyMap()) {
    val yuzbir = m.b("yuzbir")
    private val on = SWITCHES.associate { it.key to m.b(it.key, it.on) }
    operator fun get(k: String) = on[k] == true
    val limit = m.i("limit", 60).let { if (it in LIMITS) it else 60 }
    /** 101'de el sayısı, 0 sınırsız. */
    val rounds = m.i("rounds", 7).let { if (it in ROUNDS) it else 7 }
    /** Düz okeyde başlangıç puanı. */
    val start = m.i("start", 20).let { if (it in STARTS) it else 20 }
    val level = m.i("level", 1).coerceIn(0, 2)
    val theme = m.i("theme", 0).coerceIn(0, THEMES.size - 1)
    val team get() = this["team"]
    /** Oturacak bilgisayar sayısı; -1 boş koltukların hepsi. */
    val botn = m.i("botn", -1).coerceIn(-1, 3)
    /** [h] kişi varken masaya oturan bilgisayar sayısı. */
    fun fill(h: Int) = if (!this["bots"]) 0 else (4 - h).coerceAtLeast(0).let { if (botn < 0) it else minOf(it, botn) }
    fun with(m: Obj): Rules = m["preset"]?.let { p -> Rules(toMap() + PRESETS.getOrElse((p as? Number)?.toInt() ?: 1) { PRESETS[1] }) } ?: Rules(toMap() + m)
    fun toMap(): Obj = on + mapOf("yuzbir" to yuzbir, "limit" to limit, "rounds" to rounds, "start" to start, "level" to level, "theme" to theme, "botn" to botn)
    val preset get() = PRESETS.indexOfFirst { p -> p.all { (k, v) -> toMap()[k] == v } }

    /** [game]: 0 düz okey, 1 101, -1 ikisi de. */
    class Switch(val key: String, val title: String, val info: String, val on: Boolean, val game: Int)
    companion object {
        val LIMITS = listOf(30, 60, 90, 0); val ROUNDS = listOf(3, 7, 11, 0); val STARTS = listOf(10, 20, 30); val THEMES = listOf("Gece", "Çuha", "Bordo", "Mor"); val LEVELS = listOf("Kolay", "Orta", "Zor")
        val SWITCHES = listOf(
            Switch("pen", "Cezalı", "İşlek taş, okey atma ve yanlış açmaya 101 ceza.", true, 1),
            Switch("fold", "Katlamalı", "Her açan öncekinden yüksek puanla açar.", false, 1),
            Switch("steal", "Yerden okey alma", "Yerine gerçek taşı koyan okeyi alır.", false, 1),
            Switch("show", "Göstergeli", "Eşini ilk turda gösteren, ötekilerden 1 puan düşürür.", true, 0),
            Switch("paint", "Renkli gösterge", "Gösterge kırmızı ya da siyahsa puanlar iki katı.", false, 0),
            Switch("vow", "Çifte gidiş ilanı", "Çifte giden isterse duyurur, o el yalnız çiftle bitirir.", false, 0),
            Switch("team", "Eşli", "Karşılıklı oturanlar ortak, puan birlikte.", false, -1),
            Switch("bots", "Bilgisayar tamamlasın", "Boş koltuklara bilgisayar oyuncusu oturur.", true, -1),
            Switch("help", "Kolay oyun modu", "İsteyenin telefonunda öneri çıkar.", true, -1),
            Switch("joke", "Şakacı mod", "Önemli anlarda ekrana kısa espriler yazılır.", true, -1),
        )
        private fun set(vararg p: Pair<String, Any>) = mapOf(*p)
        val PRESETS = listOf(
            set("pen" to false, "fold" to false, "steal" to false, "show" to false, "paint" to false, "vow" to false, "help" to true, "limit" to 0, "rounds" to 3, "start" to 10, "level" to 0),
            set("pen" to true, "fold" to false, "steal" to false, "show" to true, "paint" to false, "vow" to false, "help" to true, "limit" to 60, "rounds" to 7, "start" to 20, "level" to 1),
            set("pen" to true, "fold" to true, "steal" to false, "show" to true, "paint" to true, "vow" to false, "help" to false, "limit" to 30, "rounds" to 11, "start" to 20, "level" to 2),
        )
        val spec: Obj = mapOf("sw" to SWITCHES.map { mapOf("k" to it.key, "t" to it.title, "x" to it.info, "g" to it.game) }, "limits" to LIMITS, "rounds" to ROUNDS, "starts" to STARTS, "themes" to THEMES, "levels" to LEVELS)
    }
}
