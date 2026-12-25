package com.virtus.tombala.scene

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.virtus.tombala.Fx
import com.virtus.tombala.engine.Goal
import com.virtus.tombala.ui.*
import kotlin.math.min

/** Çizimi [scale] ile büyütüp [at] noktasına taşır. */
private inline fun DrawScope.placed(at: Offset, scale: Float, f: DrawScope.() -> Unit) {
    drawContext.canvas.save()
    drawContext.transform.translate(at.x, at.y)
    drawContext.transform.scale(scale, scale, Offset.Zero)
    f()
    drawContext.canvas.restore()
}

/** Sol tarafta bir karakterin topu çıkarıp havaya kaldırdığı, sağda büyük topun durduğu sahnelerin ortak iskeleti. */
abstract class ActorScene : DrawScene {
    /** Topun karakterin elinden ayrıldığı an (çıkış süresinin oranı). */
    protected val launch = 0.55f

    protected abstract fun DrawScope.behind(ms: Long, w: Float, h: Float)
    /** Karakteri çizer; [spin] ve [rise] 0..1 ilerlemedir, null ise o evrede değiliz. */
    protected abstract fun DrawScope.actor(ms: Long, spin: Float?, rise: Float, held: (DrawScope.(Offset) -> Unit)?)
    protected abstract fun ballAt(ms: Long): Offset
    protected abstract fun origin(w: Float, h: Float): Pair<Offset, Float>

    override fun ballSpot(w: Float, h: Float) = StageGeo(w, h).let { it.spot to it.br }

    override fun DrawScope.still(s: StageState, pens: Pens, theme: GameTheme) {
        behind(1000L, size.width, size.height)
        val (o, k) = origin(size.width, size.height)
        placed(o, k) { actor(1000L, null, 0f, null) }
        ballShow(s, pens, launch, 1f) { Offset.Zero }
    }

    @Composable
    override fun Stage(s: StageState, modifier: Modifier) {
        val pens = LocalPens.current
        val idle = rememberClock(Unit, stepMs = 30)
        Box(modifier) {
            Spacer(Modifier.fillMaxSize().drawBehind {
                // Süre buradan izlenmez: karakter saniyede 30 kare çizilir, zayıf cihazı yormaz
                val ms = idle.longValue; val t = Snapshot.withoutReadObservation { s.time() }.toFloat(); val tm = s.timing
                behind(ms, size.width, size.height)
                val spin = if (s.busy && t < tm.spin) t / tm.spin else null
                val u = (t - tm.spin) / tm.reveal
                // Kol: çıkarken kalkar, top gittikten sonra iner
                val rise = if (!s.busy || u <= 0f) 0f else ease(u / (launch * 0.92f)) * (1 - ease((u - 1f) * tm.reveal / 450f))
                val n = s.number
                val (o, k) = origin(size.width, size.height)
                placed(o, k) {
                    actor(ms, spin, rise, if (n != null && s.busy && u > 0f && u < launch) { c -> if (s.gag != null) gag(s.gag, c, 34f, t) else smallBall(pens.narrow, n, c, 27f, ballColor(n, s.mode.max)) } else null)
                }
            })
            Spacer(Modifier.fillMaxSize().drawBehind {
                val (o, k) = origin(size.width, size.height)
                ballShow(s, pens, launch, 27f * k) { ballAt(idle.longValue).let { Offset(o.x + it.x * k, o.y + it.y * k) } }
            })
        }
    }
}

object SantaScene : ActorScene() {
    override val timing = Timing(spin = 1500, reveal = 1250, hold = 400, fly = 650)
    override fun origin(w: Float, h: Float) = min(h / 440f, w * 0.62f / 560f).let { Offset(w * 0.275f, h * 0.5f + 205f * it) to it }

    override fun DrawScope.behind(ms: Long, w: Float, h: Float) {
        val (o, k) = origin(w, h)
        drawOval(Color(0xFFF1F7FF), Offset(o.x - 330f * k, o.y - 32f * k), Size(680f * k, 70f * k))
        drawOval(Color(0xFFD3E3F6), Offset(o.x - 250f * k, o.y - 6f * k), Size(520f * k, 40f * k))
        placed(Offset(o.x - 185f * k, o.y - 4f * k), k) { pine(ms) }
        drawContext.canvas.save(); val d = density; drawContext.transform.scale(d, d, Offset.Zero)
        snow(ms, w / d, h / d, 34, 0.85f)
        drawContext.canvas.restore()
    }

