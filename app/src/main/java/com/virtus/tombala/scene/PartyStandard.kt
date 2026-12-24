package com.virtus.tombala.scene

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import com.virtus.tombala.engine.Goal
import com.virtus.tombala.engine.Mode
import com.virtus.tombala.ui.*
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

fun goalTitle(goal: Goal, place: Int, mode: Mode): String = when (goal) {
    Goal.CINKO1 -> "1. ÇİNKO!"
    Goal.CINKO2 -> "2. ÇİNKO!"
    Goal.FULL -> (if (mode == Mode.BINGO) "BİNGO!" else "TOMBALA!").let { if (place == 1) it else "$place. $it" }
}

private fun rnd(i: Int, k: Int): Float { val v = sin(i * 12.9898 + k * 78.233) * 43758.5453; return (v - kotlin.math.floor(v)).toFloat() }

/** Durumsuz konfeti: her parçanın yeri yalnız zamandan hesaplanır. */
fun DrawScope.confetti(ms: Long, count: Int, w: Float, h: Float, burst: Boolean) {
    for (i in 0 until count) {
        val delay = rnd(i, 1) * (if (burst) 500 else 3500)
        val t = (ms - delay) / 1000f
        if (t < 0) continue
        val x: Float; val y: Float
        if (burst) {
            // Alt köşelerden fışkırır
            val side = if (i % 2 == 0) 0f else 1f
            val vx = (if (side == 0f) 1 else -1) * w * (0.10f + 0.42f * rnd(i, 2))
            val vy = -h * (0.75f + 0.75f * rnd(i, 3))
            val drag = 1f - 0.12f * min(t, 4f)
            x = side * w + vx * t * drag
            y = h + vy * t + h * 0.42f * t * t
            if (y > h + 30) continue
        } else {
            val fall = h * (0.16f + 0.16f * rnd(i, 3))
            x = w * rnd(i, 2) + sin(t * 2 + i) * 24f
            y = (t * fall) % (h * 1.1f) - h * 0.05f
        }
        val s = 9f + 13f * rnd(i, 4)
        val flip = cos(t * (4 + 5 * rnd(i, 5)) + i)
        val c = BALL_COLORS[i % 9]
        if (i % 5 == 0) star(Offset(x, y), s * 0.8f, c, t * 200 + i)
        else drawRect(if (flip > 0) c else c.darker(0.25f), Offset(x - s / 2, y - s * kotlin.math.abs(flip) * 0.7f), Size(s, s * 1.4f * kotlin.math.abs(flip) + 1f))
    }
}

