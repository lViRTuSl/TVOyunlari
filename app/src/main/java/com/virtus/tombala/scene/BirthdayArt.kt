package com.virtus.tombala.scene

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.virtus.tombala.ui.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Sürpriz kutusu. Birim: alt orta (0,0), kutu 230x170. */
class GiftPose(val ms: Long, /** Titreme 0..1 */ val shake: Float = 0f, /** Kapak ve yay 0..1 */ val open: Float = 0f)

private fun path(f: Path.() -> Unit) = Path().apply(f)
private val BOX = Color(0xFF7C4DFF)
private val RIB = Color(0xFFFFD23F)

private fun DrawScope.at(o: Offset, rot: Float = 0f, sx: Float = 1f, sy: Float = 1f, f: DrawScope.() -> Unit) {
    drawContext.canvas.save()
    drawContext.transform.translate(o.x, o.y)
    if (rot != 0f) drawContext.transform.rotate(rot, Offset.Zero)
    if (sx != 1f || sy != 1f) drawContext.transform.scale(sx, sy, Offset.Zero)
    f()
    drawContext.canvas.restore()
}

private const val SPRING = 185f

/** Yayın ucundaki topun merkezi. */
fun giftBall(p: GiftPose) = Offset(sin(p.ms / 90f) * 5f * p.open, -150f - (SPRING + sin(p.ms / 70f) * 9f) * p.open)

fun DrawScope.giftBox(p: GiftPose, held: (DrawScope.(Offset) -> Unit)?) {
    val t = p.ms / 1000f
    val rot = p.shake * sin(t * 31f) * 2.6f
    val hop = -abs(sin(t * 15f)) * 9f * p.shake
    drawOval(Color.Black.copy(alpha = 0.22f), Offset(-145f, -16f), Size(290f, 34f))
    at(Offset(0f, hop), rot, 1f, 1f + 0.02f * sin(t * 2f)) {
        // İç ve yay
        if (p.open > 0.02f) {
            drawOval(Color(0xFF2B1466), Offset(-108f, -184f), Size(216f, 32f))
            val b = giftBall(p); val top = b.y + 24f; val n = 7
            val s = path {
                moveTo(0f, -160f)
                for (i in 0 until n * 2) {
                    val y0 = mix(-160f, top, (i + 0.5f) / (n * 2)); val y1 = mix(-160f, top, (i + 1f) / (n * 2)); val x = if (i % 2 == 0) 34f else -34f
                    quadraticTo(x + b.x * i / (n * 2), y0, b.x * i / (n * 2), y1)
                }
            }
            drawPath(s, Color(0xFF6B7A90), style = Stroke(10f, cap = StrokeCap.Round)); drawPath(s, Color(0xFFDDE6F2), style = Stroke(5f, cap = StrokeCap.Round))
            held?.invoke(this, b)
        }
        drawRoundRect(Brush.horizontalGradient(listOf(BOX.lighter(0.25f), BOX, BOX.darker(0.3f)), -115f, 115f), Offset(-115f, -170f), Size(230f, 170f), CornerRadius(14f))
        for ((x, y) in DOTS) drawCircle(Color.White.copy(alpha = 0.22f), 9f, Offset(x, y))
        drawRect(Brush.horizontalGradient(listOf(RIB.lighter(0.35f), RIB, RIB.darker(0.18f)), -20f, 20f), Offset(-20f, -170f), Size(40f, 170f))
        // Kapak: solundan açılır
        val lid = -118f * outBack(p.open) + p.shake * sin(t * 37f) * 3f
        at(Offset(-126f, -168f), lid) {
            drawRoundRect(Brush.horizontalGradient(listOf(BOX.lighter(0.4f), BOX.lighter(0.12f), BOX.darker(0.2f)), 0f, 252f), Offset(0f, -40f), Size(252f, 46f), CornerRadius(12f))
            drawRect(RIB, Offset(106f, -40f), Size(40f, 46f))
            // Fiyonk
            for (sx in listOf(-1f, 1f)) {
                val loop = path { moveTo(126f, -42f); cubicTo(126f + sx * 20f, -98f, 126f + sx * 92f, -98f, 126f + sx * 78f, -58f); quadraticTo(126f + sx * 60f, -36f, 126f, -42f); close() }
                drawPath(loop, RIB); drawPath(loop, RIB.darker(0.22f), style = Stroke(3.5f))
                drawOval(RIB.darker(0.30f), Offset(126f + sx * 48f - 15f, -74f), Size(30f, 18f))
            }
            drawCircle(RIB.lighter(0.3f), 14f, Offset(126f, -48f)); drawCircle(RIB.darker(0.22f), 14f, Offset(126f, -48f), style = Stroke(3f))
        }
    }
}

