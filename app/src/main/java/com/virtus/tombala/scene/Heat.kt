package com.virtus.tombala.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.virtus.tombala.ui.*
import kotlin.math.sin

/** İlk sürümün sade efekti: iki kala parlayan, tek kala hızla atan ve titreyen çerçeve. */
object GlowHeat : HeatEffect {
    override val id = "glow"
    override val title = "Parlama"
    override fun DrawScope.paint(level: Int, w: Float, h: Float, ms: Long, colors: CardColors, seed: Int) {
        val r = minOf(w, h) * 0.09f
        val p = 0.5f + 0.5f * sin(ms / (if (level == 2) 110f else 330f) + seed)
        val c = if (level == 2) Color(0xFFFF5A1F) else Color(0xFFFFC23C)
        val n = if (level == 2) 4 else 2
        if (level == 2) for (i in 1..n) roundLine(Area(-i * 3f, -i * 3f, w + i * 6f, h + i * 6f), r + i * 3f, c.copy(alpha = (0.25f + 0.55f * p) / i), 5f)
        roundLine(Area(0f, 0f, w, h), r, c.copy(alpha = if (level == 2) 1f else 0.35f + 0.6f * p), if (level == 2) 7f else 4f)
    }
    override fun shake(level: Int, ms: Long) =
        if (level < 2) Offset.Zero else Offset(sin(ms / 23f) * 1.6f, sin(ms / 31f) * 1.2f)
}
