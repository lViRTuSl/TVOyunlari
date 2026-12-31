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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.virtus.tombala.AppModel
import com.virtus.tombala.kart.BatakActivity
import com.virtus.tombala.kart.PisActivity
import com.virtus.tombala.okey.OkeyActivity
import com.virtus.tombala.poly.Json
import com.virtus.tombala.poly.Online
import com.virtus.tombala.poly.OnlineRoom
import com.virtus.tombala.poly.PolyActivity
import com.virtus.tombala.poly.PolyHost
import com.virtus.tombala.poly.isTv
import com.virtus.tombala.quiz.QuizActivity
import com.virtus.tombala.scrub.ScrubActivity
import com.virtus.tombala.scrub.ScrubEnglishActivity
import com.virtus.tombala.tabu.TabuActivity
import com.virtus.tombala.uno.UnoActivity
import kotlin.math.sin

/** Başka evin tombalasını izler; kopunca oyun koduyla yeniden bulunur. */
private fun watchTombala(m: AppModel, c: android.content.Context, r: OnlineRoom, first: String) {
    var q = first; var n = 0
    m.watch("Tombala, " + r.name.ifEmpty { "televizyon" }, { pin -> Json.write(mapOf("t" to "hello", "dev" to PolyHost.dev(c), "name" to Online.name(c), "pin" to pin)) }) {
        if (n++ > 0 && r.kod.isNotEmpty()) runCatching { kotlinx.coroutines.runBlocking { Online.byCode(c, r.kod) } }.getOrNull()?.let { if (it.second.isNotEmpty()) q = it.second }
        Online.watch(c, q)
    }
}

