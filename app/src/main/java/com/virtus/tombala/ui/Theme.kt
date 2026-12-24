package com.virtus.tombala.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Bir görünüm teması. Oyuncu kart renkleri temadan bağımsızdır, böylece kimin kartı olduğu hiç değişmez. */
class GameTheme(
    val id: String,
    val title: String,
    val dark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val glowA: Color,
    val glowB: Color,
    val panel: Color,
    val panelLine: Color,
    val text: Color,
    val textDim: Color,
    val accent: Color,
    val onAccent: Color,
    val accent2: Color,
    val focus: Color,
    val gold: Color = Color(0xFFFFC93C),
)

object Themes {
    val NEON = GameTheme(
        "neon", "Gece Neon", true,
        bgTop = Color(0xFF1B1464), bgBottom = Color(0xFF090720),
        glowA = Color(0xFFB12CFF), glowB = Color(0xFF00C2FF),
        panel = Color(0xCC17123F), panelLine = Color(0xFF4A3FA8),
        text = Color.White, textDim = Color(0xFFB9B3E6),
        accent = Color(0xFFFF2E93), onAccent = Color.White, accent2 = Color(0xFF23E5FF),
        focus = Color(0xFFFFE45C),
    )
    val CARNIVAL = GameTheme(
        "carnival", "Karnaval", true,
        bgTop = Color(0xFF9C1140), bgBottom = Color(0xFF3B0A3A),
        glowA = Color(0xFFFF8A00), glowB = Color(0xFFE91E63),
        panel = Color(0xCC4A0B33), panelLine = Color(0xFFD1477A),
        text = Color.White, textDim = Color(0xFFFFC9DA),
        accent = Color(0xFFFFB300), onAccent = Color(0xFF3B0A3A), accent2 = Color(0xFFFFE082),
        focus = Color(0xFF69F0FF),
    )
    val OCEAN = GameTheme(
        "ocean", "Okyanus", true,
        bgTop = Color(0xFF006D8F), bgBottom = Color(0xFF021B3A),
        glowA = Color(0xFF1DE9B6), glowB = Color(0xFF2979FF),
        panel = Color(0xCC052B4F), panelLine = Color(0xFF2A86A8),
        text = Color.White, textDim = Color(0xFFB5E3EE),
        accent = Color(0xFFFF7043), onAccent = Color.White, accent2 = Color(0xFF64FFDA),
        focus = Color(0xFFFFEE58),
    )
    val SUNSET = GameTheme(
        "sunset", "Gün Batımı", true,
        bgTop = Color(0xFF4A2480), bgBottom = Color(0xFFD9542B),
        glowA = Color(0xFFFF5E8A), glowB = Color(0xFFFFB74D),
        panel = Color(0xCC3A1A55), panelLine = Color(0xFFB565A7),
        text = Color.White, textDim = Color(0xFFFFDCC8),
        accent = Color(0xFFE91E63), onAccent = Color.White, accent2 = Color(0xFFFFD54F),
        focus = Color(0xFF80FFEA),
    )
    val CANDY = GameTheme(
        "candy", "Şeker", false,
        bgTop = Color(0xFFFFE3F1), bgBottom = Color(0xFFCDEBFF),
        glowA = Color(0xFFFFA6D5), glowB = Color(0xFF8FE3FF),
        panel = Color(0xE6FFFFFF), panelLine = Color(0xFFE5A9D0),
        text = Color(0xFF3B1F63), textDim = Color(0xFF7A5E9C),
        accent = Color(0xFFE0287D), onAccent = Color.White, accent2 = Color(0xFF7B2FD0),
        focus = Color(0xFFFF7A00), gold = Color(0xFFFFB81C),
    )
    val XMAS = GameTheme(
        "xmas", "Yılbaşı", true,
        bgTop = Color(0xFF0E3B66), bgBottom = Color(0xFF071A36),
        glowA = Color(0xFF2E9E6B), glowB = Color(0xFFD23B4B),
        panel = Color(0xCC0A2747), panelLine = Color(0xFF3C77A8),
        text = Color.White, textDim = Color(0xFFBFD9F0),
        accent = Color(0xFFD9202E), onAccent = Color.White, accent2 = Color(0xFF7CF5C4),
        focus = Color(0xFFFFE45C),
    )
    val BIRTHDAY = GameTheme(
        "birthday", "Doğum günü", true,
        bgTop = Color(0xFF7A2BBF), bgBottom = Color(0xFF2A1466),
        glowA = Color(0xFFFF6FB5), glowB = Color(0xFF32D6E0),
        panel = Color(0xCC351470), panelLine = Color(0xFFA36BEA),
        text = Color.White, textDim = Color(0xFFE6CFFF),
        accent = Color(0xFFFF4F9A), onAccent = Color.White, accent2 = Color(0xFFFFE45C),
        focus = Color(0xFF7CF5FF),
    )
    /** Tema seçiminde görünenler; konsept renkleri konseptle birlikte gelir. */
    val all = listOf(NEON, CARNIVAL, OCEAN, SUNSET, CANDY)
    fun byId(id: String) = (all + XMAS + BIRTHDAY).firstOrNull { it.id == id } ?: NEON
}

val LocalTheme = staticCompositionLocalOf { Themes.NEON }

/** Birbirinden ayırt edilebilen 20 kart rengi. Peş peşe gelenler özellikle uzak seçildi. */
val PLAYER_COLORS = listOf(
    0xFFE53935, 0xFF1E88E5, 0xFFFDD835, 0xFF43A047, 0xFF8E24AA,
    0xFFFB8C00, 0xFF00BCD4, 0xFFF06292, 0xFF795548, 0xFFB2D732,
    0xFF3949AB, 0xFF00897B, 0xFFFFAB91, 0xFF90A4AE, 0xFFB39DDB,
    0xFF7CF5C4, 0xFF8D1B3D, 0xFFC09A3E, 0xFF455A64, 0xFFF4F1EA,
).map { Color(it) }

fun contrast(a: Color, b: Color): Float {
    val x = a.luminance() + 0.05f; val y = b.luminance() + 0.05f
    return if (x > y) x / y else y / x
}
/** Bu rengin üstünde okunan yazı rengi. */
val Color.ink: Color get() = if (luminance() > 0.36f) Color(0xFF1A1433) else Color.White

val PAPER = Color(0xFFFFF8E7)
val PAPER_INK = Color(0xFF241B4B)

class CardColors(val base: Color) {
    val panel = base.darker(0.80f)
    val empty = base.darker(0.64f)
    val headerInk = base.ink
    /** Çıkan sayının pulu: beyaz yazı ve krem göz üstünde her renkte seçilsin diye gerekirse koyulaşır. */
    val hit: Color = generateSequence(base) { it.darker(0.12f) }.first { contrast(it, PAPER) >= 3.4f }
}
val CARD_COLORS = PLAYER_COLORS.map { CardColors(it) }

/** Topların onluk renkleri. */
val BALL_COLORS = listOf(
    0xFFFF5252, 0xFFFF9800, 0xFFFFD600, 0xFF4CD964, 0xFF1DD3C5, 0xFF3D9BFF, 0xFF7C5CFF, 0xFFE554E0, 0xFFFF5C9E,
).map { Color(it) }
/** Tombalada onluğa, 75'lik bingoda harfe göre. */
fun ballColor(n: Int, max: Int) = if (max == 75) BALL_COLORS[(n - 1) / 15 * 2] else BALL_COLORS[((n - 1) * 9 / max).coerceIn(0, 8)]
fun ballLetter(n: Int, max: Int) = if (max == 75) "BINGO"[(n - 1) / 15].toString() else null
