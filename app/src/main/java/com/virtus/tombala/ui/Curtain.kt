package com.virtus.tombala.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset

/** "Oyunu başlat" geçişi: numaralı toplar ekranı kaplar, arkada oyuncu ekleme açılır, toplar dağılır. */
const val CURTAIN_COVER = 800
const val CURTAIN_END = 1650

@Composable
fun Curtain(time: () -> Long) {
    val pens = LocalPens.current
    Spacer(Modifier.fillMaxSize().drawBehind {
        val ms = time().toFloat()
        val cols = 6; val rows = 4; val cw = size.width / cols; val ch = size.height / rows; val r = maxOf(cw, ch) * 0.78f
        for (i in 0 until cols * rows) {
            val c = i % cols; val q = i / cols; val order = ((i * 7) % (cols * rows)) / (cols * rows).toFloat()
            val into = outBack((ms - order * 330) / 440f).coerceAtLeast(0f)
            val out = ease((ms - CURTAIN_COVER - 90 - order * 300) / 420f)
            val k = into * (1 - out)
            if (k < 0.02f) continue
            val n = (i * 37) % 90 + 1
            val dx = (c + 0.5f) * cw - size.width / 2; val dy = (q + 0.5f) * ch - size.height / 2
            bigBall(pens.bold, n, Offset(size.width / 2 + dx * (1 + out * 0.9f), size.height / 2 + dy * (1 + out * 0.9f)), r * k, BALL_COLORS[i * 4 % 9], (1 - into) * 3f + out * 2f)
        }
    })
}
