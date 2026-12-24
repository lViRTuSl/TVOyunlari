package com.virtus.tombala.ui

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
    val main = rememberFocus(menu, auto, partyOn, m.results)
    LaunchedEffect(m.results) { if (m.results) { menu = false; auto = false } }
    // Çekiliş saati: top kartlara konduktan sonra kısa bir an daha işler, sonra kare istemeyi bırakır.
    val anim = m.anim
    var settled by remember(anim?.id) { mutableStateOf(false) }
    val clock = rememberClock(anim?.id, anim != null && !settled)
    if (anim != null) LaunchedEffect(anim.id) { kotlinx.coroutines.delay(anim.timing.total + 900L); settled = true }

    BackHandler {
        when {
            partyOn -> m.skipParty()
            m.results -> m.go(Screen.HOME)
            menu -> menu = false
            auto -> auto = false
            else -> { m.pause(); menu = true }
        }
    }
    Box(Modifier.fillMaxSize().onPreviewKeyEvent { e ->
        if (partyOn && (e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter)) { if (e.type == KeyEventType.KeyDown) m.skipParty(); true }
        else if (e.type != KeyEventType.KeyDown) false
        else if (e.key == Key.MediaPlayPause || e.key == Key.MediaPlay || e.key == Key.MediaPause) { m.mainButton(); true }
        else false
    }) {
        GameView(m.roster, g, anim, m.busy, clock, m.concept, heatById(m.settings.heat), board, w, h) {
            Controls(m.settings.interval, m.running, main, !menu && !auto && !m.results, partyOn, m::mainButton, { if (!menu) auto = true }) { m.pause(); menu = true }
        }
        m.party?.let { p ->
            val pc = rememberClock(p.id)
            m.concept.party.Show(p, { pc.longValue }, w, h)
        }
        if (m.results) Results(m.roster, g, w, h, main, m::replay, m::openRoster) { m.go(Screen.HOME) }
        if (auto && !partyOn && !m.results) AutoOptions(m.settings.interval, main) { auto = false; m.setInterval(it) }
        if (menu && !partyOn && !m.results) GameMenu(main, { menu = false; if (m.settings.auto) m.mainButton() }, { menu = false; m.replay() }, { m.openRoster() }, { m.go(Screen.HOME) })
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
    board: Board, w: Float, h: Float, controls: @Composable () -> Unit,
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
        val stripH = if (c.h > 900) 108f else 86f
        val gridCols = if (split) 15 else if (g.mode == Mode.BINGO) (if (wide) 15 else 10).let { if (g.mode.max % it == 0) it else 15 } else if (wide) 15 else 10
        val gridRows = g.mode.max / gridCols
        val cell = minOf((c.w - 40) / gridCols, if (split) 58f else if (wide) 36f else 40f, 66f)
        val gridH = gridRows * cell
        val ctlH = 84f
        val rest = c.h - stripH - gridH - ctlH - 26
        val stage = if (split) Area(full.x, full.y + 14, full.w * 0.5f, full.h - 20) else Area(c.x + 6, c.y + stripH + 6, c.w - 12, rest)
        val gridY = if (split) c.y + stripH + 6 + rest / 2 else stage.bottom + 6
        AwardStrip(roster, g, Modifier.place(Area(c.x + 6, c.y, c.w - 12, stripH)))
        val history = remember(g, anim) {
            val cur = anim?.number
            g.lastNumbers(7).let { l -> if (cur != null && l.firstOrNull() == cur) l.drop(1) else if (cur == null) l.drop(1) else l }.take(6)
        }
        concept.scene.Stage(
            StageState(g.mode, anim?.number ?: g.last, history, g.order.size - g.drawnCount, anim?.timing ?: concept.scene.timing, { clock.longValue }, anim?.id ?: 0, busy),
            Modifier.place(stage),
        )
        NumberBoard(g, gridCols, Modifier.place(Area(c.x + 6, gridY, c.w - 12, gridH)))
        Box(Modifier.place(Area(c.x, c.bottom - ctlH, c.w, ctlH)), Alignment.Center) { controls() }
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

/** 1. çinko, 2. çinko ve tombala kazananları. */
@Composable
private fun AwardStrip(roster: Roster, g: Game, modifier: Modifier) {
    val t = LocalTheme.current; val pens = LocalPens.current
    class Item(val title: String, val names: List<Pair<String, Color>>, val weight: Float)
    val items = remember(g, roster) {
        fun who(goal: Goal) = g.award(goal)?.winners.orEmpty().map { roster.label(it) to PLAYER_COLORS[roster.players[it].color] }
        val full = g.awards.filter { it.goal == Goal.FULL }.flatMap { a -> a.winners.map { "${a.place}. ${roster.label(it)}" to PLAYER_COLORS[roster.players[it].color] } }
        if (g.mode == Mode.BINGO) listOf(Item("BİNGO", full, 1f))
        else listOf(Item("1. ÇİNKO", who(Goal.CINKO1), 1f), Item("2. ÇİNKO", who(Goal.CINKO2), 1f), Item("TOMBALA", full, 1.35f))
    }
    // Bir ödülü üçten çok kişi paylaşınca isimler üçerli gruplar halinde dönüşümlü görünür
    var turn by remember { mutableStateOf(0) }
    if (items.any { it.names.size > 3 }) LaunchedEffect(items) { while (true) { kotlinx.coroutines.delay(2500); turn++ } }
    Spacer(modifier.drawBehind {
        val d = density; val w = size.width / d; val h = size.height / d
        drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
        val gap = 12f; val unit = (w - gap * (items.size - 1)) / items.sumOf { it.weight.toDouble() }.toFloat()
        var x = 0f
        for (it in items) {
            val a = Area(x, 0f, unit * it.weight, h); x += a.w + gap
            val won = it.names.isNotEmpty()
            round(a, 22f, if (won) t.gold else t.panel)
            if (!won) roundLine(a, 22f, t.panelLine, 2.5f)
            pens.bold.draw(this, if (it.names.size > 3) "${it.title} · ${it.names.size} KİŞİ" else it.title, a.cx, a.y + h * 0.27f, h * 0.30f, if (won) PAPER_INK else t.textDim, a.w * 0.92f)
            if (!won) { pens.medium.draw(this, "bekliyor", a.cx, a.y + h * 0.70f, h * 0.29f, t.textDim.copy(alpha = 0.7f)); continue }
            val parts = it.names.chunked(3); val shown = parts[turn % parts.size]; val pw = (a.w - 20f - 6f * (shown.size - 1)) / shown.size
            shown.forEachIndexed { i, (name, col) ->
                val p = Area(a.x + 10f + i * (pw + 6f), a.y + h * 0.48f, pw, h * 0.43f)
                round(p, h * 0.2f, col)
                roundLine(p, h * 0.2f, PAPER_INK.copy(alpha = 0.5f), 2f)
                pens.bold.draw(this, name, p.cx, p.cy, h * 0.30f, col.ink, pw - 18f)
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

@Composable
fun Results(roster: Roster, g: Game, w: Float, h: Float, focus: FocusRequester?, onReplay: () -> Unit, onRoster: () -> Unit, onHome: () -> Unit) {
    val t = LocalTheme.current; val pens = LocalPens.current
    val clock = rememberClock(Unit)
    Box(Modifier.fillMaxSize()) {
        Spacer(Modifier.fillMaxSize().drawBehind {
            val d = density
            drawRect(t.bgBottom.darker(0.2f).copy(alpha = 0.93f))
            drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
            val ms = clock.longValue
            confetti(ms, 90, w, h, burst = false)
            pens.bold.draw(this, "Oyun bitti", w / 2, 100f, 104f, t.gold)
            // Kürsü
            val full = g.awards.filter { it.goal == Goal.FULL }.flatMap { a -> a.winners.map { a.place to it } }
            val order = listOf(1, 0, 2)
            val pw = 400f; val base = h - 330f
            order.forEachIndexed { col, k ->
                val (place, i) = full.getOrNull(k) ?: return@forEachIndexed
                val p = roster.players[i]; val c = PLAYER_COLORS[p.color]
                val tall = (when (place) { 1 -> 330f; 2 -> 240f; else -> 170f }) * ease((ms - 200 - k * 180) / 700f)
                val a = Area(w / 2 + (col - 1) * (pw + 18f) - pw / 2, base - tall, pw, tall)
                drawRoundRect(Brush.verticalGradient(listOf(c.lighter(0.15f), c.darker(0.35f)), a.y, a.bottom), Offset(a.x, a.y), Size(a.w, a.h), CornerRadius(26f))
                if (tall > 120) pens.bold.draw(this, "$place", a.cx, a.y + tall * 0.5f, 130f, c.ink)
                pens.bold.draw(this, roster.label(i), a.cx, a.y - 42f, 62f, t.text, pw - 10f)
                if (place == 1) star(Offset(a.cx, a.y - 128f), 52f, t.gold, sin(ms / 300f) * 14f)
            }
            if (full.size > 3) pens.medium.draw(this, "Ödülü paylaşanlar: " + full.drop(3).joinToString { (pl, i) -> "$pl. ${roster.label(i)}" }, w / 2, base + 26f, 34f, t.text, w * 0.8f)
            val cinko = listOf(Goal.CINKO1 to "1. çinko", Goal.CINKO2 to "2. çinko").mapNotNull { (goal, s) -> g.award(goal)?.let { a -> "$s: " + a.winners.joinToString { roster.label(it) } } }
            pens.medium.draw(this, (cinko + "${g.drawnCount} sayı çekildi").joinToString("     "), w / 2, base + 84f, 40f, t.textDim, w * 0.9f)
            drawContext.canvas.restore()
        })
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 70.dp), Arrangement.spacedBy(28.dp)) {
            TvButton("Yeniden oyna", onReplay, Modifier.width(460.dp), true, height = 100.dp, size = 46f, requester = focus)
            TvButton("Oyuncuları değiştir", onRoster, height = 100.dp, size = 40f)
            TvButton("Ana ekran", onHome, height = 100.dp, size = 40f)
        }
    }
}
