package com.virtus.tombala.ui

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.virtus.tombala.R
import kotlin.math.cos

val Fredoka = FontFamily(Font(R.font.fredoka_bold, FontWeight.Bold), Font(R.font.fredoka_medium, FontWeight.Medium))

/** Sayı ve kısa yazıları doğrudan tuvale basar; TV kutularında metin düzeni hesabından çok daha ucuzdur. */
class Pen(typeface: Typeface) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.typeface = typeface; textAlign = Paint.Align.CENTER }
    private val capRatio: Float = Rect().let { paint.textSize = 100f; paint.getTextBounds("8", 0, 1, it); it.height() / 100f }

    fun width(text: String, size: Float): Float { paint.textSize = size; return paint.measureText(text) }

    fun draw(s: DrawScope, text: String, cx: Float, cy: Float, size: Float, color: Color, maxWidth: Float = 0f, align: Paint.Align = Paint.Align.CENTER) {
        paint.textSize = size
        paint.textScaleX = 1f
        if (maxWidth > 0f) {
            val w = paint.measureText(text)
            if (w > maxWidth) {
                paint.textScaleX = maxOf(0.8f, maxWidth / w)
                if (w * 0.8f > maxWidth) paint.textSize = size * maxWidth / (w * 0.8f)
            }
        }
        paint.color = color.toArgb()
        paint.textAlign = align
        val base = cy + paint.textSize * capRatio / 2
        s.drawIntoCanvas { it.nativeCanvas.drawText(text, cx, base, paint) }
        paint.textScaleX = 1f
    }
}

class Pens(val bold: Pen, val narrow: Pen, val medium: Pen)

val LocalPens = staticCompositionLocalOf<Pens> { error("Pens yok") }

@Composable
fun rememberPens(): Pens {
    val c = LocalContext.current
    return remember {
        fun p(id: Int) = Pen(ResourcesCompat.getFont(c, id)!!)
        Pens(p(R.font.fredoka_bold), p(R.font.fredoka_narrow), p(R.font.fredoka_medium))
    }
}

fun DrawScope.round(b: Area, r: Float, color: Color) =
    drawRoundRect(color, Offset(b.x, b.y), Size(b.w, b.h), CornerRadius(r))

fun DrawScope.round(b: Area, r: Float, brush: Brush) =
    drawRoundRect(brush, Offset(b.x, b.y), Size(b.w, b.h), CornerRadius(r))

fun DrawScope.roundLine(b: Area, r: Float, color: Color, width: Float) =
    drawRoundRect(color, Offset(b.x, b.y), Size(b.w, b.h), CornerRadius(r), style = Stroke(width))

fun Area.inset(d: Float) = Area(x + d, y + d, w - 2 * d, h - 2 * d)

/** Büyük, parlak tombala topu. [spin] radyan: sayı yüzü topla birlikte döner. */
fun DrawScope.bigBall(pen: Pen, number: Int?, c: Offset, r: Float, color: Color, spin: Float = 0f) {
    drawCircle(Color.Black.copy(alpha = 0.28f), r * 1.02f, c + Offset(r * 0.06f, r * 0.12f))
    drawCircle(
        Brush.radialGradient(
            0f to color.lighter(0.55f), 0.45f to color, 1f to color.darker(0.42f),
            center = c + Offset(-r * 0.32f, -r * 0.38f), radius = r * 1.55f,
        ), r, c,
    )
    val k = cos(spin)
    if (number != null && k > 0.05f) {
        val face = r * 0.62f
        drawOval(Color.White, Offset(c.x - face * k, c.y - face), Size(face * 2 * k, face * 2))
        drawOval(color.darker(0.25f), Offset(c.x - face * k, c.y - face), Size(face * 2 * k, face * 2), style = Stroke(r * 0.05f))
        if (k > 0.35f) drawContext.transform.let {
            it.scale(k, 1f, c)
            pen.draw(this, number.toString(), c.x, c.y, r * 0.86f, PAPER_INK)
            it.scale(1f / k, 1f, c)
        }
    }
    drawOval(Color.White.copy(alpha = 0.55f), Offset(c.x - r * 0.55f, c.y - r * 0.88f), Size(r * 0.7f, r * 0.34f))
}

/** Küçük top: gradyansız, ucuz. */
fun DrawScope.smallBall(pen: Pen, number: Int?, c: Offset, r: Float, color: Color) {
    drawCircle(color.darker(0.3f), r, c)
    drawCircle(color, r * 0.93f, c + Offset(-r * 0.03f, -r * 0.05f))
    if (number != null) {
        drawCircle(Color.White, r * 0.66f, c)
        pen.draw(this, number.toString(), c.x, c.y, r * 0.92f, PAPER_INK, r * 1.2f)
    } else drawCircle(Color.White.copy(alpha = 0.9f), r * 0.42f, c)
    drawCircle(Color.White.copy(alpha = 0.6f), r * 0.16f, c + Offset(-r * 0.45f, -r * 0.55f))
}

fun ease(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
fun outBack(t: Float): Float { val x = t.coerceIn(0f, 1f) - 1; return 1 + 2.4f * x * x * x + 1.4f * x * x }
fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

private val starPath = androidx.compose.ui.graphics.Path().apply {
    for (i in 0 until 10) {
        val a = Math.PI * i / 5 - Math.PI / 2; val r = if (i % 2 == 0) 1.0 else 0.45
        val x = (Math.cos(a) * r).toFloat(); val y = (Math.sin(a) * r).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun DrawScope.star(c: Offset, r: Float, color: Color, angle: Float = 0f) {
    drawContext.canvas.save()
    drawContext.transform.translate(c.x, c.y)
    if (angle != 0f) drawContext.transform.rotate(angle, Offset.Zero)
    drawContext.transform.scale(r, r, Offset.Zero)
    drawPath(starPath, color)
    drawContext.canvas.restore()
}
