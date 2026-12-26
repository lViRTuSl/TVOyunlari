package com.virtus.tombala.uno

import com.virtus.tombala.poly.*
import kotlin.random.Random

/**
 * Bilgisayar oyuncusu. Yalnız kendi elini, yerdeki kartları ve herkesin gördüğü kart sayılarını kullanır.
 * [level] 0 kolay, 1 orta, 2 zor: zayıf olan daha dalgın seçer, TVUNO demeyi unutur, rakibini az yakalar.
 */
class Brain(private val g: Engine, private val i: Int, private val level: Int, private val rnd: Random) {
    private val h get() = g.hands[i]
    private fun chance(vararg p: Double) = rnd.nextDouble() < p[level.coerceIn(0, 2)]
    private fun face(c: Card, flex: Boolean) = if (flex) c.b!! else g.face(c)
    private fun foes() = (0 until g.n).filter { it != i && g.active(it) && g.team(it) != g.team(i) }

    /** Tek kartla kalıp söylemeyen birini yakalar mı? */
    fun catches() = g.open >= 0 && g.team(g.open) != g.team(i) && g.active(i) && chance(.15, .5, .85)
    /** Sırası değilken araya girer mi? */
    fun jump(): Obj? = h.firstOrNull { g.canJump(i, it) }?.takeIf { chance(.2, .45, .75) }?.let { play(it, false, 0) }
    /** Tek karta düşmeden önce söyler mi? */
    fun calls(m: Obj) = m.s("t") == "play" && h.size == 2 && i !in g.said && chance(.75, .9, .98)

    /** Sırası gelince yapılacak hamle. Uymazsa masa [Engine.auto] ile oynatır. */
    fun move(): Obj {
        if (g.give.isNotEmpty()) return mapOf("t" to "give", "card" to h.maxBy { g.value(g.face(it)) }.id)
        // Rulette renk gelene kadar çekilir: elde az olan renk destede çoktur
        if (g.ask > 0) return mapOf("t" to "color", "c" to if (g.ask == 1 && level > 0) (0..3).minBy { c -> h.count { g.face(it).c == c } } else g.best(i))
        val o = g.options(i)
        if (o.isEmpty()) return mapOf("t" to when { g.doubt >= 0 && chance(.12, .22, if (g.hands[g.doubt].size > 5) .4 else .15) -> "doubt"; g.pen > 0 || g.penColor >= 0 -> "take"; g.canPass(i) -> "pass"; else -> "draw" })
        val (c, x, p) = o.maxBy { (c, x, p) -> score(c, face(c, x), p) + rnd.nextDouble() * doubleArrayOf(9.0, 2.5, .4)[level.coerceIn(0, 2)] }
        return play(c, x, p)
    }

    private fun play(c: Card, x: Boolean, p: Int): Obj {
        val l = foes().ifEmpty { (0 until g.n).filter { it != i && g.active(it) } }; val swap = face(c, x).let { it.k == "t" || it.k == "ws" || it.k == "n" }
        val t = if (l.isEmpty()) -1 else l.minBy { g.hands[it].size + if (swap) 0.0 else rnd.nextDouble() }
        return mapOf("t" to "play", "card" to c.id, "flex" to x, "pile" to p, "c" to g.best(i), "who" to t)
    }

    /** Bu kartı şimdi atmak ne kadar iyi? */
    private fun score(c: Card, f: Face, p: Int): Double {
        val rest = h.filter { it !== c }; val next = g.next(i); val danger = foes().minOfOrNull { g.hands[it].size } ?: 9
        val hits = g.team(next) != g.team(i) && f.k in HITS; val low = foes().minOfOrNull { g.hands[it].size } ?: 0
        var s = 0.0
        // Elde kalanlar bu renge uyuyorsa sıra bir daha gelince oynayacak kart olur
        s += (if (f.wild) (0..3).maxOf { k -> rest.count { g.face(it).c == k } } else rest.count { g.face(it).c == f.c }) * .8
        if (f.wild && g.mode != Mode.JOKER) s -= if (rest.size <= 2 || danger <= 2) 1.0 else 7.0
        // Acımasız'da eller sürekli el değiştirir: rakibe yığmak ya da büyük sayıyı atmak denemede işe yaramadı
        val calm = g.mode == Mode.ACIMASIZ
        if (f.k == "n" && !calm) s += f.n * if (danger <= 3) .4 else .12
        if (hits && !calm) s += when { g.hands[next].size <= 2 -> 12.0; g.hands[next].size <= 4 -> 4.0; else -> if (g.mode == Mode.JOKER) -2.0 else 1.0 } + f.n * .3
        s += when (f.k) {
            "p" -> rest.count { g.face(it).c == f.c } * 2.5
            "e", "two" -> 3.0
            "cl" -> g.piles[p].load * 1.5 - 3
            "m" -> 2.0
            "ah", "wa", "d1" -> 2.0 + if (danger <= 2) 4 else 0
            "wt" -> if (danger <= 3) 8.0 else 1.0
            // El değiştirmek yalnız ötekinin eli daha hafifse işe yarar
            "t", "ws" -> (rest.size - low) * 2.0 - 1
            else -> if (!g.rules.seven || f.k != "n" || rest.isEmpty()) 0.0 else if (f.n == 7) (rest.size - low) * 2.0 - 1
                // 0 atılınca arkadaki oyuncunun eli gelir
                else if (f.n == 0) (rest.size - ((0 until g.n).firstOrNull { it != i && g.active(it) && g.next(it) == i }?.let { g.hands[it].size } ?: 0)) * 2.0 else 0.0
        }
        if (g.mode == Mode.YIGIN && f.k != "cl") s -= g.piles[p].load * 1.6
        return s
    }

    private companion object { val HITS = setOf("s", "s2", "e", "d", "x", "wd", "wr", "wc", "wz", "rs", "hf", "td") }
}
