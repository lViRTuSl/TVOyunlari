package com.virtus.tombala.okey

import com.virtus.tombala.poly.*
import kotlin.random.Random

/** Kolay oyunun önerisi: [title] ne yapacağı, [text] nedeni. [tiles] parlatılacak taşlar, [act] hamlenin kendisi. */
class Hint(val title: String, val text: String, val tiles: List<Int>, val act: Obj)

/**
 * Öneren ve bilgisayar oyuncusunu yürüten akıl. Yalnız o koltuğun görebildiğini kullanır: kendi eli, yerdekiler ve atılmış taşlar.
 * [level] 0 kolay, 1 orta, 2 zor.
 */
class Brain(private val g: Engine, private val p: Int, private val level: Int = 2, private val rnd: Random = Random) {
    private val w = g.w
    private val hand: List<Int> get() = g.hands[p]
    /** Görülmemiş taş sayısı, türe göre. */
    private val unseen: IntArray by lazy { val c = IntArray(52) { 2 }; c[w.joker] = 2; for (id in g.tossed.flatten() + hand + g.melds.flatMap { it.ids }) kindOf(id).let { if (it < FAKE) c[it]-- }; c[g.indicator]--; c }
    private fun solver() = Solver(w, !g.big, g.big)

    /** Boşta kalan bir taşın umudu: yanına gelirse grup kuracak görülmemiş taşlar. */
    private fun hope(id: Int, rest: List<Int>, pairs: Boolean): Int {
        if (w.isJoker(id)) return 1000
        val k = w.real(id); if (pairs) return unseen[k] * 10
        val c = colorOf(k); val n = numOf(k); var h = 0; val ks = rest.filter { it != id && !w.isJoker(it) }.map(w::real)
        fun out(x: Int, cc: Int = c) = if (x in 1..13) unseen[cc * 13 + x - 1] else if (x == 14 && !g.big) unseen[cc * 13] else 0
        for (o in ks) {
            if (colorOf(o) == c && o != k) { val d = numOf(o) - n; if (d == 1 || d == -1) { val a = minOf(n, numOf(o)); h += 3 * (out(a - 1) + out(a + 2)) } else if (d == 2 || d == -2) h += 3 * out((n + numOf(o)) / 2) else if (!g.big && (n == 1 && numOf(o) >= 12)) h += 3 * out(if (numOf(o) == 13) 12 else 13) }
            else if (numOf(o) == n && colorOf(o) != c) for (cc in 0..3) if (cc != c && cc != colorOf(o)) h += 3 * unseen[cc * 13 + n - 1]
        }
        return h + unseen[k] / 2 + if (n in 3..11) 1 else 0
    }

    /** Atılacak en iyi taş. */
    fun worst(pairs: Boolean): Int {
        val h = hand; if (h.size == 1) return h[0]
        val groups = if (pairs) pairsOf(h, w) else solver().solve(h).let { it.groups to it.rest }
        var rest = groups.second.filterNot(w::isJoker)
        if (rest.isEmpty()) rest = groups.first.filter { it.ids.size > 3 && it.shape == Shape.RUN }.flatMap { listOf(it.ids.first(), it.ids.last()) }.filterNot(w::isJoker).ifEmpty { h.filterNot(w::isJoker) }.ifEmpty { h }
        if (level == 0 && rnd.nextInt(3) == 0) return rest[rnd.nextInt(rest.size)]
        val nextTook = if (g.big) 0 else 1
        return rest.minByOrNull { id -> val n = g.value(id)
            var s = hope(id, rest, pairs) * 10
            // 101'de elde kalan sayı ceza olur; düz okeyde komşusu az olan uçlar önce gider
            s -= if (g.big) (if (g.opened[p] > 0) n * 40 else n * 2) else 0
            if (g.big && g.rules["pen"] && g.live(id)) s += 100_000
            if (nextTook == 1 && level == 2) s += g.tossed[g.next(p)].takeLast(3).count { val k = w.real(it); numOf(k) == g.value(id) } * -6
            s }!!
    }

    /** Çifte gitmek daha mı yakın? */
    fun pairsBetter(): Boolean {
        val h = hand; if (g.big && g.opened[p] > 0) return g.opened[p] == 2; if (g.vowed[p]) return true
        val c = pairsOf(h, w).first.size; val s = solver().solve(h)
        return if (g.big) c >= 4 && s.points < 70 && c >= g.need(p, true) - 1 else c >= 5 && s.covered <= 7
    }

    private fun say(id: Int) = if (w.isJoker(id)) "okey" else nameOf(w.real(id))
    private fun it1(id: Int) = say(id) + if (w.isJoker(id)) "i" else SUFFIX[g.value(id)]

    /** Düz okeyde 14 taşın bitmesine kaç taş var; 3'ten çoksa 3. */
    fun away(h: List<Int>): Int { for (d in 0..2) if (solver().solve(h, d).covered >= 14) return d; return 3 }

