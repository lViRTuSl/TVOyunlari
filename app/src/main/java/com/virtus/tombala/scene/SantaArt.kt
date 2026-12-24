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
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Noel Baba'nın o anki duruşu. Birim: ayak ortası (0,0), boy yaklaşık 390. */
class SantaPose(
    val ms: Long,
    /** El: 0 çuvalın ağzında, 1 çuvalın içinde. */
    val dive: Float = 0f,
    /** El havaya kalktı mı (0..1). */
    val lift: Float = 0f,
    val cheer: Float = 0f,
) {
    /** Kutlamada çuvalsız, kolu havada sallanır. */
    val waving get() = cheer > 0f
    private val t = ms / 1000f
    val stir = dive * (1 - lift)
    val hand: Offset = run {
        val rest = Offset(128f, -178f)
        val inside = Offset(172f + sin(t * 9.5f) * 20f, -118f + sin(t * 13f) * 12f)
        val up = Offset(142f + sin(t * 3f) * 3f, -352f + sin(t * 5f) * 3f)
        val a = mixO(rest, inside, dive)
        // Yukarı çıkarken önce çuvalın ağzından dik çıkar
        val mouth = Offset(168f, -215f)
        if (lift <= 0f) a else if (lift < 0.4f) mixO(a, mouth, ease(lift / 0.4f)) else mixO(mouth, up, ease((lift - 0.4f) / 0.6f))
    }
}

private fun mixO(a: Offset, b: Offset, t: Float) = Offset(mix(a.x, b.x, t), mix(a.y, b.y, t))

private val RED = Color(0xFFD9202E)
private val RED_D = Color(0xFF9E1222)
private val FUR = Color(0xFFFDFBF7)
private val FUR_D = Color(0xFFD5DEEC)
private val SKIN = Color(0xFFFFCFAF)
private val SACK = Color(0xFFB5793C)
private val SACK_D = Color(0xFF7C4C20)

private fun path(f: Path.() -> Unit) = Path().apply(f)

private val coat = path {
    moveTo(-52f, -232f)
    cubicTo(-96f, -205f, -124f, -120f, -108f, -34f)
    quadraticTo(0f, -10f, 108f, -34f)
    cubicTo(124f, -120f, 96f, -205f, 52f, -232f); close()
}
private val hat = path {
    moveTo(-55f, -300f)
    cubicTo(-50f, -372f, -12f, -400f, 26f, -388f)
    cubicTo(62f, -378f, 84f, -350f, 88f, -322f)
    cubicTo(70f, -342f, 54f, -346f, 46f, -340f)
    quadraticTo(56f, -320f, 55f, -300f); close()
}
private val beard = path {
    moveTo(-50f, -272f)
    cubicTo(-74f, -230f, -58f, -178f, -34f, -168f)
    quadraticTo(-18f, -146f, 0f, -140f)
    quadraticTo(18f, -146f, 34f, -168f)
    cubicTo(58f, -178f, 74f, -230f, 50f, -272f)
    quadraticTo(36f, -244f, 0f, -246f)
    quadraticTo(-36f, -244f, -50f, -272f); close()
}
private val moustache = path {
    moveTo(0f, -254f)
    cubicTo(-14f, -266f, -40f, -258f, -52f, -236f)
    cubicTo(-34f, -232f, -12f, -230f, 0f, -243f)
    cubicTo(12f, -230f, 34f, -232f, 52f, -236f)
    cubicTo(40f, -258f, 14f, -266f, 0f, -254f); close()
}
private val sackBody = path {
    moveTo(108f, -150f)
    cubicTo(70f, -110f, 62f, -30f, 88f, 4f)
    quadraticTo(168f, 20f, 256f, 4f)
    cubicTo(284f, -30f, 270f, -110f, 232f, -150f)
    quadraticTo(170f, -128f, 108f, -150f); close()
}

