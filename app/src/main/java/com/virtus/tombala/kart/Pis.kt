package com.virtus.tombala.kart

import com.virtus.tombala.poly.*
import kotlin.random.Random

/** Pis Yedili ve ev kuralları. */
object PisKind : Kind("pis", listOf(
    Mode("Klasik", "7 üç çektirir, as bir daha oynatır, vale renk seçer", 2, 8),
    Mode("Ev usulü", "7 iki çektirir, as sıradakini atlatır, 8 yönü çevirir", 2, 8, mapOf("seven" to 2, "ace" to 1, "eight" to 1, "ten" to 1)),
    Mode("Jokerli", "İki joker eklenir: sıradaki 5 çeker, rengi sen seçersin", 2, 8, mapOf("joker" to 5)),
), listOf(
    Opt("hands", "Oyun ne zaman bitsin?", "", 5, listOf(1, 3, 5, 7, 250), listOf("Tek el", "3 el", "5 el", "7 el", "250 puanda")),
    Opt("seven", "7 kaç kart çektirsin?", "", 3, listOf(2, 3), listOf("2 kart", "3 kart")),
    Opt("ace", "As ne yapsın?", "", 0, listOf(0, 1, 2, 3), listOf("Bir daha oyna", "Sıradaki atlar", "Herkes 1 çeker", "Etkisiz")),
    Opt("eight", "8 ne yapsın?", "", 0, listOf(0, 1, 2), listOf("Sıradaki atlar", "Yön değişir", "Etkisiz")),
    Opt("ten", "10 ne yapsın?", "", 0, listOf(0, 1), listOf("Yön değişir", "Etkisiz")),
    Opt("size", "Dağıtılan kart", "", 7, listOf(5, 7, 9), listOf("5", "7", "9")),
    Opt("joker", "Joker cezası", "", 5, listOf(5, 10), listOf("5 kart", "10 kart"), setOf(2)),
    Opt("stack", "Üst üste 7", "7 yiyen de 7 atarsa ceza büyüyüp sıradakine geçer.", 1),
    Opt("club", "Sinekle başla", "Yere ilk atılan kart sinek olmalı.", 1),
    Opt("jack", "Vale üstüne vale", "Yerde vale varken üstüne vale atılabilir.", 0),
    Opt("until", "Oynayana kadar çek", "Atacak kart gelene kadar çekersin. Kapalıyken bir kart çekilir.", 0),
    Opt("call", "Tek kart uyarısı", "Tek karta düşen haber verir. Unutup yakalanan 2 kart çeker.", 1),
    Opt("plain", "Özel kartla bitmez", "Son kart 7, 8, 10, vale, as ya da joker olamaz.", 0),
    Opt("multi", "Valeyle iki, 7 ile üç kat", "El valeyle biterse cezalar iki, 7 ile biterse üç katı yazılır.", 1),
    Opt("hint", "Yardımcı", "Öner düğmesi hangi kartın iyi olduğunu söyler.", 1),
    Opt("joke", "Şakacı mod", "Önemli anlarda ekrana kısa espriler yazılır.", 1),
)) {
    override val low = true
    override fun deal(r: Rules, n: Int, rnd: Random, dealer: Int) = Pis(r, n, rnd, null, dealer)
    override fun load(r: Rules, m: Obj, rnd: Random) = Pis(r, m.i("n"), rnd, m)
    override fun show(e: Obj) = when (e.s("k")) { "deal" -> 1500L; "play" -> if (e.i("s", -1) >= 0) 1150L else 480L; "draw" -> if (e.i("n") >= 3) 1500L else 300L; "caught" -> 800L; "skip", "turn", "one", "more" -> 450L; else -> 0L }
    override fun done(r: Rules, round: Int, top: Int) = if (r["hands"] == 250) top >= 250 else round >= r["hands"]
}

