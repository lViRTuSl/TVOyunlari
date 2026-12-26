package com.virtus.tombala.uno

import com.virtus.tombala.poly.*

/** Kartın bir yüzü. [k] tür (aşağıdaki listeler), [c] renk 0..3 ya da joker için -1, [n] sayı ya da çektirdiği kart. */
data class Face(val k: String, val c: Int, val n: Int = 0) {
    val wild get() = c < 0
    /** Cezası sıradakine çektirilen kartlar; ev kuralı açıksa üst üste atılır. */
    val stacks get() = k == "d" || k == "wd" || k == "x" || k == "wr"
}
/** [b]: iki yüzlü destede karanlık yüz, güç kartlı destede güçlü yüz. [mark]: sayı kartındaki işaret (güç çevir ya da ortakla kart değiş). */
class Card(val id: Int, val a: Face, val b: Face? = null, val mark: Boolean = false)

enum class Mode(val title: String, val info: String, val min: Int = 2, val max: Int = 10) {
    KLASIK("Klasik", "Bildiğin oyun, 108 kart"),
    ACIMASIZ("Acımasız", "+6, +10, Paraşüt; 25 kartı bulan elenir"),
    IKIYUZ("İki Yüzlü", "Çevir kartıyla herkes karanlık yüze geçer"),
    JOKER("Hep Joker", "Bütün kartlar joker, her kart her karta gider"),
    TOP("Kart Topu", "Deste yerine kart fırlatan top"),
    TAKIM("Takım", "Ortaklar karşı karşıya, iki el de bitmeli", 4),
    GUC("Güç Kartı", "Gücün yeşilken kartların güçlü yüzü oynanır", 2, 8),
    YIGIN("Üç Yığın", "Üç yığından yanana at, taşırma"),
}

/** Kurulumdaki seçimler. [fix] türle bağdaşmayanları kapatır; hangi anahtarın açık olduğunu telefon ve televizyon da buradan öğrenir. */
class Rules(m: Obj = emptyMap(), last: String? = null) {
    var mode = Mode.entries.getOrElse(m.i("mode")) { Mode.KLASIK }; private set
    private val on = SWITCHES.associate { it.key to m.b(it.key, it.key == "joke" || it.key == "goal") }.toMutableMap()
    var limit = m.i("limit", 45).let { if (it in LIMITS) it else 45 }; private set
    /** Boş yerlere oturan bilgisayar sayısı; -1 kendiliğinden: tek başına oynayana üç rakip, eksik kalan masaya yetecek kadar. */
    var bots = m.i("bots", -1).let { if (it in BOTS) it else -1 }; private set
    /** Bilgisayarın gücü: 0 kolay, 1 orta, 2 zor. */
    var level = m.i("level", 1).coerceIn(0, 2); private set
    init { fix(last) }

    operator fun get(k: String) = on[k] == true
    val stack get() = this["stack"]; val seven get() = this["seven"]; val jump get() = this["jump"]; val until get() = this["until"]; val cannon get() = this["cannon"]
    val goal get() = if (!this["goal"]) 0 else if (mode == Mode.ACIMASIZ) 1000 else 500

    fun with(m: Obj) = Rules(toMap() + m, m.keys.firstOrNull { it in on })
    private fun fix(last: String?) {
        for (s in SWITCHES) if (mode in s.always) on[s.key] = true else if (s.only != null && mode !in s.only) on[s.key] = false
        // Top bir atışta ne gelirse verir; "oynayana kadar çek" ile birlikte olmaz, son açılan kalır. Acımasız'da ikisinden biri hep açıktır
        if (until && cannon) on[if (last == "until" && mode != Mode.TOP) "cannon" else "until"] = false
        if (mode == Mode.ACIMASIZ && !cannon) on["until"] = true
    }
    fun toMap(): Obj = on + mapOf("mode" to mode.ordinal, "limit" to limit, "bots" to bots, "level" to level)

    /** [h] kişi katıldığında masada kaç oyuncu olur? */
    fun total(h: Int): Int {
        if (bots == 0) return h
        var n = maxOf(if (bots > 0) h + bots else if (h == 1) 4 else h, mode.min); if (mode == Mode.TAKIM && n % 2 == 1) n++
        return maxOf(h, minOf(n, mode.max))
    }

    class Switch(val key: String, val title: String, val info: String, val only: Set<Mode>?, val always: Set<Mode> = emptySet())
    companion object {
        val LIMITS = listOf(20, 45, 90, 0)
        val BOTS = listOf(-1, 0, 1, 2, 3, 5)
        val SWITCHES = listOf(
            Switch("goal", "Puanla oyna", "500 puana kadar, Acımasız'da 1000. Kapalıysa tek el.", null),
            Switch("stack", "Üst üste ceza", "+2 üstüne +2, +4 üstüne +4 atılır, ceza büyüyüp sıradakine geçer.", setOf(Mode.KLASIK, Mode.ACIMASIZ, Mode.IKIYUZ, Mode.TOP, Mode.TAKIM), setOf(Mode.ACIMASIZ)),
            Switch("seven", "7 ve 0", "7 atan bir oyuncuyla elini değişir, 0 atılınca eller yana kayar.", setOf(Mode.KLASIK, Mode.ACIMASIZ), setOf(Mode.ACIMASIZ)),
            Switch("jump", "Araya gir", "Yerdeki kartın aynısı elindeyse sıranı beklemeden atarsın.", setOf(Mode.KLASIK, Mode.ACIMASIZ, Mode.TOP)),
            Switch("until", "Oynayana kadar çek", "Oynanacak kart gelene kadar çekersin.", setOf(Mode.KLASIK, Mode.ACIMASIZ, Mode.IKIYUZ, Mode.TAKIM)),
            Switch("cannon", "Kart topu", "Kartları top fırlatır, kaç kart geleceği belli olmaz.", setOf(Mode.KLASIK, Mode.ACIMASIZ, Mode.IKIYUZ, Mode.TOP), setOf(Mode.TOP)),
            Switch("joke", "Şakacı mod", "Oyunun önemli anlarında ekrana kısa espriler yazılır.", null),
        )
        val spec: Obj = mapOf("modes" to Mode.entries.map { m -> mapOf("t" to m.title, "x" to m.info, "min" to m.min, "max" to m.max, "off" to SWITCHES.filter { it.only != null && m !in it.only }.map { it.key }, "must" to SWITCHES.filter { m in it.always }.map { it.key }) },
            "sw" to SWITCHES.map { mapOf("k" to it.key, "t" to it.title, "x" to it.info) }, "limits" to LIMITS, "bots" to BOTS, "levels" to listOf("Kolay", "Orta", "Zor"))
    }
}