private fun DrawScope.at(o: Offset, rot: Float = 0f, sx: Float = 1f, sy: Float = 1f, f: DrawScope.() -> Unit) {
    drawContext.canvas.save()
    drawContext.transform.translate(o.x, o.y)
    if (rot != 0f) drawContext.transform.rotate(rot, Offset.Zero)
    if (sx != 1f || sy != 1f) drawContext.transform.scale(sx, sy, Offset.Zero)
    f()
    drawContext.canvas.restore()
}

/** Yumuşak kürk şeridi. */
private fun DrawScope.fur(a: Offset, b: Offset, r: Float, n: Int) {
    drawLine(FUR_D, a + Offset(0f, r * 0.22f), b + Offset(0f, r * 0.22f), r * 1.9f, StrokeCap.Round)
    for (i in 0..n) { val p = mixO(a, b, i / n.toFloat()); drawCircle(FUR, r * (0.92f + 0.16f * (i % 2)), p + Offset(0f, if (i % 2 == 0) -r * 0.12f else r * 0.10f)) }
}

private fun DrawScope.arm(shoulder: Offset, hand: Offset, bend: Float) {
    val l = 84f
    val d = hypot(hand.x - shoulder.x, hand.y - shoulder.y).coerceIn(20f, 2 * l - 1)
    val base = atan2(hand.y - shoulder.y, hand.x - shoulder.x)
    val e = base + bend * acos(d / (2 * l))
    val elbow = shoulder + Offset(cos(e) * l, sin(e) * l)
    for ((c, w) in listOf(RED_D to 50f, RED to 42f)) {
        drawLine(c, shoulder, elbow, w, StrokeCap.Round); drawLine(c, elbow, hand, w * 0.92f, StrokeCap.Round)
    }
    val a = atan2(hand.y - elbow.y, hand.x - elbow.x)
    val u = Offset(cos(a), sin(a)); val v = Offset(-u.y, u.x)
    val cuff = hand + u * 2f
    drawLine(FUR_D, cuff + v * 20f, cuff + v * -20f, 25f, StrokeCap.Round)
    for (i in -2..2) drawCircle(FUR, 11.5f, cuff + v * (i * 9.5f) + u * (if (i % 2 == 0) 1.5f else -1.5f))
    val m = hand + u * 26f
    drawCircle(Color(0xFF14663A), 21f, m); drawCircle(Color(0xFF1E8A4F), 18f, m + Offset(-2f, -3f))
    drawCircle(Color(0xFF1E8A4F), 9f, m + v * -17f + u * -3f)
}

/** Elindeki topun merkezi. */
fun santaBall(p: SantaPose): Offset {
    val s = Offset(74f, -198f); val a = atan2(p.hand.y - s.y, p.hand.x - s.x)
    return p.hand + Offset(cos(a) * 34f, sin(a) * 34f + -26f)
}