/** Uygulamanın girişi: önce oyun seçilir. Tombala bu ekranda, ötekiler kendi ekranında açılır. */
@Composable
fun Root(m: AppModel) {
    val activity = LocalContext.current as Activity
    val tv = remember { isTv(activity) }
    var tombala by rememberSaveable { mutableStateOf(false) }; var online by rememberSaveable { mutableStateOf(false) }
    // Tombala yatay oynanır; seçim ekranı telefonda dik de durabilir
    LaunchedEffect(tombala) { activity.requestedOrientation = if (tombala || tv) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    // Davet bağlantısıyla açıldı
    LaunchedEffect(m.call) { if (m.call != null && !tombala) online = true }
    // Tombala açıkken başka evden kodla izlenebilir
    LaunchedEffect(tombala) { if (tombala && Online.ready) m.goOnline(Online.spec(activity, "tombala"), Online.name(activity)) }
    if (tombala) return App(m) { m.onStop(); if (m.watching != null) m.unwatch(); m.offline(); tombala = false }
    CompositionLocalProvider(LocalTheme provides Themes.NEON) {
        VirtualScreen(portrait = true) { w, h ->
            val update = m.updater.state; var exit by remember { mutableStateOf(false) }
            var guide by rememberSaveable { mutableIntStateOf(-1) }; var last by remember { mutableIntStateOf(-1) }
            if (guide == DOWNLOAD_APP) return@VirtualScreen DownloadScreen(w, h) { last = guide; guide = -1 }
            if (guide >= 0) return@VirtualScreen GuideScreen(Guides.ALL[guide], w, h) { last = guide; guide = -1 }
            // Oyuna katılma: kod, karekod ve açık oyunlar. Oyun bitince bu listeye dönülür
            if (online) return@VirtualScreen OnlineScreen(w, h, m.call, { m.call = null }, { online = false }, { activity.startActivity(it) }) { r, q ->
                if (r.game == "tombala") { watchTombala(m, activity.applicationContext, r, q); tombala = true } else activity.startActivity(Online.open(activity, r, q))
            }
            BackHandler { exit = !exit }
            val first = rememberFocus(update == null, exit)
            // Kılavuz kapanınca kumanda açıldığı düğmeye döner
            val back = remember { FocusRequester() }; LaunchedEffect(Unit) { if (last >= 0) runCatching { back.requestFocus() } }
            PickerView(w, h, rememberClock(Unit), m.canResume, update == null && !exit, first, { guide = it }, last, back, { online = true }) { i ->
                val screen = GAMES[i].screen; if (screen == null) tombala = true else activity.startActivity(Intent(activity, screen))
            }
            if (update != null) UpdateDialog(update, m.updater::start, m.updater::later)
            if (exit) ExitQuestion("Uygulama kapanacak.", "Hayır, kal", first, { exit = false }) { exit = false; activity.finish() }
        }
    }
}

/** Seçim ekranındaki oyun; sırası [Guides.ALL] ile aynıdır. [screen] null ise tombaladır, bu ekranda açılır. Yeni oyun buraya ve Guides.ALL'a eklenir, dizilim kendiliğinden uyar. */
internal class GameEntry(val title: String, val info: String, val screen: Class<out Activity>?, /** Ağdaki ve sunucudaki adı. */ val online: String?, val art: DrawScope.(Pens, LongState) -> Unit)
internal val GAMES = listOf(
    GameEntry("Tombala", "20 kişiye kadar, tek ekranda", null, "tombala") { p, c -> tombalaArt(p, c) },
    GameEntry("MultiPoly", "İstanbul'da al, sat, kirala", PolyActivity::class.java, "poly") { p, c -> polyArt(p, c) },
    GameEntry("Çok Bilmiş", "14 bin soruluk bilgi yarışması", QuizActivity::class.java, "bilgi") { p, c -> quizArt(p, c) },
    GameEntry("TVuno", "Renk ve sayı eşle, kartını bitir", UnoActivity::class.java, "uno") { p, c -> unoArt(p, c) },
    GameEntry("Okey", "Okey ve 101, tek başına da oynanır", OkeyActivity::class.java, "okey") { p, c -> okeyArt(p, c) },
    GameEntry("Batak", "İhale, koz ve 7 tür, tek başına da", BatakActivity::class.java, "batak") { p, c -> batakArt(p, c) },
    GameEntry("Pis Yedili", "Yediyi yapıştır, kartını bitir", PisActivity::class.java, "pis") { p, c -> pisArt(p, c) },
    GameEntry("TabuTV", "Yasak kelimeyi söylemeden anlat", TabuActivity::class.java, "tabu") { p, c -> tabuArt(p, c) },
    GameEntry("scrubTV", "Harflerle kelime kur, puan topla", ScrubActivity::class.java, "scrub") { p, c -> scrubArt(p, c, false) },
    GameEntry("scrubTV English", "Oynarken İngilizce öğren, A1-C2", ScrubEnglishActivity::class.java, "scrub-en") { p, c -> scrubArt(p, c, true) },
)

/** Kılavuzların ardından gelen sıra: uygulamayı indirme ekranı. */
val DOWNLOAD_APP = Guides.ALL.size

/** [onGuide]: "Nasıl oynanır" düğmeleri, sıra [Guides.ALL] ile aynı. [last]: en son kapanan kılavuz, düğmesi [back] ile odaklanır. */
@Composable
fun PickerView(w: Float, h: Float, clock: LongState, resume: Boolean, active: Boolean, focus: FocusRequester?, onGuide: (Int) -> Unit = {}, last: Int = -1, back: FocusRequester? = null, onOnline: (() -> Unit)? = null, onGame: (Int) -> Unit) {
    val t = LocalTheme.current; val tall = h > w
    Backdrop(clock)
    Column(Modifier.fillMaxSize().padding(50.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        val n = GAMES.size; val cols = if (tall) 2 else (n + 1) / 2; val rows = (n + cols - 1) / cols; val gap = if (tall) 30f else 24f
        @Composable fun guide(w: Float) = TvButton("Uygulama kılavuzu", { onGuide(Guides.ALL.lastIndex) }, Modifier.width(w.dp), active = active, height = 80.dp, size = 36f, requester = if (last == Guides.ALL.lastIndex) back else null)
        if (tall) {
            Label("TV Oyunları", 46f, t.accent2, align = TextAlign.Center)
            Label("Hangi oyunu oynayalım?", 76f, t.text, align = TextAlign.Center)
            if (onOnline != null) { Spacer(Modifier.height(20.dp)); TvButton("Oyuna katıl", onOnline, Modifier.width(minOf(w - 130f, 1040f).dp), true, active = active, height = 92.dp, size = 42f) }
        } else Row(Modifier.width((w - 100f).dp), Arrangement.spacedBy(30.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Label("TV Oyunları", 42f, t.accent2); Label("Hangi oyunu oynayalım?", 80f, t.text); Spacer(Modifier.height(16.dp)); Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { if (onOnline != null) TvButton("Oyuna katıl", onOnline, Modifier.width(420.dp), true, active = active, height = 80.dp, size = 40f); guide(420f) } }
            DownloadCard(236f, active, if (last == DOWNLOAD_APP) back else null) { onGuide(DOWNLOAD_APP) }
        }
        Spacer(Modifier.height((if (tall) 30 else 24).dp))
        // Yatayda iki sıra, dikte ikişerli sıralar; kart boyu oyun sayısına göre küçülür
        val cw = if (tall) minOf((w - 130f) / 2, 560f) else minOf(560f, (w - 100f - gap * (cols - 1)) / cols)
        val ch = (if (tall) minOf((h - (if (onOnline != null) 542f else 430f) - gap * (rows - 1)) / rows, 680f) else (h - 392f - gap * (rows - 1)) / rows) - 80f
        GAMES.withIndex().chunked(cols).forEachIndexed { r, line ->
            if (r > 0) Spacer(Modifier.height(gap.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(gap.dp)) {
                for ((i, g) in line) Column {
                    GameCard(cw, ch, g.title, if (i == 0 && resume) "Yarım kalan oyunun duruyor" else g.info, active, if (i == 0) focus else null, clock, { onGame(i) }) { g.art(this, it, clock) }
                    Spacer(Modifier.height(14.dp))
                    TvButton("Nasıl oynanır", { onGuide(i) }, Modifier.width(cw.dp), active = active, height = 66.dp, size = 32f, requester = if (i == last) back else null)
                }
            }
        }
        if (tall) {
            Spacer(Modifier.height(28.dp))
            // Dik telefonda uygulama zaten kurulu: kod, başkasına okutmak için düğmenin arkasında
            Row(horizontalArrangement = Arrangement.spacedBy(30.dp)) { guide(minOf(cw, 520f)); TvButton("Uygulamayı indir", { onGuide(DOWNLOAD_APP) }, Modifier.width(minOf(cw, 520f).dp), active = active, height = 80.dp, size = 36f, requester = if (last == DOWNLOAD_APP) back else null) }
        }
    }
}

@Composable
private fun GameCard(w: Float, h: Float, title: String, info: String, active: Boolean, focus: FocusRequester?, clock: LongState, onClick: () -> Unit, art: DrawScope.(Pens) -> Unit) {
    val t = LocalTheme.current; val pens = LocalPens.current; val slim = h < 420f; val foot = if (slim) 128f else 222f
    Focusable(onClick, Modifier.size(w.dp, h.dp), active, 44f, grow = 1.04f, requester = focus) {
        Box(Modifier.fillMaxSize().panel(t.panel, t.panelLine, 44f, 3f)) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.size(w.dp, (h - foot).dp).drawBehind {
                    val r = 44 * density; val p = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(Offset.Zero, size), CornerRadius(r), CornerRadius(r), CornerRadius.Zero, CornerRadius.Zero)) }
                    clipPath(p) { art(pens) }
                })
                Spacer(Modifier.height((if (slim) 12 else 30).dp))
                Label(title, if (slim) 50f else 70f, t.text)
                Label(info, if (slim) 26f else 34f, t.textDim, Modifier.width((w - (if (slim) 24f else 60f)).dp).padding(top = 4.dp), bold = false, align = TextAlign.Center, lines = if (slim) 1 else 2)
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
    val w = size.width; val h = size.height; val u = minOf(h / 100f, w / 128f); val ms = clock.longValue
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

/** Çuha üstünde dört okey taşı ve ıstaka. */
private fun DrawScope.okeyArt(pens: Pens, clock: LongState) {
    val w = size.width; val h = size.height; val u = minOf(h / 100f, w / 116f); val ms = clock.longValue; val cx = w / 2
    drawRect(Brush.radialGradient(listOf(Color(0xFF239A66), Color(0xFF0C4530)), Offset(cx, h * 0.4f), maxOf(w, h) * 0.8f)); drawCircle(Color(0x18FFFFFF), 58 * u, Offset(cx, h * 0.42f), style = Stroke(1.2f * u))
    listOf(1 to 9, 2 to 10, 0 to 11, 3 to 1).forEachIndexed { i, (c, n) ->
        val tw = 25 * u; val x = cx + (i - 1.5f) * 27.5f * u; val y = h * 0.44f + kotlin.math.abs(i - 1.5f) * 4 * u + sin(ms / 700f + i * 0.9f) * 1.4f * u
        rotate((i - 1.5f) * 6f, Offset(x, y)) { translate(x - tw / 2, y - tw * 0.68f) { okeyTile(c, n, tw, pens) } }
    }
    drawRoundRect(Color(0x55000000), Offset(cx - 60 * u, h * 0.745f), Size(120 * u, 15 * u), CornerRadius(4 * u))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFB87443), Color(0xFF6B3819)), h * 0.72f, h * 0.72f + 15 * u), Offset(cx - 60 * u, h * 0.72f), Size(120 * u, 15 * u), CornerRadius(4 * u))
}

