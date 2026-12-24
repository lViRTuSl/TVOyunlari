package com.virtus.tombala.poly

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * İstanbul piyasası. Fiyatları güncellemek için yalnız bu dosyadaki sayıları değiştirmek yeter; tahta sırası ve renk grupları kendiliğinden kurulur.
 * [m2]: satılık konutun ortalama m² fiyatı, TL. [yield]: ilçede yıllık brüt kiranın satış fiyatına oranı, yüzde. [pic]: yerin çizimi ([Board.squares] içindeki yeri).
 * Kaynaklar: (i) ilçe ortalaması ve kira oranı, sibelgpt.com Kasım 2026; (m) mahalle ortalaması, emlakjet.com 21-24 Aralık 2026; (h) mahalle alt sınırı, 10haber.net ve gazeteoksijen.com Temmuz 2026.
 */
class Place(val pic: Int, val m2: Int, val yield: Double) { val name get() = Board.squares[pic].name }

val PLACES = listOf(
    Place(14, 55_400, 10.38),  // Balat (m), kira Fatih
    Place(13, 58_815, 10.38),  // Fatih (i)
    Place(3, 62_408, 8.94),    // Bağcılar (i)
    Place(1, 63_309, 7.75),    // Esenler (i)
    Place(8, 73_797, 7.02),    // Pendik (i)
    Place(11, 81_962, 8.55),   // Eyüpsultan (i)
    Place(6, 85_069, 6.81),    // Ümraniye (i)
    Place(9, 87_294, 7.45),    // Kartal (i)
    Place(31, 92_947, 7.95),   // Şişli (i)
    Place(26, 98_586, 8.25),   // Beyoğlu (i)
    Place(23, 105_000, 5.27),  // Moda (h), kira Kadıköy
    Place(16, 123_735, 5.52),  // Üsküdar (i)
    Place(27, 134_262, 8.25),  // Cihangir (m), kira Beyoğlu
    Place(19, 141_500, 5.52),  // Çengelköy (m), kira Üsküdar
    Place(24, 165_000, 5.27),  // Caddebostan (h), kira Kadıköy
    Place(34, 170_200, 4.78),  // Ortaköy (m), kira Beşiktaş
    Place(18, 170_600, 5.52),  // Kuzguncuk (m), kira Üsküdar
    Place(21, 174_945, 5.27),  // Kadıköy (i)
    Place(29, 186_000, 8.25),  // Galata (m, Bereketzade), kira Beyoğlu
    Place(32, 189_240, 4.78),  // Beşiktaş (i)
    Place(37, 200_000, 7.95),  // Nişantaşı (h), kira Şişli
    Place(39, 250_000, 4.78),  // Bebek (h), kira Beşiktaş
)

/** Bir evin bedeli, bin TL, gruplara göre. Resmî 2026 yapı birim maliyeti (konutta m² başına 19.800 - 33.900 TL, 3 Şubat 2026 tarihli Resmî Gazete) ile [HOUSE_M2] m² inşaat. */
val BUILD_M2 = listOf(19_800, 19_800, 21_050, 21_050, 23_400, 26_450, 30_000, 33_900)
var HOUSE_M2 = 300
/** Bir yer kaç m² daire sayılır. */
const val FLAT_M2 = 100

/** Bir oyunun fiyat düzeni. Oyunla birlikte sürümü saklanır: eski kayıtlar başladıkları tahta ve tutarlarla sürer. */
class Market(rules: Rules, val version: Int = VERSION) {
    val real = rules.on("money")
    /** Bir birim kaç bin TL; 0 ise klasik küçük sayılar. */
    val unit = if (!real) 0 else if (version < 2) 50 else 10
    val pic: List<Int>
    val squares: List<Square>
    val houseCost: List<Int>
    private val k: Double