fun DrawScope.santa(p: SantaPose, held: (DrawScope.(Offset) -> Unit)? = null) {
    val t = p.ms / 1000f
    val breath = 1f + 0.010f * sin(t * 2.1f) + 0.02f * p.cheer * sin(t * 16f)
    val tilt = -1.5f + sin(t * 1.3f) * 1.2f + p.stir * 7f - p.lift * 6f
    drawOval(Color(0xFF0B2A4A).copy(alpha = 0.28f), Offset(-130f, -14f), Size(if (p.waving) 260f else 420f, 40f))
    // Çizmeler
    for (sx in listOf(-1f, 1f)) {
        drawRoundRect(Color(0xFF17131F), Offset(sx * 50f - 32f, -40f), Size(64f, 46f), CornerRadius(20f))
        drawOval(Color(0xFF2B2436), Offset(sx * 56f - 38f, -16f), Size(76f, 26f))
        drawOval(Color.White.copy(alpha = 0.18f), Offset(sx * 56f - 24f, -12f), Size(30f, 8f))
    }
    // Sol kol belde
    arm(Offset(-68f, -200f), Offset(-104f + 2f * sin(t * 2.1f), -112f), 1f)
    at(Offset.Zero, 0f, breath, 1f) {
        drawPath(coat, Brush.radialGradient(0f to Color(0xFFF04A50), 0.55f to RED, 1f to RED_D, center = Offset(-30f, -165f), radius = 190f))
        fur(Offset(-100f, -36f), Offset(100f, -36f), 14f, 13)
        fur(Offset(0f, -190f), Offset(0f, -50f), 11f, 10)
        // Kemer
        drawPath(path { moveTo(-117f, -112f); quadraticTo(0f, -84f, 117f, -112f); lineTo(114f, -80f); quadraticTo(0f, -52f, -114f, -80f); close() }, Color(0xFF1B1622))
        drawRoundRect(Color(0xFFFFC93C), Offset(-27f, -106f), Size(54f, 44f), CornerRadius(9f), style = Stroke(9f))
        drawRoundRect(Color(0xFFFFF1B8), Offset(-29f, -108f), Size(54f, 44f), CornerRadius(9f), style = Stroke(2.5f))
        drawRoundRect(Color(0xFFFFC93C), Offset(-4f, -89f), Size(20f, 8f), CornerRadius(4f))
    }
    // Baş
    at(Offset(0f, -232f), tilt) { at(Offset(0f, 232f)) { head(p, t) } }
    if (p.waving) { arm(Offset(74f, -198f), Offset(128f + sin(t * 11f) * 22f, -318f), 1f); return }
    // Çuvalın arkası, kol, çuvalın önü
    val wig = p.stir * sin(t * 15f) * 2.6f
    at(Offset(170f, 0f), wig, 1f + p.stir * 0.03f * sin(t * 19f), 1f) { at(Offset(-170f, 0f)) {
        drawOval(SACK_D, Offset(104f, -176f), Size(132f, 50f)); drawOval(Color(0xFF2A1608), Offset(112f, -170f), Size(116f, 38f))
        // Karışırken ağızda zıplayan toplar
        for (i in 0 until 4) {
            val u = abs(sin(t * (6f + i * 1.3f) + i * 1.7f)) * p.stir
            val c = Offset(126f + i * 29f, -142f - u * 38f)
            drawCircle(BALL_COLORS[(i * 2 + 1) % 9], 15f, c); drawCircle(Color.White, 8f, c)
        }
    } }
    arm(Offset(74f, -198f), p.hand, if (p.hand.y > -230f) -1f else 1f)
    held?.invoke(this, santaBall(p))
    at(Offset(170f, 0f), wig, 1f + p.stir * 0.03f * sin(t * 19f), 1f) { at(Offset(-170f, 0f)) { sackFront() } }
}

private fun DrawScope.sackFront() {
    drawPath(sackBody, Brush.radialGradient(0f to Color(0xFFD79A55), 0.6f to SACK, 1f to SACK_D, center = Offset(140f, -90f), radius = 165f))
    drawPath(path { moveTo(104f, -152f); quadraticTo(170f, -118f, 236f, -152f) }, SACK_D, style = Stroke(20f, cap = StrokeCap.Round))
    drawPath(path { moveTo(104f, -156f); quadraticTo(170f, -122f, 236f, -156f) }, Color(0xFFE3AC68), style = Stroke(13f, cap = StrokeCap.Round))
    for ((x, k) in listOf(120f to -14f, 150f to -4f, 196f to 6f, 224f to 15f))
        drawPath(path { moveTo(x, -130f); quadraticTo(x + k * 0.3f, -105f, x + k * 1.6f, -82f) }, SACK_D.copy(alpha = 0.55f), style = Stroke(4f, cap = StrokeCap.Round))
    // Yıldızlı yama
    at(Offset(172f, -52f), -6f) {
        drawRoundRect(Color(0xFF1E8A4F), Offset(-32f, -30f), Size(64f, 60f), CornerRadius(9f))
        for (i in 0 until 4) { drawLine(FUR, Offset(-26f + i * 15f, -26f), Offset(-19f + i * 15f, -26f), 2.5f); drawLine(FUR, Offset(-26f + i * 15f, 26f), Offset(-19f + i * 15f, 26f), 2.5f) }
        star(Offset.Zero, 21f, Color(0xFFFFC93C))
    }
}

