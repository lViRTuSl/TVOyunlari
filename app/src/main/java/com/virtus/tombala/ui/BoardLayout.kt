package com.virtus.tombala.ui

import com.virtus.tombala.engine.Mode
import kotlin.math.ceil
import kotlin.math.min

/** Birimler: ekran 1920x1080 sanal birime ölçeklenir. */
data class Area(val x: Float, val y: Float, val w: Float, val h: Float) {
    val cx get() = x + w / 2
    val cy get() = y + h / 2
    val right get() = x + w
    val bottom get() = y + h
    fun overlaps(o: Area) = x < o.right && o.x < right && y < o.bottom && o.y < bottom
}

data class Board(val slots: List<Area>, val center: Area)

/** Kartları ekranın çevresine dizer, ortayı çekilişe bırakır. Oyuncu azaldıkça kartlar büyür. */
fun boardLayout(n: Int, w: Float, h: Float, mode: Mode): Board {
    val gap = 8f
    if (mode == Mode.BINGO && n > 6) {
        // Bingo kartı dikine: üstte ve altta iki sıra, ortada geniş alan
        val top = (n + 1) / 2
        val ch = h * 0.24f; val cw = min(ch * 0.98f, (w - gap) / top - gap)
        fun line(y: Float, count: Int) = List(count) { Area((w - count * (cw + gap) + gap) / 2 + it * (cw + gap), y, cw, ch) }
        return Board(line(gap, top) + line(h - gap - ch, n - top), Area(gap, ch + 2 * gap, w - 2 * gap, h - 2 * ch - 4 * gap))
    }
    if (n <= 12) {
        // İki yan sütun
        val rows = maxOf(1, ceil(n / 2f).toInt())
        val rowH = (h - gap) / rows
        val aspect = if (mode == Mode.TOMBALA) 2.75f else 0.98f
        val maxW = w * (if (rows <= 2) 0.325f else 0.31f)
        val cw = min(maxW, maxOf((rowH - gap) * aspect, if (mode == Mode.TOMBALA) w * 0.262f else w * 0.13f))
        val ch = min(rowH - gap, cw / (if (mode == Mode.TOMBALA) 1.6f else 0.95f))
        val left = (n + 1) / 2
        fun column(x: Float, count: Int) = List(count) { r ->
            val y0 = (h - count * (ch + gap) + gap) / 2
            Area(x, if (rows <= 2) y0 + r * (ch + gap) else gap + r * rowH + (rowH - gap - ch) / 2, cw, ch)
        }
        val l = column(gap, left); val r = column(w - gap - cw, n - left)
        val slots = (0 until n).map { if (it % 2 == 0) l[it / 2] else r[it / 2] }
        val cx = cw + 2 * gap
        return Board(slots, Area(cx, gap, w - 2 * cx, h - 2 * gap))
    }
    // Çerçeve: üst, sağ, alt, sol. 13-16 oyuncuda 4'er, 17-20 oyuncuda 5'er.
    val k = if (n <= 16) 4 else 5
    val rows = k + 2
    val cw = (w - gap) / k - gap
    val ch = (h - gap) / rows - gap
    val miss = 4 * k - n
    val bottomN = k - miss
    val slots = ArrayList<Area>()
    fun xAt(i: Int, count: Int) = (w - count * (cw + gap) + gap) / 2 + i * (cw + gap)
    for (i in 0 until k) slots += Area(xAt(i, k), gap, cw, ch)
    for (i in 0 until k) slots += Area(w - gap - cw, gap + (i + 1) * (ch + gap), cw, ch)
    for (i in bottomN - 1 downTo 0) slots += Area(xAt(i, bottomN), h - gap - ch, cw, ch)
    for (i in k - 1 downTo 0) slots += Area(gap, gap + (i + 1) * (ch + gap), cw, ch)
    val cx = cw + 2 * gap; val cy = ch + 2 * gap
    return Board(slots, Area(cx, cy, w - 2 * cx, h - 2 * cy))
}

/**
 * Ödül kutuları (1. çinko, 2. çinko, tombala). İsim azken tek satırdır; listeler uzadıkça önce üç satıra,
 * sonra bütün oyuncuların sığacağı yüksekliğe büyür. [counts] kutulardaki isim sayısı, [n] oyuncu sayısı.
 */
class AwardBoxes(counts: List<Int>, n: Int, w: Float, tall: Boolean) {
    private val base = if (tall) 108f else 86f
    private val rowH = if (tall) 38f else 27f
    val title = base * 0.45f
    val widths = if (counts.size == 1) listOf(w) else ((w - 24f) / 2.6f).let { listOf(it, it, it * 0.6f) }
    private val cols = widths.map { ((it - 9f) / 103f).toInt().coerceIn(1, 4) }
    private fun rowsFor(count: Int, c: Int) = (count + c - 1) / c
    val rows = run {
        val need = counts.indices.maxOf { rowsFor(counts[it], cols[it]) }
        val most = maxOf(need, rowsFor(n, cols[0]))
        if (need <= 1) 1 else if (need <= 3) minOf(3, most) else most
    }
    val height = if (rows == 1) base else title + rows * rowH + 8f

    /** Kutudaki isimlerin yerleri. Sığdıkları en az sütuna dizilirler, böylece az isim büyük yazılır. */
    fun chips(box: Int, count: Int): List<Area> {
        if (count == 0) return emptyList()
        val c = if (rows == 1) count else (1..cols[box]).first { rowsFor(count, it) <= rows }
        val gap = 5f; val body = height - title - 8f
        val cw = (widths[box] - 2 * 7f - gap * (c - 1)) / c
        val ch = minOf(body / rowsFor(count, c), base * 0.48f) - 3f
        return List(count) { Area(7f + it % c * (cw + gap), title + it / c * (ch + 3f), cw, ch) }
    }
}

/** Bir kartın iç ölçüleri. */
class CardGeometry(val w: Float, val h: Float, val mode: Mode) {
    val pad = min(w, h) * 0.028f
    val header = h * (if (mode == Mode.TOMBALA) 0.21f else 0.155f)
    /** Bingoda sütun harflerinin şeridi. */
    val letters = if (mode == Mode.BINGO) h * 0.095f else 0f
    val radius = min(w, h) * 0.09f
    val grid = Area(pad, header + letters, w - 2 * pad, h - header - letters - pad)
    val gap = grid.w * 0.006f
    val cellW = (grid.w - gap * (mode.cols + 1)) / mode.cols
    val cellH = (grid.h - gap * (mode.rows + 1)) / mode.rows
    fun cell(i: Int): Area {
        val c = i % mode.cols; val r = i / mode.cols
        return Area(grid.x + gap + c * (cellW + gap), grid.y + gap + r * (cellH + gap), cellW, cellH)
    }
}
