package com.virtus.tombala.scene

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.virtus.tombala.ui.*
import kotlin.math.sin

/**
 * Çekiliş şakası: torbadan top yerine çıkan nesne. Yalnız görüntüdür; ardından aynı çekilişin gerçek topu gelir.
 * Çizimler özgündür, birim: merkez (0,0), yarıçap yaklaşık 100.
 */
enum class Gag(val text: String, internal val paint: DrawScope.(ms: Float) -> Unit) {
    RABBIT("Tavşan da oynamak istemiş!", { rabbit(it) }),
    CARROT("Bu top değil, havuç!", { carrot() }),
    PIGEON("Güvercin çıktı, top nerede?", { pigeon(it) }),
    SOCK("Kayıp çorap bulundu!", { sock() }),
    DUCK("Vak! Sayı değil, ördek!", { duck(it) }),
    BANANA("Muz çıktı, sayı çıkmadı!", { banana() }),
    FISH("Bu balık buraya nasıl girdi?", { fish(it) });

    companion object {
        /** Şaka çekilişinin süreleri: normal çıkış, seyretme payı, uçuş yok. */
        fun timing(t: Timing) = Timing(t.spin, t.reveal, 1500, 0)
        /** Ardından gelen gerçek çekiliş: karışma kısadır. */
        fun after(t: Timing) = t.copy(spin = (t.spin * 0.6f).toInt())
        const val EXIT = 380f
    }
}

/** Nesneyi [c] noktasında [r] yarıçapında çizer. */
fun DrawScope.gag(g: Gag, c: Offset, r: Float, ms: Float, tilt: Float = 0f) {
    drawContext.canvas.save()
    drawContext.transform.translate(c.x, c.y); drawContext.transform.scale(r / 100f, r / 100f, Offset.Zero); drawContext.transform.rotate(tilt, Offset.Zero)
    with(g) { paint(ms) }
    drawContext.canvas.restore()
}

/** Büyük topun yerinde nesne ve altında sözü. [t] çekilişin başından beri geçen süre. */
fun DrawScope.gagShow(gag: Gag, pens: Pens, tm: Timing, t: Float, at: Offset, r: Float, u: Float) {
    val out = ((t - (tm.total - Gag.EXIT)) / Gag.EXIT).coerceIn(0f, 1f)
    val g = StageGeo(size.width, size.height)
    val hop = if (u >= 1f) kotlin.math.abs(sin((t - tm.spin - tm.reveal) / 190f)) * r * 0.10f else 0f
    // Güvercin uçup gider, ötekiler aşağı düşer
    val p = if (gag == Gag.PIGEON) at + Offset(out * r * 2.2f, -hop - out * out * r * 3f) else at + Offset(0f, -hop + out * out * r * 3.4f)
    drawCircle(Color.White.copy(alpha = 0.14f * (1 - out)), r * 1.25f, at)
    clipStage { gag(gag, p, r, t, if (u < 1f) (1 - u) * 200f else sin(t / 150f) * 7f + out * 60f) }
    if (u < 1f) return
    val a = minOf(1f, (t - tm.spin - tm.reveal) / 160f) * (1 - out)
    val fs = size.height * 0.082f; val w = minOf(pens.bold.width(gag.text, fs) + fs * 1.2f, size.width * 0.56f); val h = fs * 1.55f
    val x = minOf(g.spot.x, size.width - w / 2 - 4f); val y = g.spot.y + g.br * 1.24f
    drawRoundRect(Color(0xFFFFF7E0).copy(alpha = a), Offset(x - w / 2, y - h / 2), Size(w, h), CornerRadius(h / 2))
    pens.bold.draw(this, gag.text, x, y, fs, Color(0xFF241B4B).copy(alpha = a), w - fs * 0.8f)
}

