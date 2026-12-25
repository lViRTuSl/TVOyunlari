package com.virtus.tombala.uno

import com.virtus.tombala.poly.*
import kotlin.random.Random

/** Yere atılan kartların yığını. [color] geçerli renk, -1 ise her kart uyar. [load], [cap] yalnız Üç Yığın'da: dolunca taşar. */
class Pile(val cards: ArrayList<Card>, var face: Face, var color: Int) { var load = 0; var cap = 0; var lit = true }

/**
 * Bir elin kuralları; saf ve Android'siz. Oyuncular 0'dan başlayan sırayla anılır.
 * [act] her isteği denetler: uygunsa null, değilse oyuncuya yazılacak nedeni verir. Beklenen kişi [waiting], yerine en basit hamle [auto].
 */
class Engine(val rules: Rules, val n: Int, private val rnd: Random = Random, saved: Obj? = null, first: Int = 0) {
    val mode = rules.mode
    val cards = deck(mode)
    val hands = List(n) { ArrayList<Card>() }
    val piles = ArrayList<Pile>()
    var draw = ArrayList<Card>(); private set
    var dir = 1; private set
    var cur = first; private set
    /** Bekleyen ceza: [pen] kart ya da [penColor] rengi gelene kadar. [doubt]: itiraz edilebilecek atan, [bluff]: elinde o renk vardı. */
    var pen = 0; private set
    var penColor = -1; private set
    private var penFace = Face("d", 0); var doubt = -1; private set; private var bluff = false
    /** Bu sırada çekilen kart: yalnız o atılabilir. */
    var drawn = -1; private set
    /** İkili at: aynı yığına aynı renkten bir kart daha. */
    var pair = -1; private set
    /** 1: rulet için renk seçilecek, 2: çevrilen destede joker çıktı. */
    var ask = 0; private set
    val give = LinkedHashMap<Int, Int>()
    var dark = false; private set
    val out = LinkedHashSet<Int>()
    val power = BooleanArray(n) { true }
    val said = HashSet<Int>()
    /** Tek kartla kalıp söylemeyen; sıradaki oynayana kadar yakalanabilir. */
    var open = -1; private set
    var over = false; private set
    var winner = -1; private set
    var gained = 0; private set
    var rev = 0; private set
    private var stuck = 0
    /** Ekranların canlandırdığı olaylar; [seq] hiç geri gitmez. */
    val events = ArrayList<Obj>(); var seq = 0; private set
    /** İtirazda açılan eli yalnız itiraz eden görür: (gören, sahibi, kartlar). */
    var peek: Triple<Int, Int, List<Card>>? = null; private set

    init { if (saved != null) restore(saved) else deal() }

    // Yardımcılar

    fun face(c: Card) = if (dark && c.b != null && mode == Mode.IKIYUZ) c.b else c.a
    fun team(i: Int) = if (mode == Mode.TAKIM) i % (n / 2) else i
    fun mate(i: Int) = if (mode == Mode.TAKIM) (i + n / 2) % n else -1
    fun active(i: Int) = i !in out && !(mode == Mode.TAKIM && hands[i].isEmpty())
    val alive get() = (0 until n).count(::active)
    fun next(from: Int, steps: Int = 1): Int { var i = from; repeat(steps) { var g = 0; do { i = (i + dir + n) % n } while (!active(i) && ++g < n) }; return i }
    fun waiting(): List<Int> = if (over) emptyList() else if (give.isNotEmpty()) give.filterValues { it < 0 }.keys.toList() else listOf(cur)
    private fun ev(k: String, vararg m: Pair<String, Any?>) { events += linkedMapOf<String, Any?>("k" to k, "q" to ++seq).also { it.putAll(m) }; if (events.size > 60) events.removeAt(0) }
    fun json(f: Face, c: Card? = null): List<Any?> = listOf(f.k, f.c, f.n, c?.mark == true)