/** Standart kutlama: kazanan kart yerinden kalkıp ortada büyür, arkasında ışınlar döner, konfeti patlar. */
class CardParty(
    /** Kartların arkasına ve önüne çizilen konsept süsleri. */
    private val back: DrawScope.(ms: Long, w: Float, h: Float, goal: Goal) -> Unit,
    private val front: DrawScope.(ms: Long, w: Float, h: Float, goal: Goal) -> Unit,
) : PartyScene {
    override fun duration(goal: Goal) = if (goal == Goal.FULL) 7000 else 5000

    @Composable
    override fun Show(e: PartyEvent, time: () -> Long, w: Float, h: Float) {
        val theme = LocalTheme.current; val pens = LocalPens.current
        val total = duration(e.goal)
        fun open(ms: Long) = ease(ms / 650f) * (1 - ease((ms - (total - 500)) / 500f))
        val mode = e.winners[0].card.mode
        Box(Modifier.fillMaxSize()) {
            Spacer(Modifier.fillMaxSize().drawWithCache {
                val ray = Path().apply {
                    val len = sqrt(size.width * size.width + size.height * size.height)
                    for (i in 0 until 12) {
                        val a = i * Math.PI / 6
                        moveTo(0f, 0f); lineTo((cos(a) * len).toFloat(), (sin(a) * len).toFloat())
                        lineTo((cos(a + Math.PI / 12) * len).toFloat(), (sin(a + Math.PI / 12) * len).toFloat()); close()
                    }
                }
                onDrawBehind {
                    val ms = time(); val o = open(ms)
                    drawRect(theme.bgBottom.darker(0.3f).copy(alpha = 0.80f * o))
                    drawContext.canvas.save()
                    drawContext.transform.translate(size.width / 2, size.height * 0.56f)
                    drawContext.transform.rotate(ms * 0.012f, Offset.Zero)
                    drawPath(ray, theme.gold.copy(alpha = 0.16f * o))
                    drawContext.canvas.restore()
                    if (o > 0.5f) { val d = density; drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero); back(ms, w, h, e.goal); drawContext.canvas.restore() }
                }
            })
            val n = e.winners.size
            val cols = if (n <= 2) n else ceil(sqrt(n.toFloat())).toInt()
            val rows = ceil(n / cols.toFloat()).toInt()
            val areaW = w * 0.9f; val areaH = h * 0.62f; val gap = 28f
            val aspect = if (mode == Mode.TOMBALA) 2.3f else 0.95f
            val cw = min((areaW - gap * (cols - 1)) / cols, ((areaH - gap * (rows - 1)) / rows) * aspect).coerceAtMost(1250f)
            val ch = cw / aspect
            e.winners.forEachIndexed { i, look ->
                val r = i / cols; val inRow = if (r == rows - 1) n - r * cols else cols
                val tx = (w - inRow * cw - (inRow - 1) * gap) / 2 + (i % cols) * (cw + gap)
                val ty = h * 0.60f - (rows * ch + (rows - 1) * gap) / 2 + r * (ch + gap)
                val from = e.slots[i]
                CardFace(look, Modifier.place(Area(tx, ty, cw, ch)).graphicsLayer {
                    val ms = time(); val o = open(ms)
                    transformOrigin = TransformOrigin(0f, 0f)
                    val beat = 1f + 0.018f * sin(ms / 170f) * o
                    scaleX = mix(from.w / cw, 1f, o) * beat; scaleY = mix(from.h / ch, 1f, o) * beat
                    translationX = mix(from.x - tx, 0f, o) * density; translationY = mix(from.y - ty, 0f, o) * density
                    rotationZ = sin(o * Math.PI.toFloat()) * -5f
                })
            }
            Spacer(Modifier.fillMaxSize().drawBehind {
                val ms = time(); val o = open(ms); val d = density
                drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
                // Süsler aşağıdan yükselir
                drawContext.canvas.save(); drawContext.transform.translate(0f, (1 - o) * h * 0.5f)
                if (o > 0f) front(ms, w, h, e.goal)
                drawContext.canvas.restore()
                val text = goalTitle(e.goal, e.place, mode)
                val fs = 170f
                val widths = text.map { pens.bold.width(it.toString(), fs) }
                var x = w / 2 - widths.sum() / 2
                text.forEachIndexed { i, ch2 ->
                    val u = outBack((ms - 350 - i * 45) / 380f) * (1 - ease((ms - (total - 450)) / 350f))
                    val cx = x + widths[i] / 2
                    val y = h * 0.135f + sin(ms / 210f + i * 0.6f) * 10f
                    if (u > 0.02f) {
                        pens.bold.draw(this, ch2.toString(), cx + 5, y + 8, fs * u, Color.Black.copy(alpha = 0.45f))
                        pens.bold.draw(this, ch2.toString(), cx, y, fs * u, if (i % 2 == 0) theme.gold else Color.White)
                    }
                    x += widths[i]
                }
                if (e.joke != null) {
                    val p = pens.bold.width(e.joke, 44f).coerceAtMost(w * 0.86f) / 2 + 40f
                    val u = outBack((ms - 700) / 380f) * o
                    if (u > 0.02f) { val a = Area(w / 2 - p * u, h * 0.955f - 38f * u, 2 * p * u, 76f * u); round(a, a.h * 0.5f, PAPER); pens.bold.draw(this, e.joke, a.cx, a.cy, 44f * u, PAPER_INK, a.w - 60f * u) }
                } else if (e.winners.size > 1 && o > 0.9f) pens.medium.draw(this, "Aynı sayıyla tamamladılar, ödül paylaşılıyor", w / 2, h * 0.965f, 38f, Color.White)
                drawContext.canvas.restore()
            })
        }
    }
}

val StandardParty = CardParty({ _, _, _, _ -> }, { ms, w, h, goal -> confetti(ms - 300, if (goal == Goal.FULL) 170 else 110, w, h, burst = true) })
val STANDARD = Concept("standard", "Standart", GlobeScene, StandardParty)