    fun hint(): Hint? = think()?.let { if (it.act.s("t") == "draw" && g.deck.isEmpty()) Hint("Eli kapat", "Deste bitti, yandaki taş işine yaramıyor.", emptyList(), mapOf("t" to "end")) else it }
    private fun think(): Hint? {
        if (g.over || g.cur != p) return null
        val h = hand; val pairs = pairsBetter()
        if (g.phase == Phase.DRAW) {
            val s = if (g.refused) -1 else g.side(); val dk = g.deck.isNotEmpty(); val draw = Hint("Desteden çek", if (s >= 0) "Yandaki ${say(s)} şimdi işine yaramıyor." else "Yanda taş yok.", emptyList(), mapOf("t" to "draw"))
            if (s < 0) return draw
            val more = h + s
            if (!g.big) {
                if (pairs) { val a = pairsOf(h, w).first.size; val b = pairsOf(more, w).first.size; return if (b > a) Hint("Yandaki ${it1(s)} al", "Çifte gidiyorsun, $b çiftin olur.", listOf(s), mapOf("t" to "take")) else draw }
                val a = solver().solve(h).covered; val r = solver().solve(more); if (r.covered <= a && !w.isJoker(s)) return if (dk) draw else Hint("Eli kapat", "Deste bitti, yandaki taş işine yaramıyor.", emptyList(), mapOf("t" to "end"))
                val m = r.groups.firstOrNull { s in it.ids }; return Hint("Yandaki ${it1(s)} al", if (m == null) "Okey her taşın yerine geçer." else describe(m) + " tamamlanır.", listOf(s), mapOf("t" to "take"))
            }
            if (!(g.rules["pen"] && w.isJoker(s))) {
                if (g.opened[p] > 0) { if (g.spots(s).isNotEmpty() || g.opened[p] == 1 && solver().solve(more).groups.any { s in it.ids }) return Hint("Yandaki ${it1(s)} al", "Hemen yere koyabilirsin.", listOf(s), mapOf("t" to "take")) }
                else { val r = solver().solve(more); val q = pairsOf(more, w).first
                    if (r.points >= g.need(p, false) && r.groups.any { s in it.ids }) return Hint("Yandaki ${it1(s)} al", "Onunla ${r.points} puan açabilirsin.", listOf(s), mapOf("t" to "take"))
                    if (q.size >= g.need(p, true) && q.any { s in it.ids }) return Hint("Yandaki ${it1(s)} al", "Onunla ${q.size} çift açabilirsin.", listOf(s), mapOf("t" to "take")) }
            }
            return if (dk) draw else Hint("Eli kapat", "Deste bitti.", emptyList(), mapOf("t" to "end"))
        }
        if (!g.big) {
            // Bitiyor mu? Okey atarak bitirmek iki kat yazar
            val win = h.distinctBy { kindOf(it) }.sortedByDescending { w.isJoker(it) }.firstOrNull { g.wins(h - it) != 0 }
            if (win != null) return Hint("Bitir!", if (w.isJoker(win)) "Okeyi bitir alanına bırak, puan iki kat." else "${say(win).replaceFirstChar { it.uppercase() }} taşını bitir alanına bırak.", listOf(win), mapOf("t" to "fin", "id" to win))
            val t = worst(pairs); val left = h - t; val x = if (pairs) 7 - pairsOf(left, w).first.size else away(left)
            return Hint("${it1(t).replaceFirstChar { it.uppercase() }} at", if (pairs) "Çifte git: ${7 - x} çiftin var, $x çift kaldı." else if (x in 1..2) "Bitmene $x taş kalır." else "En az işine yarayacak taş bu.", listOf(t), mapOf("t" to "toss", "id" to t))
        }
        // 101
        if (g.opened[p] == 0) {
            val r = solver().solve(h); val q = pairsOf(h, w).first; var gs = r.groups; if (r.rest.isEmpty()) gs = trim(gs)
            if (gs.sumOf { it.points } >= g.need(p, false)) { val e = after(gs); return Hint("${gs.sumOf { it.points }} puanla açabilirsin", e, gs.flatMap { it.ids }, mapOf("t" to "open", "g" to gs.map { it.ids })) }
            if (q.size >= g.need(p, true) && q.size * 2 < h.size) return Hint("${q.size} çiftle açabilirsin", "Çift açan yeni seri açamaz ama yerdekilere işler.", q.flatMap { it.ids }, mapOf("t" to "open", "g" to q.map { it.ids }))
            if (g.taken >= 0) return Hint("Taşı geri bırak", "Yandan aldığın taşla açamıyorsun.", listOf(g.taken), mapOf("t" to "back"))
            val t = worst(pairs); return Hint("${it1(t).replaceFirstChar { it.uppercase() }} at", (if (pairs) "Çifte git: ${q.size} çiftin var, ${g.need(p, true)} gerekiyor." else "Elinde ${r.points} puan var, ${g.need(p, false)} gerekiyor.") + if (g.rules["pen"] && g.live(t)) " İşlek taş, 101 ceza yazılır." else "", listOf(t), mapOf("t" to "toss", "id" to t))
        }
        if (h.size > 1) {
            if (g.opened[p] == 1) { var gs = solver().solve(h).groups; if (gs.sumOf { it.ids.size } >= h.size) gs = trim(gs); if (gs.isNotEmpty()) return Hint("Yeni grubunu yere koy", describe(gs[0]) + if (gs.size > 1) " ve ${gs.size - 1} grup daha." else " hazır.", gs.flatMap { it.ids }, mapOf("t" to "open", "g" to gs.map { it.ids })) }
            if (g.opened[p] == 2 || g.opened.any { it == 2 }) { val q = pairsOf(h.filterNot(w::isJoker), w).first.let { if (it.size * 2 >= h.size) it.dropLast(1) else it }; if (q.isNotEmpty()) return Hint("Çiftini yere koy", "${q.size} çiftin hazır.", q.flatMap { it.ids }, mapOf("t" to "open", "g" to q.map { it.ids })) }
            val l = h.filter { x -> !w.isJoker(x) && g.melds.any { g.fit(x, it) >= 0 } }; if (l.isNotEmpty()) return Hint(if (l.size == 1) "${it1(l[0]).replaceFirstChar { it.uppercase() }} işle" else "${l.size} taşı işle", "Parlayan taşlar yerdeki gruplara uyuyor.", l, mapOf("t" to "layall"))
            for (x in h) g.spots(x).firstOrNull()?.takeIf { !w.isJoker(x) }?.let { return Hint("Yerdeki okeyi al", "${it1(x).replaceFirstChar { c -> c.uppercase() }} onun yerine koyunca okey sana geçer.", listOf(x), mapOf("t" to "lay", "id" to x, "m" to it.id)) }
            // Okey son taş değilse yere işlenir ki elde kalıp ceza olmasın
            val j = h.firstOrNull(w::isJoker); if (j != null && h.size == 2) { val m = g.melds.firstOrNull { g.fit(h.first { x -> x != j }, it) >= 0 }; if (m == null) g.melds.firstOrNull { g.fit(j, it) >= 0 }?.let { return Hint("Okeyi işle", "Son taşını atıp bitirirsin.", listOf(j), mapOf("t" to "lay", "id" to j, "m" to it.id)) } }
        }
        if (g.taken >= 0 && g.taken in h) return Hint("Taşı geri bırak", "Yandan aldığın taş yere konamıyor.", listOf(g.taken), mapOf("t" to "back"))
        val t = worst(g.opened[p] == 2); return Hint(if (h.size == 1) "Son taşını at, bitir!" else "${it1(t).replaceFirstChar { it.uppercase() }} at", if (h.size == 1) "Eli kazanıyorsun." else "Elde büyük sayı bırakma, cezası çok olur.", listOf(t), mapOf("t" to "toss", "id" to t))
    }