private fun DrawScope.head(p: SantaPose, t: Float) {
    // Kulaklar ve yüz
    for (sx in listOf(-1f, 1f)) drawCircle(Color(0xFFF2B492), 11f, Offset(sx * 50f, -270f))
    drawCircle(Brush.radialGradient(0f to Color(0xFFFFE0C8), 0.7f to SKIN, 1f to Color(0xFFF0B08C), center = Offset(-12f, -288f), radius = 66f), 50f, Offset(0f, -272f))
    for (sx in listOf(-1f, 1f)) drawCircle(Color(0xFFFF7B7B).copy(alpha = 0.45f), 13f, Offset(sx * 31f, -258f))
    drawPath(beard, Brush.verticalGradient(listOf(FUR, FUR, FUR_D), -270f, -140f))
    for ((x, y, r) in BEARD) { drawCircle(FUR_D, r, Offset(x, y + 2.5f)); drawCircle(FUR, r * 0.93f, Offset(x, y)) }
    drawPath(path { moveTo(-20f, -200f); quadraticTo(-15f, -180f, -4f, -168f); moveTo(16f, -205f); quadraticTo(16f, -186f, 8f, -172f) }, FUR_D, style = Stroke(3f, cap = StrokeCap.Round))
    // Ağız: top çıkınca kocaman gülümser
    val open = 0.35f + 0.65f * maxOf(p.lift, p.cheer * abs(sin(t * 8f)))
    drawOval(Color(0xFF7A1420), Offset(-15f, -244f), Size(30f, 9f + 17f * open))
    drawOval(Color(0xFFFF8A8A), Offset(-9f, -236f + 10f * open), Size(18f, 7f * open))
    drawPath(moustache, FUR_D.let { Color(0xFFF1F4FA) }); drawPath(moustache, FUR_D, style = Stroke(1.6f))
    drawCircle(Color(0xFFF08A78), 11.5f, Offset(0f, -262f)); drawCircle(Color.White.copy(alpha = 0.6f), 3.5f, Offset(-4f, -266f))
    // Gözler: çuvala, sonra topa bakar; arada kırpar
    val blink = if ((t % 3.4f) > 3.25f) 0.1f else 1f
    val look = Offset(p.stir * 4.5f + p.lift * 4f + sin(t * 0.7f) * 1.5f, p.stir * 3f - p.lift * 4.5f)
    for (sx in listOf(-1f, 1f)) {
        val e = Offset(sx * 19f, -283f)
        drawOval(Color.White, Offset(e.x - 9f, e.y - 11f * blink), Size(18f, 22f * blink))
        if (blink > 0.5f) { drawCircle(Color(0xFF2C4A86), 6.6f, e + look); drawCircle(Color(0xFF10162B), 4f, e + look); drawCircle(Color.White, 2f, e + look + Offset(-2f, -2.4f)) }
        val b = -4f * maxOf(p.lift, p.cheer)
        drawLine(FUR, Offset(e.x - 11f, -300f + b + sx * 2f), Offset(e.x + 11f, -300f + b - sx * 2f), 8f, StrokeCap.Round)
    }
    // Şapka
    drawPath(hat, Brush.linearGradient(listOf(Color(0xFFF04A50), RED, RED_D), Offset(-40f, -390f), Offset(70f, -300f)))
    drawPath(path { moveTo(46f, -340f); quadraticTo(26f, -350f, 14f, -338f) }, RED_D, style = Stroke(4f, cap = StrokeCap.Round))
    fur(Offset(-50f, -306f), Offset(50f, -306f), 14.5f, 9)
    val pom = Offset(90f + sin(t * 2.6f) * 2f + p.cheer * sin(t * 16f) * 4f, -314f + abs(sin(t * 2.6f)) * 2f)
    drawCircle(FUR_D, 18f, pom + Offset(1f, 2.5f)); drawCircle(FUR, 17f, pom); drawCircle(Color.White, 8f, pom + Offset(-4f, -5f))
}