/** Düşen nesne sahnenin dışına, sayı tablosunun üstüne taşmaz. */
private inline fun DrawScope.clipStage(f: DrawScope.() -> Unit) {
    drawContext.canvas.save(); drawContext.canvas.clipRect(0f, -size.height, size.width, size.height); f(); drawContext.canvas.restore()
}

private fun shape(f: Path.() -> Unit) = Path().apply { f(); close() }
private fun DrawScope.oval(cx: Float, cy: Float, rx: Float, ry: Float, c: Color) = drawOval(c, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))
private fun DrawScope.dot(cx: Float, cy: Float, r: Float, c: Color) = drawCircle(c, r, Offset(cx, cy))
private fun DrawScope.eye(cx: Float, cy: Float, r: Float) { dot(cx, cy, r, Color(0xFF1D1836)); dot(cx - r * 0.3f, cy - r * 0.35f, r * 0.36f, Color.White) }
private fun DrawScope.turned(deg: Float, x: Float, y: Float, f: DrawScope.() -> Unit) { drawContext.canvas.save(); drawContext.transform.rotate(deg, Offset(x, y)); f(); drawContext.canvas.restore() }
private val INK = Color(0xFF1D1836)

private val CARROT_BODY = shape { moveTo(-34f, -38f); cubicTo(-14f, -56f, 14f, -56f, 34f, -38f); cubicTo(38f, 10f, 14f, 70f, 0f, 98f); cubicTo(-14f, 70f, -38f, 10f, -34f, -38f) }
private fun DrawScope.carrot() = turned(18f, 0f, 0f) {
    for ((a, l) in listOf(-32f to 46f, 0f to 58f, 30f to 48f)) turned(a, 0f, -44f) { oval(0f, -44f - l / 2, 11f, l / 2 + 6f, if (a == 0f) Color(0xFF4CC36A) else Color(0xFF2E9E50)) }
    drawPath(CARROT_BODY, Color(0xFFFF8A1E))
    clipPath(CARROT_BODY) {
        oval(-26f, 10f, 12f, 70f, Color(0xFFFFB057))
        for ((x, y) in listOf(16f to -16f, -10f to 8f, 14f to 30f, -4f to 54f)) drawLine(Color(0xFFD96A0B), Offset(x - 13f, y), Offset(x + 13f, y + 3f), 5f, StrokeCap.Round)
    }
    eye(-12f, -14f, 6.5f); eye(13f, -14f, 6.5f)
    drawArc(INK, 20f, 140f, false, Offset(-10f, -14f), Size(21f, 20f), style = Stroke(4f, cap = StrokeCap.Round))
}

private fun DrawScope.rabbit(ms: Float) {
    val f = sin(ms / 130f) * 5f; val fur = Color(0xFFF4EFE9); val pink = Color(0xFFFFB3C4)
    for (s in listOf(-1f, 1f)) turned(s * (12f + f), s * 22f, -20f) { oval(s * 24f, -64f, 15f, 42f, fur); oval(s * 24f, -60f, 7.5f, 31f, pink) }
    oval(0f, 28f, 66f, 58f, Color(0xFFDCD3C8)); oval(0f, 24f, 64f, 56f, fur)
    oval(-38f, 40f, 13f, 9f, pink.copy(alpha = 0.7f)); oval(38f, 40f, 13f, 9f, pink.copy(alpha = 0.7f))
    eye(-24f, 12f, 10f); eye(24f, 12f, 10f)
    oval(-11f, 41f, 14f, 11f, Color.White); oval(11f, 41f, 14f, 11f, Color.White); oval(0f, 32f, 8f, 5.5f, Color(0xFFFF7F9C))
    drawRoundRect(Color.White, Offset(-8.5f, 49f), Size(8f, 17f), CornerRadius(2f)); drawRoundRect(Color.White, Offset(0.5f, 49f), Size(8f, 17f), CornerRadius(2f))
    drawLine(Color(0xFFC9BFB2), Offset(0f, 50f), Offset(0f, 65f), 1.6f)
    for (s in listOf(-1f, 1f)) for (k in -1..1) drawLine(Color(0xFFB7AB9C), Offset(s * 26f, 40f + k * 5f), Offset(s * 74f, 38f + k * 13f), 2f, StrokeCap.Round)
}

