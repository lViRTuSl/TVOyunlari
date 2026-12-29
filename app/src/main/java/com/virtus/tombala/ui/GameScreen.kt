package com.virtus.tombala.ui

import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.virtus.tombala.AppModel
import com.virtus.tombala.DrawAnim
import com.virtus.tombala.Screen
import com.virtus.tombala.Settings
import com.virtus.tombala.engine.Game
import com.virtus.tombala.engine.Goal
import com.virtus.tombala.engine.Mode
import com.virtus.tombala.engine.Roster
import com.virtus.tombala.engine.standings
import com.virtus.tombala.namesText
import com.virtus.tombala.scene.Concept
import com.virtus.tombala.scene.HeatEffect
import com.virtus.tombala.scene.StageState
import com.virtus.tombala.scene.confetti
import com.virtus.tombala.scene.heatById
import com.virtus.tombala.scene.NoHeat
import androidx.compose.ui.zIndex
import kotlin.math.sin

@Composable
fun GameScreen(m: AppModel, w: Float, h: Float) {
    val g = m.game ?: return
    val n = m.roster.players.size
    val board = remember(n, w, h, g.mode) { boardLayout(n, w, h, g.mode) }
    SideEffect { m.slotOf = { board.slots[it] } }
    var menu by remember { mutableStateOf(false) }
    var auto by remember { mutableStateOf(false) }
    val partyOn = m.party != null
    // Çıkış sorusu; değeri, soru açılmadan önce otomatik çekilişin sürüp sürmediği
    var exit by remember { mutableStateOf<Boolean?>(null) }
    var exitJoke by remember { mutableStateOf<String?>(null) }
    val asked = exit != null && !partyOn
    val main = rememberFocus(menu, auto, asked, partyOn, m.results, m.knocks.isEmpty())
    fun stay() { if (exit == true && !m.running) m.mainButton(); exit = null }
    LaunchedEffect(m.results) { if (m.results) { menu = false; auto = false } }
    // Çekiliş saati: top kartlara konduktan sonra kısa bir an daha işler, sonra kare istemeyi bırakır.
    val anim = m.anim
    var settled by remember(anim?.id) { mutableStateOf(false) }
    val clock = rememberClock(anim?.id, anim != null && !settled)
    if (anim != null) LaunchedEffect(anim.id) { kotlinx.coroutines.delay(anim.timing.total + 900L); settled = true }

    val far = m.watching != null
    BackHandler(!far) {
        when {
            exit != null -> stay()
            menu -> menu = false
            auto -> auto = false
            else -> { exit = m.running; exitJoke = if (m.results) null else m.exitJoke(); m.pause(); if (partyOn) m.skipParty() }
        }
    }
    Box(Modifier.fillMaxSize().onPreviewKeyEvent { e ->
        if (far) false else if (partyOn && (e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter)) { if (e.type == KeyEventType.KeyDown) m.skipParty(); true }
        else if (e.type != KeyEventType.KeyDown) false
        else if (e.key == Key.MediaPlayPause || e.key == Key.MediaPlay || e.key == Key.MediaPause) { m.mainButton(); true }
        else false
    }) {
        GameView(m.roster, g, anim, m.busy, clock, m.concept, heatById(m.settings.heat), board, w, h, if (asked || menu || auto || m.results) null else m.joke) {
            if (far) Label("${m.watching} · canlı izliyorsun", 34f, LocalTheme.current.textDim, bold = false) else Controls(m.settings.interval, m.running, main, !menu && !auto && !asked && !m.results, partyOn, m::mainButton, { if (!menu && !asked) auto = true }) { m.pause(); menu = true }
        }
        m.party?.let { p ->
            val pc = rememberClock(p.id)
            m.concept.party.Show(p, { pc.longValue }, w, h)
        }
        if (m.results) Results(m.roster, g, w, h, main, { if (!far) m.replay() }, { if (!far) m.openRoster() }, !asked && !far, m.endJoke) { if (!far) m.go(Screen.HOME) }
        if (auto && !partyOn && !m.results) AutoOptions(m.settings.interval, main) { auto = false; m.setInterval(it) }
        if (menu && !partyOn && !m.results) GameMenu(main, { menu = false; if (m.settings.auto) m.mainButton() }, { menu = false; m.replay() }, { m.openRoster() }, { m.go(Screen.HOME) })
        if (asked) ExitQuestion(
            if (m.results) "Ana ekrana dönülecek." else "Oyun saklanır, ana ekrandan kaldığın yerden sürer.",
            if (m.results) "Hayır, kal" else "Hayır, oyunda kal", main, ::stay, exitJoke,
        ) { exit = null; m.go(Screen.HOME) }
    }
}

