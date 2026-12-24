package com.virtus.tombala.ui

import android.graphics.Paint
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import com.virtus.tombala.engine.Card
import com.virtus.tombala.engine.Mode

/** Kartın üstünde görünen durum. Yalnız değişince yeniden çizilir. */
data class CardLook(
    val number: Int,
    val name: String,
    val color: Int,
    val card: Card,
    val drawn: Set<Int>,
    /** Kazandıkları: "1", "2" çinko; "T1".. tombala sırası. */
    val medals: List<Medal> = emptyList(),
    val left: Int? = null,
)

data class Medal(val text: String, val gold: Boolean)

@Composable
fun CardFace(look: CardLook, modifier: Modifier) {
    val pens = LocalPens.current
    val theme = LocalTheme.current
    // Kart, içeriği değişene kadar hazır doku olarak kalır; arkada animasyon oynarken yeniden çizilmez.
    Spacer(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val g = CardGeometry(size.width, size.height, look.card.mode)
        val col = CARD_COLORS[look.color]
        val outer = Area(0f, 0f, g.w, g.h)
        val head = Brush.verticalGradient(listOf(col.base.lighter(0.22f), col.base), 0f, g.header)
        val full = look.card.fullLines(look.drawn)
        val lineCells = full.flatMap { look.card.lines[it] }.toSet()
        onDrawBehind {
            round(outer, g.radius, head)
            if (g.letters > 0) for (i in 0 until 5) pens.bold.draw(this, "BINGO"[i].toString(), g.cell(i).cx, g.header + g.letters * 0.46f, g.letters * 1.05f, col.headerInk)
            round(g.grid, g.radius * 0.6f, col.panel)
            val cellR = minOf(g.cellW, g.cellH) * 0.16f
            val big = look.card.mode == Mode.BINGO
            val fs = minOf(g.cellH * 0.86f, g.cellW * (if (big) 0.7f else 0.86f))
            look.card.cells.forEachIndexed { i, n ->
                val b = g.cell(i)
                when {
                    n == 0 -> round(b, cellR, col.empty)
                    n == Card.FREE -> { round(b, cellR, theme.gold); star(Offset(b.cx, b.cy), minOf(b.w, b.h) * 0.36f, Color.White) }
                    n in look.drawn -> {
                        round(b, cellR, col.hit)
                        roundLine(b.inset(b.h * 0.035f), cellR, if (i in lineCells) theme.gold else Color.White.copy(alpha = 0.75f), b.h * (if (i in lineCells) 0.09f else 0.05f))
                        pens.narrow.draw(this, n.toString(), b.cx, b.cy, fs, Color.White, b.w * 0.9f)
                    }
                    else -> {
                        round(b, cellR, PAPER)
                        pens.narrow.draw(this, n.toString(), b.cx, b.cy, fs, PAPER_INK, b.w * 0.92f)
                    }
                }
            }
            // Başlık: sıra numarası, isim, kazandıkları
            val hy = g.header * 0.53f
            val br = g.header * 0.36f
            val bx = g.pad + br + g.w * 0.012f
            drawCircle(col.headerInk, br, Offset(bx, hy))
            pens.bold.draw(this, look.number.toString(), bx, hy, br * 1.25f, col.base.darker(if (col.headerInk == Color.White) 0.15f else 0f).let { if (contrast(it, col.headerInk) < 2.5f) PAPER_INK else it }, br * 1.7f)
            var rx = g.w - g.pad - g.w * 0.012f
            for (m in look.medals.asReversed()) {
                val mw = maxOf(br * 2, pens.bold.width(m.text, br * 1.2f) + br * 0.9f)
                val mb = Area(rx - mw, hy - br, mw, br * 2)
                round(mb, br, if (m.gold) theme.gold else Color.White)
                pens.bold.draw(this, m.text, mb.cx, mb.cy, br * 1.2f, PAPER_INK)
                rx -= mw + br * 0.25f
            }
            val left = look.left
            if (left != null && look.medals.none { it.gold }) {
                pens.medium.draw(this, "$left", rx - br * 0.6f, hy, br * 1.45f, col.headerInk.copy(alpha = 0.75f))
                rx -= br * 1.6f
            }
            val nx = bx + br * 1.35f
            pens.bold.draw(this, look.name, nx, hy, g.header * 0.66f, col.headerInk, rx - nx - br * 0.4f, Paint.Align.LEFT)
        }
    })
}
