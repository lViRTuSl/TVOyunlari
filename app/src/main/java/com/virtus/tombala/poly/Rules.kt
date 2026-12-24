package com.virtus.tombala.poly

/** Kurulum ve Ayarlar penceresinde görünen bir kural. İlk seçenek değil, [def] klasik değerdir. */
class RuleSpec(val key: String, val title: String, val info: String, val def: Int, vararg val choices: Pair<Int, String>) { val isMoney get() = key in listOf("startCash", "salary", "jailFine") }

private fun tl(vararg v: Int) = v.map { it to money(it) }.toTypedArray()
private fun onOff(on: String = "Açık", off: String = "Kapalı") = arrayOf(1 to on, 0 to off)

private fun dots(n: Long) = n.toString().reversed().chunked(3).joinToString(".").reversed()

/** Oyun hep klasik tutarlarla hesaplar; [real] ise yazarken her birim 50 bin TL gösterilir: 60 → 3 milyon TL. Böylece oranlar ve küsurlar hiç bozulmaz. */
fun money(n: Int, real: Boolean = false): String {
    val s = if (n < 0) "-" else ""; val a = kotlin.math.abs(n.toLong()); if (!real || a == 0L) return "$s${dots(a)} TL"
    val bin = a * 50; if (bin < 1000) return "$s$bin bin TL"
    val f = (bin % 1000 / 10).toString().padStart(2, '0').trimEnd('0'); return "$s${dots(bin / 1000)}${if (f.isEmpty()) "" else ",$f"} milyon TL"
}

val RULES: List<RuleSpec> = listOf(
    RuleSpec("minutes", "Oyun süresi", "Süre dolunca en zengin oyuncu kazanır. Süresiz oyunda son kalan kazanır.", 0, 0 to "Süresiz", 60 to "60 dakika", 90 to "90 dakika", 120 to "120 dakika"),
    RuleSpec("money", "Para", "Gerçekçide tutarlar bugünün fiyatlarına yakındır: Bebek 20 milyon TL. Klasikte küçük sayılar kullanılır: Bebek 400 TL.", 1, 1 to "Gerçekçi", 0 to "Klasik"),
    RuleSpec("startCash", "Başlangıç parası", "Herkes oyuna bu parayla başlar.", 1500, *tl(1000, 1500, 2000, 2500)),
    RuleSpec("salary", "Başlangıçtan geçiş", "Başlangıç karesinden her geçişte alınan para.", 200, *tl(100, 200, 300, 400)),
    RuleSpec("doubleStart", "Başlangıca tam gelme", "Tam Başlangıç karesinde duran iki kat para alır.", 0, *onOff("İki kat", "Normal")),
    RuleSpec("deal", "Başta tapu dağıt", "Oyun başında herkese bedava tapu verilir, oyun kısalır.", 0, 0 to "Yok", 2 to "2 tapu", 3 to "3 tapu"),
    RuleSpec("firstLap", "İlk turda satın alma", "Kapalıysa kimse ilk turunu bitirmeden yer alamaz.", 1, *onOff()),
    RuleSpec("auction", "Açık artırma", "Satın alınmayan yer herkese açık artırmayla satılır.", 1, *onOff()),
    RuleSpec("pool", "Çay Bahçesi parası", "Vergi ve cezalar ortada birikir, Çay Bahçesi'nde duran hepsini alır.", 0, *onOff("Birikir", "Yok")),
    RuleSpec("limited", "Ev ve otel sayısı", "Klasikte bankada 32 ev ve 12 otel vardır, biterse beklenir.", 1, 1 to "Sınırlı", 0 to "Sınırsız"),
    RuleSpec("even", "Evleri eşit dikme", "Bir gruptaki yerlere evler sırayla ve eşit dikilir.", 1, *onOff("Zorunlu", "Serbest")),
    RuleSpec("hotelAt", "Otel için gereken ev", "Kısa oyunda üç evden sonra otel dikilebilir.", 4, 4 to "4 ev", 3 to "3 ev"),
    RuleSpec("jailTurns", "Zindanda bekleme", "Bu kadar denemede çift zar gelmezse para ödenip çıkılır.", 3, 1 to "1 tur", 2 to "2 tur", 3 to "3 tur"),
    RuleSpec("jailFine", "Zindandan çıkış", "Beklemeden çıkmak için ödenen para.", 50, *tl(50, 100, 200)),
    RuleSpec("jailRent", "Zindandayken kira", "Zindandaki oyuncu kira toplamaya devam eder mi?", 1, *onOff("Toplar", "Toplayamaz")),
    RuleSpec("turnSec", "Hamle süresi", "Süre dolunca oyun, zorunlu hamleyi oyuncunun yerine yapar.", 0, 0 to "Sınırsız", 30 to "30 saniye", 60 to "60 saniye", 120 to "2 dakika"),
)

class Rules(m: Obj = emptyMap()) {
    /** Tanınmayan ya da listede olmayan değerler klasiğe döner. */
    private val v: Map<String, Int> = RULES.associate { r -> r.key to m.i(r.key, r.def).let { x -> if (r.choices.any { it.first == x }) x else r.def } }
    operator fun get(k: String): Int = v.getValue(k)
    fun on(k: String) = get(k) != 0
    fun toMap(): Obj = v
    fun with(m: Obj) = Rules(v + m)
    val classic get() = RULES.all { v[it.key] == it.def }

    companion object {
        val spec: List<Obj> = RULES.map { r -> mapOf("key" to r.key, "title" to r.title, "info" to r.info, "def" to r.def, "money" to r.isMoney, "choices" to r.choices.map { mapOf("v" to it.first, "t" to it.second) }) }
    }
}