    override fun DrawScope.actor(ms: Long, spin: Float?, rise: Float, held: (DrawScope.(Offset) -> Unit)?) =
        santa(SantaPose(ms, if (spin != null) ease(spin / 0.18f) else if (rise > 0f && held != null) 1f else 0f, rise), held)

    override fun ballAt(ms: Long) = santaBall(SantaPose(ms, 0f, 1f))
}

object GiftScene : ActorScene() {
    override val timing = Timing(spin = 1350, reveal = 1050, hold = 400, fly = 650)
    override fun origin(w: Float, h: Float) = min(h / 430f, w * 0.58f / 500f).let { Offset(w * 0.36f, h * 0.5f + 200f * it) to it }

    override fun DrawScope.behind(ms: Long, w: Float, h: Float) {
        val (o, k) = origin(w, h); val d = density
        drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
        bunting(ms, w / d, 2f, 22f, 34f)
        drawContext.canvas.restore()
        for (i in 0 until 3) balloon(o + Offset((-300f + i * 46f) * k, (-290f - (i % 2) * 44f + kotlin.math.sin(ms / 700f + i * 2) * 10f) * k), 31f * k, BALL_COLORS[i * 3 % 9], 10f * k)
        placed(Offset(o.x - 240f * k, o.y), k * 0.95f) { cake(ms) }
    }

    override fun DrawScope.actor(ms: Long, spin: Float?, rise: Float, held: (DrawScope.(Offset) -> Unit)?) =
        giftBox(GiftPose(ms, if (spin != null) ease(min(spin, 1 - spin) * 5) else 0f, rise), held)

    override fun ballAt(ms: Long) = giftBall(GiftPose(ms, 0f, 1f))
}

val XMAS = Concept(
    "xmas", "Yılbaşı", SantaScene,
    CardParty(
        back = { ms, w, h, _ -> fireworks(ms - 500, w, h); snow(ms, w, h, 60) },
        front = { ms, w, h, goal ->
            placed(Offset(178f, h - 14f), 0.86f) { santa(SantaPose(ms, cheer = 1f)) }
            confetti(ms - 300, if (goal == Goal.FULL) 90 else 50, w, h, burst = true)
        },
    ),
    themeId = "xmas", spinFx = Fx.JINGLE, fullFx = Fx.XMAS, cheer = "Ho ho ho!",
    ambient = { ms, w, h -> snow(ms, w, h, 40, 0.6f) },
    home = { ms, w, h ->
        drawOval(Color(0xFFF1F7FF), Offset(-200f, h - 90f), Size(w + 400f, 260f))
        placed(Offset(w - 420f, h - 46f), 1.2f) { pine(ms) }; placed(Offset(w - 150f, h - 40f), 0.9f) { pine(ms + 900) }
        placed(Offset(210f, h - 36f), 1.12f) { santa(SantaPose(ms, dive = if (ms % 9000 < 3500) 1f else 0f)) }
        snow(ms, w, h, 70)
    },
)

val BIRTHDAY = Concept(
    "birthday", "Doğum günü", GiftScene,
    CardParty(
        back = { ms, w, h, _ -> risingBalloons(ms + 3000, w, h, 16, 46f) },
        front = { ms, w, h, goal ->
            placed(Offset(150f, h - 20f), 1.15f) { cake(ms) }
            placed(Offset(w - 160f, h - 20f), 0.95f) { giftBox(GiftPose(ms, 0.35f, 0f), null) }
            confetti(ms - 300, if (goal == Goal.FULL) 170 else 110, w, h, burst = true)
        },
    ),
    themeId = "birthday", spinFx = Fx.SPIN, fullFx = Fx.BIRTHDAY, cheer = "",
    ambient = null,
    home = { ms, w, h ->
        risingBalloons(ms + 9000, w, h, 14, 44f); bunting(ms, w, -4f, 46f, 74f)
        placed(Offset(215f, h - 40f), 1.5f) { cake(ms) }
        placed(Offset(w - 225f, h - 40f), 1.25f) { giftBox(GiftPose(ms, if (ms % 5000 < 900) 0.8f else 0f, 0f), null) }
    },
)

val CONCEPTS = listOf(STANDARD, XMAS, BIRTHDAY)
fun conceptById(id: String) = CONCEPTS.firstOrNull { it.id == id } ?: STANDARD