/** [onMain] tek basış, [onAuto] basılı tutma. */
@Composable
fun Controls(interval: Int, running: Boolean, focus: FocusRequester, active: Boolean, party: Boolean, onMain: () -> Unit, onAuto: () -> Unit, onMenu: () -> Unit) {
    val t = LocalTheme.current; val auto = interval > 0
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        TvButton(if (!auto) "Çekiliş yap" else if (running) "Duraklat" else "Devam et", onMain, Modifier.width(250.dp), true, active = active, requester = focus, height = 72.dp, onLong = onAuto)
        Column(Modifier.width(196.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label(if (auto) "$interval saniyede bir" else "Otomatik için", 25f, if (auto) t.text else t.textDim, bold = auto)
            Label(if (auto) "değiştir: basılı tut" else "OK'e basılı tut", 23f, t.textDim, bold = false)
        }
        TvButton("Menü", onMenu, Modifier.width(146.dp), active = active && !party, height = 72.dp)
    }
}

/** "Çekiliş yap" basılı tutulunca açılan seçenekler. */
@Composable
fun AutoOptions(interval: Int, focus: FocusRequester, onPick: (Int) -> Unit) = Dialog("Otomatik çekiliş") {
    val start = if (interval > 0) interval else 10
    for (s in Settings.INTERVALS.filter { it > 0 }) {
        TvButton("$s saniyede bir", { onPick(s) }, Modifier.width(660.dp), s == interval, height = 88.dp, size = 38f, requester = if (s == start) focus else null)
        Spacer(Modifier.height(20.dp))
    }
    TvButton("Elle çekiliş", { onPick(0) }, Modifier.width(660.dp), interval == 0, height = 88.dp, size = 38f)
}

@Composable
private fun GameMenu(focus: FocusRequester, onResume: () -> Unit, onReplay: () -> Unit, onRoster: () -> Unit, onHome: () -> Unit) {
    Dialog("Oyun durdu") {
        val b = Modifier.width(660.dp)
        TvButton("Devam et", onResume, b, true, height = 88.dp, size = 40f, requester = focus)
        Spacer(Modifier.height(20.dp))
        TvButton("Yeniden çekiliş, yeni kartlar", onReplay, b, height = 88.dp, size = 38f)
        Spacer(Modifier.height(20.dp))
        TvButton("Oyuncuları değiştir", onRoster, b, height = 88.dp, size = 38f)
        Spacer(Modifier.height(20.dp))
        TvButton("Ana ekran", onHome, b, height = 88.dp, size = 38f)
    }
}