    private fun deal() {
        draw = ArrayList(cards.shuffled(rnd))
        repeat(7) { for (h in hands) h += draw.removeAt(draw.size - 1) }
        repeat(if (mode == Mode.YIGIN) 3 else 1) {
            // Güncel kural: ilk kart sayı kartı çıkana kadar açılır; Hep Joker'de ilk kartın etkisi yoktur
            val i = if (mode == Mode.JOKER) draw.size - 1 else draw.indexOfLast { it.a.k == "n" }; val c = draw.removeAt(i)
            piles += Pile(arrayListOf(c), c.a, c.a.c).also { it.cap = cap() }
        }
        light(); ev("deal")
    }
    private fun cap() = 5 + rnd.nextInt(5)
    private fun light() { if (mode != Mode.YIGIN) return; val k = 1 + rnd.nextInt(3); val s = (0..2).shuffled(rnd).take(k); piles.forEachIndexed { i, p -> p.lit = i in s } }

    private fun match(f: Face, p: Pile) = f.c < 0 || p.color < 0 || f.c == p.color || p.face.c >= 0 && f.k == p.face.k && f.n == p.face.n
    private fun canStack(f: Face) = rules.stack && penColor < 0 && f.stacks && if (mode == Mode.ACIMASIZ) f.n >= penFace.n else f.k == penFace.k && f.n == penFace.n

    /** [flex]: güç kartının güçlü yüzü. Sırası gelen oyuncu bu kartı bu yığına atabilir mi? */
    fun playable(i: Int, c: Card, flex: Boolean = false, pile: Int = 0): Boolean {
        val p = piles.getOrNull(pile) ?: return false
        if (over || ask > 0 || give.isNotEmpty() || flex && (mode != Mode.GUC || c.b == null || !power[i])) return false
        val f = if (flex) c.b!! else face(c)
        if (pen > 0 || penColor >= 0) return canStack(f)
        if (drawn >= 0 && c.id != drawn) return false
        if (pair >= 0) return pile == pair && f.c == p.color
        if (!p.lit || f.k == "t" && hands[i].size == 1) return false
        return match(f, p)
    }
    /** Güçlü yüz ve yığın seçenekleriyle atılabilecek her şey. */
    fun options(i: Int): List<Triple<Card, Boolean, Int>> = hands[i].flatMap { c -> piles.indices.flatMap { p -> listOf(false, true).filter { playable(i, c, it, p) }.map { Triple(c, it, p) } } }
    fun canJump(i: Int, c: Card) = rules.jump && !over && i != cur && active(i) && pen == 0 && penColor < 0 && ask == 0 && pair < 0 && face(c).let { it.c >= 0 && !(it.k == "t" && hands[i].size == 1) && it == piles[0].face }
    fun needsColor(f: Face) = f.wild && mode != Mode.JOKER && mode != Mode.YIGIN && f.k != "wz"
    fun needsTarget(f: Face) = f.k == "t" || f.k == "ws" || f.k == "wt" || rules.seven && f.k == "n" && f.n == 7
    fun canDraw(i: Int) = !over && i == cur && pen == 0 && penColor < 0 && ask == 0 && give.isEmpty() && drawn < 0 && pair < 0 && !(mode == Mode.ACIMASIZ && options(i).isNotEmpty())
    fun canPass(i: Int) = !over && i == cur && (pair >= 0 || drawn >= 0 && mode != Mode.ACIMASIZ)

    // Kart çekme

    private fun refill(): Boolean {
        if (draw.isNotEmpty()) return true
        for (p in piles) { val top = p.cards.removeAt(p.cards.size - 1); draw.addAll(p.cards); p.cards.clear(); p.cards += top }
        if (draw.isEmpty()) return false
        draw.shuffle(rnd); ev("mix"); return true
    }
    private fun one(i: Int): Card? { if (i in out || !refill()) return null; val c = draw.removeAt(draw.size - 1); hands[i] += c; said -= i; if (open == i) open = -1; if (mode == Mode.ACIMASIZ && hands[i].size >= 25) drop(i); return c }
    /** Acımasız: 25 kartı bulan elenir, kartları yerdekilerin altına girer. */
    private fun drop(i: Int) { if (alive <= 1) return; out += i; piles[0].cards.addAll(0, hands[i]); hands[i].clear() }
    private fun shot(): Int = when (rnd.nextInt(100)) { in 0..49 -> 0; in 50..76 -> 1 + rnd.nextInt(2); in 77..91 -> 3 + rnd.nextInt(2); else -> 5 + rnd.nextInt(4) }

