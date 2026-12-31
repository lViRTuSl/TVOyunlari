package com.virtus.tombala.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

private fun path(d: String): Path = PathParser().parsePathString(d).toPath()
private fun dot(x: Float, y: Float, r: Float) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

/** Kılavuz simgeleri, 24x24 kutuda: [line] çizgi, [fill] dolgu. */
enum class Icon(line: String = "", fill: String = "") {
    TV("M3 5h18v12H3zM8 20.500h8"),
    QR("M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4z", "M13.500 13.500h3v3h-3zM18 13.500h3v3h-3zM15.700 17.500h3v3h-3z"),
    PHONE("M7 2.500h10v19H7zM11 18.500h2"),
    PEOPLE("", dot(9f, 8f, 3.6f) + "M2 20c0-9 14-9 14 0z" + dot(17.2f, 9f, 2.7f) + "M17.600 20c0-2.600-.8-4.600-2.200-6 3-1.200 6.800.6 6.800 6z"),
    BALL(dot(12f, 12f, 9f), dot(12f, 12f, 3.6f)),
    EYE("M2 12c5-8.500 15-8.500 20 0-5 8.500-15 8.500-20 0z", dot(12f, 12f, 3f)),
    CUP("M7 5H3.500c0 4 1.500 6 4.500 6M17 5h3.500c0 4-1.500 6-4.500 6", "M7 3h10v6c0 4-2 6-4 6.600V18h3v3H8v-3h3v-2.400C9 15 7 13 7 9z"),
    DICE("M4 4h16v16H4z", dot(8.5f, 8.5f, 1.6f) + dot(15.5f, 8.5f, 1.6f) + dot(12f, 12f, 1.6f) + dot(8.5f, 15.5f, 1.6f) + dot(15.5f, 15.5f, 1.6f)),
    HOUSE("", "M12 3l10 9h-3v9h-5v-6h-4v6H5v-9H2z"),
    SWAP("M4 8h15M15 4l4 4-4 4M20 16H5M9 12l-4 4 4 4"),
    BARS("M4 4h16v16H4zM9.300 4v16M14.700 4v16"),
    MONEY("M2.500 6h19v12h-19z", dot(12f, 12f, 3f)),
    START("M5 21.500V3", "M5 3.500h14l-3.500 4.500L19 12.500H5z"),
    CLOCK(dot(12f, 12f, 9f) + "M12 7v5.500l3.500 2"),
    QUESTION("M8.500 8.500c0-5 7.500-4.500 7.500 0 0 3-4 3-4 6.500", dot(12f, 19.5f, 1.6f)),
    CARDS("M4 7l8-2 3 13-8 2zM15.500 5H20v13h-2"),
    BELL("M10 20.500h4", "M12 2.500c4 0 6 3 6 6.500 0 5 1 6.500 2.500 8.500h-17C5 15.500 6 14 6 9c0-3.500 2-6.500 6-6.500z"),
    REMOTE("M8 2.500h8v19H8z", dot(12f, 8f, 2.2f) + dot(12f, 13.5f, 1.1f) + dot(12f, 17.2f, 1.1f)),
    WIFI("M2.500 10c5.500-5.500 13.500-5.500 19 0M6.500 14.200c3.200-3.200 7.800-3.200 11 0", dot(12f, 18.5f, 1.8f)),
    BACK("M20 12H5M11 5.500L4.500 12l6.500 6.500"),
    RESUME("M4.500 12a7.500 7.500 0 1 0 2.500-5.600M4.500 3.500v5h5"),
    DOWN("M12 3.500v11.500M7 10.500l5 5 5-5M4.500 20.500h15"),
    ;
    val stroke: Path? by lazy { if (line.isEmpty()) null else path(line) }
    val solid: Path? by lazy { if (fill.isEmpty()) null else path(fill) }
}