    /** Elde atılacak bir taş kalsın diye uzun gruptan bir uç ya da en küçük grup ayrılır. */
    private fun trim(l: List<Group>): List<Group> {
        val i = l.indexOfFirst { it.ids.size > 3 && it.shape != Shape.PAIR && !w.isJoker(it.ids.first()) }
        if (i >= 0) { val x = l[i]; return l.toMutableList().also { it[i] = Group(x.shape, x.ids.drop(1), x.kinds.drop(1)) } }
        return l.sortedBy { it.points }.drop(1)
    }
    private fun after(gs: List<Group>): String { val rest = hand - gs.flatMap { it.ids }.toSet(); val l = rest.count { !w.isJoker(it) && g.live(it) }; return if (l > 0) "Sonra parlayan taşlarını yerdekilere işlersin." else "Kalan ${rest.size} taştan birini atarsın." }
    private fun describe(m: Group): String { val c = COLOR_NAMES[colorOf(m.kinds[0])].replaceFirstChar { it.uppercase() }; return if (m.shape == Shape.SET) "${numOf(m.kinds[0])} grubu" else "$c " + m.kinds.joinToString("-") { numOf(it).toString() } }

    /** Bilgisayarın hamlesi: önerinin kendisi. Zayıf düzey yandaki taşı arada kaçırır ve açışı bekletir. */
    fun move(): Obj {
        if (g.canShow(p)) return mapOf("t" to "show")
        val h = hint() ?: return mapOf("t" to "draw")
        if (level == 0 && h.act.s("t") == "take" && g.deck.isNotEmpty() && rnd.nextInt(3) == 0) return mapOf("t" to "draw")
        return h.act
    }

    companion object { private val SUFFIX = listOf("", "'i", "'yi", "'ü", "'ü", "'i", "'yı", "'yi", "'i", "'u", "'u", "'i", "'yi", "'ü") }
}
