package com.virtus.tombala.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.virtus.tombala.AppModel
import com.virtus.tombala.poly.PolyActivity
import com.virtus.tombala.poly.isTv
import com.virtus.tombala.quiz.QuizActivity
import com.virtus.tombala.uno.UnoActivity
import kotlin.math.sin

/** Uygulamanın girişi: önce oyun seçilir. Tombala bu ekranda, ötekiler kendi ekranında açılır. */
@Composable
fun Root(m: AppModel) {
    val activity = LocalContext.current as Activity
    val tv = remember { isTv(activity) }
    var tombala by rememberSaveable { mutableStateOf(false) }
    // Tombala yatay oynanır; seçim ekranı telefonda dik de durabilir
    LaunchedEffect(tombala) { activity.requestedOrientation = if (tombala || tv) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    if (tombala) return App(m) { m.onStop(); tombala = false }
    CompositionLocalProvider(LocalTheme provides Themes.NEON) {
        VirtualScreen(portrait = true) { w, h ->
            val update = m.updater.state; var exit by remember { mutableStateOf(false) }
            var guide by rememberSaveable { mutableIntStateOf(-1) }; var last by remember { mutableIntStateOf(-1) }
            if (guide == DOWNLOAD_APP) return@VirtualScreen DownloadScreen(w, h) { last = guide; guide = -1 }
            if (guide >= 0) return@VirtualScreen GuideScreen(Guides.ALL[guide], w, h) { last = guide; guide = -1 }
            BackHandler { exit = !exit }
            val first = rememberFocus(update == null, exit)
            // Kılavuz kapanınca kumanda açıldığı düğmeye döner
            val back = remember { FocusRequester() }; LaunchedEffect(Unit) { if (last >= 0) runCatching { back.requestFocus() } }
            PickerView(w, h, rememberClock(Unit), m.canResume, update == null && !exit, first, { guide = it }, last, back) { i ->
                when (i) { 0 -> tombala = true; 1 -> activity.startActivity(Intent(activity, PolyActivity::class.java)); 2 -> activity.startActivity(Intent(activity, QuizActivity::class.java)); else -> activity.startActivity(Intent(activity, UnoActivity::class.java)) }
            }
            if (update != null) UpdateDialog(update, m.updater::start, m.updater::later)
            if (exit) ExitQuestion("Uygulama kapanacak.", "Hayır, kal", first, { exit = false }) { exit = false; activity.finish() }
        }
    }
}

/** Kılavuzların ardından gelen sıra: uygulamayı indirme ekranı. */
val DOWNLOAD_APP = Guides.ALL.size

/** [onGuide]: "Nasıl oynanır" düğmeleri, sıra [Guides.ALL] ile aynı. [last]: en son kapanan kılavuz, düğmesi [back] ile odaklanır. */
@Composable
fun PickerView(w: Float, h: Float, clock: LongState, resume: Boolean, active: Boolean, focus: FocusRequester?, onGuide: (Int) -> Unit = {}, last: Int = -1, back: FocusRequester? = null, onGame: (Int) -> Unit) {
    val t = LocalTheme.current; val tall = h > w
    Backdrop(clock)
    Column(Modifier.fillMaxSize().padding(50.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        if (tall) {
            Label("TV Oyunları", 46f, t.accent2, align = TextAlign.Center)
            Label("Hangi oyunu oynayalım?", 76f, t.text, align = TextAlign.Center)
        } else Row(Modifier.width((4 * minOf(820f, (w - 220f) / 4) + 120f).dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column { Label("TV Oyunları", 46f, t.accent2); Label("Hangi oyunu oynayalım?", 84f, t.text) }
            DownloadCard(274f, active, if (last == DOWNLOAD_APP) back else null) { onGuide(DOWNLOAD_APP) }
        }
        Spacer(Modifier.height((if (tall) 36 else 26).dp))
        // Dik ekranda ikişerli iki sıra
        val cw = if (tall) minOf((w - 130f) / 2, 560f) else minOf(820f, (w - 220f) / 4); val ch = if (tall) minOf((h - 450f) / 2 - 104f, 680f) else 454f
        val game: @Composable (Int, String, String, DrawScope.(Pens) -> Unit) -> Unit = { i, title, info, art ->
            Column {
                GameCard(cw, ch, title, info, active, if (i == 0) focus else null, clock, { onGame(i) }, art)
                Spacer(Modifier.height(18.dp))
                TvButton("Nasıl oynanır", { onGuide(i) }, Modifier.width(cw.dp), active = active, height = 80.dp, size = 36f, requester = if (i == last) back else null)
            }
        }
        val a: @Composable () -> Unit = { game(0, "Tombala", if (resume) "Yarım kalan oyunun duruyor" else "20 kişiye kadar, tek ekranda") { tombalaArt(it, clock) }; game(1, "MultiPoly", "İstanbul'da al, sat, kirala") { polyArt(it, clock) } }
        val b: @Composable () -> Unit = { game(2, "Çok Bilmiş", "14 bin soruluk bilgi yarışması") { quizArt(it, clock) }; game(3, "TVuno", "Renk ve sayı eşle, kartını bitir") { unoArt(it, clock) } }
        if (tall) { Row(horizontalArrangement = Arrangement.spacedBy(30.dp)) { a() }; Spacer(Modifier.height(30.dp)); Row(horizontalArrangement = Arrangement.spacedBy(30.dp)) { b() } }
        else Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) { a(); b() }
        Spacer(Modifier.height((if (tall) 28 else 24).dp))
        Row(horizontalArrangement = Arrangement.spacedBy(30.dp)) {
            TvButton("Uygulama kılavuzu", { onGuide(Guides.ALL.lastIndex) }, Modifier.width((if (tall) minOf(cw, 520f) else 520f).dp), active = active, height = 80.dp, size = 36f, requester = if (last == Guides.ALL.lastIndex) back else null)
            // Dik telefonda uygulama zaten kurulu: kod, başkasına okutmak için düğmenin arkasında
            if (tall) TvButton("Uygulamayı indir", { onGuide(DOWNLOAD_APP) }, Modifier.width(minOf(cw, 520f).dp), active = active, height = 80.dp, size = 36f, requester = if (last == DOWNLOAD_APP) back else null)
        }
    }
}

@Composable
private fun GameCard(w: Float, h: Float, title: String, info: String, active: Boolean, focus: FocusRequester?, clock: LongState, onClick: () -> Unit, art: DrawScope.(Pens) -> Unit) {
    val t = LocalTheme.current; val pens = LocalPens.current
    Focusable(onClick, Modifier.size(w.dp, h.dp), active, 44f, grow = 1.04f, requester = focus) {
        Box(Modifier.fillMaxSize().panel(t.panel, t.panelLine, 44f, 3f)) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.size(w.dp, (h - 222f).dp).drawBehind {
                    val r = 44 * density; val p = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(Offset.Zero, size), CornerRadius(r), CornerRadius(r), CornerRadius.Zero, CornerRadius.Zero)) }
                    clipPath(p) { art(pens) }
                })
                Spacer(Modifier.height(30.dp))
                Label(title, 70f, t.text)
                Label(info, 34f, t.textDim, Modifier.width((w - 60f).dp).padding(top = 6.dp), bold = false, align = TextAlign.Center, lines = 2)
            }
        }
    }
}