class Pis(r: Rules, n: Int, rnd: Random, m: Obj? = null, first: Int = 0) : Engine(r, n, rnd) {
    val draw = ArrayList<Int>()
    /** Atılan kartlar; en üstteki yerdekidir. "Sinekle başla" açıkken baştan boştur. */
    val pile = ArrayList<Int>()
    /** Uyulacak renk; vale ya da jokerle seçilir. */
    var color = 2; private set
    var dir = 1; private set
    /** Birikmiş çekme cezası. */
    var pen = 0; private set
    /** Bu sırada çekilen ve atılabilecek kart. */
    var drawn = -1; private set
    private var took = false
    /** Tek kartını haber vermeyen ve yakalanabilecek oyuncu. */
    var open = -1; private set
    val said = HashSet<Int>()
    var winner = -1; private set
    var times = 1; private set
    private var mixes = 0; private var stuck = 0

    init {
        if (m == null) {
            val decks = if (n > 4 || n * r["size"] > 32) 2 else 1
            for (d in 0 until decks) draw += (0 until 52).map { it + d * 54 }; if (r.mode == 2) { draw += 52; draw += 53 }
            draw.shuffle(rnd); for (h in hands) repeat(r["size"]) { h += draw.removeAt(draw.lastIndex) }
            if (!r.on("club")) { val i = draw.indexOfLast { !special(it) }; pile += draw.removeAt(i); color = suit(pile[0]) }
            cur = first; ev("deal", "p" to first, "c" to (pile.lastOrNull() ?: -1))
        } else { base(m); draw += m.ints("draw"); pile += m.ints("pile"); color = m.i("color"); dir = m.i("dir"); pen = m.i("pen"); drawn = m.i("drawn"); took = m.b("took"); open = m.i("open"); said += m.ints("said"); winner = m.i("winner"); times = m.i("times", 1); mixes = m.i("mixes"); stuck = m.i("stuck") }
    }
    override fun extra(): Obj = mapOf("draw" to draw, "pile" to pile, "color" to color, "dir" to dir, "pen" to pen, "drawn" to drawn, "took" to took, "open" to open, "said" to said.toList(), "winner" to winner, "times" to times, "mixes" to mixes, "stuck" to stuck)

    /** Kartın görevi: d çektir, x joker, j renk seç, a bir daha, s atlat, e herkes çeker, r yön, boş sıradan. */
    fun job(c: Int): Char = when (rank(c)) { 0 -> 'x'; 7 -> 'd'; 11 -> 'j'; 14 -> "ase "[r["ace"]]; 8 -> "sr "[r["eight"]]; 10 -> "r "[r["ten"]]; else -> ' ' }
    private fun special(c: Int) = job(c) != ' '
    private val wilds = "xj"
    fun can(i: Int, c: Int): Boolean {
        if (over || i != cur || drawn >= 0 && c != drawn) return false
        if (hands[i].size == 1 && r.on("plain") && special(c)) return false
        val top = pile.lastOrNull(); val k = job(c)
        if (pen > 0) return r.on("stack") && (k == 'x' || k == 'd' && top != null && rank(top) == 7)
        if (k == 'x') return true
        if (k == 'j') return top == null || rank(top) != 11 || r.on("jack") || suit(c) == color
        return suit(c) == color || top != null && rank(top) > 0 && rank(c) == rank(top)
    }
    fun canDraw(i: Int) = !over && i == cur && (pen > 0 || !took)
    private fun canPass(i: Int) = !over && i == cur && pen == 0 && took
    private fun after(i: Int, k: Int = 1) = ((i + dir * k) % n + n) % n

    override fun act(i: Int, m: Obj): String? {
        if (over) return ""
        when (m.s("t")) {
            "play" -> { val c = m.i("c", -1); if (i != cur) return "Sıra sende değil"; if (c !in hands[i]) return ""; if (!can(i, c)) return "Bu kart şimdi atılmaz"; val s = m.i("s", -1); if (job(c) in wilds && s !in 0..3) return "Renk seç"; play(i, c, s) }
            "draw" -> { if (!canDraw(i)) return ""; if (open >= 0 && open != i) open = -1; if (pen > 0) { val k = pen; pen = 0; give(i, k, "pen"); next(after(i)) } else take(i) }
            "pass" -> { if (!canPass(i)) return ""; ev("pass", "p" to i); next(after(i)) }
            "call" -> { if (!r.on("call") || i in said) return ""; if (open == i) { open = -1; said += i; ev("one", "p" to i) } else if (hands[i].size == 2 && i == cur) said += i else return "" }
            "catch" -> { if (open < 0 || open == i) return ""; val o = open; open = -1; ev("caught", "p" to o, "by" to i); give(o, 2, "late") }
            else -> return ""
        }
        rev++; return null
    }