    /** [i] oyuncusuna [k] kart (topla [k] atış) ya da [color] gelene kadar. */
    private fun pull(i: Int, k: Int, why: String, color: Int = -1, extra: Int = 0): Int {
        val was = i in out; var got = 0; var last: Card? = null
        if (color >= 0) while (true) { last = one(i) ?: break; got++; if (i in out || face(last).c == color) break }
        repeat(k + extra) { repeat(if (rules.cannon) shot() else 1) { if (one(i) != null) got++ } }
        ev(if (rules.cannon && color < 0) "shot" else "draw", "p" to i, "n" to got, "why" to why, "by" to k)
        if (!was && i in out) ev("out", "p" to i)
        return got
    }

    // Hamleler

    fun act(i: Int, m: Obj): String? {
        if (over || i !in 0 until n) return ""
        val t = m.s("t"); val r = when (t) {
            "play" -> tryPlay(i, m)
            "draw" -> if (!canDraw(i)) (if (i == cur && mode == Mode.ACIMASIZ && options(i).isNotEmpty()) "Atabileceğin kart var, Acımasız'da çekemezsin" else "") else { drawTurn(i); null }
            "pass" -> if (!canPass(i)) "" else { val at = pair; val two = at >= 0; pair = -1; drawn = -1; if (mode == Mode.YIGIN) press(i, if (two) at else piles.indices.filter { piles[it].lit }.minBy { piles[it].load }, null); ev("pass", "p" to i); move(1); null }
            "take" -> if (i != cur || pen == 0 && penColor < 0) "" else { take(i); null }
            "doubt" -> if (i != cur || doubt < 0) "" else { judge(i); null }
            "color" -> { val c = m.i("c", -1); if (i != cur || ask == 0 || c !in 0..3) "" else { choose(i, c); null } }
            "give" -> { val c = hands[i].firstOrNull { it.id == m.i("card", -1) }; if (c == null || (give[i] ?: 0) >= 0) "" else { give[i] = c.id; swapGifts(); null } }
            "call" -> call(i)
            "catch" -> if (open < 0 || i == open || !active(i) && mode != Mode.TAKIM || mode == Mode.TAKIM && team(i) == team(open)) "" else { val o = open; open = -1; ev("caught", "p" to o, "by" to i); pull(o, 2, "caught"); null }
            else -> ""
        }
        if (r != null) return r
        if (t != "call" && t != "catch") peek = peek?.takeIf { t == "doubt" }
        rev++; settle(); return null
    }

    private fun call(i: Int): String? {
        val o = open; val h = hands[i].size
        if (o >= 0 && (o == i || team(o) == team(i))) { open = -1; said += o; ev("one", "p" to o); return null }
        if (h != 2 || i in said) return ""
        said += i; ev("one", "p" to i); return null
    }

    private fun tryPlay(i: Int, m: Obj): String? {
        val c = hands[i].firstOrNull { it.id == m.i("card", -1) } ?: return ""
        val flex = m.b("flex"); val at = m.i("pile"); val jump = i != cur && canJump(i, c)
        if (i != cur && !jump) return "Sıra sende değil"
        if (!jump && !playable(i, c, flex, at)) return why(i, c, flex, at)
        val f = if (flex) c.b!! else face(c); val color = m.i("c", -1); val who = m.i("who", -1)
        if (needsColor(f) && color !in 0..3) return "Önce renk seç"
        val swap = f.k == "n" && hands[i].size == 1
        if (needsTarget(f) && !swap && (who !in 0 until n || who == i || !active(who))) return "Önce bir oyuncu seç"
        if (jump) { cur = i; drawn = -1; ev("jump", "p" to i) }
        play(i, c, f, flex, at, color, who); return null
    }

