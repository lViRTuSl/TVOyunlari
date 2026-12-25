package com.virtus.tombala.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.virtus.tombala.ui.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private fun hash(i: Int, k: Int): Float { val v = sin(i * 12.9898 + k * 78.233) * 43758.5453; return (v - floor(v)).toFloat() }

/** Kartın çevresinde [p] (0..1) konumundaki nokta; sol üstten saat yönünde. */
private fun edge(p: Float, w: Float, h: Float): Offset {
    var d = (p - floor(p)) * 2 * (w + h)
    if (d < w) return Offset(d, 0f); d -= w
    if (d < h) return Offset(w, d); d -= h
    if (d < w) return Offset(w - d, h); d -= w
    return Offset(0f, h - d)
}

private fun DrawScope.halo(w: Float, h: Float, c: Color, a: Float, n: Int) {
    val r = minOf(w, h) * 0.09f
    for (i in 1..n) roundLine(Area(-i * 3f, -i * 3f, w + i * 6f, h + i * 6f), r + i * 3f, c.copy(alpha = a / i), 4f)
}

/** Alev: iki kala kor gibi ısınır, tek kala kartın çevresi tutuşur. */
object FlameHeat : HeatEffect {
    override val id = "flame"
    override val title = "Alev"
    private val path = Path()
    private const val LOOP = 1200f
    private const val FRAMES = 18
    private const val PAD = 44f
    /** Alev yalnız kenardadır; kartın ortası için resim tutulmaz. Sıra: üst, alt, sol, sağ. */
    private fun bands(w: Float, h: Float) = listOf(
        Area(-PAD, -PAD, w + 2 * PAD, PAD + 14f), Area(-PAD, h - PAD, w + 2 * PAD, 2 * PAD),
        Area(-PAD, 14f, 2 * PAD, h - PAD - 14f), Area(w - PAD, 14f, 2 * PAD, h - PAD - 14f),
    )
    private var key = Triple(0f, 0f, 0f)
    private var step = 1
    private val frames = arrayOfNulls<List<ImageBitmap>>(FRAMES)
    fun trim() = frames.fill(null)

    /** Karelerin toplamı: eski Android'de resimler uygulamanın kendi küçük belleğinde durur. */
    private val budget = if (android.os.Build.VERSION.SDK_INT < 26) 24_000_000f else 64_000_000f

