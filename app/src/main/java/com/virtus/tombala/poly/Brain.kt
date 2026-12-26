package com.virtus.tombala.poly

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * MultiPoly'nin bilgisayar oyuncusu. Kuralları [Engine] denetler; burada yalnız ne isteneceğine karar verilir.
 * Ötekilerin parası gizli olduğundan hesaba katılmaz. [level] 0 kolay, 1 orta, 2 zor.
 */
class Brain(private val g: Engine, private val id: Int, private val level: Int, private val rnd: Random) {
    private val me get() = g.p(id)
    private val mk get() = g.mk
    private fun price(i: Int) = mk.squares[i].price
    private fun owns(q: Int, i: Int) = g.owner[i] == q
    private fun set(i: Int) = Board.groupOf(i)
    /** Kira ödemek için elde tutulan para; oyun ilerleyip kiralar büyüdükçe artar. */
    private val reserve: Int get() {
        val worst = (0 until 40).filter { g.owner[it] >= 0 && g.owner[it] != id && !g.mort[it] }.map { g.rent(it, sum = 7) }.sortedDescending().take(6)
        val fear = if (worst.isEmpty()) 0 else worst.average().toInt(); return when (level) { 0 -> max(mk.amt(150), fear); 1 -> max(mk.amt(80), fear * 6 / 10); else -> max(mk.amt(50), fear * 35 / 100) }
    }

    // Değer biçme

    /** Bir kişinin tapularının değeri: aynı renkten parçalar birbirini yükseltir, tam grup asıl kazançtır. */
    private fun value(l: Set<Int>): Double {
        var s = 0.0
        for ((_, x) in l.groupBy { set(it).first() }) { val n = set(x[0]).size; val sum = x.sumOf { price(it) * if (g.mort[it]) .45 else 1.0 }
            s += sum * when (mk.squares[x[0]].kind) { Kind.STATION -> doubleArrayOf(1.0, 1.15, 1.35, 1.6)[x.size - 1]; Kind.UTILITY -> if (x.size == n) 1.25 else .9; else -> if (x.size == n) 2.3 else if (x.size == n - 1) 1.2 else 1.0 } }
        return s
    }
    private fun full(l: Set<Int>) = l.groupBy { set(it).first() }.count { (k, x) -> mk.squares[k].kind == Kind.LAND && x.size == set(k).size }
    /** [q] için bu yerin eklediği değer. */
    private fun worthTo(q: Int, i: Int): Double { val l = g.props(q).toSet() - i; return value(l + i) - value(l) }
    /** Rakiplerden birinin grubunu tamamlar mı? */
    private fun blocks(i: Int) = mk.squares[i].kind == Kind.LAND && g.players.any { q -> q.id != id && !q.out && set(i).all { it == i || owns(q.id, it) } }

    // Sırası gelince

    /** Beklenen oyuncu buysa yapılacak tek hamle. Boş dönerse masa zorunlu hamleyi yaptırır. */
    fun move(): Obj? {
        val q = me; val step = g.step
        if (g.debts.isNotEmpty()) return raise(g.debts[0].amt)
        return when (g.phase) {
            Engine.Phase.ROLL -> if (q.jail > 0) mapOf("a" to jail(), "step" to step) else improve() ?: mapOf("a" to "roll", "step" to step)
            Engine.Phase.BUY -> mapOf("a" to if (buys(q.pos)) "buy" else "decline", "step" to step)
            Engine.Phase.CARD -> mapOf("a" to "ok", "step" to step)
            else -> improve() ?: mapOf("a" to "end", "step" to step)
        }
    }

    private fun buys(i: Int): Boolean {
        val c = me.cash; if (c < price(i)) return false; val left = c - price(i)
        return if (level == 0) left >= mk.amt(100) && rnd.nextInt(100) < 70 else level == 2 || worthTo(id, i) > price(i) * 1.5 || blocks(i) || left >= reserve
    }
    /** Başta dışarıda olmak yer almaya yarar, sonra zindan kiradan korur. */
    private fun jail(): String {
        val free = (0 until 40).count { mk.squares[it].ownable && g.owner[it] < 0 }; val fine = mk.amt(g.rules["jailFine"])
        if (level > 0 && free < 6 && me.jail <= g.rules["jailTurns"] - 1) return "roll"
        return if (me.free.isNotEmpty()) "cardjail" else if (me.cash >= fine + reserve) "payjail" else "roll"
    }

