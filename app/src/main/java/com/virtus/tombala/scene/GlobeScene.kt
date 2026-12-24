package com.virtus.tombala.scene

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.virtus.tombala.ui.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Kürenin içindeki toplar: birim çember içinde basit bir 2B fizik. */
class BallPit(val count: Int, seed: Int = 7) {
    val r = 0.135f
    val x = FloatArray(count); val y = FloatArray(count)
    private val vx = FloatArray(count); private val vy = FloatArray(count)
    val color = IntArray(count) { it % 9 }
    private val rnd = Random(seed)
    var calm = false; private set

    init {
        for (i in 0 until count) { val a = rnd.nextFloat() * 6.28f; val d = rnd.nextFloat() * 0.7f; x[i] = cos(a) * d; y[i] = sin(a) * d }
        repeat(240) { step(1 / 60f, 0f, count) }
    }

    /** [power] 0: durgun, 1: tam karışma. Çekilen toplar azaldıkça [active] düşer. */
    fun step(dt: Float, power: Float, active: Int) {
        val lim = 1f - r
        for (i in 0 until active) {
            vy[i] += 3.4f * dt
            if (power > 0f) {
                // Alttan üfleyen hava ve dönen kafesin sürüklemesi
                val d = hypot(x[i], y[i]) + 0.001f
                vx[i] += (-y[i] / d * 5.5f + (rnd.nextFloat() - 0.5f) * 26f) * power * dt
                vy[i] += (x[i] / d * 5.5f + (rnd.nextFloat() - 0.5f) * 26f - (if (y[i] > 0.1f) 13f else 0f)) * power * dt
            }
            val damp = if (power > 0f) 0.995f else 0.982f
            vx[i] *= damp; vy[i] *= damp
            val sp = hypot(vx[i], vy[i]); if (sp > 3.4f) { vx[i] *= 3.4f / sp; vy[i] *= 3.4f / sp }
            x[i] += vx[i] * dt; y[i] += vy[i] * dt
        }
        repeat(3) {
            for (i in 0 until active) for (j in i + 1 until active) {
                val dx = x[j] - x[i]; val dy = y[j] - y[i]; val q = dx * dx + dy * dy
                if (q < 4 * r * r && q > 1e-7f) {
                    val d = sqrt(q); val nx = dx / d; val ny = dy / d; val push = (2 * r - d) / 2
                    x[i] -= nx * push; y[i] -= ny * push; x[j] += nx * push; y[j] += ny * push
                    val rel = (vx[j] - vx[i]) * nx + (vy[j] - vy[i]) * ny
                    if (rel < 0) { val k = rel * 0.82f; vx[i] += nx * k; vy[i] += ny * k; vx[j] -= nx * k; vy[j] -= ny * k }
                }
            }
            for (i in 0 until active) {
                val d = hypot(x[i], y[i])
                if (d > lim) {
                    val nx = x[i] / d; val ny = y[i] / d
                    x[i] = nx * lim; y[i] = ny * lim
                    val vn = vx[i] * nx + vy[i] * ny
                    if (vn > 0) { vx[i] -= nx * vn * 1.6f; vy[i] -= ny * vn * 1.6f }
                }
            }
        }
        var e = 0f
        for (i in 0 until active) e = maxOf(e, hypot(vx[i], vy[i]))
        calm = power == 0f && e < 0.12f
    }
}

/** Standart sahne: içinde topların karıştığı cam küre. */
object GlobeScene : DrawScene {
    override val timing = Timing(spin = 1250, reveal = 750, hold = 450, fly = 650)

    override fun ballSpot(w: Float, h: Float) = StageGeo(w, h).let { it.spot to it.br }