    /**
     * Alev kareleri ekranın gerçek pikseliyle bir kez hazırlanır; bütün kartlar aynı kareleri farklı anlardan oynatır.
     * Belleğe sığmazsa çözünürlük değil kare sayısı azalır.
     */
    private fun DrawScope.flame(w: Float, h: Float, ms: Long) {
        val k = density; val bands = bands(w, h)
        if (key != Triple(w, h, k)) {
            key = Triple(w, h, k); frames.fill(null)
            val one = bands.sumOf { (it.w * it.h).toDouble() }.toFloat() * k * k * 4
            step = listOf(1, 2, 3, 6).firstOrNull { FRAMES / it * one <= budget } ?: 6
        }
        val i = ((ms % LOOP.toLong()) * FRAMES / LOOP.toLong()).toInt() / step * step
        val img = frames[i] ?: bands.map { a ->
            ImageBitmap((a.w * k).toInt().coerceAtLeast(1), (a.h * k).toInt().coerceAtLeast(1)).also { b ->
                CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(b), Size(b.width.toFloat(), b.height.toFloat())) {
                    drawContext.transform.scale(b.width / a.w, b.height / a.h, Offset.Zero); drawContext.transform.translate(-a.x, -a.y)
                    val t = (i * LOOP / FRAMES).toLong()
                    tongues(2, w, h, t, 3, 1.15f, Color(0xFFE8290B).copy(alpha = 0.88f))
                    tongues(2, w, h, t + 340, 3, 0.80f, Color(0xFFFF8A00))
                    tongues(2, w, h, t + 720, 3, 0.46f, Color(0xFFFFE680))
                }
            }
        }.also { frames[i] = it }
        // Birim ölçüsü yuvarlanmasın diye şeritler piksel ölçeğinde basılır
        drawContext.canvas.save(); drawContext.transform.scale(1 / k, 1 / k, Offset.Zero)
        bands.forEachIndexed { n, a -> val x = kotlin.math.round(a.x * k).toInt(); val y = kotlin.math.round(a.y * k).toInt(); drawImage(img[n], dstOffset = IntOffset(x, y), dstSize = IntSize(kotlin.math.round((a.x + a.w) * k).toInt() - x, kotlin.math.round((a.y + a.h) * k).toInt() - y)) }
        drawContext.canvas.restore()
    }

    private fun DrawScope.tongues(level: Int, w: Float, h: Float, ms: Long, seed: Int, scale: Float, color: Color) {
        path.reset()
        val hh = (7f + h * 0.05f) * scale
        fun tongue(x: Float, y: Float, bw: Float, i: Int, lean: Float) {
            // Döngü LOOP ms'de kapanır, böylece kareler önbellekten tekrar oynatılabilir
            val t = ms / LOOP * 2 * Math.PI.toFloat()
            val k = 0.55f + 0.45f * sin(t * (1 + (hash(i, seed) * 3).toInt()) + i * 1.9f)
            val tip = hh * (0.6f + 0.7f * hash(i, 3)) * (0.55f + 0.65f * k)
            val sway = sin(t + i * 2.4f) * bw * 0.35f + lean
            path.moveTo(x - bw / 2, y)
            path.quadraticTo(x - bw * 0.42f + sway * 0.2f, y - tip * 0.5f, x + sway, y - tip)
            path.quadraticTo(x + bw * 0.46f + sway * 0.2f, y - tip * 0.45f, x + bw / 2, y)
            path.close()
        }
        val bw = 27f * scale
        val n = (w / 21f).toInt()
        for (i in 0..n) {
            val x = w * i / n
            tongue(x, 5f, bw, i, 0f)
            tongue(x, h + 13f, bw, i + 50, 0f)
        }
        val m = (h / 19f).toInt()
        for (i in 1..m) {
            val y = h * i / m + 6f
            tongue(1f, y, bw * 0.75f, i + 100, -9f * scale)
            tongue(w - 1f, y, bw * 0.75f, i + 150, 9f * scale)
        }
        drawPath(path, color)
    }

    override fun DrawScope.paint(level: Int, w: Float, h: Float, ms: Long, colors: CardColors, seed: Int) {
        val r = minOf(w, h) * 0.09f
        val p = 0.5f + 0.5f * sin(ms / (if (level == 2) 120f else 380f) + seed)
        if (level == 1) {
            halo(w, h, Color(0xFFFFA726), 0.30f + 0.35f * p, 2)
            roundLine(Area(0f, 0f, w, h), r, Color(0xFFFFC23C).copy(alpha = 0.55f + 0.45f * p), 4f)
        } else {
            halo(w, h, Color(0xFFFF3D00), 0.45f + 0.3f * p, 4)
            flame(w, h, ms + seed * 217L)
        }
        // Kıvılcımlar
        val n = if (level == 2) 12 else 4
        for (i in 0 until n) {
            val life = 900f + 700f * hash(i, 7)
            val u = ((ms + 1600 * hash(i, 8)) % life) / life
            val x = w * hash(i, 9 + (ms / life).toInt() % 13) + sin(u * 7 + i) * 8f
            drawCircle(Color(0xFFFFD54F).copy(alpha = 1 - u), 3.4f * (1 - u * 0.6f), Offset(x, h * (1 - u * 1.15f)))
        }
    }

    override fun shake(level: Int, ms: Long) = if (level < 2) Offset.Zero else Offset(sin(ms / 23f) * 1.6f, sin(ms / 31f) * 1.2f)
}

/** Patlamak üzere: fitil kartın çevresinde yanar, tek kala kart şişip kızarır. */
object BombHeat : HeatEffect {
    override val id = "bomb"
    override val title = "Bomba"