/** Çuha üstünde koz papazı, ası ve yelpaze. */
private fun DrawScope.batakArt(pens: Pens, clock: LongState) {
    val w = size.width; val h = size.height; val u = minOf(h / 100f, w / 128f); val ms = clock.longValue; val cx = w / 2
    drawRect(Brush.radialGradient(listOf(Color(0xFF1F8A5B), Color(0xFF0A3324)), Offset(cx, h * 0.45f), maxOf(w, h) * 0.8f)); drawCircle(Color(0x40F2C450), 60 * u, Offset(cx, h * 0.5f), style = Stroke(1.2f * u))
    listOf(3 to 10, 1 to 13, 0 to 14, 2 to 12, 1 to 11).forEachIndexed { i, (s, r) -> rotate((i - 2) * 15f + sin(ms / 900f + i * 0.5f) * 1.6f, Offset(cx, h * 0.5f + 78 * u)) { translate(cx - 18 * u, h * 0.5f - 27 * u) { playingCard(s, r, 36 * u, pens) } } }
}

/** Üst üste yedilerin altında çekilen kartlar. */
private fun DrawScope.pisArt(pens: Pens, clock: LongState) {
    val w = size.width; val h = size.height; val u = minOf(h / 100f, w / 128f); val ms = clock.longValue; val cx = w / 2; val cy = h * 0.5f
    drawRect(Brush.linearGradient(listOf(Color(0xFF8E2B5E), Color(0xFF2B1040)), Offset.Zero, Offset(w, h))); drawCircle(Color(0x18FFFFFF), 58 * u, Offset(cx, cy))
    listOf(Triple(2, -30f, -20f), Triple(3, -10f, -7f), Triple(1, 10f, 7f), Triple(0, 30f, 20f)).forEachIndexed { i, (s, x, a) -> val y = cy + sin(ms / 600f + i * 0.9f) * 1.8f * u; rotate(a, Offset(cx + x * u, y)) { translate(cx + x * u - 19 * u, y - 28 * u) { playingCard(s, 7, 38 * u, pens) } } }
    val r = 13 * u + sin(ms / 260f) * 0.6f * u; val c = Offset(cx + 47 * u, cy - 27 * u); drawCircle(Color.White, r * 1.12f, c); drawCircle(Color(0xFFE3303C), r, c); pens.bold.draw(this, "+3", c.x, c.y, 13 * u, Color.White)
}

