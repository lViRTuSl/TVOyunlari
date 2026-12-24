package com.virtus.tombala.engine

import kotlin.random.Random

enum class Goal { CINKO1, CINKO2, FULL }

data class Rules(
    val mode: Mode = Mode.TOMBALA,
    /** true: ilk tombalada biter. false: üç kart dolana kadar sürer. */
    val stopAtFirst: Boolean = false,
)

/** Bir ödül. Aynı sayıyla tamamlayanlar ödülü paylaşır, o yüzden [winners] birden çok olabilir. */
data class Award(
    val goal: Goal,
    /** FULL için 1, 2 ya da 3. Paylaşılan sıradan sonraki sıra atlanır (1, 1, 3). */
    val place: Int,
    val winners: List<Int>,
    val number: Int,
    val drawIndex: Int,
)

data class DrawResult(val number: Int, val hits: List<Int>, val awards: List<Award>)

/**
 * Oyunun değişmez durumu. Torbadaki sıra baştan karıştırılır ([order]); durum yalnız kaç sayı çekildiğinden
 * türer, bu yüzden kayıttan aynen geri kurulabilir.
 */
class Game private constructor(
    val rules: Rules,
    val cards: List<Card>,
    val order: List<Int>,
    val drawnCount: Int,
    val awards: List<Award>,
) {
    val mode get() = rules.mode
    val drawn: Set<Int> = order.subList(0, drawnCount).toHashSet()
    val last: Int? get() = if (drawnCount == 0) null else order[drawnCount - 1]
    fun lastNumbers(n: Int): List<Int> = order.subList(maxOf(0, drawnCount - n), drawnCount).asReversed()

    private val fullWinners: Set<Int> = awards.filter { it.goal == Goal.FULL }.flatMap { it.winners }.toSet()

    /** Oyunun bitmesi için dolması gereken kart sayısı. İki kişiyle oynanınca ilk kazanan yeter. */
    val target: Int get() = if (rules.stopAtFirst || cards.size <= 2) 1 else 3

    val finished: Boolean get() = fullWinners.size >= target || drawnCount >= order.size

    fun award(goal: Goal): Award? = awards.firstOrNull { it.goal == goal }
    fun placeOf(card: Int): Int? = awards.firstOrNull { it.goal == Goal.FULL && card in it.winners }?.place

    /** [goal] şartını sağlayan bütün kartlar, yapış sırasıyla. Ödülü ilk yapan alır ([award]); burada sonradan yapanlar da vardır. */
    fun reached(goal: Goal): List<Int> {
        if (goal == Goal.FULL || mode == Mode.BINGO) return awards.filter { it.goal == goal }.flatMap { it.winners }
        val at = HashMap<Int, Int>().apply { for (i in 0 until drawnCount) put(order[i], i) }
        // Her sıranın dolduğu çekiliş; en erken dolan 1. çinko, ikincisi 2. çinkodur
        return cards.indices.mapNotNull { c ->
            val done = cards[c].lines.mapNotNull { l -> l.map { at[cards[c].cells[it]] }.takeIf { null !in it }?.maxOf { it!! } }.sorted()
            done.getOrNull(goal.ordinal)?.let { c to it }
        }.sortedBy { it.second }.map { it.first }
    }

    private fun isComplete(card: Card, d: Set<Int>) = when (mode) {
        Mode.TOMBALA -> card.missingTotal(d) == 0
        Mode.BINGO -> card.fullLines(d).isNotEmpty()
    }

    fun draw(): Pair<Game, DrawResult> {
        check(!finished) { "Oyun bitti" }
        val number = order[drawnCount]
        val d = drawn + number
        val hits = cards.indices.filter { number in cards[it].numbers }
        val new = ArrayList<Award>()
        if (mode == Mode.TOMBALA) {
            for ((goal, need) in listOf(Goal.CINKO1 to 1, Goal.CINKO2 to 2)) {
                if (award(goal) == null) {
                    val w = hits.filter { cards[it].fullLines(d).size >= need }
                    if (w.isNotEmpty()) new += Award(goal, 1, w, number, drawnCount)
                }
            }
        }
        val full = hits.filter { it !in fullWinners && isComplete(cards[it], d) }
        if (full.isNotEmpty()) new += Award(Goal.FULL, fullWinners.size + 1, full, number, drawnCount)
        return Game(rules, cards, order, drawnCount + 1, awards + new) to DrawResult(number, hits, new)
    }

    /** Kartın sıradaki açık ödüle kaç sayısı kaldı. Kartı biten oyuncu için null. */
    fun distance(card: Int): Int? {
        if (finished || card in fullWinners) return null
        val c = cards[card]
        val perLine = c.missingPerLine(drawn).sorted()
        if (mode == Mode.BINGO) return perLine[0]
        var best = c.missingTotal(drawn)
        if (award(Goal.CINKO1) == null) best = minOf(best, perLine[0])
        if (award(Goal.CINKO2) == null) best = minOf(best, perLine[0] + perLine[1])
        return best
    }

    companion object {
        fun start(rules: Rules, cards: List<Card>, random: Random): Game =
            Game(rules, cards, (1..rules.mode.max).shuffled(random), 0, emptyList())

        fun restore(rules: Rules, cards: List<Card>, order: List<Int>, drawnCount: Int): Game {
            require(order.sorted() == (1..rules.mode.max).toList()) { "Bozuk kayıt" }
            var g = Game(rules, cards, order, 0, emptyList())
            while (g.drawnCount < drawnCount && !g.finished) g = g.draw().first
            return g
        }
    }
}

/** Oyun sonu sırası. [left]: kartı tamamlamaya kalan sayı. [award]: tombala (bingo) yaptıysa ödülü. */
data class Standing(val rank: Int, val card: Int, val left: Int, val award: Award?)

/** Önce tamamlayanlar, sonra kalan sayısı az olan. Eşit durumdakiler aynı sırayı paylaşır. */
fun Game.standings(): List<Standing> {
    val won = awards.filter { it.goal == Goal.FULL }.flatMap { a -> a.winners.map { Standing(a.place, it, 0, a) } }
    fun left(c: Card) = if (mode == Mode.BINGO) c.missingPerLine(drawn).min() else c.missingTotal(drawn)
    val rest = (cards.indices - won.map { it.card }.toSet()).map { it to left(cards[it]) }.sortedBy { it.second }
    return won + rest.map { (i, l) -> Standing(won.size + 1 + rest.count { it.second < l }, i, l, null) }
}