/** Oyun tahtası. Durumu dışarıdan alır, böylece istenen herhangi bir an tek kare olarak çizilebilir. */
@Composable
fun GameView(
    roster: Roster, g: Game, anim: DrawAnim?, busy: Boolean, clock: LongState, concept: Concept, heat: HeatEffect,
    board: Board, w: Float, h: Float, joke: String? = null, controls: @Composable () -> Unit,
) {
    val ambient = rememberClock(concept.id, concept.ambient != null, 40)
    Backdrop(if (concept.ambient != null) ambient else null, concept.ambient)
    Box(Modifier.fillMaxSize()) {
        // Kartlar
        for (i in roster.players.indices) {
            val s = board.slots[i]
            val look = remember(roster, g, i) { AppModel.lookOf(roster, g, i) }
            val level = g.distance(i)?.let { if (it == 1) 2 else if (it == 2) 1 else 0 } ?: 0
            HotCard(look, s, level, heat, i)
        }
        // Orta alan. Çok geniş orta alanda (bingo) sahne solda, tablo ve tuşlar sağda durur.
        val full = board.center
        val split = full.w / full.h > 2.4f
        val c = if (split) Area(full.x + full.w * 0.5f, full.y, full.w * 0.5f, full.h) else full
        val wide = c.w / c.h > 1.2f
        val items = remember(roster, g) { awardItems(roster, g) }
        val boxes = remember(items, c) { AwardBoxes(items.map { it.names.size }, roster.players.size, c.w - 12, c.h > 900) }
        val stripH = boxes.height
        val gridCols = if (split) 15 else if (g.mode == Mode.BINGO) (if (wide) 15 else 10).let { if (g.mode.max % it == 0) it else 15 } else if (wide) 15 else 10
        val gridRows = g.mode.max / gridCols
        val cell = minOf((c.w - 40) / gridCols, if (split) 58f else if (!wide) 40f else if (c.h - stripH < 560f) 30f else 36f, 66f)
        val gridH = gridRows * cell
        val ctlH = 84f
        val rest = c.h - stripH - gridH - ctlH - 26
        val stage = if (split) Area(full.x, full.y + 14, full.w * 0.5f, full.h - 20) else Area(c.x + 6, c.y + stripH + 6, c.w - 12, rest)
        val gridY = if (split) c.y + stripH + 6 + rest / 2 else stage.bottom + 6
        AwardStrip(items, boxes, Modifier.place(Area(c.x + 6, c.y, c.w - 12, stripH)))
        val history = remember(g, anim) {
            val cur = anim?.number
            g.lastNumbers(7).let { l -> if (cur != null && l.firstOrNull() == cur) l.drop(1) else if (cur == null) l.drop(1) else l }.take(6)
        }
        concept.scene.Stage(
            StageState(g.mode, anim?.number ?: g.last, history, g.order.size - g.drawnCount, anim?.timing ?: concept.scene.timing, { clock.longValue }, anim?.id ?: 0, busy, anim?.gag, anim?.again == true),
            Modifier.place(stage),
        )
        NumberBoard(g, gridCols, Modifier.place(Area(c.x + 6, gridY, c.w - 12, gridH)))
        Box(Modifier.place(Area(c.x, c.bottom - ctlH, c.w, ctlH)), Alignment.Center) { controls() }
        if (joke != null) JokeBubble(joke, Area(c.x + 10, gridY - 10, c.w - 20, gridH + 20))
        // Topun kartlara uçuşu ve göze konuşu
        if (anim != null) FlyLayer(roster, anim, clock, concept, stage, board, g.mode)
    }
}

@Composable
fun HotCard(look: CardLook, s: Area, heatLevel: Int, heat: HeatEffect, seed: Int) {
    val level = if (heat === NoHeat) 0 else heatLevel
    val clock = rememberClock(level > 0, level > 0, 30)
    val colors = CARD_COLORS[look.color]
    Box(Modifier.zIndex(level.toFloat()).place(s).graphicsLayer {
        if (level > 0) { val k = heat.scale(level, clock.longValue + seed * 77); scaleX = k; scaleY = k; val o = heat.shake(level, clock.longValue + seed * 77); translationX = o.x * density; translationY = o.y * density }
    }) {
        CardFace(look, Modifier.fillMaxSize())
        if (level > 0) Spacer(Modifier.fillMaxSize().drawBehind {
            val d = density
            drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
            with(heat) { paint(level, s.w, s.h, clock.longValue, colors, seed) }
            drawContext.canvas.restore()
        })
    }
}