private fun DrawScope.tombalaArt(pens: Pens, clock: LongState) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF5B2BD9), Color(0xFF2A1466))))
    val s = size.minDimension; val ms = clock.longValue
    listOf(Triple(7, 0.2f, 0.34f), Triple(41, 0.5f, 0.46f), Triple(90, 0.8f, 0.32f), Triple(23, 0.33f, 0.76f), Triple(58, 0.68f, 0.78f)).forEachIndexed { i, (n, x, y) ->
        bigBall(pens.bold, n, Offset(size.width * x, size.height * y + sin(ms / 600f + i) * s * 0.02f), s * (if (i == 1) 0.25f else 0.17f), BALL_COLORS[(n - 1) * 9 / 90])
    }
}

/** Yelpaze açılmış renkli kartlar. */
private fun DrawScope.unoArt(pens: Pens, clock: LongState) {
    val w = size.width; val h = size.height; val u = minOf(h / 100f, w / 116f); val ms = clock.longValue
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1F4C8F), Color(0xFF0B1430)))); drawCircle(Color(0x22FFFFFF), 55 * u, Offset(w * 0.5f, h * 0.95f))
    val l = listOf(Color(0xFF1A1A2B) to "+4", Color(0xFFE3303C) to "7", Color(0xFFF7B500) to "2", Color(0xFF25A24A) to "9", Color(0xFF1C78E5) to "+2")
    l.forEachIndexed { i, (c, t) -> rotate((i - 2) * 15f + sin(ms / 900f + i * 0.5f) * 1.6f, Offset(w / 2, h * 0.5f + 78 * u)) {
        val cw = 34 * u; val ch = 51 * u; val o = Offset(w / 2 - cw / 2, h * 0.5f - 26 * u)
        drawRoundRect(Color(0x55000000), Offset(o.x + u, o.y + 1.5f * u), Size(cw, ch), CornerRadius(4.5f * u)); drawRoundRect(Color.White, o, Size(cw, ch), CornerRadius(4.5f * u))
        drawRoundRect(c, Offset(o.x + 2 * u, o.y + 2 * u), Size(cw - 4 * u, ch - 4 * u), CornerRadius(3 * u))
        val x0 = o.x + 2 * u; val x1 = o.x + cw - 2 * u; drawPath(Path().apply { moveTo(x0, o.y + 20 * u); lineTo(x1, o.y + 9 * u); lineTo(x1, o.y + 31 * u); lineTo(x0, o.y + 42 * u); close() }, if (i == 0) Color(0xFF34344D) else Color.White)
        pens.bold.draw(this, t, w / 2, o.y + ch / 2, 21 * u, if (i == 0) Color(0xFFFFD04A) else c); pens.bold.draw(this, t, o.x + 6.5f * u, o.y + 7.5f * u, 7 * u, Color.White)
    } }
}