    private fun why(i: Int, c: Card, flex: Boolean, at: Int): String {
        val f = if (flex) c.b ?: return "" else face(c)
        return when {
            ask > 0 -> "Önce renk seç"
            pen > 0 || penColor >= 0 -> if (rules.stack) "Bu kart cezanın üstüne atılmaz" else "Önce cezayı çek ya da itiraz et"
            flex && !power[i] -> "Gücün kırmızı, güçlü yüz oynanamaz"
            drawn >= 0 && c.id != drawn -> "Yalnız çektiğin kartı atabilirsin"
            pair >= 0 -> "İkinci kart aynı renkten olmalı"
            piles.getOrNull(at)?.lit == false -> "Bu yığının ışığı yanmıyor"
            f.k == "t" -> "Bu kartla el bitirilmez"
            else -> "Renk ya da simge uymuyor"
        }
    }

    private fun play(i: Int, c: Card, f: Face, flex: Boolean, at: Int, color: Int, who: Int) {
        val p = piles[at]; val h = hands[i]
        if (open != i) open = -1
        // +4'e itiraz: atan, elinde o renkten kart varken attıysa haksızdır. Cezanın üstüne atılana itiraz olmaz
        val lied = p.color >= 0 && h.any { it !== c && face(it).c == p.color }; val fresh = pen == 0 && penColor < 0
        h.remove(c); p.cards += c; drawn = -1; stuck = 0; val second = pair >= 0; pair = -1
        // Güçlü yüzle oynansa da oyun kartın olağan yüzünün rengiyle sürer
        p.face = if (flex) c.a else f; p.color = when { needsColor(f) -> color; f.wild -> -1; else -> p.face.c }
        ev("play", "p" to i, "f" to json(f, c), "pile" to at, "c" to p.color, "flex" to flex, "left" to h.size)
        if (flex) { power[i] = false; resetPower() }
        if (h.size == 1) { if (i in said) Unit else open = i } else said -= i

        var go = 1; val two = alive == 2
        fun swap(o: Int) { val x = ArrayList(h); h.clear(); h.addAll(hands[o]); hands[o].clear(); hands[o].addAll(x); ev("swap", "p" to i, "o" to o); relabel() }
        fun penalty(k: Int) { pen += k; penFace = f; doubt = -1 }
        when (f.k) {
            "n" -> if (rules.seven && f.n == 7 && h.isNotEmpty() && who >= 0) swap(who)
                else if (rules.seven && f.n == 0 && h.isNotEmpty()) { val o = (0 until n).filter(::active); val x = o.map { ArrayList(hands[it]) }; o.forEachIndexed { k, _ -> val to = o[(k + dir + o.size) % o.size]; hands[to].clear(); hands[to].addAll(x[k]) }; ev("rotate", "dir" to dir); relabel() }
                else if (c.mark && mode == Mode.GUC) { power[i] = !power[i]; resetPower() }
                else if (c.mark && mode == Mode.TAKIM && h.isNotEmpty() && hands[mate(i)].isNotEmpty()) { give[i] = -1; give[mate(i)] = -1; ev("gift", "p" to i, "o" to mate(i)) }
            "s" -> { go = 2; ev("skip", "p" to next(i)) }
            "s2" -> { go = if (two) 2 else 3; ev("skip", "p" to next(i), "n" to go - 1); if (go == 3) ev("skip", "p" to next(i, 2)) }
            "e" -> { go = 0; ev("skipall", "p" to i) }
            "r" -> { dir = -dir; ev("turn", "dir" to dir); if (two) go = 2 }
            "rs" -> { dir = -dir; ev("turn", "dir" to dir); ev("skip", "p" to next(i)); go = 2 }
            "d", "x" -> penalty(f.n)
            "wd" -> { penalty(f.n); if (fresh) { doubt = i; bluff = lied } }
            "wr" -> { dir = -dir; ev("turn", "dir" to dir); penalty(f.n); if (two) go = 0 }
            "wc" -> { penColor = color; doubt = i; bluff = lied }
            "p" -> { val l = h.filter { face(it).c == f.c }; h.removeAll(l.toSet()); p.cards.addAll(p.cards.size - 1, l); ev("chute", "p" to i, "l" to l.map { json(face(it), it) }); if (h.size == 1) open = i else if (open == i) open = -1 }
            "f" -> flip(i)
            "wz" -> { ask = 1; ev("roulette", "p" to next(i)) }
            "t", "ws" -> if (h.isNotEmpty()) swap(who)
            "ah" -> { var o = next(i); val l = ArrayList<Int>(); while (o != i && o !in l) { l += o; o = next(o) }; l.forEach { pull(it, 1, "all") } }
            "hf" -> { val o = next(i); var g = 0; while (pull(o, 1, "fire") == 0 && ++g < 12 && (draw.isNotEmpty() || refill())) Unit; go = 2 }
            "wt" -> pull(who, f.n, "target")
            "m" -> { val o = mate(i); if (active(o)) { ev("mate", "p" to i, "o" to o); if (hands[o].any { match(face(it), p) }) { cur = o; go = -1 } else { pull(i, 2, "mate"); cur = next(o) } } }
            "td" -> { val o = next(i); pull(o, 2, "team"); if (mate(o) != i) pull(mate(o), 2, "team"); go = 2 }
            "d1", "wa" -> others(i).forEach { pull(it, f.n, "all") }
            "wf" -> { for (k in 0 until n) power[k] = !power[k]; ev("power"); resetPower() }
            "two" -> if (!second && h.any { face(it).c == f.c }) pair = at
            "cl" -> { p.load = 0; p.cap = cap(); ev("clear", "pile" to at) }
        }
        if (mode == Mode.YIGIN && f.k != "cl" && pair < 0) press(i, at, f)
        if (done(i)) return
        if (pair >= 0) return
        if (go >= 0) move(go)
    }