@Composable
private fun FlyLayer(roster: Roster, anim: DrawAnim, clock: LongState, concept: Concept, stage: Area, board: Board, mode: Mode) {
    val pens = LocalPens.current
    val targets = remember(anim.id, board) {
        anim.hits.map { i ->
            val s = board.slots[i]; val b = CardGeometry(s.w, s.h, mode).cell(roster.players[i].card.indexOf(anim.number))
            Area(s.x + b.x, s.y + b.y, b.w, b.h)
        }
    }
    val spot = remember(stage) { concept.scene.ballSpot(stage.w, stage.h).let { (o, r) -> Offset(stage.x + o.x, stage.y + o.y) to r } }
    Spacer(Modifier.fillMaxSize().drawBehind {
        val t = clock.longValue; val tm = anim.timing
        val u = (t - tm.flyAt) / tm.fly.toFloat()
        if (u <= 0f || t > tm.total + 700) return@drawBehind
        val d = density; val col = ballColor(anim.number, mode.max)
        drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
        // Toplar art arda kalkar; kaç karta giderse gitsin hepsi u = 1'de yerine varmış olur
        val lag = minOf(0.05f, 0.4f / (targets.size - 1).coerceAtLeast(1))
        targets.forEachIndexed { k, b ->
            val v = ((u - k * lag) / (1 - lag * (targets.size - 1))).coerceIn(0f, 1f)
            val r1 = minOf(b.w, b.h) * 0.62f
            if (u < 1f) {
                val e = ease(v)
                val (o, r0) = spot
                val lift = -140f * sin(e * Math.PI.toFloat())
                for (q in 3 downTo 1) {
                    val e2 = ease((v - q * 0.05f).coerceAtLeast(0f))
                    drawCircle(col.copy(alpha = 0.16f), mix(r0 * 0.6f, r1, e2), Offset(mix(o.x, b.cx, e2), mix(o.y, b.cy, e2) - 140f * sin(e2 * Math.PI.toFloat())))
                }
                smallBall(pens.narrow, anim.number, Offset(mix(o.x, b.cx, e), mix(o.y, b.cy, e) + lift), mix(r0 * 0.6f, r1, e), col)
            } else {
                val p = ((t - tm.total) / 650f).coerceIn(0f, 1f)
                drawCircle(Color.White.copy(alpha = 0.9f * (1 - p)), r1 * (1f + 2.4f * p), Offset(b.cx, b.cy), style = Stroke(9f * (1 - p) + 1f))
                for (i in 0 until 8) {
                    val a = i * Math.PI.toFloat() / 4 + k
                    star(Offset(b.cx + kotlin.math.cos(a) * r1 * (1 + 2.6f * p), b.cy + sin(a) * r1 * (1 + 2.6f * p)), 11f * (1 - p), Color(0xFFFFE45C), p * 180)
                }
            }
        }
        drawContext.canvas.restore()
    })
}

private class AwardName(val text: String, val color: Color, /** Ödülü alan. */ val first: Boolean)
private class AwardItem(val title: String, val names: List<AwardName>)

/** 1. çinko, 2. çinko ve tombala yapan herkes, yapış sırasıyla. */
private fun awardItems(roster: Roster, g: Game): List<AwardItem> {
    fun item(title: String, goal: Goal) = AwardItem(title, g.reached(goal).map {
        val place = if (goal == Goal.FULL) "${g.placeOf(it)}. " else ""
        AwardName(place + roster.label(it), PLAYER_COLORS[roster.players[it].color], goal != Goal.FULL && it in g.award(goal)?.winners.orEmpty())
    })
    return if (g.mode == Mode.BINGO) listOf(item("BİNGO", Goal.FULL)) else listOf(item("1. ÇİNKO", Goal.CINKO1), item("2. ÇİNKO", Goal.CINKO2), item("TOMBALA", Goal.FULL))
}

/** Ödülü alan (ilk yapan) yıldızla gösterilir. */
@Composable
private fun AwardStrip(items: List<AwardItem>, boxes: AwardBoxes, modifier: Modifier) {
    val t = LocalTheme.current; val pens = LocalPens.current
    Spacer(modifier.drawBehind {
        val d = density; val h = boxes.height; val th = boxes.title
        drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
        var x = 0f
        items.forEachIndexed { k, it ->
            val a = Area(x, 0f, boxes.widths[k], h); x += a.w + 12f
            val won = it.names.isNotEmpty()
            round(a, 22f, if (won) t.gold else t.panel)
            if (!won) roundLine(a, 22f, t.panelLine, 2.5f)
            pens.bold.draw(this, if (it.names.size > 1) "${it.title} · ${it.names.size}" else it.title, a.cx, th * 0.55f, th * 0.68f, if (won) PAPER_INK else t.textDim, a.w * 0.9f)
            if (!won) pens.medium.draw(this, "bekliyor", a.cx, th + (h - th) * 0.42f, th * 0.62f, t.textDim.copy(alpha = 0.7f))
            boxes.chips(k, it.names.size).forEachIndexed { i, c ->
                val p = Area(a.x + c.x, c.y, c.w, c.h); val n = it.names[i]
                round(p, p.h * 0.42f, n.color)
                roundLine(p, p.h * 0.42f, PAPER_INK.copy(alpha = 0.5f), 2f)
                val mark = if (n.first) p.h * 0.62f else 0f
                if (n.first) star(Offset(p.x + p.h * 0.5f, p.cy), p.h * 0.36f, n.color.ink, 0f)
                (if (p.w < 170f) pens.narrow else pens.bold).draw(this, n.text, p.cx + mark / 2, p.cy, p.h * 0.82f.coerceAtMost(34f / p.h), n.color.ink, p.w - 12f - mark)
            }
        }
        drawContext.canvas.restore()
    })
}