    override fun DrawScope.paint(level: Int, w: Float, h: Float, ms: Long, colors: CardColors, seed: Int) {
        val r = minOf(w, h) * 0.09f
        val lap = if (level == 2) 1700f else 5200f
        val u = ((ms + seed * 400) % lap) / lap
        val beat = if (level == 2) abs(sin(ms / 140f)) else 0.5f + 0.5f * sin(ms / 420f)
        if (level == 2) { drawRoundRect(Color(0xFFFF1744).copy(alpha = 0.26f * beat), Offset.Zero, Size(w, h), androidx.compose.ui.geometry.CornerRadius(r)); halo(w, h, Color(0xFFFF1744), 0.35f + 0.5f * beat, 4) }
        // Fitil: yanmamış kısım açık, yanmış kısım koyu kırmızı
        roundLine(Area(1f, 1f, w - 2, h - 2), r, Color(0xFFE9D8A6), 5f)
        val steps = 46
        for (i in 0 until steps) {
            val a = u * i / steps; val b = u * (i + 1) / steps
            val pa = edge(a, w, h); val pb = edge(b, w, h)
            if (pa.x == pb.x || pa.y == pb.y) drawLine(Color(0xFF5A1A12), pa, pb, 6f)
        }
        val s = edge(u, w, h)
        for (i in 0 until 9) {
            val a = hash(i, (ms / 60).toInt() % 97) * 6.28f; val l = (if (level == 2) 24f else 15f) * (0.4f + hash(i, (ms / 45).toInt() % 89))
            drawLine(if (i % 2 == 0) Color(0xFFFFE082) else Color(0xFFFF9100), s, s + Offset(cos(a) * l, sin(a) * l), 2.6f, StrokeCap.Round)
        }
        drawCircle(Color(0xFFFF9100).copy(alpha = 0.5f), 12f, s); drawCircle(Color.White, 6f, s)
        // Bomba simgesi başlığın ortasında
        val br = h * 0.085f * (1f + 0.22f * beat * (level - 1)); val c = Offset(w * 0.66f, h * 0.112f)
        drawCircle(if (level == 2 && beat > 0.6f) Color(0xFFFF1744) else Color(0xFF22202E), br, c)
        drawCircle(Color.White, br, c, style = Stroke(2f))
        drawCircle(Color.White.copy(alpha = 0.7f), br * 0.22f, c + Offset(-br * 0.35f, -br * 0.35f))
        val f = c + Offset(br * 0.95f, -br * 0.95f)
        drawLine(Color(0xFFE9D8A6), c + Offset(br * 0.6f, -br * 0.65f), f, 3.5f, StrokeCap.Round)
        star(f, br * (0.45f + 0.25f * beat), Color(0xFFFFC400), ms * 0.3f)
    }

    override fun scale(level: Int, ms: Long) = if (level < 2) 1f else 1f + 0.022f * abs(sin(ms / 140f))
}

/** Elektrik: kartın çevresinde ark atar, tek kala yıldırımlar kartı sarar. */
object ElectricHeat : HeatEffect {
    override val id = "electric"
    override val title = "Elektrik"
    private val path = Path()

    override fun DrawScope.paint(level: Int, w: Float, h: Float, ms: Long, colors: CardColors, seed: Int) {
        val r = minOf(w, h) * 0.09f
        val frame = (ms / 70).toInt()
        val on = level == 2 || (ms / 700 + seed) % 3 != 1L
        val p = 0.5f + 0.5f * sin(ms / 160f + seed)
        halo(w, h, Color(0xFF00B0FF), (if (level == 2) 0.6f else 0.28f) * (0.6f + 0.4f * p), if (level == 2) 4 else 2)
        roundLine(Area(0f, 0f, w, h), r, Color(0xFF80E5FF).copy(alpha = if (level == 2) 0.9f else 0.55f), 3.5f)
        if (!on) return
        val bolts = if (level == 2) 5 else 2
        path.reset()
        for (b in 0 until bolts) {
            val from = hash(b, seed + 5) + ms * (if (level == 2) 0.00022f else 0.00012f)
            val len = if (level == 2) 0.17f else 0.10f; val n = 9
            for (i in 0..n) {
                val e = edge(from + len * i / n, w, h)
                val j = if (i == 0 || i == n) 0f else 1f
                val x = e.x + (hash(i + b * 20, frame % 101) - 0.5f) * 24f * j; val y = e.y + (hash(i + b * 20, frame % 103 + 7) - 0.5f) * 24f * j
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                if (level == 2 && i == n / 2 && hash(b, frame % 61) > 0.45f) {
                    val inx = x + (w / 2 - e.x) * 0.16f; val iny = y + (h / 2 - e.y) * 0.4f
                    path.lineTo((x + inx) / 2 + 9f, (y + iny) / 2 - 7f); path.lineTo(inx, iny); path.moveTo(x, y)
                }
            }
        }
        drawPath(path, Color(0xFF00B0FF).copy(alpha = 0.55f), style = Stroke(8f, cap = StrokeCap.Round))
        drawPath(path, Color.White, style = Stroke(2.8f, cap = StrokeCap.Round))
        if (level == 2 && frame % 17 == seed % 17) drawRoundRect(Color.White.copy(alpha = 0.28f), Offset.Zero, Size(w, h), androidx.compose.ui.geometry.CornerRadius(r))
    }

    override fun shake(level: Int, ms: Long) = if (level < 2 || (ms / 70) % 5 > 1) Offset.Zero else Offset(sin(ms / 9f) * 2.2f, cos(ms / 11f) * 1.6f)
}

object NoHeat : HeatEffect {
    override val id = "off"
    override val title = "Kapalı"
    override fun DrawScope.paint(level: Int, w: Float, h: Float, ms: Long, colors: CardColors, seed: Int) {}
}

val HEATS = listOf(FlameHeat, BombHeat, ElectricHeat, NoHeat)
fun heatById(id: String): HeatEffect = HEATS.firstOrNull { it.id == id } ?: FlameHeat