/** Soru balonu ve dört şık. */
private fun DrawScope.quizArt(pens: Pens, clock: LongState) {
    val w = size.width; val h = size.height; val u = h / 100f; val ms = clock.longValue
    drawRect(Brush.verticalGradient(listOf(Color(0xFF7A2FA8), Color(0xFF3A1C8C))))
    drawCircle(Color(0x33FFFFFF), 46 * u, Offset(w * 0.12f, h * 0.05f)); drawCircle(Color(0x22FFFFFF), 60 * u, Offset(w * 0.95f, h))
    val cy = h * 0.31f + sin(ms / 700f) * u; val bw = 62 * u; val bh = 40 * u
    drawPath(Path().apply { moveTo(w / 2 - 8 * u, cy + bh / 2 - u); lineTo(w / 2 - 12 * u, cy + bh / 2 + 9 * u); lineTo(w / 2 + 6 * u, cy + bh / 2 - u); close() }, Color.White)
    drawRoundRect(Color.White, Offset(w / 2 - bw / 2, cy - bh / 2), Size(bw, bh), CornerRadius(12 * u))
    pens.bold.draw(this, "?", w / 2, cy, 34 * u, Color(0xFF5B2BD9))
    val cw = minOf(w * 0.42f, 58 * u); val ch = 14 * u
    listOf(Color(0xFFE8456B), Color(0xFF2F7DE8), Color(0xFFD98A10), Color(0xFF17996B)).forEachIndexed { i, c ->
        val x = w / 2 + (if (i % 2 == 0) -cw - 2 * u else 2 * u); val y = h * 0.64f + i / 2 * 17 * u; val lit = (ms / 900 % 4).toInt() == i
        drawRoundRect(c, Offset(x, y), Size(cw, ch), CornerRadius(4 * u)); if (lit) drawRoundRect(Color.White, Offset(x, y), Size(cw, ch), CornerRadius(4 * u), style = Stroke(1.2f * u))
        pens.bold.draw(this, "ABCD".substring(i, i + 1), x + 8 * u, y + ch / 2, 9 * u, Color.White)
        drawRoundRect(Color(0x66FFFFFF), Offset(x + 16 * u, y + 5.5f * u), Size(cw - 24 * u, 3 * u), CornerRadius(1.5f * u))
    }
}