    @Composable
    override fun Stage(s: StageState, modifier: Modifier) {
        val theme = LocalTheme.current; val pens = LocalPens.current
        val pit = remember { BallPit(30) }
        val tick = remember { mutableIntStateOf(0) }
        val state by rememberUpdatedState(s)
        val active = ((s.left / s.mode.max.toFloat()) * 30).toInt().coerceIn(3, 30)
        LaunchedEffect(s.drawId, active) {
            var last = withFrameMillis { it }
            var done = false
            while (!done) withFrameMillis { now ->
                val dt = ((now - last) / 1000f).coerceIn(0.001f, 0.034f); last = now
                val t = state.time()
                val spinning = state.busy && t < state.timing.spin
                val power = if (!spinning) 0f else ease(min(t / 250f, (state.timing.spin - t) / 250f))
                pit.step(dt, power, active)
                tick.intValue++
                done = pit.calm && !spinning && t > state.timing.spin
            }
        }
        Box(modifier) {
            // Gövde ve cam arkası
            Spacer(Modifier.fillMaxSize().drawWithCache {
                val g = StageGeo(size.width, size.height); val r = g.r; val c = g.c
                val leg = Path().apply {
                    moveTo(c.x - r * 0.62f, c.y + r * 1.52f); lineTo(c.x + r * 0.62f, c.y + r * 1.52f)
                    lineTo(c.x + r * 0.40f, c.y + r * 0.84f); lineTo(c.x - r * 0.40f, c.y + r * 0.84f); close()
                }
                val metal = Brush.horizontalGradient(listOf(theme.gold.darker(0.45f), theme.gold.lighter(0.35f), theme.gold, theme.gold.darker(0.5f)), c.x - r * 0.7f, c.x + r * 0.7f)
                val glass = Brush.radialGradient(0f to theme.accent2.copy(alpha = 0.10f), 0.75f to theme.accent2.copy(alpha = 0.14f), 1f to theme.accent2.copy(alpha = 0.42f), center = c, radius = r * 1.03f)
                val halo = Brush.radialGradient(listOf(theme.accent2.copy(alpha = 0.35f), Color.Transparent), c, r * 1.5f)
                onDrawBehind {
                    drawCircle(halo, r * 1.5f, c)
                    drawOval(Color.Black.copy(alpha = 0.35f), Offset(c.x - r * 0.95f, c.y + r * 1.47f), Size(r * 1.9f, r * 0.2f))
                    drawPath(leg, metal)
                    drawRoundRect(metal, Offset(c.x - r * 0.75f, c.y + r * 1.42f), Size(r * 1.5f, r * 0.16f), CornerRadius(r * 0.08f))
                    drawCircle(Color.Black.copy(alpha = 0.25f), r * 1.03f, c)
                    drawCircle(glass, r * 1.03f, c)
                }
            })
            // Toplar ve dönen kafes
            Spacer(Modifier.fillMaxSize().drawBehind {
                tick.intValue
                val g = StageGeo(size.width, size.height)
                val t = s.time()
                val sp = s.timing.spin.toFloat()
                for (i in 0 until active) {
                    val p = g.c + Offset(pit.x[i] * g.r, pit.y[i] * g.r); val br = pit.r * g.r
                    val col = BALL_COLORS[pit.color[i]]
                    drawCircle(col.darker(0.32f), br, p)
                    drawCircle(col, br * 0.9f, p + Offset(-br * 0.05f, -br * 0.08f))
                    drawCircle(Color.White.copy(alpha = 0.92f), br * 0.42f, p)
                    drawCircle(Color.White.copy(alpha = 0.55f), br * 0.16f, p + Offset(-br * 0.42f, -br * 0.5f))
                }
                // Kafes: meridyenler döndükçe genişliği değişen elipsler
                val rot = s.drawId * 1.3f + if (s.busy) ease(t / sp) * 2.6f * PI.toFloat() else 2.6f * PI.toFloat()
                val wire = Stroke(g.r * 0.018f)
                for (i in 0 until 4) {
                    val k = cos(rot + i * PI.toFloat() / 4)
                    val hw = g.r * kotlin.math.abs(k)
                    drawOval(theme.gold.copy(alpha = 0.30f + 0.25f * kotlin.math.abs(sin(rot + i * PI.toFloat() / 4))), Offset(g.c.x - hw, g.c.y - g.r), Size(hw * 2, g.r * 2), style = wire)
                }
                // Kol
                val a = rot * 1.5f
                val hub = g.c + Offset(g.r * 1.13f, 0f); val grip = hub + Offset(cos(a), sin(a)) * (g.r * 0.24f)
                drawLine(theme.gold.darker(0.25f), g.c + Offset(g.r, 0f), hub, g.r * 0.07f)
                drawLine(theme.gold, hub, grip, g.r * 0.05f)
                drawCircle(theme.gold.darker(0.2f), g.r * 0.06f, hub)
                drawCircle(theme.accent, g.r * 0.075f, grip)
            })
            // Cam parlaması ve halka
            Spacer(Modifier.fillMaxSize().drawWithCache {
                val g = StageGeo(size.width, size.height); val r = g.r; val c = g.c
                val ring = Brush.linearGradient(listOf(theme.gold.lighter(0.5f), theme.gold, theme.gold.darker(0.45f), theme.gold.lighter(0.2f)), Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r))
                val shine = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(Offset(c.x - r * 0.72f, c.y - r * 0.86f), Size(r * 0.85f, r * 0.52f)))
                }
                val shineBrush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.02f)), c.y - r * 0.86f, c.y - r * 0.3f)
                onDrawBehind {
                    drawCircle(ring, r * 1.03f, c, style = Stroke(r * 0.055f))
                    drawPath(shine, shineBrush)
                    drawArc(Color.White.copy(alpha = 0.25f), 20f, 60f, false, Offset(c.x - r * 0.88f, c.y - r * 0.88f), Size(r * 1.76f, r * 1.76f), style = Stroke(r * 0.04f))
                    drawRoundRect(ring, Offset(c.x - r * 0.16f, c.y - r * 1.17f), Size(r * 0.32f, r * 0.18f), CornerRadius(r * 0.06f))
                    // Topun çıktığı oluk
                    drawLine(theme.gold.darker(0.3f), Offset(c.x + r * 0.30f, c.y + r * 0.92f), g.out + Offset(0f, r * 0.16f), r * 0.34f, androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(Color(0xFF1B1130), Offset(c.x + r * 0.32f, c.y + r * 0.93f), g.out + Offset(0f, r * 0.16f), r * 0.24f, androidx.compose.ui.graphics.StrokeCap.Round)
                }
            })
            Spacer(Modifier.fillMaxSize().drawBehind { ballShow(s, pens, 0f, StageGeo(size.width, size.height).r * 0.12f) { StageGeo(size.width, size.height).out } })
        }
    }
}