    init {
        val lands = Board.squares.indices.filter { Board.squares[it].kind == Kind.LAND }
        val order = PLACES.sortedBy { it.m2 }
        pic = if (version < 2) Board.squares.indices.toList() else Board.squares.indices.map { i -> lands.indexOf(i).let { n -> if (n < 0) i else order[n].pic } }
        if (version < 2 || !real) {
            k = 1.0; houseCost = Board.houseCost
            squares = Board.squares.mapIndexed { i, s -> Square(s.kind, Board.squares[pic[i]].name, s.price, s.group, s.rent) }
        } else {
            val lo = order.first().m2.toDouble(); val hi = order.last().m2.toDouble(); val a = rules["mMin"] * 10.0; val b = max(rules["mMax"] * 10.0, a * 1.2)
            // Seçilen iki uca, gerçek fiyatların aralıkları korunarak yayılır. Birim: 10 bin TL
            val price = order.map { neat(a + (it.m2 - lo) / (hi - lo) * (b - a)).let { x -> x + x % 2 } }
            k = price.average() / lands.map { Board.squares[it].price }.average()
            val std = order.sumOf { it.m2.toDouble() * FLAT_M2 / 10_000 } / order.size
            houseCost = BUILD_M2.map { neat(it * HOUSE_M2 / 10_000.0 * price.average() / std).let { x -> max(2, x + x % 2) } }
            squares = Board.squares.mapIndexed { i, s ->
                val n = lands.indexOf(i)
                if (n < 0) Square(s.kind, s.name, if (s.price > 0) amt(s.price).let { it + it % 2 } else 0, s.group) else {
                    val p = price[n]; val base = p * order[n].yield / 100
                    // Boş yer gerçek yıllık kirayı alır. Evli kiralar klasik oyunda yerin fiyatına oranı neyse odur, ama her ev kirayı mutlaka artırır
                    val r = (1..5).map { j -> max(s.rent[j].toDouble() / s.price * p, base * STEP[j]) }
                    Square(s.kind, order[n].name, p, s.group, listOf(max(1, neat(base))) + r.map { neat(it) })
                }
            }
        }
    }

    /** Klasik bir tutarın bu piyasadaki karşılığı, yuvarlak sayı olarak. */
    fun amt(classic: Int): Int { if (k == 1.0 && unit != 10) return classic; val x = abs(classic) * k; if (x < 1) return if (classic < 0) -1 else if (classic == 0) 0 else 1
        val p = 10.0.pow(max(0, x.toInt().toString().length - 2)); return ((x / p).roundToInt() * p).roundToInt() * if (classic < 0) -1 else 1 }
    fun money(n: Int) = money(n, unit)
    val auto get() = amt(1500)
    val start = if (!real || version < 2) rules["startCash"] else if (rules["mStart"] > 0) rules["mStart"] * 10 else auto
    fun cardText(id: Int) = Board.card(id).text.replace(Regex("(\\d+) TL")) { money(amt(it.groupValues[1].toInt())) }
    /** Artırma ve teklif düğmelerinin adımları: 1, 2 ya da 5 ile başlayan yuvarlak tutarlar. */
    private fun steps() = listOf(10, 20, 100).map { c -> val x = c * k; val p = 10.0.pow(x.toInt().toString().length - 1); val f = x / p; ((if (f < 1.5) 1 else if (f < 3.5) 2 else if (f < 7.5) 5 else 10) * p).roundToInt() }

    val key = "$version/$real/${squares.hashCode2()}/$start"
    private fun List<Square>.hashCode2() = joinToString { "${it.name}${it.price}${it.rent}" }.hashCode()
    fun toMap(): Obj = mapOf("squares" to squares.mapIndexed { i, s -> mapOf("name" to s.name, "kind" to s.kind.name, "price" to s.price, "group" to s.group, "rent" to s.rent, "pic" to pic[i], "set" to if (s.ownable) Board.groupOf(i) else emptyList()) },
        "cost" to houseCost, "unit" to unit, "start" to start, "auto" to auto, "steps" to if (unit == 0) emptyList() else steps(), "station" to (0..3).map { amt(25 shl it) }, "util" to listOf(amt(4), amt(10)),
        "amt" to listOf(50, 100, 200, 300, 400).associate { it.toString() to amt(it) }, "key" to key)

    companion object {
        const val VERSION = 2
        /** Evli kira, boş arsa kirasının en az bu kadar katı olur. */
        val STEP = listOf(1.0, 3.0, 6.0, 12.0, 18.0, 25.0)
        /** Okunaklı sayı: 1 milyona kadar 10 bin, 100 milyona kadar 100 bin, üstünde 1 milyon TL adımı. */
        fun neat(x: Double): Int { val s = if (x < 100) 1 else if (x < 10_000) 10 else 100; return max(1, (x / s).roundToInt() * s) }
    }
}
