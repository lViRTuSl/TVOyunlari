package com.virtus.tombala.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import com.virtus.tombala.AppModel
import com.virtus.tombala.engine.CardFactory
import com.virtus.tombala.engine.Mode
import com.virtus.tombala.scene.HEATS
import com.virtus.tombala.scene.HeatEffect
import kotlin.random.Random

/** Görünüm seçimi: temalar ve az kalan kartın heyecan efekti, canlı örnekleriyle. */
@Composable
fun LooksScreen(m: AppModel, w: Float, h: Float, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    LooksView(m.settings.theme, m.settings.heat, w, h, rememberFocus(Unit), { m.change(m.settings.copy(theme = it)) }, { m.change(m.settings.copy(heat = it)) }, onClose)
}

private fun row(count: Int, y: Float, hh: Float, w: Float): List<Area> {
    val gap = 34f; val cw = (w - 120f - gap * (count - 1)) / count
    return List(count) { Area(60f + it * (cw + gap), y, cw, hh) }
}

@Composable
fun LooksView(theme: String, heat: String, w: Float, h: Float, focus: FocusRequester, onTheme: (String) -> Unit, onHeat: (String) -> Unit, onClose: () -> Unit) {
    val t = LocalTheme.current
    Backdrop()
    Box(Modifier.fillMaxSize()) {
        Label("Tema", 52f, t.text, Modifier.place(Area(64f, 40f, 900f, 70f)))
        val rows = row(Themes.all.size, 128f, 280f, w)
        Themes.all.forEachIndexed { i, th ->
            Choice(rows[i], th.title, th.id == theme, if (th.id == theme) focus else null, { onTheme(th.id) }) { ThemeSample(th) }
        }
        Label("Çinkoya ya da tombalaya 1 kalan kart", 52f, t.text, Modifier.place(Area(64f, 470f, 1500f, 70f)))
        val er = row(HEATS.size, 566f, 310f, w)
        HEATS.forEachIndexed { i, e -> Choice(er[i], e.title, e.id == heat, null, { onHeat(e.id) }) { HeatSample(e, er[i].w, er[i].h - 74f, i) } }
        TvButton("Tamam", onClose, Modifier.place(Area(w / 2 - 210f, h - 134f, 420f, 90f)), true, size = 40f, height = androidx.compose.ui.unit.Dp(90f))
    }
}

@Composable
private fun Choice(a: Area, title: String, selected: Boolean, focus: FocusRequester?, onClick: () -> Unit, sample: @Composable () -> Unit) {
    val t = LocalTheme.current
    Focusable(onClick, Modifier.place(a), radius = 28f, grow = 1.04f, requester = focus) {
        Box(Modifier.fillMaxSize().panel(t.panel, if (selected) t.accent else t.panelLine, 28f, if (selected) 7f else 2f)) {
            Box(Modifier.place(Area(0f, 0f, a.w, a.h - 74f))) { sample() }
            Label((if (selected) "✓ " else "") + title, 36f, if (selected) t.accent2 else t.text, Modifier.place(Area(0f, a.h - 64f, a.w, 54f)), align = TextAlign.Center)
        }
    }
}

@Composable
private fun ThemeSample(th: GameTheme) {
    val pens = LocalPens.current
    Spacer(Modifier.fillMaxSize().drawBehind {
        val d = density; val p = 16 * d
        val a = Area(p, p, size.width - 2 * p, size.height - p)
        val r = CornerRadius(18 * d)
        val o = Offset(a.x, a.y); val s = androidx.compose.ui.geometry.Size(a.w, a.h)
        drawRoundRect(Brush.verticalGradient(listOf(th.bgTop, th.bgBottom), a.y, a.bottom), o, s, r)
        drawRoundRect(Brush.radialGradient(listOf(th.glowA.copy(alpha = 0.5f), Color.Transparent), Offset(a.x + a.w * 0.2f, a.y), a.w * 0.6f), o, s, r)
        drawRoundRect(Brush.radialGradient(listOf(th.glowB.copy(alpha = 0.45f), Color.Transparent), Offset(a.right, a.bottom), a.w * 0.6f), o, s, r)
        bigBall(pens.bold, 41, Offset(a.x + a.w * 0.30f, a.cy), a.h * 0.32f, BALL_COLORS[4])
        val b = Area(a.x + a.w * 0.56f, a.y + a.h * 0.22f, a.w * 0.36f, a.h * 0.22f)
        round(b, 12 * d, th.panel); drawRoundRect(th.panelLine, Offset(b.x, b.y), androidx.compose.ui.geometry.Size(b.w, b.h), CornerRadius(12 * d), style = Stroke(2 * d))
        pens.bold.draw(this, "Aa", b.cx, b.cy, b.h * 0.7f, th.text)
        round(Area(b.x, a.y + a.h * 0.56f, b.w, b.h), 12 * d, th.accent)
    })
}

@Composable
private fun HeatSample(e: HeatEffect, w: Float, h: Float, i: Int) {
    val look = remember {
        val card = CardFactory.create(Mode.TOMBALA, 1, Random(11 + i)).single()
        CardLook(i + 1, listOf("Ayşe", "Mehmet", "Zeynep", "Can")[i], listOf(1, 3, 4, 6)[i], card, card.numbers.drop(1).toSet(), left = 1)
    }
    val cw = w - 90f; val ch = minOf(h - 74f, cw * 0.5f)
    HotCard(look, Area((w - cw) / 2, (h - ch) / 2 + 12f, cw, ch), 2, e, i)
}
