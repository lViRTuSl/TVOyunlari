package com.virtus.tombala.okey

import com.virtus.tombala.poly.*
import kotlin.random.Random

/** Yere açılan grup. [fresh]: bu tur eklenen taşlar, [ends]: bu tur alt ve üst uca kaç taş işlendi. */
class Meld(val id: Int, val owner: Int, val shape: Shape, var ids: List<Int>, var kinds: List<Int>, var low: Int = 0, var high: Int = 0)

enum class Phase { DRAW, PLAY }

/**
 * Bir elin kuralları; saf ve Android'siz. Koltuklar 0'dan başlar, sıra sağa doğru (artarak) döner; herkes solundakinin attığını alabilir.
 * [act] her isteği denetler: uygunsa null, değilse oyuncuya yazılacak nedeni verir.
 */
class Engine(val rules: Rules, val n: Int, private val rnd: Random = Random, saved: Obj? = null, val first: Int = 0) {
    val big = rules.yuzbir
    var indicator = 0; private set
    lateinit var w: Wild; private set
    val hands = List(n) { ArrayList<Int>() }
    var deck = ArrayList<Int>(); private set
    /** Her oyuncunun attıkları; en sondaki üsttedir ve sağındaki alabilir. */
    val tossed = List(n) { ArrayList<Int>() }
    val melds = ArrayList<Meld>()
    /** 101'de açış: 0 açmadı, 1 seri, 2 çift. [opening] açtığı puan ya da çift sayısı. */
    val opened = IntArray(n); val opening = IntArray(n)
    /** Oyun içi cezalar ve el sonu puanları. */
    val penalty = IntArray(n); val gain = IntArray(n)
    var cur = first; private set
    var phase = Phase.PLAY; private set
    /** Yandan alınan ve bu tur kullanılması gereken taş. */
    var taken = -1; private set
    var drawn = -1; private set
    var refused = false; private set
    /** Düz okey: ilk atışını yapmayan göstergeyi gösterebilir. */
    val turns = IntArray(n); var shown = -1; private set
    /** Çifte gittiğini ilan edenler. */
    val vowed = BooleanArray(n)
    var over = false; private set
    var winner = -1; private set
    /** Bitiş türü: okeyle, çiftten, elden. */
    var byOkey = false; private set; var byPairs = false; private set; var byHand = false; private set
    var rev = 0; private set
    val events = ArrayList<Obj>(); var seq = 0; private set
    private var undo: Obj? = null

    init { if (saved != null) restore(saved) else deal() }

    fun mate(p: Int) = if (rules.team && n == 4) (p + 2) % 4 else -1
    fun left(p: Int) = (p + n - 1) % n
    fun next(p: Int) = (p + 1) % n
    /** Sıradakinin alabileceği taş. */
    fun side(p: Int = cur) = tossed[left(p)].lastOrNull() ?: -1
    private fun ev(k: String, vararg m: Pair<String, Any?>) { events += linkedMapOf<String, Any?>("k" to k, "q" to ++seq).also { it.putAll(m) }; if (events.size > 60) events.removeAt(0) }

    private fun deal() {
        val all = ArrayList((0 until TILES).shuffled(rnd)); val i = all.indexOfFirst { kindOf(it) != FAKE }; indicator = kindOf(all.removeAt(i)); w = Wild(okeyOf(indicator))
        val size = if (big) 21 else 14; for (k in 0 until n) { val p = (first + k) % n; repeat(if (k == 0) size + 1 else size) { hands[p] += all.removeAt(all.lastIndex) } }
        deck = all; ev("deal")
    }

    // Açma eşiği

    /** Katlamalıda önceki açışın bir fazlası; eşlide ortağı açan için alt sınır değişmez. */
    fun need(p: Int, pairs: Boolean): Int {
        val base = if (pairs) 5 else 101; if (!rules["fold"] || mate(p) >= 0 && opened[mate(p)] > 0) return base
        return maxOf(base, (0 until n).filter { opened[it] == (if (pairs) 2 else 1) }.maxOfOrNull { opening[it] + 1 } ?: 0)
    }
    fun value(id: Int) = numOf(w.real(id))

    // Hamleler

