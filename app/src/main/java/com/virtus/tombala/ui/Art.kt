package com.virtus.tombala.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp

// Çizim sahnelerinin ortak, saf yardımcıları.

fun Color.darker(f: Float) = lerp(this, Color.Black, f)
fun Color.lighter(f: Float) = lerp(this, Color.White, f)

fun ease(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
fun outBack(t: Float): Float { val x = t.coerceIn(0f, 1f) - 1; return 1 + 2.4f * x * x * x + 1.4f * x * x }
fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

private val starPath = Path().apply {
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
