package com.virtus.tombala.engine

import kotlin.random.Random

/** Oyun türü. TOMBALA: 90 sayı, 9x3 kart. BINGO: 75 sayı, 5x5 kart, ortası boş (serbest). */
enum class Mode(val max: Int, val cols: Int, val rows: Int) {
    TOMBALA(90, 9, 3),
    BINGO(75, 5, 5),
}

/**
 * Bir oyun kartı. [cells] satır satır dizilir; 0 boş göz, [FREE] serbest göz demektir.
 */
class Card(val mode: Mode, val cells: List<Int>) {
    init { require(cells.size == mode.cols * mode.rows) }

    val numbers: List<Int> = cells.filter { it > 0 }

    /** Tamamlanınca sayılan sıralar: göz numaraları. Tombalada yalnız satırlar; bingoda satır, sütun ve çaprazlar. */
    val lines: List<List<Int>> = when (mode) {
        Mode.TOMBALA -> (0 until 3).map { r -> (0 until 9).map { r * 9 + it }.filter { cells[it] > 0 } }
        Mode.BINGO -> buildList {
            for (r in 0 until 5) add((0 until 5).map { r * 5 + it })
            for (c in 0 until 5) add((0 until 5).map { it * 5 + c })
            add((0 until 5).map { it * 6 })
            add((0 until 5).map { 4 + it * 4 })
        }
    }

    fun indexOf(number: Int): Int = cells.indexOf(number)

    private fun missingIn(line: List<Int>, drawn: Set<Int>) = line.count { cells[it] > 0 && cells[it] !in drawn }

    fun missingPerLine(drawn: Set<Int>): List<Int> = lines.map { missingIn(it, drawn) }

    fun fullLines(drawn: Set<Int>): List<Int> = lines.indices.filter { missingIn(lines[it], drawn) == 0 }

    fun missingTotal(drawn: Set<Int>): Int = numbers.count { it !in drawn }

    override fun equals(other: Any?) = other is Card && other.mode == mode && other.cells == cells
    override fun hashCode() = cells.hashCode()

    companion object { const val FREE = -1 }
}

object CardFactory {

    /** Birbirinden farklı [count] kart üretir; [taken] içindeki kartlarla da çakışmaz. */
    fun create(mode: Mode, count: Int, random: Random, taken: Collection<Card> = emptyList()): List<Card> {
        val seen = taken.mapTo(HashSet()) { it.numbers.toSet() }
        val out = ArrayList<Card>(count)
        while (out.size < count) {
            val card = one(mode, random)
            if (seen.add(card.numbers.toSet())) out += card
        }
        return out
    }

    private fun one(mode: Mode, random: Random) = if (mode == Mode.TOMBALA) tombala(random) else bingo(random)

    /** Tombala sütunu: 1-9, 10-19 ... 80-90. */
    fun tombalaColumn(c: Int): IntRange = when (c) {
        0 -> 1..9
        8 -> 80..90
        else -> c * 10..c * 10 + 9
    }

    private fun tombala(random: Random): Card {
        // Her satıra 5 göz seç; dokuz sütunun hepsi en az bir sayı alana kadar yeniden dene.
        var rows: List<List<Int>>
        do { rows = List(3) { (0 until 9).shuffled(random).take(5) } } while (rows.flatten().toSet().size < 9)
        val cells = IntArray(27)
        for (c in 0 until 9) {
            val used = (0 until 3).filter { c in rows[it] }
            val nums = tombalaColumn(c).shuffled(random).take(used.size).sorted()
            used.forEachIndexed { i, r -> cells[r * 9 + c] = nums[i] }
        }
        return Card(Mode.TOMBALA, cells.toList())
    }

    private fun bingo(random: Random): Card {
        val cells = IntArray(25)
        for (c in 0 until 5) {
            (c * 15 + 1..c * 15 + 15).shuffled(random).take(5).forEachIndexed { r, n -> cells[r * 5 + c] = n }
        }
        cells[12] = Card.FREE
        return Card(Mode.BINGO, cells.toList())
    }
}