private val DOTS = listOf(-88f to -140f, -52f to -112f, -90f to -78f, -50f to -46f, -86f to -20f, 52f to -138f, 88f to -108f, 50f to -76f, 90f to -44f, 54f to -16f)

/** Mumları titreyen iki katlı pasta. Alt orta (0,0), boy yaklaşık 250. */
fun DrawScope.cake(ms: Long) {
    drawOval(Color.Black.copy(alpha = 0.18f), Offset(-105f, -12f), Size(210f, 26f))
    drawPath(path { moveTo(-20f, -30f); lineTo(20f, -30f); lineTo(38f, 0f); lineTo(-38f, 0f); close() }, Color(0xFFB9C6DB))
    drawOval(Color(0xFFE8EEF8), Offset(-104f, -44f), Size(208f, 26f))
    fun tier(y: Float, hw: Float, h: Float, c: Color, drip: Color, seed: Int) {
        drawRoundRect(Brush.horizontalGradient(listOf(c.lighter(0.35f), c, c.darker(0.16f)), -hw, hw), Offset(-hw, y - h), Size(hw * 2, h), CornerRadius(12f))
        val n = 7
        drawRoundRect(drip, Offset(-hw - 2f, y - h - 4f), Size(hw * 2 + 4f, 22f), CornerRadius(11f))
        for (i in 0 until n) { val x = -hw + hw * 2 * (i + 0.5f) / n; val l = 14f + 13f * ((i * 5 + seed) % 4) / 3f; drawLine(drip, Offset(x, y - h + 8f), Offset(x, y - h + 8f + l), hw * 2 / n * 0.72f, StrokeCap.Round) }
        for (i in 0 until 9) drawCircle(BALL_COLORS[(i + seed) % 9], 4.5f, Offset(-hw + 14f + (hw * 2 - 28f) * i / 8f, y - 12f - (i % 2) * 8f))
    }
    tier(-32f, 88f, 82f, Color(0xFFFF8FB8), Color(0xFFFFF6FA), 0)
    tier(-114f, 60f, 64f, Color(0xFF8FE3E0), Color(0xFFFF5C9E), 2)
    for (i in 0 until 5) {
        val x = -40f + i * 20f; val c = BALL_COLORS[(i * 2) % 9]
        drawRoundRect(c, Offset(x - 4.5f, -222f), Size(9f, 42f), CornerRadius(4f)); drawLine(Color.White.copy(alpha = 0.7f), Offset(x - 3f, -196f), Offset(x + 3f, -206f), 3f)
        val f = 1f + 0.18f * sin(ms / 70f + i * 2f); val s = sin(ms / 130f + i) * 2f
        drawCircle(Color(0xFFFFC93C).copy(alpha = 0.28f), 17f * f, Offset(x, -236f))
        drawPath(path { moveTo(x - 6.5f, -230f); quadraticTo(x - 7f, -240f, x + s, -236f - 17f * f); quadraticTo(x + 7f, -240f, x + 6.5f, -230f); quadraticTo(x, -222f, x - 6.5f, -230f); close() }, Color(0xFFFF9100))
        drawOval(Color(0xFFFFF3B0), Offset(x - 3f, -238f), Size(6f, 11f))
    }
}