/** Boğaz: gökyüzü, tepeler, cami, kule, köprü ve iki zar. */
private fun DrawScope.polyArt(pens: Pens, clock: LongState) {
    val w = size.width; val h = size.height; val u = h / 100f; val g = h * 0.80f
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0C3A55), Color(0xFF1D7288))))
    drawCircle(Color(0xFFFFCB47), 9 * u, Offset(w * 0.80f, h * 0.22f))
    val hill = Color(0xFF155A72); drawOval(hill, Offset(-w * 0.1f, g - 26 * u), Size(w * 0.7f, 60 * u)); drawOval(hill, Offset(w * 0.45f, g - 20 * u), Size(w * 0.75f, 50 * u))
    val ink = Color(0xFF082B40)
    fun box(x: Float, top: Float, bw: Float) = drawRect(ink, Offset(x, g - top * u), Size(bw * u, top * u))
    fun cap(cx: Float, base: Float, tip: Float, half: Float) = drawPath(Path().apply { moveTo(cx - half * u, g - base * u); lineTo(cx, g - tip * u); lineTo(cx + half * u, g - base * u); close() }, ink)
    val c = w * 0.2f
    box(c - 18 * u, 12f, 36f); drawArc(ink, 180f, 180f, true, Offset(c - 14 * u, g - 25 * u), Size(28 * u, 28 * u)); drawArc(ink, 180f, 180f, true, Offset(c - 8 * u, g - 33 * u), Size(16 * u, 20 * u))
    for (x in listOf(-23f, 20f)) { box(c + x * u, 42f, 3f); cap(c + (x + 1.5f) * u, 42f, 49f, 1.5f) }
    val k = w * 0.43f; box(k - 4 * u, 30f, 8f); box(k - 5.5f * u, 32f, 11f); cap(k, 32f, 46f, 6f)
    val l = w * 0.58f; val r = w * 0.93f; box(l, 40f, 2.4f); box(r, 40f, 2.4f); drawRect(ink, Offset(w * 0.48f, g - 7 * u), Size(w, 2.4f * u))
    drawPath(Path().apply { moveTo(w * 0.48f, g - 6 * u); lineTo(l + u, g - 39 * u); quadraticTo((l + r) / 2, g + 14 * u, r + u, g - 39 * u); lineTo(w * 1.03f, g - 10 * u) }, ink, style = Stroke(1.4f * u))
    drawRect(Color(0xFF2391A0), Offset(0f, g), Size(w, h - g))
    for ((i, x) in listOf(0.1f, 0.35f, 0.62f, 0.85f).withIndex()) drawRect(Color.White.copy(alpha = 0.22f), Offset(w * x + sin(clock.longValue / 900f + i) * 4 * u, g + (4 + i % 2 * 7) * u), Size(12 * u, 0.8f * u))
    fun die(cx: Float, cy: Float, a: Float, dots: List<Pair<Int, Int>>) = rotate(a, Offset(cx, cy)) {
        val q = 22 * u; drawRoundRect(Color(0xFFC9BDA4), Offset(cx - q / 2, cy - q / 2 + 1.4f * u), Size(q, q), CornerRadius(5 * u)); drawRoundRect(Color(0xFFFFFDF6), Offset(cx - q / 2, cy - q / 2), Size(q, q), CornerRadius(5 * u))
        for ((x, y) in dots) drawCircle(Color(0xFF17263A), 2.1f * u, Offset(cx + x * 6 * u, cy + y * 6 * u))
    }
    die(w * 0.44f, h * 0.24f, -12f, listOf(-1 to -1, 1 to -1, -1 to 0, 1 to 0, -1 to 1, 1 to 1)); die(w * 0.60f, h * 0.28f, 14f, listOf(-1 to -1, 1 to -1, 0 to 0, -1 to 1, 1 to 1))
}
