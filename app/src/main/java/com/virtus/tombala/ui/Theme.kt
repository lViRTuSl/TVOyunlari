package com.virtus.tombala.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
    val all = listOf(NEON)
    fun byId(id: String) = all.firstOrNull { it.id == id } ?: NEON
}

val LocalTheme = staticCompositionLocalOf { Themes.NEON }

/** Birbirinden ayırt edilebilen 20 kart rengi. Peş peşe gelenler özellikle uzak seçildi. */
val PLAYER_COLORS = listOf(
    0xFFE53935, 0xFF1E88E5, 0xFFFDD835, 0xFF43A047, 0xFF8E24AA,
    0xFFFB8C00, 0xFF00BCD4, 0xFFF06292, 0xFF795548, 0xFFB2D732,
    0xFF3949AB, 0xFF00897B, 0xFFFFAB91, 0xFF90A4AE, 0xFFB39DDB,
    0xFF7CF5C4, 0xFF8D1B3D, 0xFFC09A3E, 0xFF455A64, 0xFFF4F1EA,
).map { Color(it) }

fun Color.darker(f: Float) = lerp(this, Color.Black, f)
fun Color.lighter(f: Float) = lerp(this, Color.White, f)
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
fun ballColor(n: Int, max: Int) = BALL_COLORS[((n - 1) * 9 / max).coerceIn(0, 8)]