    private fun others(i: Int) = (0 until n).filter { it != i && active(it) }
    /** El değişince kimin tek kartı kaldıysa eski söz geçmez; yakalama hakkı da düşer. */
    private fun relabel() { said.clear(); open = -1 }
    private fun resetPower() { if (power.none { it }) { power.fill(true); ev("power") } }
    /** Üç Yığın: yığına basınca yük artar, dolarsa taşar ve basan çeker. */
    private fun press(i: Int, at: Int, f: Face?) {
        val p = piles[at]; if (++p.load < p.cap) return
        val k = 1 + rnd.nextInt(4); p.load = 0; p.cap = cap(); ev("burst", "p" to i, "pile" to at, "n" to k)
        if (f?.k == "gv") { val l = others(i); if (l.isNotEmpty()) repeat(k) { pull(l[rnd.nextInt(l.size)], 1, "gift") } } else pull(i, k, "burst")
    }

    private fun flip(i: Int) {
        dark = !dark; val p = piles[0]; p.cards.reverse(); draw.reverse(); val f = face(p.cards.last()); p.face = f; p.color = f.c
        ev("flip", "dark" to dark, "f" to json(f)); relabel(); if (hands[i].size == 1) open = i
        if (f.wild) ask = 2
    }

    /** Sırayı [steps] kişi ilerletir. */
    private fun move(steps: Int) { cur = if (steps == 0) cur else next(cur, steps); drawn = -1; light() }

    private fun drawTurn(i: Int) {
        if (open != i) open = -1
        if (rules.cannon) { pull(i, 1, "turn"); if (draw.isEmpty() && !refill()) stuck++ else stuck = 0; return move(1) }
        var got = 0; var ok = false; val was = i in out
        do { val c = one(i) ?: break; got++; if (i in out) break; drawn = c.id; ok = piles.indices.any { playable(i, c, false, it) || playable(i, c, true, it) } } while (rules.until && !ok)
        ev("draw", "p" to i, "n" to got, "why" to "turn"); if (!was && i in out) ev("out", "p" to i)
        if (got == 0) { if (++stuck > 2 * n) return finish(-1) } else stuck = 0
        if (ok && i !in out) return
        drawn = -1; if (mode == Mode.YIGIN) press(i, piles.indices.filter { piles[it].lit }.minBy { piles[it].load }, null); move(1)
    }