    fun act(p: Int, a: Obj): String? {
        if (over || p !in 0 until n) return ""
        val t = a.s("t"); val card = a.i("id", -1)
        if (t == "show") return show(p)
        if (t == "vow") return vow(p)
        if (p != cur) return "Sıra sende değil"
        val e = if (phase == Phase.DRAW) when (t) {
            "draw" -> draw(); "take" -> take(); "end" -> if (deck.isEmpty()) { empty(); null } else "Destede taş var"
            else -> "Önce taş çek"
        } else when (t) {
            "toss" -> toss(card); "fin" -> finish(card); "open" -> open(a.l("g").map { g -> (g as? List<*>).orEmpty().mapNotNull { (it as? Number)?.toInt() } })
            "lay" -> lay(listOf(card to a.i("m", -1))); "layall" -> layAll(); "back" -> back()
            else -> ""
        }
        if (e == null) rev++
        return e
    }

    private fun show(p: Int): String? {
        if (big || !rules["show"] || shown >= 0 || turns[p] > 0 || hands[p].none { kindOf(it) == indicator }) return "Gösterge şimdi gösterilemez"
        shown = p; ev("show", "p" to p); rev++; return null
    }
    fun canShow(p: Int) = !over && !big && rules["show"] && shown < 0 && turns[p] == 0 && hands[p].any { kindOf(it) == indicator }
    private fun vow(p: Int): String? { if (big || !rules["vow"] || vowed[p]) return ""; vowed[p] = true; ev("vow", "p" to p); rev++; return null }

    private fun draw(): String? {
        if (deck.isEmpty()) return "Destede taş kalmadı"
        val t = deck.removeAt(deck.lastIndex); hands[cur] += t; drawn = t; taken = -1; ready(); ev("draw", "p" to cur); return null
    }
    private fun take(): String? {
        val t = side(); if (t < 0) return "Alınacak taş yok"
        if (refused) return "Bu taşı geri bıraktın, desteden çek"
        if (big && rules["pen"] && w.isJoker(t)) return "Atılan okey alınmaz"
        tossed[left(cur)].removeAt(tossed[left(cur)].lastIndex); hands[cur] += t; taken = if (big) t else -1; drawn = t; ready(); ev("take", "p" to cur, "id" to t); return null
    }
    private fun ready() { phase = Phase.PLAY; undo = null; melds.forEach { it.low = 0; it.high = 0 } }

    private fun keep() { if (undo == null) undo = snap() }
    private fun snap(): Obj = mapOf("hand" to hands[cur].toList(), "melds" to melds.map(::meldJson), "opened" to opened[cur], "opening" to opening[cur], "taken" to taken, "pen" to penalty.toList())

    /** Bu tur yere konanları geri alır; konan yoksa yandan alınan taşı bırakır. */
    private fun back(): String? {
        val u = undo
        if (u != null) { hands[cur].clear(); hands[cur] += u.ints("hand"); melds.clear(); u.objs("melds").forEach { melds += meldOf(it) }; opened[cur] = u.i("opened"); opening[cur] = u.i("opening"); taken = u.i("taken", -1); u.ints("pen").forEachIndexed { i, v -> penalty[i] = v }; undo = null; ev("undo", "p" to cur); return null }
        if (!canBack()) return "Geri alınacak bir şey yok"
        val t = taken; hands[cur] -= t; tossed[left(cur)] += t; taken = -1; drawn = -1; refused = true; phase = Phase.DRAW; ev("back", "p" to cur, "id" to t); if (deck.isEmpty()) empty(); return null
    }
    fun canBack() = phase == Phase.PLAY && !over && (undo != null || taken >= 0 && taken in hands[cur])

    private fun fine(p: Int, why: String) { if (!rules["pen"]) return; penalty[p] += 101; ev("pen", "p" to p, "n" to 101, "why" to why) }