private val PIGEON_TAIL = shape { moveTo(-40f, 26f); lineTo(-96f, 30f); lineTo(-90f, 48f); lineTo(-98f, 60f); lineTo(-30f, 56f) }
private val PIGEON_WING = shape { moveTo(22f, 6f); cubicTo(-6f, -20f, -58f, -14f, -76f, 20f); cubicTo(-52f, 24f, -34f, 40f, 0f, 40f); cubicTo(18f, 38f, 28f, 22f, 22f, 6f) }
private fun DrawScope.pigeon(ms: Float) {
    val body = Color(0xFF9DAAC0)
    for (x in listOf(-6f, 14f)) { drawLine(Color(0xFFE8685A), Offset(x, 66f), Offset(x, 92f), 5f, StrokeCap.Round); drawLine(Color(0xFFE8685A), Offset(x - 9f, 93f), Offset(x + 11f, 93f), 5f, StrokeCap.Round) }
    drawPath(PIGEON_TAIL, Color(0xFF66738C))
    oval(0f, 32f, 58f, 42f, body); turned(-20f, 40f, 0f) { oval(38f, -8f, 21f, 40f, Color(0xFF3FA08C)) }; oval(36f, 14f, 24f, 14f, Color(0xFF8C6BC0))
    dot(48f, -44f, 26f, body); drawPath(shape { moveTo(70f, -52f); lineTo(97f, -40f); lineTo(70f, -34f) }, Color(0xFFFFA93B)); oval(70f, -50f, 7f, 5f, Color.White)
    dot(54f, -50f, 8.5f, Color(0xFFFF8A3D)); eye(54f, -50f, 5.2f)
    turned(sin(ms / 85f) * 24f - 8f, 22f, 10f) { drawPath(PIGEON_WING, Color(0xFFB9C4D6)); drawPath(PIGEON_WING, Color(0xFF66738C), style = Stroke(4f)); drawLine(Color(0xFF66738C), Offset(-52f, 12f), Offset(-8f, 22f), 6f, StrokeCap.Round) }
}

private val SOCK = shape { moveTo(-46f, -78f); lineTo(14f, -78f); lineTo(16f, 14f); cubicTo(22f, 34f, 60f, 30f, 74f, 48f); cubicTo(88f, 74f, 66f, 90f, 40f, 88f); cubicTo(0f, 88f, -44f, 76f, -44f, 36f) }
private fun DrawScope.sock() = turned(-8f, 0f, 0f) {
    drawPath(SOCK, Color(0xFFE94B5B))
    clipPath(SOCK) {
        for (i in 0..3) drawRect(Color.White, Offset(-80f, -44f + i * 26f), Size(100f, 11f))
        dot(74f, 74f, 30f, Color(0xFF2EC4B6)); dot(-42f, 66f, 26f, Color(0xFF2EC4B6))
        turned(12f, -10f, 34f) { drawRect(Color(0xFFFFD166), Offset(-24f, 34f), Size(28f, 24f)) }
    }
    drawRoundRect(Color(0xFF2EC4B6), Offset(-52f, -92f), Size(72f, 26f), CornerRadius(9f))
    for (i in 0..3) drawLine(INK, Offset(-26f + i * 8f, 28f), Offset(-26f + i * 8f, 36f), 2.4f, StrokeCap.Round)
    for ((a, x) in listOf(0f to -20f, 160f to 14f, 260f to -2f)) { val y = -106f - sin(a) * 6f; drawArc(Color(0xFFA7E05A), 180f, 200f, false, Offset(x - 5f, y), Size(12f, 12f), style = Stroke(3.4f, cap = StrokeCap.Round)) }
}