    private fun take(i: Int) { val k = pen; val c = penColor; clearPen(); if (open != i) open = -1; pull(i, k, "pen", c); move(1) }
    private fun clearPen() { pen = 0; penColor = -1; doubt = -1 }
    private fun judge(i: Int) {
        val o = doubt; val k = pen; val c = penColor; val guilty = bluff; peek = Triple(i, o, ArrayList(hands[o])); clearPen(); open = -1
        ev("judge", "p" to i, "o" to o, "guilty" to guilty)
        if (guilty) pull(o, k, "judge", c) else { pull(i, k, "judge", c, 2); move(1) }
    }
    private fun choose(i: Int, c: Int) { val a = ask; ask = 0; piles[0].color = c; ev("color", "p" to i, "c" to c); if (a == 1) { pull(i, 0, "roulette", c); move(1) } }
    private fun swapGifts() {
        if (give.values.any { it < 0 }) return
        val (a, b) = give.keys.toList(); val x = hands[a].first { it.id == give[a] }; val y = hands[b].first { it.id == give[b] }
        hands[a].remove(x); hands[b].remove(y); hands[a] += y; hands[b] += x; give.clear(); ev("gifted", "p" to a, "o" to b)
    }

    /** Her hamleden sonra: elenen sıradakiler atlanır, yapacak seçimi olmayan cezayı kendiliğinden çeker. */
    private fun settle() {
        var g = 0
        while (!over && g++ < 4 * n) {
            if (mode == Mode.ACIMASIZ && alive == 1) return finish((0 until n).first(::active))
            if (mode == Mode.TAKIM) for (i in 0 until n) { val h = hands[i]; val o = hands[mate(i)]; if (give.isEmpty() && o.isEmpty() && h.size > 1) { repeat(h.size / 2) { o += h.removeAt(rnd.nextInt(h.size)) }; ev("share", "p" to i, "o" to mate(i), "n" to o.size); said -= i; said -= mate(i); if (open == i || open == mate(i)) open = -1 } }
            if (give.isNotEmpty()) return
            if (!active(cur)) { cur = next(cur); continue }
            if ((pen > 0 || penColor >= 0) && doubt < 0 && hands[cur].none { canStack(face(it)) }) { take(cur); continue }
            return
        }
    }

    /** Eli biten kazanır; son kart çektiren kartsa sıradaki önce çeker, sonra puan sayılır. */
    private fun done(i: Int): Boolean {
        if (hands[i].isNotEmpty() || i in out) return false
        if (mode == Mode.TAKIM && hands[mate(i)].isNotEmpty()) return false
        val v = next(i).let { if (it == i) (i + 1) % n else it }
        if (pen > 0 || penColor >= 0) { val k = pen; val c = penColor; clearPen(); if (mode != Mode.TAKIM) pull(v, k, "pen", c) }
        ask = 0; finish(i); return true
    }

    private fun finish(w: Int) {
        // Kimse oynayamaz ve çekecek kart kalmazsa elindeki puanı en az olan kazanır
        winner = if (w >= 0) w else (0 until n).filter(::active).minBy(::points); over = true; open = -1; give.clear(); ask = 0; clearPen()
        gained = (0 until n).filter { team(it) != team(winner) }.sumOf { if (it in out) 250 else points(it) }
        ev("over", "p" to winner, "n" to gained, "stuck" to (w < 0)); peek = null
    }
    fun points(i: Int) = hands[i].sumOf { value(face(it)) }
    fun value(f: Face) = when {
        f.k == "n" -> f.n
        mode == Mode.IKIYUZ -> when (f.k) { "d" -> if (f.n == 1) 10 else 20; "e" -> 30; "w" -> 40; "wd" -> 50; "wc" -> 60; else -> 20 }
        mode == Mode.JOKER -> if (f.k == "w") 20 else 50
        f.k == "p" && mode == Mode.TOP || f.k == "t" -> 30
        f.wild -> 50
        else -> 20
    }