    /** Oyuncunun ıstakada dizdiği grupları yere açar. İlk açışta eşik aranır, tutmazsa ceza yazılır. */
    private fun open(g: List<List<Int>>): String? {
        if (!big) return ""
        val h = hands[cur]; val all = g.flatten(); if (g.isEmpty() || all.toSet().size != all.size || all.any { it !in h }) return "Açılacak grup yok"
        val pairs = g.all { it.size == 2 }; val gs = g.map { groupOf(it, w, false, pairs) ?: return "Gruplardan biri geçerli değil" }
        if (all.size >= h.size) return "Son taşı atman gerekir"
        if (opened[cur] == 0) {
            val v = if (pairs) gs.size else gs.sumOf { it.points }; val need = need(cur, pairs)
            // Bütün taşlarını bir turda indiren, 101'i bulmasa da açar
            if (v < need && !(all.size == h.size - 1)) { fine(cur, "open"); return if (rules["pen"]) { rev++; "Yetmedi: $v / $need. 101 ceza yazıldı" } else "Yetmiyor: $v / $need" }
            keep(); opened[cur] = if (pairs) 2 else 1; opening[cur] = v; ev("open", "p" to cur, "n" to v, "pairs" to pairs)
        } else {
            if (pairs && opened[cur] == 1 && opened.none { it == 2 }) return "Çift açan olmadan çift konmaz"
            if (!pairs && opened[cur] == 2) return "Çiftle açan yeni seri açamaz, yerdekilere işler"
            keep(); ev("meld", "p" to cur, "n" to all.size)
        }
        for (x in gs) melds += Meld((melds.maxOfOrNull { it.id } ?: 0) + 1, cur, x.shape, x.ids, x.kinds)
        h.removeAll(all.toSet()); return null
    }

    /** Taş bu gruba nereye oturur: 0 başa, 1 sona (perde hep sona); oturmazsa -1. */
    fun fit(id: Int, m: Meld): Int {
        val k = w.real(id); val j = w.isJoker(id)
        if (m.shape == Shape.PAIR) return -1
        if (m.shape == Shape.SET) return if (m.ids.size < 4 && (j || numOf(k) == numOf(m.kinds[0]) && (k !in m.kinds || jokerFrees(m, k)))) 1 else -1
        val lo = numOf(m.kinds.first()); val hi = numOf(m.kinds.last()); val c = colorOf(m.kinds[0])
        if (hi < 13 && m.high < 2 && (j || k == c * 13 + hi)) return 1
        return if (lo > 1 && m.low < 2 && (j || k == c * 13 + lo - 2)) 0 else -1
    }
    /** Perdeki okeyin rengi kesin değildir: gelen taş onun yerini istiyorsa okey boştaki renge kayar. */
    private fun jokerFrees(m: Meld, k: Int): Boolean { val i = m.kinds.indexOf(k); return i >= 0 && w.isJoker(m.ids[i]) && m.ids.size < 4 }
    private fun stealAt(id: Int, m: Meld): Int { if (!rules["steal"] || w.isJoker(id) || m.shape == Shape.PAIR || m.shape == Shape.SET && m.ids.size < 4) return -1; val i = m.kinds.indexOf(w.real(id)); return if (i >= 0 && w.isJoker(m.ids[i])) i else -1 }
    /** Taşın işlenebileceği gruplar. */
    fun spots(id: Int) = melds.filter { fit(id, it) >= 0 || stealAt(id, it) >= 0 }

    private fun put(id: Int, m: Meld): Boolean {
        val s = fit(id, m); val k = w.real(id)
        if (s < 0) { val i = stealAt(id, m); if (i < 0) return false; val o = m.ids[i]; m.ids = m.ids.toMutableList().also { it[i] = id }; hands[cur] -= id; hands[cur] += o; ev("steal", "p" to cur, "o" to m.owner, "id" to id, "m" to m.id); if (m.owner != cur && m.owner != mate(cur)) fine(m.owner, "steal"); return true }
        if (m.shape == Shape.SET) { val ks = m.kinds.toMutableList(); val i = if (w.isJoker(id)) -1 else ks.indexOf(k); val free = (0..3).map { it * 13 + numOf(ks[0]) - 1 }.first { it !in ks }; if (i >= 0) { ks[i] = free; ks += k } else ks += if (w.isJoker(id)) free else k; m.ids += id; m.kinds = ks }
        else if (s == 1) { m.ids += id; m.kinds += m.kinds.last() + 1; m.high++ } else { m.ids = listOf(id) + m.ids; m.kinds = listOf(m.kinds.first() - 1) + m.kinds; m.low++ }
        hands[cur] -= id; ev("lay", "p" to cur, "id" to id, "m" to m.id, "o" to m.owner); return true
    }