/** Konuşma balonu, yasak işaretli kart ve düdük. */
private fun DrawScope.tabuArt(pens: Pens, clock: LongState) {
    val w = size.width; val h = size.height; val u = minOf(h / 100f, w / 110f); val ms = clock.longValue; val cx = w / 2; val cy = h * 0.52f; val red = Color(0xFFE5293E)
    drawRect(Brush.linearGradient(listOf(Color(0xFFE8552E), Color(0xFF7A2FA8), Color(0xFF1787D8)), Offset.Zero, Offset(w, h)))
    for (i in 0 until 9) rotate(i * 40f + ms / 90f, Offset(cx, cy)) { drawPath(Path().apply { moveTo(cx, cy); lineTo(cx - 14 * u, cy - 140 * u); lineTo(cx + 14 * u, cy - 140 * u); close() }, Color(0x14FFFFFF)) }
    fun bubble(x: Float, y: Float, bw: Float, bh: Float, tail: Float, t: String, c: Color) {
        drawPath(Path().apply { moveTo(x + tail * u, y + bh / 2 * u - u); lineTo(x + tail * 1.7f * u, y + (bh / 2 + 9) * u); lineTo(x + tail * 0.2f * u, y + bh / 2 * u - u); close() }, Color.White)
        drawRoundRect(Color.White, Offset(x - bw / 2 * u, y - bh / 2 * u), Size(bw * u, bh * u), CornerRadius(8 * u)); pens.bold.draw(this, t, x, y, 15 * u, c)
    }
    rotate(-6f + sin(ms / 800f) * 2f, Offset(cx, cy)) {
        val cw = 42 * u; val ch = 58 * u; val o = Offset(cx - cw / 2, cy - ch / 2 + 6 * u)
        drawRoundRect(Color(0x55000000), Offset(o.x + u, o.y + 1.6f * u), Size(cw, ch), CornerRadius(6 * u)); drawRoundRect(Color(0xFFFFFDF6), o, Size(cw, ch), CornerRadius(6 * u))
        drawRoundRect(Color(0xFF7A3BE0), Offset(o.x + 2 * u, o.y + 2 * u), Size(cw - 4 * u, 17 * u), CornerRadius(4.5f * u)); drawRoundRect(Color.White, Offset(o.x + 9 * u, o.y + 8.5f * u), Size(cw - 18 * u, 4 * u), CornerRadius(2 * u))
        for (i in 0 until 4) { val y = o.y + (25 + i * 8) * u; drawCircle(red, 2 * u, Offset(o.x + 6.5f * u, y), style = Stroke(1.1f * u)); drawLine(red, Offset(o.x + 5.2f * u, y - 1.3f * u), Offset(o.x + 7.8f * u, y + 1.3f * u), 1.1f * u); drawRoundRect(Color(0xFFD9CFEF), Offset(o.x + 12 * u, y - 1.6f * u), Size((22 - i * 3 % 5 * 2) * u, 3.2f * u), CornerRadius(1.6f * u)) }
    }
    bubble(cx - 33 * u, cy - 28 * u + sin(ms / 500f) * u, 27f, 21f, 6f, "?!", Color(0xFFE8552E)); bubble(cx + 34 * u, cy - 18 * u - sin(ms / 500f) * u, 25f, 19f, -6f, "…", Color(0xFF1787D8))
    val r = 13 * u + sin(ms / 260f) * 0.5f * u; val c = Offset(cx + 27 * u, cy + 24 * u); drawCircle(Color.White, r * 1.25f, c); drawCircle(red, r * 0.85f, c, style = Stroke(r * 0.3f)); drawLine(red, Offset(c.x - r * 0.55f, c.y - r * 0.55f), Offset(c.x + r * 0.55f, c.y + r * 0.55f), r * 0.3f)
}