/** Çıkan sayıları gösteren tablo. */
@Composable
private fun NumberBoard(g: Game, cols: Int, modifier: Modifier) {
    val t = LocalTheme.current; val pens = LocalPens.current
    Spacer(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawBehind {
        val rows = g.mode.max / cols
        val ch = size.height / rows; val side = if (g.mode == Mode.BINGO) ch * 0.95f else 0f
        val cw = minOf((size.width - side) / cols, ch * 1.75f); val x0 = (size.width - cw * cols + side) / 2
        val letters = g.mode == Mode.BINGO && cols == 15
        for (n in 1..g.mode.max) {
            val a = Area(x0 + (n - 1) % cols * cw, (n - 1) / cols * ch, cw, ch).inset(ch * 0.05f)
            val on = n in g.drawn
            val col = ballColor(n, g.mode.max)
            round(a, ch * 0.24f, if (on) col else t.panel)
            if (letters && n % 15 == 1) pens.bold.draw(this, "BINGO"[n / 15].toString(), x0 - ch * 0.5f, a.cy, ch * 0.8f, col)
            if (n == g.last) roundLine(a, ch * 0.24f, Color.White, ch * 0.10f)
            pens.narrow.draw(this, n.toString(), a.cx, a.cy, ch * 0.66f, if (on) PAPER_INK else t.textDim.copy(alpha = 0.55f))
        }
    })
}

/** Şakacı modun konuşma balonu: sayı tablosunun üstünde kısa süre durur. */
@Composable
fun JokeBubble(text: String, a: Area) {
    val t = LocalTheme.current
    val clock = rememberClock(text); val pop = remember(text) { derivedStateOf { minOf(clock.longValue, 420L) } }
    Box(Modifier.place(a).zIndex(4f), Alignment.Center) {
        Row(Modifier.graphicsLayer { val s = outBack(pop.value / 420f).coerceAtLeast(0f); scaleX = s; scaleY = s }.panel(PAPER, t.gold, 34f, 5f).padding(horizontal = 22.dp, vertical = 14.dp),
            Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Spacer(Modifier.size(64.dp).drawBehind {
                val r = size.width / 2
                drawCircle(t.gold); drawCircle(PAPER_INK, r, style = Stroke(r * 0.08f))
                for (s in listOf(-1f, 1f)) drawArc(PAPER_INK, 200f, 140f, false, Offset(center.x + s * r * 0.36f - r * 0.2f, center.y - r * 0.42f), Size(r * 0.4f, r * 0.4f), style = Stroke(r * 0.1f))
                drawArc(PAPER_INK, 0f, 180f, true, Offset(center.x - r * 0.52f, center.y - r * 0.44f), Size(r * 1.04f, r * 1.04f))
            })
            Label(text, if (a.w > 760) 40f else 34f, PAPER_INK, Modifier.weight(1f, false), lines = 4)
        }
    }
}

private val MEDALS = listOf(Color(0xFFFFC93C), Color(0xFFCBD5E1), Color(0xFFD08A55))