    /** Ev dikmek ya da ipotek kaldırmak. */
    private fun improve(): Obj? {
        if (g.auction != null) return null; val q = me; val keep = reserve
        val groups = g.props(id).filter { mk.squares[it].kind == Kind.LAND && set(it).all { j -> owns(id, j) } }
        groups.filter { g.mort[it] }.minByOrNull(::price)?.let { if (q.cash >= price(it) * 11 / 20 + 2 + keep) return mapOf("a" to "unmort", "p" to it) }
        // Üçüncü ev kiranın en çok sıçradığı yerdir: bedeline göre en çok kira getiren seçilir
        val best = groups.filter { g.buildProblem(q, it) == null && q.cash - mk.houseCost[mk.squares[it].group] >= keep }.maxByOrNull { i -> val r = mk.squares[i].rent; val l = g.level[i]; val up = r[if (l >= g.rules["hotelAt"]) 5 else l + 1] - g.rent(i)
            up.toDouble() / mk.houseCost[mk.squares[i].group] + (if (l < 3) 1 else 0) + if (level == 0) rnd.nextDouble() * 3 else 0.0 }
        if (best != null && (level > 0 || rnd.nextInt(3) == 0)) return mapOf("a" to "build", "p" to best)
        g.props(id).filter { g.mort[it] }.minByOrNull(::price)?.let { if (q.cash >= price(it) * 11 / 20 + 2 + keep * 2 + mk.amt(100)) return mapOf("a" to "unmort", "p" to it) }
        return null
    }

    /** Borç için: önce tek tapular, sonra evler, en son grup yerleri. Yetmezse boş döner, oyun iflası kendisi işler. */
    private fun raise(need: Int): Obj? {
        if (me.cash >= need) return null; val l = g.props(id)
        fun can(i: Int) = !g.mort[i] && (mk.squares[i].kind != Kind.LAND || set(i).none { g.level[it] > 0 })
        val single = l.filter { i -> can(i) && !(mk.squares[i].kind == Kind.LAND && set(i).all { owns(id, it) }) }
        single.minByOrNull(::price)?.let { return mapOf("a" to "mort", "p" to it) }
        l.filter { g.level[it] > 0 }.sortedWith(compareBy<Int> { mk.squares[it].group }.thenByDescending { g.level[it] }).firstOrNull()?.let { return mapOf("a" to "sell", "p" to it) }
        return l.filter(::can).minByOrNull(::price)?.let { mapOf("a" to "mort", "p" to it) }
    }

    // Açık artırma

    /** Verebileceği en yüksek tutar. */
    private fun limit(au: Auction): Int {
        val spare = me.cash - if (level == 2) mk.amt(20) else reserve / 2
        if (au.house) return min(spare, mk.houseCost[mk.squares[au.prop].group] * (3 + level) / 2)
        val v = worthTo(id, au.prop) * doubleArrayOf(.75, .92, 1.0)[level] + if (level > 0 && blocks(au.prop)) price(au.prop) * .5 * level else 0.0
        // Kişiye ve yere göre biraz oynar, aynı artırmada hep aynı kalır
        return min(spare.toDouble(), v * (.88 + Random(id * 41 + au.prop * 7 + g.step).nextDouble() * .24)).toInt()
    }
    /** Yeni teklif tutarı; istemiyorsa 0. */
    fun bid(au: Auction): Int {
        val m = limit(au); val st = if (mk.unit > 0) mk.steps else if (au.high < 100) listOf(10, 25, 50) else listOf(10, 50, 100)
        val l = st.map { au.high + it }.filter { it <= m }; if (l.isEmpty()) return 0
        return if (au.high < m / 2) l[rnd.nextInt(l.size)] else l[0]
    }

    // Teklifler

