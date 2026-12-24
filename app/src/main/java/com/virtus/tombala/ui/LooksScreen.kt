package com.virtus.tombala.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import com.virtus.tombala.AppModel
import com.virtus.tombala.engine.CardFactory
import com.virtus.tombala.engine.Mode
import com.virtus.tombala.scene.CONCEPTS
import com.virtus.tombala.scene.Concept
import com.virtus.tombala.scene.HEATS
import com.virtus.tombala.scene.StageState
import com.virtus.tombala.scene.HeatEffect
import kotlin.random.Random

/** Görünüm seçimi: temalar ve az kalan kartın heyecan efekti, canlı örnekleriyle. */
@Composable
fun LooksScreen(m: AppModel, w: Float, h: Float, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    LooksView(m.settings.theme, m.settings.heat, m.settings.concept, w, h, rememberFocus(Unit), { m.change(m.settings.copy(theme = it)) }, { m.change(m.settings.copy(heat = it)) }, m::chooseConcept, onClose)
}

private fun row(count: Int, y: Float, hh: Float, w: Float): List<Area> {
    val gap = 34f; val cw = (w - 120f - gap * (count - 1)) / count
    return List(count) { Area(60f + it * (cw + gap), y, cw, hh) }
}

@Composable
fun LooksView(theme: String, heat: String, concept: String, w: Float, h: Float, focus: FocusRequester, onTheme: (String) -> Unit, onHeat: (String) -> Unit, onConcept: (String) -> Unit, onClose: () -> Unit, only: String = "looks") {
    val t = LocalTheme.current
    Backdrop()
    Box(Modifier.fillMaxSize()) {
        fun head(text: String, y: Float) = Area(64f, y, 1700f, 54f) to text
        @Composable fun Head(p: Pair<Area, String>) = Label(p.second, 42f, t.text, Modifier.place(p.first))
        Head(head("Konsept", 22f))
        val cr = row(CONCEPTS.size, 84f, 262f, w)
        if (only != "themes" && only != "heats") CONCEPTS.forEachIndexed { i, c -> Choice(cr[i], c.title, c.id == concept, if (c.id == concept) focus else null, { onConcept(c.id) }) { ConceptSample(c) } }
        Head(head("Tema renkleri", 362f))
        val rows = row(Themes.all.size, 424f, 206f, w)
        if (only != "concepts" && only != "heats") Themes.all.forEachIndexed { i, th -> Choice(rows[i], th.title, th.id == theme, null, { onTheme(th.id) }) { ThemeSample(th) } }
        Head(head("Çinkoya ya da tombalaya 1 kalan kart", 646f))
        val er = row(HEATS.size, 708f, 246f, w)
        if (only != "concepts" && only != "themes") HEATS.forEachIndexed { i, e -> Choice(er[i], e.title, e.id == heat, null, { onHeat(e.id) }) { HeatSample(e, er[i].w, er[i].h - 60f, i) } }
        TvButton("Tamam", onClose, Modifier.place(Area(w / 2 - 210f, h - 104f, 420f, 80f)), true, size = 38f, height = androidx.compose.ui.unit.Dp(80f))
    }
}

@Composable
private fun Choice(a: Area, title: String, selected: Boolean, focus: FocusRequester?, onClick: () -> Unit, sample: @Composable () -> Unit) {
    val t = LocalTheme.current
    Focusable(onClick, Modifier.place(a), radius = 28f, grow = 1.04f, requester = focus) {
        Box(Modifier.fillMaxSize().panel(t.panel, if (selected) t.accent else t.panelLine, 28f, if (selected) 7f else 2f)) {
            Box(Modifier.place(Area(0f, 0f, a.w, a.h - 60f))) { sample() }
            Label((if (selected) "✓ " else "") + title, 32f, if (selected) t.accent2 else t.text, Modifier.place(Area(0f, a.h - 54f, a.w, 48f)), align = TextAlign.Center)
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
    val ch = h - 62f; val cw = minOf(w - 90f, ch * 2.4f)
    HotCard(look, Area((w - cw) / 2, (h - ch) / 2 + 8f, cw, ch), 2, e, i)
}

@Composable
private fun ConceptSample(c: Concept) {
    val th = Themes.byId(c.themeId); val pens = LocalPens.current
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val d = density; val p = 12 * d; val r = CornerRadius(18 * d)
        val sky = Brush.verticalGradient(listOf(th.bgTop, th.bgBottom))
        // Sahne bir kez resme çizilir; ekran odak gezerken yalnız resmi basar
        val w = 430f * d; val h = minOf(182f * d, size.height - p)
        val img = ImageBitmap(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1))
        CanvasDrawScope().draw(this, layoutDirection, Canvas(img), androidx.compose.ui.geometry.Size(w, h)) {
            with(c.scene) { still(StageState(Mode.TOMBALA, 41, emptyList(), 80, c.scene.timing, { 99999L }, 0, false), pens, th) }
        }
        onDrawBehind {
            drawRoundRect(sky, Offset(p, p), androidx.compose.ui.geometry.Size(size.width - 2 * p, size.height - p), r)
            drawImage(img, Offset((size.width - w) / 2, 16 * d))
        }
    })
}

/** Yalnız deneme derlemesinde: tek bir görsel parçayı büyük gösterir. */
@Composable
fun Demo(name: String) = androidx.compose.runtime.CompositionLocalProvider(LocalTheme provides Themes.NEON) {
    VirtualScreen { w, _ ->
        Backdrop()
        val part = name.removePrefix("looks-").takeIf { name.startsWith("looks") }
        if (part != null) LooksView("neon", "flame", "standard", w, 1080f, rememberFocus(Unit), {}, {}, {}, {}, part)
        CONCEPTS.firstOrNull { it.id == name.removePrefix("s-") }?.let { c ->
            val k = if (name.startsWith("s-")) 430f / 1200f else 1f
            c.scene.Stage(StageState(Mode.TOMBALA, 41, listOf(5, 17, 90), 80, c.scene.timing, { 99999L }, 0, false), Modifier.place(Area(300f, 200f, 1200f * k, 420f * k + (1 - k) * 50f)))
        }
        HEATS.indexOfFirst { it.id == name }.takeIf { it >= 0 }?.let { i -> Box(Modifier.place(Area(500f, 300f, 700f, 400f))) { HeatSample(HEATS[i], 700f, 400f, i) } }
    }
}