/** Kurdeleli madalya. */
private fun DrawScope.medal(pens: Pens, rank: Int, c: Offset, r: Float) {
    val col = MEDALS[rank - 1]
    for (s in listOf(-1f, 1f)) drawLine(if (s < 0) Color(0xFFE5484D) else Color(0xFF3B82F6), Offset(c.x + s * r * 0.62f, c.y - r * 1.55f), Offset(c.x + s * r * 0.12f, c.y - r * 0.5f), r * 0.42f)
    drawCircle(Color.Black.copy(alpha = 0.3f), r, Offset(c.x + r * 0.06f, c.y + r * 0.1f))
    drawCircle(Brush.radialGradient(listOf(col.lighter(0.45f), col), Offset(c.x - r * 0.35f, c.y - r * 0.4f), r * 1.5f), r, c)
    drawCircle(col.darker(0.28f), r * 0.80f, c, style = Stroke(r * 0.08f))
    pens.bold.draw(this, "$rank", c.x, c.y, r * 1.15f, PAPER_INK)
}

/** Oyun sonu: tebrik, ilk üç madalyayla kürsüde, kalanlar altta iki sütunda. */
@Composable
fun Results(roster: Roster, g: Game, w: Float, h: Float, focus: FocusRequester?, onReplay: () -> Unit, onRoster: () -> Unit, active: Boolean = true, joke: String? = null, onHome: () -> Unit) {
    // Açık renkli temada altın ve konfeti seçilmez; sonuç hep koyu zeminde gösterilir
    val t = LocalTheme.current.let { if (it.bgBottom.luminance() > 0.3f) Themes.NEON else it }; val pens = LocalPens.current
    val clock = rememberClock(Unit)
    val rise = remember { derivedStateOf { minOf(clock.longValue, 1800L) } }
    val all = remember(g) { g.standings() }
    val rest = remember(all) { all.filter { it.rank > 3 } }
    fun cinko(i: Int) = listOf(Goal.CINKO1 to "1. çinko", Goal.CINKO2 to "2. çinko").filter { (goal, _) -> g.award(goal)?.winners?.contains(i) == true }.map { it.second }
    val rows = (rest.size + 1) / 2; val rowH = minOf(66f, 500f / maxOf(rows, 1))
    val listY = h - 130f - rows * rowH; val base = listY - 58f
    CompositionLocalProvider(LocalTheme provides t) { Box(Modifier.fillMaxSize()) {
        Spacer(Modifier.fillMaxSize().drawBehind {
            val d = density; val ms = clock.longValue
            drawRect(t.bgBottom.darker(0.2f).copy(alpha = 0.95f))
            drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
            confetti(ms, 70, w, h, burst = false)
            if (ms < 6000) confetti(ms - 900, 130, w, h, burst = true)
            drawContext.canvas.restore()
        })
        Spacer(Modifier.fillMaxSize().drawBehind {
            val d = density; val ms = rise.value
            drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
            val first = all.filter { it.rank == 1 }.map { roster.label(it.card) }
            pens.bold.draw(this, "Tebrikler ${namesText(first)}!", w / 2, 64f, 84f * outBack(ms / 600f), t.gold, w - 200f)
            // Kürsü: ortada altın, solda gümüş, sağda bronz. Sırayı paylaşanlar aynı basamağa çıkar.
            val pw = minOf(520f, (w - 160f) / 3); val top = 118f
            val shift = if (all.none { it.rank == 3 } && all.any { it.rank == 2 }) (pw + 18f) / 2 else 0f
            for (rank in 1..3) {
                val who = all.filter { it.rank == rank }; if (who.isEmpty()) continue
                val grow = ease((ms - (3 - rank) * 280) / 700f)
                val tall = minOf(340f, (base - top) * 0.5f) * (when (rank) { 1 -> 1f; 2 -> 0.78f; else -> 0.6f })
                val a = Area(w / 2 + (when (rank) { 1 -> 0; 2 -> -1; else -> 1 }) * (pw + 18f) - pw / 2 + shift, base - tall * grow, pw, tall * grow)
                drawRoundRect(Brush.verticalGradient(listOf(MEDALS[rank - 1].copy(alpha = 0.55f), MEDALS[rank - 1].copy(alpha = 0.12f)), a.y, base), Offset(a.x, a.y), Size(a.w, a.h), CornerRadius(26f))
                roundLine(a, 26f, MEDALS[rank - 1], 4f)
                if (grow < 0.6f) continue
                medal(pens, rank, Offset(a.cx, a.y + a.h * 0.58f), tall * 0.36f)
                val info = if (who.size == 1) listOf(who[0].award?.let { "${it.drawIndex + 1}. sayıda bitirdi" } ?: "${who[0].left} sayı kaldı") + cinko(who[0].card)
                    else listOf(who[0].award?.let { "${it.drawIndex + 1}. sayıda bitirdiler" } ?: "${who[0].left} sayı kaldı")
                pens.medium.draw(this, info.joinToString(" · "), a.cx, a.y - 24f, 32f, t.text, pw - 10f)
                val cols = if (who.size == 1) 1 else 2; val lines = (who.size + cols - 1) / cols
                val ph = minOf(74f, (a.y - 46f - top) / lines); val cw = pw / cols
                who.forEachIndexed { k, s ->
                    val r = k / cols; val inRow = if (r == lines - 1) who.size - r * cols else cols
                    val c = PLAYER_COLORS[roster.players[s.card].color]
                    val p = Area(a.cx - inRow * cw / 2 + (k % cols) * cw, a.y - 46f - (lines - r) * ph, cw, ph).inset(3f)
                    round(p, p.h * 0.4f, c); roundLine(p, p.h * 0.4f, PAPER_INK.copy(alpha = 0.5f), 2f)
                    val marks = if (who.size > 1) cinko(s.card).joinToString("") { "  " + it.take(2) + "Ç" } else ""
                    pens.bold.draw(this, roster.label(s.card) + marks, p.cx, p.cy, p.h * 0.72f, c.ink, p.w - 28f)
                }
            }
            drawContext.canvas.restore()
        })
        Spacer(Modifier.fillMaxSize().graphicsLayer { alpha = ease((rise.value - 900) / 700f) }.drawBehind {
            val d = density
            drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
            val filled = all.filter { it.rank in 2..3 && it.award == null }.map { it.rank }.distinct()
            val note = if (filled.isEmpty()) "" else "     ${filled.joinToString(" ve ") { "$it." }} sıra kartında en az sayı kalana göre"
            pens.medium.draw(this, "${g.drawnCount} sayı çekildi$note" + (joke?.let { "     $it" } ?: ""), w / 2, listY - 27f, 34f, t.textDim, w * 0.9f)
            val cw = (w - 120f - 30f) / 2
            rest.forEachIndexed { k, s ->
                val a = Area(60f + (k / rows) * (cw + 30f), listY + (k % rows) * rowH, cw, rowH).inset(3f)
                val c = PLAYER_COLORS[roster.players[s.card].color]; val fs = a.h * 0.68f
                round(a, a.h * 0.3f, t.panel); roundLine(a, a.h * 0.3f, t.panelLine, 2f)
                pens.bold.draw(this, "${s.rank}.", a.x + 78f, a.cy, fs, t.textDim, 0f, Paint.Align.RIGHT)
                drawCircle(c, a.h * 0.26f, Offset(a.x + 112f, a.cy))
                pens.bold.draw(this, roster.label(s.card), a.x + 144f, a.cy, fs, t.text, cw * 0.40f, Paint.Align.LEFT)
                pens.medium.draw(this, cinko(s.card).joinToString(" · "), a.right - 250f, a.cy, fs * 0.84f, t.gold, cw * 0.28f, Paint.Align.RIGHT)
                pens.medium.draw(this, "${s.left} sayı kaldı", a.right - 24f, a.cy, fs * 0.9f, t.text, 220f, Paint.Align.RIGHT)
            }
            drawContext.canvas.restore()
        })
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp), Arrangement.spacedBy(28.dp)) {
            TvButton("Yeni oyun", onReplay, Modifier.width(460.dp), true, active = active, height = 84.dp, size = 42f, requester = focus)
            TvButton("Oyuncuları değiştir", onRoster, active = active, height = 84.dp, size = 38f)
            TvButton("Ana ekran", onHome, active = active, height = 84.dp, size = 38f)
        }
    } }
}