private fun DrawScope.duck(ms: Float) {
    val y = Color(0xFFFFD43B); val open = 4f + 5f * kotlin.math.abs(sin(ms / 160f))
    drawPath(shape { moveTo(-58f, 34f); lineTo(-96f, 2f); lineTo(-40f, 8f) }, Color(0xFFF2B705))
    oval(-6f, 46f, 70f, 42f, Color(0xFFF2B705)); oval(-6f, 41f, 69f, 41f, y); dot(28f, -26f, 42f, y)
    oval(-22f, 40f, 34f, 21f, Color(0xFFF2B705)); oval(-24f, 35f, 31f, 18f, Color(0xFFFFE27A))
    oval(74f, -20f + open, 25f, 9f, Color(0xFFE8590C)); oval(75f, -26f, 28f, 10f, Color(0xFFFF8A1E))
    eye(38f, -40f, 9.5f); oval(40f, -6f, 9f, 6f, Color(0xFFFFA8A8).copy(alpha = 0.7f))
    turned(-10f, 20f, -68f) { drawLine(Color(0xFFF2B705), Offset(18f, -66f), Offset(8f, -86f), 7f, StrokeCap.Round); drawLine(Color(0xFFF2B705), Offset(24f, -66f), Offset(26f, -90f), 7f, StrokeCap.Round) }
}

private val BANANA = shape { moveTo(-62f, -66f); cubicTo(-72f, 20f, -10f, 82f, 78f, 62f); cubicTo(90f, 58f, 92f, 46f, 82f, 40f); cubicTo(20f, 36f, -18f, -6f, -36f, -72f) }
private fun DrawScope.banana() = turned(6f, 0f, 0f) {
    drawPath(BANANA, Color(0xFFFFD83D))
    clipPath(BANANA) { drawPath(Path().apply { moveTo(-60f, -50f); cubicTo(-58f, 26f, 0f, 74f, 84f, 58f) }, Color(0xFFE9B010), style = Stroke(15f)) }
    drawLine(Color(0xFF7A5A1E), Offset(-49f, -68f), Offset(-54f, -90f), 14f, StrokeCap.Round); dot(85f, 50f, 9f, Color(0xFF5B431A))
    eye(-22f, 0f, 8f); eye(2f, 24f, 8f)
    drawArc(INK, 0f, 130f, false, Offset(-34f, 8f), Size(28f, 26f), style = Stroke(4.5f, cap = StrokeCap.Round))
}

private fun DrawScope.fish(ms: Float) {
    val k = sin(ms / 110f)
    turned(k * 9f, -40f, 0f) { drawPath(shape { moveTo(-44f, 0f); lineTo(-98f, -44f); cubicTo(-82f, -14f, -82f, 14f, -98f, 44f) }, Color(0xFF1C7ED6)) }
    drawPath(shape { moveTo(-26f, -36f); cubicTo(-10f, -82f, 30f, -72f, 42f, -36f) }, Color(0xFF1C7ED6))
    oval(12f, 0f, 74f, 48f, Color(0xFF4DABF7)); oval(18f, 18f, 56f, 26f, Color(0xFFA5D8FF))
    for (i in 0..2) drawArc(Color(0xFF1C7ED6), -70f, 140f, false, Offset(-44f + i * 21f, -24f), Size(24f, 46f), style = Stroke(4f, cap = StrokeCap.Round))
    dot(54f, -14f, 15f, Color.White); eye(57f, -13f, 8.5f)
    oval(86f, 10f, 7f, 5f + 4f * kotlin.math.abs(k), Color(0xFFE8596B))
    for (i in 0..1) { val u = (ms / 900f + i * 0.5f) % 1f; drawCircle(Color.White.copy(alpha = 0.8f * (1 - u)), 6f + 4f * i, Offset(94f + i * 8f, -20f - u * 70f), style = Stroke(3f)) }
}