fun DrawScope.icon(i: Icon, color: Color) = scale(size.minDimension / 24f, size.minDimension / 24f, Offset.Zero) {
    i.stroke?.let { drawPath(it, color, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    i.solid?.let { drawPath(it, color) }
}

/** TVuno kartı: tür, renk (-1 joker) ve sayı uno/Deck.kt'deki gibi. Çizimi uno/kart.js'teki kartın sadesidir. */
class UnoCard(val k: String, val c: Int, val n: Int = 0)

private val UNO = listOf(Color(0xFFE3303C), Color(0xFFF7B500), Color(0xFF25A24A), Color(0xFF1C78E5))
private val INK = Color(0xFF16162A)
private val GOLD = Color(0xFFFFD04A)
private val shapes = HashMap<String, Path>()
private fun shape(d: String) = shapes.getOrPut(d) { path(d) }

private val TILE = listOf(Color(0xFFE02F3E), Color(0xFFEE9B00), Color(0xFF1877E0), Color(0xFF22253A))
private val MARKS = listOf("M12 21.500C-3 12 3 1.500 12 7.500 21 1.500 27 12 12 21.500z", "M12 1.500l3.200 6.900 7.500.9-5.500 5.200 1.400 7.400L12 18.300l-6.600 3.600 1.400-7.400L1.300 9.300l7.500-.9z", "M12 1C19 10 20.500 12.500 20.500 15a8.500 8 0 0 1-17 0C3.500 12.500 5 10 12 1z", "M4 3h16v18H4z")
/** Okey taşı, eni [w]: renk 0 kırmızı, 1 sarı, 2 mavi, 3 siyah; -1 sahte okey, -2 arkası dönük. Çizimi okey/tas.js'teki taşın sadesidir. */
fun DrawScope.okeyTile(c: Int, n: Int, w: Float, pens: Pens) {
    val r = CornerRadius(w * 0.15f); drawRoundRect(Color(0x44000000), Offset(w * 0.02f, w * 0.1f), Size(w, w * 1.3f), r); drawRoundRect(Color(0xFFC4B690), Offset(0f, w * 0.06f), Size(w, w * 1.3f), r)
    drawRoundRect(if (c == -2) Color(0xFFEFE4CB) else Color(0xFFFCF8EC), Offset.Zero, Size(w, w * 1.3f), r)
    when (c) {
        -1 -> withTransform({ translate(w * 0.1f, w * 0.25f); scale(w * 0.02f, w * 0.02f, Offset.Zero) }) { drawPath(shape("M20 1l3.700 10L33 6.500 29 16l10 4-10 4 4 9.500L23.700 29 20 39l-3.700-10L7 33.500 11 24 1 20l10-4L7 6.500 16.300 11z"), Color(0xFF7A3BE0)) }
        -2 -> withTransform({ translate(w * 0.17f, w * 0.27f); scale(w * 0.011f, w * 0.011f, Offset.Zero) }) { drawPath(shape("M20 4l10 11L40 4M5 17h50v36H5z"), Color(0xFFC9B88E), style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        else -> { pens.bold.draw(this, "$n", w / 2, w * 0.49f, w * 0.72f, TILE[c]); withTransform({ translate(w * 0.36f, w * 0.91f); scale(w * 0.0117f, w * 0.0117f, Offset.Zero) }) { drawPath(shape(MARKS[c]), TILE[c]) } }
    }
}

/** scrubTV harf taşı, eni [w]; [v] puanı, boş taşta 0. */
fun DrawScope.scrubTile(t: String, v: Int, gold: Boolean, w: Float, o: Offset, pens: Pens) {
    val r = CornerRadius(w * 0.17f); drawRoundRect(Color(0x55000000), Offset(o.x + w * 0.03f, o.y + w * 0.13f), Size(w, w), r); drawRoundRect(if (gold) Color(0xFFC98208) else Color(0xFF8F97DD), Offset(o.x, o.y + w * 0.07f), Size(w, w), r)
    drawRoundRect(if (gold) Color(0xFFFFD35C) else Color(0xFFF4F6FF), o, Size(w, w), r); val c = if (gold) Color(0xFF3D2300) else Color(0xFF26166B)
    if (t.isNotEmpty()) pens.bold.draw(this, t, o.x + w * (if (v > 0) 0.46f else 0.5f), o.y + w * 0.48f, w * 0.66f, c); if (v > 0) pens.bold.draw(this, "$v", o.x + w * 0.84f, o.y + w * 0.82f, w * 0.24f, c)
}

private val SUIT = listOf("M12 1.500C19.500 8.500 22.200 12 22.200 15.600A4.900 4.900 0 0 1 13.300 18.300Q13.700 21 16 22.500H8Q10.300 21 10.700 18.300A4.900 4.900 0 0 1 1.800 15.600C1.800 12 4.500 8.500 12 1.500z", "M12 22C3.500 15 1.700 11.500 1.700 7.800A5.300 5.300 0 0 1 12 6.200A5.300 5.300 0 0 1 22.300 7.800C22.300 11.500 20.500 15 12 22z", "M10.800 15.400A4.800 4.800 0 1 1 8 8.400A4.700 4.700 0 1 1 16 8.400A4.800 4.800 0 1 1 13.200 15.400Q13.600 20.500 16 22.500H8Q10.400 20.500 10.800 15.400z", "M12 1.200Q15.200 7.800 20.300 12Q15.200 16.200 12 22.800Q8.800 16.200 3.700 12Q8.800 7.800 12 1.200z")
private val TON = listOf(Color(0xFF3B57C4), Color(0xFFD23B55), Color(0xFF1F8A5B), Color(0xFFE28A1B))
/** İskambil kartı, eni [w]: renk 0 maça, 1 kupa, 2 sinek, 3 karo; değer 2..14. Çizimi iskambil/kagit.js'teki kartın sadesidir. */
fun DrawScope.playingCard(s: Int, r: Int, w: Float, pens: Pens) {
    val h = w * 1.5f; val c = if (s % 2 == 1) Color(0xFFD3223A) else Color(0xFF171C33); val t = when (r) { 11 -> "J"; 12 -> "Q"; 13 -> "K"; 14 -> "A"; else -> "$r" }
    fun sym(x: Float, y: Float, z: Float, col: Color) = withTransform({ translate(x - z / 2, y - z / 2); scale(z / 24f, z / 24f, Offset.Zero) }) { drawPath(shape(SUIT[s]), col) }
    drawRoundRect(Color(0x55000000), Offset(w * 0.03f, w * 0.05f), Size(w, h), CornerRadius(w * 0.1f)); drawRoundRect(Color.White, Offset.Zero, Size(w, h), CornerRadius(w * 0.1f))
    if (r > 10) drawRoundRect(TON[s].copy(alpha = 0.16f), Offset(w * 0.27f, h * 0.1f), Size(w * 0.46f, h * 0.8f), CornerRadius(w * 0.06f))
    pens.bold.draw(this, t, w * 0.17f, h * 0.13f, w * 0.3f, c); sym(w * 0.17f, h * 0.29f, w * 0.22f, c)
    if (r in 11..13) { pens.bold.draw(this, t, w * 0.52f, h * 0.44f, w * 0.52f, TON[s]); sym(w * 0.52f, h * 0.72f, w * 0.34f, c) } else sym(w * 0.54f, h * 0.55f, w * 0.56f, c)
}

/** 100x150 oranında kart, kutunun ortasına sığdırılır. "kagit" iskambil kartı, "okey" okey taşı, "harf" scrubTV taşı (n harfin kodu, c puanı) olarak çizilir. */
fun DrawScope.unoCard(card: UnoCard, pens: Pens) {
    if (card.k == "kagit") { val cw = minOf(size.width, size.height / 1.5f); return translate((size.width - cw) / 2, (size.height - cw * 1.5f) / 2) { playingCard(card.c, card.n, cw, pens) } }
    if (card.k == "okey") { val tw = minOf(size.width, size.height / 1.36f); return translate((size.width - tw) / 2, (size.height - tw * 1.36f) / 2) { okeyTile(card.c, card.n, tw, pens) } }
    if (card.k == "harf") { val tw = minOf(size.width, size.height) * 0.9f; return scrubTile(if (card.n > 32) card.n.toChar().toString() else "", card.c, card.c > 4, tw, Offset((size.width - tw) / 2, (size.height - tw) / 2), pens) }
    val s = minOf(size.width / 100f, size.height / 150f)
    withTransform({ translate((size.width - 100 * s) / 2, (size.height - 150 * s) / 2); scale(s, s, Offset.Zero) }) {
        val wild = card.c < 0; val col = if (wild) Color(0xFF1A1A2B) else UNO[card.c]
        drawRoundRect(Color.White, Offset.Zero, Size(100f, 150f), CornerRadius(13f)); drawRoundRect(col, Offset(6f, 6f), Size(88f, 138f), CornerRadius(8.5f))
        drawPath(shape("M6 58L94 24V92L6 126z"), if (wild) Color(0xFF34344D) else Color.White)
        translate(50f, 75f) { scale(1.35f, 1.35f, Offset.Zero) { symbol(card, if (wild) Color.White else col, pens) } }
    }
}

private fun DrawScope.arrow(d: String, x: Float, y: Float, a: Float, c: Color) {
    drawPath(shape(d), c, style = Stroke(5f, cap = StrokeCap.Round))
    translate(x, y) { rotate(a, Offset.Zero) { drawPath(shape("M-3-8L10 0-3 8z"), c) } }
}
private fun DrawScope.wheel() = repeat(4) { i -> rotate(i * 90f, Offset.Zero) { shape("M0 0C-5-11 3-23 17-22 21-10 12-1 0 0z").let { drawPath(it, UNO[i]); drawPath(it, Color.White, style = Stroke(1.6f)) } } }
private fun DrawScope.plus(n: Int, s: Float, c: Color, pens: Pens) { for ((x, y) in listOf(-2f to 0f, 2f to 0f, 0f to -2f, 0f to 2f)) pens.bold.draw(this, "+$n", x, y, s, Color.White); pens.bold.draw(this, "+$n", 0f, 0f, s, c) }

/** Ortası 0,0 ve yarıçapı 22 kadar. */
private fun DrawScope.symbol(card: UnoCard, c: Color, pens: Pens) {
    when (card.k) {
        "n" -> pens.bold.draw(this, card.n.toString(), 0f, 0f, 48f, c)
        "s" -> { drawCircle(c, 6.5f, Offset(0f, 11f)); arrow("M-18 9A18 18 0 0 1 14 -4", 15f, -1f, 62f, c) }
        "r" -> for (a in listOf(0f, 180f)) rotate(a, Offset.Zero) { arrow("M-15 5A16 16 0 0 1 8 -13", 10f, -12f, 28f, c) }
        "e" -> { arrow("M6 -16A17 17 0 1 0 17 2", 17f, -1f, -88f, c); for (x in listOf(-6f, 1f, 8f)) drawCircle(c, 3f, Offset(x, 1f)) }
        "p" -> { drawPath(shape("M-22-3A22 20 0 0 1 22-3Q15-9 7.500-3 0-9-7.500-3-15-9-22-3z"), c); drawPath(shape("M-21-2L-2 12M-7.500-2L-1 12M7.500-2L1 12M21-2L2 12"), c, style = Stroke(1.8f)); drawRoundRect(c, Offset(-6f, 10f), Size(12f, 13f), CornerRadius(2.5f)) }
        "f" -> { drawRoundRect(c, Offset(-15f, -19f), Size(15f, 38f), CornerRadius(4f)); drawRoundRect(Color.White, Offset(1f, -18f), Size(14f, 36f), CornerRadius(4f)); drawRoundRect(c, Offset(1f, -18f), Size(14f, 36f), CornerRadius(4f), style = Stroke(3f)); drawPath(shape("M-11 0H9M5-5l6 5-6 5"), GOLD, style = Stroke(3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        "two" -> { rotate(-12f, Offset.Zero) { drawRoundRect(c, Offset(-17f, -16f), Size(20f, 29f), CornerRadius(4f)) }; rotate(10f, Offset.Zero) { drawRoundRect(c, Offset(-2f, -13f), Size(20f, 29f), CornerRadius(4f)); drawRoundRect(Color.White, Offset(-2f, -13f), Size(20f, 29f), CornerRadius(4f), style = Stroke(2f)) } }
        "d" -> plus(card.n, 36f, c, pens)
        "w" -> wheel()
        "wd", "x" -> { wheel(); plus(card.n, if (card.n > 9) 23f else 26f, INK, pens) }
        "hf" -> { drawPath(shape("M2-23C4-10 18-8 18 6A18 17 0 0 1-18 6C-18-3-10-7-9-15-4-10-2-7-2-7S3-12 2-23z"), Color(0xFFFF7A1A)); drawPath(shape("M1-6C2 1 9 3 9 10A9 9 0 0 1-9 10C-9 5-5 3-4-1-2 1-1 2-1 2S1-1 1-6z"), GOLD) }
        "m" -> { drawCircle(c, 6f, Offset(-9f, -9f)); drawCircle(c, 6f, Offset(9f, -9f)); drawPath(shape("M-20 14c0-20 21-20 21 0zM-1 14c0-20 21-20 21 0z"), c) }
        "wf" -> drawPath(shape("M5-24L-14 4H-2L-6 24 15-6H3z"), GOLD)
    }
}
