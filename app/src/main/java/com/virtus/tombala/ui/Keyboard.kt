package com.virtus.tombala.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.virtus.tombala.engine.MAX_NAME
import java.util.Locale

private val TR = Locale("tr", "TR")

/** "ayşe nur" -> "Ayşe Nur"; I/ı ve İ/i Türkçe kurala göre. */
fun nameCase(s: String): String = buildString {
    var start = true
    for (ch in s) { append(if (start) ch.toString().uppercase(TR) else ch.toString().lowercase(TR)); start = ch == ' ' }
}

private enum class K { CHAR, SPACE, BACK, CLEAR, OK, NEXT }
private class KeyDef(val kind: K, val label: String, val x: Float, val w: Float)

private const val KW = 104f
private const val KH = 82f
private const val KG = 10f

private fun keyRows(next: Boolean): List<List<KeyDef>> {
    val rows = listOf("1234567890", "QWERTYUIOPĞÜ", "ASDFGHJKLŞİ", "ZXCVBNMÖÇ.-").map { r ->
        val x0 = (12 - r.length) * (KW + KG) / 2
        r.mapIndexed { i, c -> KeyDef(K.CHAR, c.toString(), x0 + i * (KW + KG), KW) }
    }
    val unit = KW + KG
    val fn = listOf(KeyDef(K.CLEAR, "Temizle", 0f, 2 * unit - KG), KeyDef(K.SPACE, "Boşluk", 2 * unit, 8 * unit - KG), KeyDef(K.BACK, "Sil", 10 * unit, 2 * unit - KG))
    val done = if (next) listOf(KeyDef(K.OK, "Bitti", 0f, 5 * unit - KG), KeyDef(K.NEXT, "Tamam, sıradaki oyuncu", 5 * unit, 7 * unit - KG))
    else listOf(KeyDef(K.OK, "Tamam", 0f, 12 * unit - KG))
    return rows + listOf(fn, done)
}

/**
 * Kumandayla yazmak için ekran klavyesi. Tek odak noktasıdır, tuşlar arasında kendi gezinir; bu yüzden ok tuşları
 * hiçbir zaman pencerenin dışına kaçmaz. Bağlıysa gerçek klavye ve dokunma da çalışır.
 */
@Composable
fun NameKeyboard(
    title: String, placeholder: String, initial: String, color: Color, showNext: Boolean,
    onDone: (name: String, next: Boolean) -> Unit,
) {
    val t = LocalTheme.current; val pens = LocalPens.current
    val rows = remember(showNext) { keyRows(showNext) }
    var text by remember(title) { mutableStateOf(initial) }
    var row by remember { mutableIntStateOf(1) }
    var col by remember { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    // Geri tuşu yazılanı kaybettirmez
    androidx.activity.compose.BackHandler { done(text, false) }

    fun type(s: String) { if (text.length < MAX_NAME) text = nameCase(text + s) }
    fun press(k: KeyDef) = when (k.kind) {
        K.CHAR -> type(k.label)
        K.SPACE -> if (text.isNotEmpty() && !text.endsWith(" ")) type(" ") else Unit
        K.BACK -> text = text.dropLast(1)
        K.CLEAR -> text = ""
        K.OK -> done(text, false)
        K.NEXT -> done(text, true)
    }
    fun vertical(d: Int) {
        val from = rows[row][col]; val cx = from.x + from.w / 2
        row = (row + d + rows.size) % rows.size
        col = rows[row].indices.minBy { i -> rows[row][i].let { k -> if (cx in k.x..k.x + k.w) 0f else kotlin.math.abs(k.x + k.w / 2 - cx) } }
    }

    Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black.copy(alpha = 0.6f)) }.pointerInput(Unit) { detectTapGestures { } }, Alignment.Center) {
        Column(
            Modifier.panel(t.bgTop, t.panelLine, 40f, 3f).padding(44.dp)
                .focusRequester(focus)
                .onPreviewKeyEvent { e ->
                    val down = e.type == KeyEventType.KeyDown
                    when (e.key) {
                        Key.DirectionLeft -> { if (down) col = (col - 1 + rows[row].size) % rows[row].size; true }
                        Key.DirectionRight -> { if (down) col = (col + 1) % rows[row].size; true }
                        Key.DirectionUp -> { if (down) vertical(-1); true }
                        Key.DirectionDown -> { if (down) vertical(1); true }
                        Key.DirectionCenter, Key.NumPadEnter -> { if (down) press(rows[row][col]); true }
                        Key.Enter -> { if (down) { if (e.nativeKeyEvent.source and android.view.InputDevice.SOURCE_DPAD == android.view.InputDevice.SOURCE_DPAD) press(rows[row][col]) else done(text, showNext) }; true }
                        Key.Backspace -> { if (down) text = text.dropLast(1); true }
                        else -> {
                            val c = e.utf16CodePoint.toChar()
                            if (c.isLetterOrDigit() || c == ' ' || c == '.' || c == '-') { if (down) type(c.toString()); true } else false
                        }
                    }
                }
                .focusable(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Label(title, 38f, t.textDim, bold = false)
            Spacer(Modifier.height(14.dp))
            Spacer(Modifier.size(900.dp, 110.dp).drawBehind {
                drawRoundRect(color, cornerRadius = CornerRadius(30 * density))
                val fs = 64f * density
                val shown = text.ifEmpty { placeholder }
                pens.bold.draw(this, shown, size.width / 2, size.height / 2, fs, color.ink.copy(alpha = if (text.isEmpty()) 0.45f else 1f), size.width * 0.9f)
                if (text.isNotEmpty()) {
                    val x = size.width / 2 + pens.bold.width(text, fs) / 2 + 8 * density
                    drawRect(color.ink, Offset(x, size.height * 0.24f), Size(5 * density, size.height * 0.52f))
                }
            })
            Spacer(Modifier.height(30.dp))
            val total = 12 * (KW + KG) - KG
            Spacer(
                Modifier.width(total.dp).height((rows.size * (KH + KG) - KG).dp)
                    .pointerInput(rows) {
                        detectTapGestures { p ->
                            val x = p.x / density; val r = (p.y / density / (KH + KG)).toInt().coerceIn(rows.indices)
                            val i = rows[r].indexOfFirst { x >= it.x && x <= it.x + it.w }
                            if (i >= 0) { row = r; col = i; press(rows[r][i]) }
                        }
                    }
                    .drawBehind {
                        val d = density
                        rows.forEachIndexed { r, keys ->
                            keys.forEachIndexed { i, k ->
                                val sel = r == row && i == col
                                val a = Area(k.x * d, r * (KH + KG) * d, k.w * d, KH * d)
                                val main = k.kind == (if (showNext) K.NEXT else K.OK)
                                round(a, 18 * d, if (sel) t.focus else if (main) t.accent else t.panelLine.copy(alpha = 0.45f))
                                if (sel) roundLine(a.inset(-3 * d), 21 * d, Color.White, 4 * d)
                                pens.bold.draw(this, k.label, a.cx, a.cy, (if (k.kind == K.CHAR) 44f else 34f) * d, if (sel) PAPER_INK else if (main) t.onAccent else t.text)
                            }
                        }
                    },
            )
        }
    }
}