    private fun lay(l: List<Pair<Int, Int>>): String? {
        if (!big) return ""; if (opened[cur] == 0) return "Önce elini açman gerekir"
        val (id, mi) = l[0]; val m = melds.firstOrNull { it.id == mi } ?: return "Yerde bu grup yok"; if (id !in hands[cur]) return ""
        if (hands[cur].size < 2 && stealAt(id, m) < 0) return "Son taşı atman gerekir"
        if (fit(id, m) < 0 && stealAt(id, m) < 0) return if (m.shape == Shape.RUN && (m.low >= 2 || m.high >= 2)) "Bir turda aynı uca en çok 2 taş işlenir" else "Bu taş buraya işlenmez"
        val u = undo ?: snap(); if (!put(id, m)) return "Bu taş buraya işlenmez"; if (undo == null) undo = u; return null
    }
    private fun layAll(): String? {
        if (!big) return ""; if (opened[cur] == 0) return "Önce elini açman gerekir"
        val u = undo ?: snap(); var c = 0; var go = true
        while (go && hands[cur].size > 1) { go = false; for (id in hands[cur].filterNot(w::isJoker).sortedByDescending { if (it == taken) 99 else value(it) }) { val m = melds.firstOrNull { fit(id, it) >= 0 } ?: continue; if (put(id, m)) { c++; go = true; break } } }
        if (c == 0) return "İşlenecek taş yok"; if (undo == null) undo = u; return null
    }

    /** İşlek: yerdeki bir gruba oturan taş. */
    fun live(id: Int) = !w.isJoker(id) && melds.any { m -> val a = m.low; val b = m.high; m.low = 0; m.high = 0; (fit(id, m) >= 0).also { m.low = a; m.high = b } }

    private fun toss(id: Int): String? {
        val h = hands[cur]; if (id !in h) return ""
        if (taken >= 0 && taken in h) return "Yandan aldığın taşı kullan ya da geri bırak"
        if (big && opened[cur] > 0 && h.size == 1) return finish(id)
        if (big) { if (w.isJoker(id)) fine(cur, "okey") else if (live(id)) fine(cur, "live") }
        h -= id; tossed[cur] += id; ev("toss", "p" to cur, "id" to id); pass(); return null
    }

    private fun pass() {
        turns[cur]++; cur = next(cur); phase = Phase.DRAW; taken = -1; drawn = -1; refused = false; undo = null
        if (big && (0 until n).all { opened[it] == 2 }) return empty()
        if (deck.isEmpty() && !sideHelps()) empty()
    }
    /** Deste bittiğinde yandaki taş işe yarıyor mu? */
    private fun sideHelps(): Boolean {
        val t = side(); if (t < 0 || big && rules["pen"] && w.isJoker(t)) return false; val h = hands[cur] + t
        if (!big) return h.any { x -> wins(h - x) != 0 }
        if (opened[cur] > 0) return melds.any { fit(t, it) >= 0 } || opened[cur] == 1 && Solver(w, false, true).solve(h).groups.any { t in it.ids }
        val s = Solver(w, false, true).solve(h); return s.points >= need(cur, false) && s.groups.any { t in it.ids } || pairsOf(h, w).first.let { l -> l.size >= need(cur, true) && l.any { t in it.ids } }
    }

    /** Düz okeyde 14 taş biter mi: 0 hayır, 1 serilerle, 2 çiftlerle. Çifte bitmek için ilan gerekmez; ilan eden yalnız çiftle bitirir. */
    fun wins(h: List<Int>): Int = if (pairsOf(h, w).first.size * 2 == h.size) 2 else if (!vowed.getOrElse(cur) { false } && Solver(w, true, false).solve(h).covered >= h.size) 1 else 0

    private fun finish(id: Int): String? {
        val h = hands[cur]; if (id !in h) return ""
        if (big) {
            if (h.size != 1 || opened[cur] == 0) return "Elinde tek taş kalınca bitirirsin"
            byPairs = opened[cur] == 2; byHand = (0 until n).none { it != cur && opened[it] > 0 } && undo?.i("opened") == 0
        } else { val r = wins(h - id); if (r == 0) return if (vowed[cur]) "Yedi çiftin tamam değil" else "Elin henüz tamam değil"; byPairs = r == 2 }
        byOkey = w.isJoker(id); h -= id; tossed[cur] += id; winner = cur; over = true; score(); ev("fin", "p" to cur, "id" to id, "okey" to byOkey, "pairs" to byPairs, "hand" to byHand); return null
    }

