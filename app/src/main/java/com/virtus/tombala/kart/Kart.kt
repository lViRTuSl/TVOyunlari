package com.virtus.tombala.kart

import com.virtus.tombala.poly.*
import kotlin.random.Random

/**
 * İskambil kartı bir sayıdır: 54'lük destede sıra numarası, ikinci destede 54 fazlası. Renkler 0 maça, 1 kupa, 2 sinek, 3 karo;
 * değer 2..14 (11 vale, 12 kız, 13 papaz, 14 as). 52 ve 53 jokerdir.
 */
fun suit(c: Int) = (c % 54).let { if (it >= 52) -1 else it / 13 }
fun rank(c: Int) = (c % 54).let { if (it >= 52) 0 else it % 13 + 2 }
fun card(s: Int, r: Int) = s * 13 + r - 2
val SUITS = listOf("maça", "kupa", "sinek", "karo")
fun rankName(r: Int) = when (r) { 0 -> "joker"; 11 -> "vale"; 12 -> "kız"; 13 -> "papaz"; 14 -> "as"; else -> "$r" }
fun name(c: Int) = if (suit(c) < 0) "joker" else "${SUITS[suit(c)]} ${rankName(rank(c))}"

/** Kurulumdaki bir seçim. [names] boşsa açma kapama düğmesidir (0/1). [only] yalnız bu türlerde görünür. */
class Opt(val key: String, val title: String, val info: String, val def: Int = 0, val vals: List<Int> = listOf(0, 1), val names: List<String> = emptyList(), val only: Set<Int>? = null)
/** Oyunun türü. [preset]: tür seçilince ayarların aldığı değerler. */
class Mode(val title: String, val info: String, val min: Int, val max: Int, val preset: Map<String, Int> = emptyMap(), val teams: Boolean = false)

/** Masanın bir oyundan bildiği her şey; kuralları [Engine] yürütür. */
abstract class Kind(val key: String, val modes: List<Mode>, val opts: List<Opt>) {
    /** Puanı düşük olan mı önde? */
    open val low = false
    abstract fun deal(r: Rules, n: Int, rnd: Random, dealer: Int): Engine
    abstract fun load(r: Rules, m: Obj, rnd: Random): Engine
    /** Olayın ekranda süreceği süre: bilgisayar bu bitmeden oynamaz. */
    abstract fun show(e: Obj): Long
    /** Oyun bitti mi? [round] oynanan el, [top] en yüksek puan. */
    open fun done(r: Rules, round: Int, top: Int) = round >= r["hands"]
    val spec: Obj by lazy { mapOf("modes" to modes.mapIndexed { i, m -> mapOf("t" to m.title, "x" to m.info, "min" to m.min, "max" to m.max, "off" to opts.filter { it.only != null && i !in it.only }.map { it.key }) },
        "opts" to opts.map { mapOf("k" to it.key, "t" to it.title, "x" to it.info, "v" to it.vals, "n" to it.names) }, "limits" to Rules.LIMITS, "levels" to Rules.LEVELS) }
}

class Rules(val kind: Kind, m: Obj = emptyMap()) {
    val mode = m.i("mode").coerceIn(0, kind.modes.lastIndex)
    val info get() = kind.modes[mode]
    private val set = kind.opts.associate { o -> val d = info.preset[o.key] ?: o.def; o.key to if (o.only != null && mode !in o.only) 0 else m.i(o.key, d).let { if (it in o.vals) it else d } }
    /** Hamle süresi, saniye; 0 sınırsız. */
    val limit = m.i("limit", 45).let { if (it in LIMITS) it else 45 }
    /** Bilgisayarın gücü: 0 kolay, 1 orta, 2 zor. */
    val level = m.i("level", 1).coerceIn(0, 2)
    /** Boş yerlere oturan bilgisayar; -1 kendiliğinden. */
    val bots = m.i("bots", -1).coerceIn(-1, 9)
    /** Eşli türlerde ilk oyuncunun eşinin kaçıncı sıradaki kişi olduğu. */
    val pair = m.i("pair", 1).coerceIn(0, 2)

    operator fun get(k: String) = set[k] ?: 0
    fun on(k: String) = set[k] == 1
    /** Tür değişince o türün alışılmış ayarları gelir. */
    fun with(m: Obj): Rules { val t = m["mode"] != null && m.i("mode") != mode; return Rules(kind, (if (t) toMap().filterKeys { k -> kind.opts.none { it.key == k && (it.only != null || kind.modes.any { x -> k in x.preset }) } } else toMap()) + m) }
    fun toMap(): Obj = set + mapOf("mode" to mode, "limit" to limit, "level" to level, "bots" to bots, "pair" to pair)
    /** [h] kişiyle masada kaç oyuncu olur? Fazlası sırasını bekler. */
    fun total(h: Int) = (if (bots >= 0) h + bots else if (h == 1) 4 else h).coerceIn(info.min, info.max)
    companion object { val LIMITS = listOf(20, 45, 90, 0); val LEVELS = listOf("Kolay", "Orta", "Zor") }
}

/** Bir elin kuralları ve durumu. Oyuncular 0..n-1 sıradadır. */
abstract class Engine(val r: Rules, val n: Int, val rnd: Random) {
    val hands = List(n) { ArrayList<Int>() }
    var cur = 0; protected set
    var over = false; protected set
    /** Her değişen durumda artar. */
    var rev = 0; protected set
    var seq = 0; protected set
    val events = ArrayDeque<Obj>()
    protected fun ev(k: String, vararg p: Pair<String, Any?>) { events.addLast(linkedMapOf<String, Any?>("q" to ++seq, "k" to k).also { it.putAll(p) }); while (events.size > 40) events.removeFirst() }

    /** Hamle. Olduysa null, olmadıysa oyuncuya söylenecek söz (boşsa sessiz geçilir). */
    abstract fun act(i: Int, m: Obj): String?
    open fun waiting(): List<Int> = if (over) emptyList() else listOf(cur)
    /** Bilgisayarın hamlesi. */
    abstract fun move(i: Int, level: Int): Obj
    fun auto(i: Int) { act(i, move(i, 1)) }
    /** Yardımcının önerisi: "x" yazısı, varsa "c" kartı. */
    abstract fun tip(i: Int): Obj?
    /** Herkesin gördüğü, oyuncu başına görünen ve yalnız sahibine giden bölümler. */
    abstract fun view(): Obj
    abstract fun seat(i: Int): Obj
    abstract fun mine(i: Int): Obj
    /** Elin sonunda oyuncuların puanı ve kazananlar. */
    abstract fun gains(): List<Int>
    abstract fun won(i: Int): Boolean
    open fun team(i: Int) = i
    protected abstract fun extra(): Obj
    fun save(): Obj = mapOf("n" to n, "hands" to hands, "cur" to cur, "over" to over, "rev" to rev, "seq" to seq, "ev" to events.toList()) + extra()
    protected fun base(m: Obj) { m.l("hands").forEachIndexed { i, l -> hands[i] += (l as List<*>).map { (it as Number).toInt() } }; cur = m.i("cur"); over = m.b("over"); rev = m.i("rev"); seq = m.i("seq"); events += m.objs("ev") }
}