fun DrawScope.balloon(c: Offset, r: Float, color: Color, sway: Float) {
    drawPath(path { moveTo(c.x, c.y + r * 1.22f); cubicTo(c.x + sway, c.y + r * 1.9f, c.x - sway, c.y + r * 2.6f, c.x + sway * 0.6f, c.y + r * 3.3f) }, Color.White.copy(alpha = 0.55f), style = Stroke(2.4f))
    drawPath(path { moveTo(c.x - r * 0.13f, c.y + r * 1.26f); lineTo(c.x + r * 0.13f, c.y + r * 1.26f); lineTo(c.x, c.y + r * 1.08f); close() }, color.darker(0.2f))
    drawOval(Brush.radialGradient(0f to color.lighter(0.5f), 0.5f to color, 1f to color.darker(0.28f), center = c + Offset(-r * 0.32f, -r * 0.4f), radius = r * 1.7f), Offset(c.x - r, c.y - r * 1.12f), Size(r * 2, r * 2.26f))
    drawOval(Color.White.copy(alpha = 0.5f), Offset(c.x - r * 0.58f, c.y - r * 0.78f), Size(r * 0.34f, r * 0.52f))
}

/** Yukarı süzülen balonlar. */
fun DrawScope.risingBalloons(ms: Long, w: Float, h: Float, count: Int, size: Float) {
    for (i in 0 until count) {
        val k = (i * 53 % 100) / 100f; val r = size * (0.7f + 0.6f * k)
        val y = h + r * 1.5f - (ms * (0.09f + 0.07f * k) + i * 311f) % (h + r * 6f)
        balloon(Offset(w * ((i * 41 + 7) % 100) / 100f + sin(ms / 900f + i) * 18f, y), r, BALL_COLORS[(i * 4) % 9], sin(ms / 600f + i) * 14f)
    }
}

/** Bayrak süsü. */
fun DrawScope.bunting(ms: Long, w: Float, y: Float, sag: Float, size: Float) {
    val n = (w / (size * 1.25f)).toInt().coerceAtLeast(4)
    fun p(u: Float) = Offset(w * u, y + sag * 4 * u * (1 - u))
    drawPath(path { moveTo(0f, y); quadraticTo(w / 2, y + sag * 2, w, y) }, Color.White.copy(alpha = 0.8f), style = Stroke(3f))
    for (i in 0 until n) {
        val a = p((i + 0.12f) / n); val b = p((i + 0.88f) / n); val m = Offset((a.x + b.x) / 2 + sin(ms / 500f + i) * size * 0.12f, (a.y + b.y) / 2 + size)
        val c = BALL_COLORS[(i * 2) % 9]
        drawPath(path { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(m.x, m.y); close() }, c)
        drawCircle(Color.White.copy(alpha = 0.55f), size * 0.12f, Offset(m.x, (a.y + m.y) / 2 - size * 0.08f))
    }
}

/** Havai fişek: patlamalar sırayla, yeri ve rengi yalnız zamandan. */
fun DrawScope.fireworks(ms: Long, w: Float, h: Float, every: Int = 420) {
    if (ms < 0) return
    val life = 1500f
    for (k in (ms / every).toInt() downTo maxOf(0, ((ms - life) / every).toInt())) {
        val age = (ms - k * every) / life; if (age !in 0f..1f) continue
        val fx = abs(sin(k * 12.99f + 1) * 437.58f) % 1f; val fy = abs(sin(k * 78.23f + 2) * 951.13f) % 1f
        val c = Offset(w * (0.06f + 0.88f * fx), h * (0.08f + 0.42f * fy)); val col = BALL_COLORS[(k * 5) % 9]
        val reach = h * (0.16f + 0.10f * fy)
        if (age < 0.1f) drawCircle(col.lighter(0.6f).copy(alpha = 0.6f * (1 - age * 10)), reach * 0.16f, c)
        val e = 1 - (1 - age) * (1 - age) * (1 - age); val fall = h * 0.10f * age * age
        for (ring in 0..1) for (i in 0 until 20) {
            val a = i * 2 * PI.toFloat() / 20 + ring * 0.16f + k; val q = reach * (if (ring == 0) 1f else 0.6f)
            val u = Offset(cos(a), sin(a)); val p = c + u * (q * e) + Offset(0f, fall)
            val cc = (if (ring == 0) col else Color(0xFFFFE9A8)).copy(alpha = (1 - age) * (1 - age).coerceAtMost(1f) + 0.0f)
            drawLine(cc, c + u * (q * e * 0.72f) + Offset(0f, fall * 0.8f), p, 4.5f * (1 - age) + 1f, StrokeCap.Round)
            drawCircle(cc.lighter(0.4f), 4.5f * (1 - age) + 1f, p)
        }
    }
}