/**
 * Desteler. Klasik 108, Acımasız 168, İki Yüzlü, Hep Joker ve Kart Topu 112 karttır.
 * n sayı, s pas, r yön, e herkesi atla, d çektir, p Paraşüt (rengin hepsi), f çevir, w renk seç, wd itiraz edilebilen +, wc rengi bulana kadar çektir,
 * x +6/+10, wr yön ve +4, wz renk ruleti, t el değiş, ah herkese top, hf gelene kadar top, s2 iki kişi atla, wt seçtiğine çektir, ws zorunlu el değiş,
 * m sıra ortağa, td iki rakibe +2, d1 herkes çeker, rs yön ve pas, wa herkes 2 çeker, wf güçleri çevir, two ikili at, cl yığını boşalt, gv taşarsa dağıt.
 */
fun deck(mode: Mode): List<Card> {
    val l = ArrayList<Card>()
    fun add(times: Int, a: Face, b: Face? = null, mark: Boolean = false) = repeat(times) { l += Card(l.size, a, b, mark) }
    fun colors(f: (Int) -> Unit) = (0..3).forEach(f)
    fun numbers(c: Int, from: Int = 0) { for (n in from..9) add(if (n == 0) 1 else 2, Face("n", c, n), mark = mode == Mode.TAKIM && n == 5) }
    when (mode) {
        Mode.KLASIK, Mode.TAKIM -> { colors { c -> numbers(c); for (k in listOf("s", "r")) add(2, Face(k, c)); add(2, Face("d", c, 2)) }
            if (mode == Mode.KLASIK) { add(4, Face("w", -1)); add(4, Face("wd", -1, 4)) } else { add(4, Face("w", -1)); add(4, Face("m", -1)); add(4, Face("td", -1, 2)) } }
        Mode.ACIMASIZ -> { colors { c -> for (n in 0..9) add(2, Face("n", c, n)); for (k in listOf("s", "r", "p")) add(3, Face(k, c)); add(3, Face("d", c, 2)); add(2, Face("d", c, 4)); add(2, Face("e", c)) }
            add(8, Face("wr", -1, 4)); add(8, Face("wz", -1)); add(4, Face("x", -1, 6)); add(4, Face("x", -1, 10)) }
        Mode.IKIYUZ -> {
            fun side(d: Int, s: String, w: Face): List<Face> { val o = ArrayList<Face>(); colors { c -> for (n in 1..9) repeat(2) { o += Face("n", c, n) }; repeat(2) { o += Face("d", c, d); o += Face(s, c); o += Face("r", c); o += Face("f", c) } }; repeat(4) { o += Face("w", -1); o += w }; return o }
            // İki yüzün eşleşmesi sabit bir karışımdır: 37 ile 112 aralarında asal
            val a = side(1, "s", Face("wd", -1, 2)); val b = side(5, "e", Face("wc", -1)); a.forEachIndexed { i, f -> add(1, f, b[(i * 37 + 11) % b.size]) } }
        Mode.JOKER -> { add(48, Face("w", -1)); add(12, Face("r", -1)); add(12, Face("s", -1)); add(8, Face("s2", -1)); add(12, Face("d", -1, 2)); add(8, Face("d", -1, 4)); add(6, Face("wt", -1, 2)); add(6, Face("ws", -1)) }
        Mode.TOP -> { colors { c -> numbers(c, 1); for (k in listOf("s", "r")) add(2, Face(k, c)); add(2, Face("d", c, 2)); add(1, Face("p", c)); add(1, Face("t", c)) }; add(4, Face("w", -1)); add(2, Face("ah", -1)); add(2, Face("hf", -1)) }
        Mode.GUC -> { colors { c -> val o = (c + 1) % 4; for (n in 1..8) { add(1, Face("n", c, n)); add(1, Face("n", c, n), mark = n > 4) }
            add(1, Face("s", c)); add(1, Face("r", c)); add(1, Face("d", c, 2)); add(1, Face("s", c), Face("e", o)); add(1, Face("r", c), Face("rs", (o + 1) % 4)); add(1, Face("d", c, 2), Face("d1", (o + 2) % 4, 1)) }
            add(4, Face("wf", -1)); add(4, Face("w", -1), Face("wt", -1, 2)); add(4, Face("wd", -1, 4), Face("wt", -1, 4)); add(4, Face("w", -1), Face("wa", -1, 2)) }
        Mode.YIGIN -> { colors { c -> numbers(c); for (k in listOf("s", "r", "two")) add(2, Face(k, c)) }; for (k in listOf("w", "cl", "gv")) add(4, Face(k, -1)) }
    }
    return l
}