    private fun after(q: Int, o: Offer): Set<Int> = g.props(q).toSet().let { if (q == o.from) it - o.gp.toSet() + o.wp else it - o.wp.toSet() + o.gp }
    /** Anlaşmanın [q] için kazancı, para olarak. */
    private fun gain(q: Int, o: Offer): Double {
        val a = after(q, o); val sign = if (q == o.from) 1 else -1; val b = g.props(q).toSet()
        val tax = (a - b).filter { g.mort[it] }.sumOf { price(it) / 20 }
        return value(a) - value(b) + sign * ((o.wc - o.gc) + (o.wj - o.gj) * mk.amt(45).toDouble()) - tax
    }
    private fun size(o: Offer) = (o.gp + o.wp).sumOf(::price) + o.gc + o.wc
    /** Karşı taraf grup tamamlıyorsa bunun bedelini ister. */
    private fun fair(o: Offer): Double {
        val x = if (o.from == id) o.to else o.from; val gives = full(after(x, o)) - full(g.props(x).toSet()); val gets = full(after(id, o)) - full(g.props(id).toSet())
        return gain(id, o) - size(o) * doubleArrayOf(-.04, .04, .08)[level] - if (gives > gets) (gives - gets) * mk.amt(200) * level * .5 else 0.0
    }
    private fun affords(o: Offer): Boolean { val pay = if (o.from == id) o.gc - o.wc else o.wc - o.gc; return pay <= 0 || me.cash - pay >= reserve / 2 }
    fun accepts(o: Offer) = affords(o) && fair(o) >= 0
    /** Az farkla kaçan teklife fark parayla kapatılarak karşılık verilir. */
    fun counter(o: Offer): Obj? {
        if (level == 0 || o.wp.isEmpty()) return null; val miss = round(-fair(o) * 1.03); if (miss <= 0 || miss > size(o) * 1.6) return null
        // Benden istenen para önce düşer, kalanı ondan istenir
        val cut = min(miss, o.wc); val r = Offer(0, id, o.from, o.wc - cut, o.wp, o.wj, o.gc + miss - cut, o.gp, o.gj)
        return if (affords(r)) mapOf("a" to "offer", "to" to r.to, "re" to o.id, "gc" to r.gc, "gp" to r.gp, "gj" to r.gj, "wc" to r.wc, "wp" to r.wp, "wj" to r.wj) else null
    }
    private fun round(x: Double): Int { val s = if (mk.unit > 0) mk.steps[0] else 10; return if (x <= 0) 0 else ((x / s).toInt() + 1) * s }

    /** Grubunu tamamlayacak ya da iki tarafı da yaklaştıracak bir takas arar. [skip]: kısa süre önce geri çevrilenler. */
    fun propose(skip: Set<String>): Pair<String, Obj>? {
        if (g.auction != null || g.debts.isNotEmpty()) return null; val mine = g.props(id); var best: Triple<Double, String, Offer>? = null
        fun tradable(i: Int) = mk.squares[i].kind != Kind.LAND || set(i).none { g.level[it] > 0 }
        for (k in mine.filter { mk.squares[it].kind == Kind.LAND }.map { set(it) }.distinct()) {
            val miss = k.filter { !owns(id, it) }; if (miss.isEmpty() || miss.any { g.owner[it] < 0 } || !tradable(k[0])) continue; val x = g.owner[miss[0]]; if (miss.any { g.owner[it] != x } || g.p(x).out) continue
            val spare = mine.filter { it !in k && tradable(it) && !(mk.squares[it].kind == Kind.LAND && set(it).all { j -> owns(id, j) }) }
            for (give in listOf(emptyList<Int>()) + spare.map { listOf(it) }) {
                val key = "$x/$miss/$give"; if (key in skip) continue
                // Karşı tarafın da kazançlı çıkacağı para bulunur
                val bare = Offer(0, id, x, 0, give, 0, 0, miss, 0); val need = size(bare) * .1 - gain(x, bare); val o = if (need > 0) Offer(0, id, x, round(need), give, 0, 0, miss, 0) else Offer(0, id, x, 0, give, 0, (round(-need * .7) - round(1.0)).coerceAtLeast(0), miss, 0)
                if (!accepts(o)) continue; val w = fair(o); if (best == null || w > best!!.first) best = Triple(w, key, o)
            }
        }
        return best?.let { (_, k, o) -> k to mapOf("a" to "offer", "to" to o.to, "gc" to o.gc, "gp" to o.gp, "gj" to 0, "wc" to o.wc, "wp" to o.wp, "wj" to 0) }
    }
}