    private fun next(k: Int) { cur = k; drawn = -1; took = false }
    private fun play(i: Int, c: Int, s: Int) {
        if (open >= 0 && open != i) open = -1
        hands[i] -= c; pile += c; val k = job(c); color = if (k in wilds) s else suit(c)
        ev("play", "p" to i, "c" to c, "s" to if (k in wilds) s else -1)
        val left = hands[i].size; val solo = n == 2
        if (left == 1 && r.on("call")) { if (i in said) ev("one", "p" to i) else open = i } else if (left != 1) said -= i
        when (k) {
            'd' -> pen += r["seven"]; 'x' -> pen += r["joker"]
            'r' -> { dir = -dir; ev("turn", "d" to dir) }
            'e' -> { var q = after(i); while (q != i) { give(q, 1, "all"); q = after(q) } }
        }
        // Son kart 7 ise cezası çekilir, sonra puanlar yazılır
        if (left == 0) { if (pen > 0) { give(after(i), pen, "pen"); pen = 0 }; winner = i; times = if (r.on("multi")) (if (rank(c) == 11) 2 else if (rank(c) == 7) 3 else 1) else 1; over = true; open = -1; ev("over", "p" to i, "x" to times); return }
        next(when (k) { 's' -> { ev("skip", "p" to after(i)); after(i, 2) }; 'a' -> { ev("more", "p" to i); i }; 'r' -> if (solo) { ev("more", "p" to i); i } else after(i); else -> after(i) })
    }

    private fun pull(): Int? {
        if (draw.isEmpty()) { if (pile.size < 2 || mixes >= 4) return null; mixes++; val top = pile.removeAt(pile.lastIndex); draw += pile.shuffled(rnd); pile.clear(); pile += top; ev("mix") }
        return draw.removeAt(draw.lastIndex)
    }
    private fun give(i: Int, k: Int, why: String) { var x = 0; repeat(k) { pull()?.let { hands[i] += it; x++ } }; if (hands[i].size != 1) said -= i; if (x > 0) ev("draw", "p" to i, "n" to x, "why" to why) }
    private fun take(i: Int) {
        var x = 0; var c: Int? = null
        while (x < 30) { val k = pull() ?: break; c = k; hands[i] += k; x++; if (!r.on("until") || can(i, k)) break }
        if (hands[i].size != 1) said -= i
        ev("draw", "p" to i, "n" to x, "why" to "turn"); took = true
        if (c != null && can(i, c)) drawn = c else { if (x == 0) ev("pass", "p" to i); next(after(i)) }
        // Deste dört kez karılıp yine bittiyse el uzamaz: elinde en az ceza olan kazanır
        if (x == 0 && draw.isEmpty() && ++stuck >= n) { winner = (0 until n).minByOrNull(::points)!!; over = true; ev("over", "p" to winner, "x" to 1, "stuck" to true) } else if (x > 0) stuck = 0
    }

    private fun worth(c: Int) = when (rank(c)) { 0 -> 50; 11 -> 25; 7 -> 20; 14 -> 15; in 10..13 -> 10; else -> rank(c) }
    fun points(i: Int) = hands[i].sumOf(::worth)
    override fun gains() = (0 until n).map { if (it == winner) 0 else points(it) * times }
    override fun won(i: Int) = i == winner