/** Sahne alanının ölçüleri: solda gösteri, sağda büyük top, altında önceki sayılar. */
class StageGeo(val w: Float, val h: Float) {
    val r = min(h * 0.385f, w * 0.215f)
    val c = Offset(w * 0.27f, h * 0.5f - r * 0.16f)
    val out = Offset(c.x + r * 0.62f, c.y + r * 1.12f)
    val br = min(h * 0.30f, w * 0.17f)
    val spot = Offset(w * 0.735f, h * 0.38f)
    val hist = h * 0.875f
    val hr = min(h * 0.082f, w * 0.036f)
}


/** Çıkan büyük top ve önceki sayılar. Top [from] noktasından, çıkış süresinin [launch] oranında yola çıkar. */
fun DrawScope.ballShow(s: StageState, pens: Pens, launch: Float, r0: Float, from: () -> Offset) {
    val g = StageGeo(size.width, size.height); val t = s.time().toFloat(); val tm = s.timing
    val slide = if (s.busy) ease(t / 420f) else 1f
    val step = g.hr * 2.35f
    val x0 = g.spot.x - step * 2
    // Önceki sayılar: en yenisi solda, yenisi gelirken sağa kayarlar
    for (i in 0 until min(6, s.history.size)) {
        val n = s.history[i]
        val pos = i - (1 - slide)
        if (i == 0 && slide < 1f) {
            val p = Offset(mix(g.spot.x, x0, slide), mix(g.spot.y, g.hist, slide))
            bigBall(pens.bold, n, p, mix(g.br, g.hr, slide), ballColor(n, s.mode.max), 0f, ballLetter(n, s.mode.max))
        } else {
            val a = if (pos > 4f) (5 - pos).coerceIn(0f, 1f) else 1f
            if (a > 0.02f) smallBall(pens.narrow, n, Offset(x0 + step * pos, g.hist), g.hr * (0.6f + 0.4f * a), ballColor(n, s.mode.max))
        }
    }
    val n = s.number ?: return
    val u = if (s.busy) ((t - tm.spin) / tm.reveal - launch) / (1 - launch) else 1f
    if (u > 0f) {
        val e = ease(u)
        val a = from()
        val mid = Offset((a.x + g.spot.x) / 2, if (launch > 0f) minOf(a.y, g.spot.y) - g.br * 0.4f else a.y + g.r * 0.25f)
        val p = lerp2(lerp2(a, mid, e), lerp2(mid, g.spot, e), e)
        val rr = mix(r0, g.br, outBack(u))
        if (u >= 1f || e > 0.6f) drawCircle(ballColor(n, s.mode.max).copy(alpha = 0.18f), rr * 1.18f, p)
        bigBall(pens.bold, n, p, rr, ballColor(n, s.mode.max), (1 - e) * 4 * PI.toFloat(), ballLetter(n, s.mode.max))
    }
}

private fun lerp2(a: Offset, b: Offset, t: Float) = Offset(mix(a.x, b.x, t), mix(a.y, b.y, t))
