package com.virtus.tombala.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.dp
import com.virtus.tombala.engine.Card
import com.virtus.tombala.engine.CardFactory
import com.virtus.tombala.engine.Mode
import com.virtus.tombala.scene.FlameHeat
import kotlin.random.Random

/** Bir oyunun ya da uygulamanın kılavuzu. Kumandayla da dokunarak da sayfa sayfa gezilir, telefonda dik durabilir. */
@Composable
fun GuideScreen(g: Guide, w: Float, h: Float, onClose: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    BackHandler { if (page > 0) page-- else onClose() }
    GuideView(g, page, w, h, rememberFocus(Unit), { if (page > 0) page-- }) { if (page < g.pages.lastIndex) page++ else onClose() }
}

@Composable
fun GuideView(g: Guide, page: Int, w: Float, h: Float, focus: FocusRequester, onPrev: () -> Unit, onNext: () -> Unit) {
    val t = LocalTheme.current; val p = g.pages[page]; val tall = h > w; val many = g.pages.size > 1
    val x = if (tall) 50f else 90f; val top = if (tall) 90f else 50f
    Backdrop()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.place(Area(x, top, w - 2 * x, 190f))) {
            Label(g.name, 40f, t.accent2)
            Label(p.title, if (tall) 76f else 72f, t.text)
            if (p.note.isNotEmpty()) Label(p.note, if (tall) 34f else 36f, t.textDim, bold = false)
        }
        val y = top + if (p.note.isEmpty()) 160f else 206f
        val body = Area(x, y, w - 2 * x, h - y - 210f)
        if (p.art >= 0) Pictured(p, body, tall) else Tips(p, body, tall)
        if (many) Spacer(Modifier.place(Area(0f, h - 184f, w, 30f)).drawBehind {
            val d = density
            for (i in g.pages.indices) drawCircle(if (i == page) t.accent2 else t.panelLine, (if (i == page) 11f else 8f) * d, Offset(size.width / 2 + (i - (g.pages.size - 1) / 2f) * 40f * d, size.height / 2))
        })
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 50.dp), Arrangement.spacedBy(24.dp)) {
            if (many) TvButton("Önceki", onPrev, Modifier.width(320.dp), enabled = page > 0, height = 90.dp, size = 40f)
            TvButton(if (page < g.pages.lastIndex) "Sonraki" else "Anladım", onNext, Modifier.width(420.dp), true, height = 90.dp, size = 42f, requester = focus)
        }
    }
}

/** Kutucuklar: televizyonda iki, dik telefonda tek sütun. Az kutu varsa büyür, çok kutu varsa küçülür. */
@Composable
private fun Tips(p: GuidePage, a: Area, tall: Boolean) {
    val t = LocalTheme.current; val pens = LocalPens.current
    val n = p.tips.size; val cols = if (tall) 1 else 2; val rows = (n + cols - 1) / cols; val gap = if (rows > 4) 14f else 24f
    val cw = (a.w - (cols - 1) * gap) / cols; val ch = minOf((a.h - (rows - 1) * gap) / rows, 330f)
    val y0 = a.y + (a.h - rows * ch - (rows - 1) * gap) / 2 * if (tall) 0f else 1f
    val head = if (ch > 260) 50f else if (ch > 170) 44f else 38f; val body = if (ch > 260) 40f else if (ch > 170) 35f else 32f
    p.tips.forEachIndexed { i, tip ->
        val hue = BALL_COLORS[(i * 2 + 5) % 9]
        val s = Area(a.x + i % cols * (cw + gap), y0 + i / cols * (ch + gap), cw, ch); val pad = if (ch > 170) 30f else 16f
        Row(Modifier.place(s).panel(t.panel, t.panelLine, 34f, 3f).padding(horizontal = pad.dp), Arrangement.spacedBy(pad.dp), Alignment.CenterVertically) {
            if (tip.card != null) Spacer(Modifier.size((ch * 0.58f).dp, (ch - 20f).dp).drawBehind { unoCard(tip.card, pens) })
            else { val r = minOf(ch - 40f, 130f); Spacer(Modifier.size(r.dp).drawBehind { drawCircle(hue.darker(0.12f)); inset(size.minDimension * 0.24f) { icon(tip.icon, hue.darker(0.12f).ink) } }) }
            Column {
                Label(if (p.steps) "${i + 1}. ${tip.title}" else tip.title, head, t.text)
                Label(tip.text, body, t.textDim, Modifier.fillMaxWidth().padding(top = 2.dp), bold = false, lines = 4)
            }
        }
    }
}

/** Örnek kart ve açıklaması: yan yana, dik ekranda alt alta. */
@Composable
private fun Pictured(p: GuidePage, a: Area, tall: Boolean) {
    val art = if (tall) Area(a.x + 20f, a.y + 20f, a.w - 40f, minOf(a.h * 0.42f, 560f)) else Area(a.x, a.y, a.w * 0.48f, a.h)
    Art(p.art, art)
    val text = if (tall) Area(a.x + 20f, art.bottom + 50f, a.w - 40f, a.bottom - art.bottom - 50f) else Area(art.right + 70f, a.y, a.right - art.right - 70f, a.h)
    Column(Modifier.place(text), Arrangement.spacedBy(34.dp, if (tall) Alignment.Top else Alignment.CenterVertically)) {
        for (s in p.lines) Label(s, 44f, LocalTheme.current.text, bold = false, lines = 4)
    }
}

@Composable
private fun Art(page: Int, a: Area) {
    val bingo = page == 5
    val card = remember(bingo) { CardFactory.create(if (bingo) Mode.BINGO else Mode.TOMBALA, 1, Random(8)).single() }
    val look = remember(page) {
        fun row(vararg r: Int) = r.flatMap { card.lines[it] }.map { card.cells[it] }.filter { it != Card.FREE }
        when (page) {
            2 -> CardLook(2, "Mehmet", 1, card, (row(1) + row(0).take(2)).toSet(), listOf(Medal("1.Ç", false)))
            3 -> CardLook(4, "Zeynep", 4, card, card.numbers.toSet(), listOf(Medal("1.", true)))
            4 -> CardLook(5, "Can", 3, card, card.numbers.drop(1).toSet(), left = 1)
            else -> CardLook(6, "Elif", 5, card, (row(10) + row(1).take(2)).toSet(), listOf(Medal("1.", true)))
        }
    }
    val cw = if (bingo) a.h * 0.95f else a.w - 30f; val ch = if (bingo) a.h else minOf(a.h, cw * 0.46f)
    val s = Area(a.cx - cw / 2, a.cy - ch / 2, cw, ch)
    if (page == 4) HotCard(look, s, 2, FlameHeat, 1) else CardFace(look, Modifier.place(s))
}