    override fun view(): Obj = linkedMapOf("top" to (pile.lastOrNull() ?: -1), "under" to pile.dropLast(1).takeLast(3), "count" to pile.size, "color" to color, "dir" to dir, "pen" to pen, "deck" to draw.size, "open" to open, "winner" to winner, "times" to times, "gains" to if (over) gains() else null, "left" to if (over) hands else null)
    override fun seat(i: Int): Obj = mapOf("cards" to hands[i].size, "said" to (i in said), "points" to if (over) points(i) else null)
    override fun mine(i: Int): Obj { val t = !over && i == cur
        return mapOf("hand" to hands[i], "ok" to if (t) hands[i].filter { can(i, it) } else emptyList(), "my" to mapOf("turn" to t, "wait" to t, "draw" to (canDraw(i) && pen == 0), "take" to (t && pen > 0), "pass" to canPass(i), "drawn" to (if (t) drawn else -1), "call" to (!over && r.on("call") && i !in said && (open == i || t && hands[i].size == 2 && hands[i].any { can(i, it) })), "catch" to if (!over && open >= 0 && open != i) open else null)) }

    // Bilgisayar

    /** Unuttuğu oluyor: kolay bilgisayar tek kartını bazen haber vermez, başkasını seyrek yakalar. */
    fun calls(level: Int) = rnd.nextDouble() < listOf(.55, .85, .97)[level]
    fun catches(level: Int) = rnd.nextDouble() < listOf(.15, .45, .8)[level]
    private fun best(h: List<Int>) = (0..3).maxByOrNull { s -> h.count { suit(it) == s && job(it) != 'j' } * 10 + h.filter { suit(it) == s }.sumOf(::worth) * .1 }!!
    override fun move(i: Int, level: Int): Obj {
        val h = hands[i]; val l = h.filter { can(i, it) }
        if (l.isEmpty()) return mapOf("t" to if (canDraw(i)) "draw" else "pass")
        if (level == 0 && rnd.nextDouble() < .35) return l.random(rnd).let { mapOf("t" to "play", "c" to it, "s" to if (job(it) in wilds) rnd.nextInt(4) else -1) }
        val near = (0 until n).filter { it != i }.minOf { hands[it].size }; val nx = hands[after(i)].size
        val c = l.maxByOrNull { x -> val rest = h - x; var v = worth(x) * (if (near <= 2) .5 else .2) + rest.count { suit(it) == suit(x) } * 1.2 + rest.count { rank(it) == rank(x) } * .8
            v += when (job(x)) { 'd' -> if (nx <= 3) 12.0 else -1.0; 'x' -> if (nx <= 3) 14.0 else -6.0; 'j' -> if (near <= 2 || rest.size <= 2) 2.0 else -9.0; 's' -> if (nx <= 2) 9.0 else 1.0; 'r' -> if (nx <= 2) 7.0 else .5
                'a' -> if (rest.any { suit(it) == suit(x) || rank(it) == 14 || job(it) in wilds }) 6.0 else -5.0; 'e' -> 3.0; else -> 0.0 }
            if (rest.isEmpty()) v += 100 + (if (r.on("multi")) worth(x) else 0); v }!!
        return mapOf("t" to "play", "c" to c, "s" to if (job(c) in wilds) best((h - c).ifEmpty { h }) else -1)
    }
    override fun tip(i: Int): Obj? {
        if (over || i != cur) return null; val m = move(i, 2)
        if (m.s("t") == "draw") return mapOf("x" to if (pen > 0) "Cezayı çekmekten başka çare yok" else "Uyan kartın yok, kart çek")
        if (m.s("t") == "pass") return mapOf("x" to "Çektiğin kart uymuyor, geç")
        val c = m.i("c"); val s = m.i("s"); val nx = hands[after(i)].size
        return mapOf("c" to c, "s" to s, "x" to when { hands[i].size == 1 -> "Bununla bitiriyorsun"; job(c) in wilds -> "${rankName(rank(c)).replaceFirstChar { it.uppercase() }} at, rengi ${SUITS[s]} yap"; pen > 0 -> "Cezanın üstüne at, sıradakine geçsin"; job(c) == 'a' -> "Asla başla, bir daha oynarsın"; job(c) in "ds" && nx <= 3 -> "Sıradakinin eli azaldı, onu durdur"; worth(c) >= 10 -> "Elde kalırsa pahalı, bundan kurtul"; else -> "Elindeki renge en uygunu bu" })
    }
}