private val BEARD = listOf(
    Triple(-56f, -240f, 13f), Triple(-59f, -217f, 14f), Triple(-52f, -194f, 15f), Triple(-37f, -174f, 15f), Triple(-19f, -159f, 14f), Triple(0f, -151f, 14f),
    Triple(56f, -240f, 13f), Triple(59f, -217f, 14f), Triple(52f, -194f, 15f), Triple(37f, -174f, 15f), Triple(19f, -159f, 14f),
)

/** Karlı çam: ışıkları sırayla yanıp söner. Kök (0,0), boy 300. */
fun DrawScope.pine(ms: Long) {
    drawRoundRect(Color(0xFF6B4226), Offset(-13f, -40f), Size(26f, 44f), CornerRadius(5f))
    val tiers = listOf(Triple(-30f, 98f, 118f), Triple(-108f, 80f, 104f), Triple(-178f, 60f, 96f))
    for ((y, hw, hh) in tiers) {
        val p = path { moveTo(0f, y - hh); quadraticTo(hw * 0.35f, y - hh * 0.4f, hw, y); quadraticTo(hw * 0.5f, y + 17f, 0f, y + 9f); quadraticTo(-hw * 0.5f, y + 17f, -hw, y); quadraticTo(-hw * 0.35f, y - hh * 0.4f, 0f, y - hh); close() }
        drawPath(p, Brush.horizontalGradient(listOf(Color(0xFF2FA866), Color(0xFF1C7A49), Color(0xFF0E5231)), -hw, hw))
        drawPath(path { moveTo(-hw, y); quadraticTo(-hw * 0.5f, y + 17f, 0f, y + 9f); quadraticTo(hw * 0.5f, y + 17f, hw, y); quadraticTo(hw * 0.55f, y + 2f, 0f, y - 4f); quadraticTo(-hw * 0.55f, y + 2f, -hw, y); close() }, Color(0xFFF2F8FF))
    }
    for (i in LIGHTS.indices) {
        val (x, y) = LIGHTS[i]; val on = 0.45f + 0.55f * abs(sin(ms / 420f + i * 1.1f)); val c = BALL_COLORS[i * 2 % 9]
        drawCircle(c.copy(alpha = 0.35f * on), 13f, Offset(x, y)); drawCircle(c.darker(0.35f * (1 - on)), 6.5f, Offset(x, y)); drawCircle(Color.White.copy(alpha = 0.7f * on), 2.2f, Offset(x - 2f, y - 2f))
    }
    drawCircle(Color(0xFFFFE082).copy(alpha = 0.30f + 0.15f * sin(ms / 300f)), 38f, Offset(0f, -280f))
    star(Offset(0f, -280f), 25f, Color(0xFFFFC93C), sin(ms / 700f) * 8f)
}

private val LIGHTS = listOf(-58f to -48f, -20f to -58f, 24f to -50f, 62f to -44f, -44f to -122f, -4f to -134f, 40f to -124f, -26f to -194f, 18f to -198f, 0f to -232f)

/** Kar: her tanenin yeri yalnız zamandan. */
fun DrawScope.snow(ms: Long, w: Float, h: Float, count: Int, alpha: Float = 0.9f) {
    for (i in 0 until count) {
        val k = (i * 61 % 100) / 100f; val r = 2.2f + 4.2f * k
        val y = (ms * (0.035f + 0.05f * k) + i * 197f) % (h + 20f) - 10f
        val x = (i * 137.5f + sin(ms / 1300f + i) * 26f + ms * 0.008f) % (w + 20f) - 10f
        drawCircle(Color.White.copy(alpha = alpha * (0.45f + 0.55f * k)), r, Offset(x, y))
    }
}