    private fun empty() { over = true; winner = -1; score(); ev("empty") }

    /** El sonu. Düz okeyde kayıp puan eksi, 101'de ceza artı yazılır. */
    private fun score() {
        if (!big) {
            if (shown >= 0) for (p in 0 until n) if (p != shown && p != mate(shown)) gain[p] -= 1
            if (winner >= 0) { var v = if (byPairs && byOkey) 8 else if (byPairs || byOkey) 4 else 2; if (rules["paint"] && colorOf(indicator) in listOf(0, 3)) v *= 2; for (p in 0 until n) if (p != winner && p != mate(winner)) gain[p] -= v }
            return
        }
        val k = (if (byOkey) 2 else 1) * (if (byPairs) 2 else 1) * (if (byHand) 2 else 1); val none = winner < 0 && opened.all { it == 0 }; val pairs = winner < 0 && opened.all { it == 2 }
        for (p in 0 until n) {
            val js = hands[p].count(w::isJoker) * 101
            gain[p] = penalty[p] + if (p == winner) -101 * k else if (winner >= 0 && p == mate(winner) || none) 0 else if (pairs) js
                else if (opened[p] == 0) 202 * minOf(k, 4) else hands[p].filterNot(w::isJoker).sumOf(::value) * (if (opened[p] == 2) 2 else 1) * (if (byOkey || byPairs) 2 else 1) + js
        }
    }

    /** Takılan hamleyi çözer: konanı geri alır, desteden çeker, en son bir taş atar. */
    fun force(card: Int) { val p = cur; if (over) return; if (phase == Phase.DRAW) act(p, mapOf("t" to if (deck.isEmpty()) "end" else "draw")) else if (undo != null || taken >= 0 && taken in hands[p]) act(p, mapOf("t" to "back")) else act(p, mapOf("t" to "toss", "id" to card)) }

    // Kayıt

    private fun meldJson(m: Meld): Obj = mapOf("id" to m.id, "o" to m.owner, "s" to m.shape.ordinal, "l" to m.ids, "k" to m.kinds, "a" to m.low, "b" to m.high)
    private fun meldOf(o: Obj) = Meld(o.i("id"), o.i("o"), Shape.entries[o.i("s")], o.ints("l"), o.ints("k"), o.i("a"), o.i("b"))
    fun save(): Obj = mapOf("n" to n, "first" to first, "ind" to indicator, "hands" to hands, "deck" to deck, "tossed" to tossed, "melds" to melds.map(::meldJson), "opened" to opened, "opening" to opening, "pen" to penalty, "gain" to gain, "cur" to cur, "phase" to phase.ordinal, "taken" to taken, "drawn" to drawn, "refused" to refused,
        "turns" to turns, "shown" to shown, "vowed" to vowed, "over" to over, "winner" to winner, "by" to listOf(byOkey, byPairs, byHand), "undo" to undo, "seq" to seq, "rev" to rev)
    private fun restore(o: Obj) {
        indicator = o.i("ind"); w = Wild(okeyOf(indicator));
        fun many(k: String, to: List<ArrayList<Int>>) = o.l(k).forEachIndexed { i, l -> to[i] += (l as List<*>).mapNotNull { (it as? Number)?.toInt() } }
        fun into(k: String, a: IntArray) = o.ints(k).forEachIndexed { i, v -> a[i] = v }
        many("hands", hands); many("tossed", tossed); deck = ArrayList(o.ints("deck")); o.objs("melds").forEach { melds += meldOf(it) }; into("opened", opened); into("opening", opening); into("pen", penalty); into("gain", gain); into("turns", turns)
        cur = o.i("cur"); phase = Phase.entries[o.i("phase")]; taken = o.i("taken", -1); drawn = o.i("drawn", -1); refused = o.b("refused"); shown = o.i("shown", -1); o.l("vowed").forEachIndexed { i, v -> vowed[i] = v == true }
        over = o.b("over"); winner = o.i("winner", -1); val by = o.l("by"); byOkey = by.getOrNull(0) == true; byPairs = by.getOrNull(1) == true; byHand = by.getOrNull(2) == true; undo = o.o("undo"); seq = o.i("seq"); rev = o.i("rev")
    }
}