/** Tahta parçası üstünde harf taşlarıyla kurulmuş iki kelime; [en] İngilizce öğreten sürüm. */
private fun DrawScope.scrubArt(pens: Pens, clock: LongState, en: Boolean) {
    val w = size.width; val h = size.height; val u = minOf(h / 100f, w / 176f); val ms = clock.longValue; val q = 25 * u; val x0 = w / 2 - 3.5f * q; val y0 = h / 2 - 1.5f * q
    drawRect(Brush.linearGradient(if (en) listOf(Color(0xFF0E7C86), Color(0xFF1D3F9E)) else listOf(Color(0xFFB02A8E), Color(0xFF3A1690)), Offset.Zero, Offset(w, h)))
    val hot = mapOf(0 to Color(0xFFFF6A3D), 6 to Color(0xFF6D45FF), 9 to Color(0xFF1F8FE0), 14 to Color(0xFFE0399B), 20 to Color(0xFF1F8FE0), 17 to Color(0xFFE0399B))
    for (r in -1..3) for (c in -1..7) drawRoundRect(if (r in 0..2 && c in 0..6) hot[r * 7 + c] ?: Color(0x3A000000) else Color(0x24000000), Offset(x0 + c * q + u, y0 + r * q + u), Size(q - 2 * u, q - 2 * u), CornerRadius(4 * u))
    fun tile(r: Int, c: Int, t: String, v: Int, gold: Boolean, i: Int) {
        val s = q - 2.4f * u; val o = Offset(x0 + c * q + 1.2f * u, y0 + r * q + 1.2f * u + minOf(0f, sin(ms / 420f - i * 0.7f)) * 2.6f * u)
        scrubTile(t, v, gold, s, o, pens)
    }
    val a = if (en) listOf("L" to 1, "E" to 1, "A" to 1, "R" to 1, "N" to 1) else listOf("K" to 1, "E" to 1, "L" to 1, "İ" to 1, "M" to 2, "E" to 1)
    a.forEachIndexed { i, (t, v) -> tile(1, i + (if (en) 1 else 0), t, v, false, i) }
    if (en) { tile(0, 5, "O", 1, true, 6); tile(2, 5, "W", 4, true, 7) } else { tile(0, 4, "U", 3, true, 6); tile(2, 4, "U", 3, true, 7) }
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