    // Yerine oynama

    fun best(i: Int): Int = (0..3).maxBy { c -> hands[i].count { face(it).c == c } }
    /** Oyunda olmayan ya da süresi dolan oyuncu için geçerli, basit hamle. */
    fun auto(i: Int) {
        if (over || i !in waiting()) return
        if (give.isNotEmpty()) { act(i, mapOf("t" to "give", "card" to hands[i].maxBy { value(face(it)) }.id)); return }
        if (ask > 0) { act(i, mapOf("t" to "color", "c" to best(i))); return }
        val o = options(i).filter { (c, x, _) -> !(x && c.b?.k == "d1") }.sortedBy { (c, x, _) -> val f = if (x) c.b!! else face(c); (if (f.k == "n") 0 else if (!f.wild) 10 else if (f.k == "wd" || f.k == "wc") 30 else 20) - (if (f.k == "n") f.n else 0) / 20.0 }
        if (o.isEmpty()) { act(i, mapOf("t" to if (pen > 0 || penColor >= 0) "take" else if (canPass(i)) "pass" else "draw")); return }
        if (hands[i].size == 2) call(i)
        val (c, x, p) = o.first(); val t = others(i).minBy { hands[it].size }
        act(i, mapOf("t" to "play", "card" to c.id, "flex" to x, "pile" to p, "c" to best(i), "who" to t))
    }

    // Kayıt: kartlar numaralarıyla yazılır, deste türden yeniden kurulur

    fun save(): Obj = mapOf("n" to n, "hands" to hands.map { h -> h.map { it.id } }, "draw" to draw.map { it.id }, "piles" to piles.map { p -> mapOf("l" to p.cards.map { it.id }, "f" to listOf(p.face.k, p.face.c, p.face.n), "c" to p.color, "load" to p.load, "cap" to p.cap, "lit" to p.lit) },
        "dir" to dir, "cur" to cur, "pen" to pen, "penColor" to penColor, "penFace" to listOf(penFace.k, penFace.c, penFace.n), "doubt" to doubt, "bluff" to bluff, "drawn" to drawn, "pair" to pair, "ask" to ask, "give" to give.map { listOf(it.key, it.value) }, "dark" to dark,
        "out" to out.toList(), "power" to power, "said" to said.toList(), "open" to open, "over" to over, "winner" to winner, "gained" to gained, "stuck" to stuck, "seq" to seq)

    private fun faceOf(l: List<Any?>) = Face(l[0] as String, (l[1] as Number).toInt(), (l[2] as Number).toInt())
    private fun restore(m: Obj) {
        m.l("hands").forEachIndexed { i, h -> (h as List<*>).forEach { hands[i] += cards[(it as Number).toInt()] } }; m.ints("draw").forEach { draw += cards[it] }
        m.objs("piles").forEach { p -> piles += Pile(ArrayList(p.ints("l").map { cards[it] }), faceOf(p.l("f")), p.i("c")).also { it.load = p.i("load"); it.cap = p.i("cap"); it.lit = p.b("lit") } }
        dir = m.i("dir", 1); cur = m.i("cur"); pen = m.i("pen"); penColor = m.i("penColor", -1); penFace = faceOf(m.l("penFace")); doubt = m.i("doubt", -1); bluff = m.b("bluff"); drawn = m.i("drawn", -1); pair = m.i("pair", -1); ask = m.i("ask")
        m.l("give").forEach { (it as List<*>).let { x -> give[(x[0] as Number).toInt()] = (x[1] as Number).toInt() } }; dark = m.b("dark"); out += m.ints("out"); m.l("power").forEachIndexed { i, b -> power[i] = b == true }; said += m.ints("said")
        open = m.i("open", -1); over = m.b("over"); winner = m.i("winner", -1); gained = m.i("gained"); stuck = m.i("stuck"); seq = m.i("seq")
    }
}
