package com.virtus.tombala.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** 1 dp = ekranın 1080'de biri (kısa kenar). Böylece her TV ve tablette aynı oranlar çıkar. */
@Composable
fun VirtualScreen(/** Dik ekranda kısa kenar 1080 birim sayılır. */ portrait: Boolean = false, content: @Composable (w: Float, h: Float) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pw = constraints.maxWidth.toFloat(); val ph = constraints.maxHeight.toFloat()
        val scale = (if (portrait && ph > pw) minOf(pw / 1080f, ph / 1700f) else minOf(pw / 1920f, ph / 1080f)).coerceAtLeast(0.1f)
        CompositionLocalProvider(LocalDensity provides Density(scale, 1f), LocalPens provides rememberPens()) {
            content(pw / scale, ph / scale)
        }
    }
}

/** Bileşen ekranda kaldıkça akan süre (ms). [key] değişince sıfırlanır. [running] kapalıyken kare istemez. */
@Composable
fun rememberClock(key: Any?, running: Boolean = true, /** En sık yenileme aralığı; süs animasyonlarında zayıf cihazı yormamak için. */ stepMs: Int = 0): LongState {
    val t = remember(key) { mutableLongStateOf(0L) }
    LaunchedEffect(key, running) {
        if (!running) return@LaunchedEffect
        val start = withFrameMillis { it } - t.longValue
        while (true) withFrameMillis { val n = it - start; if (n - t.longValue >= stepMs) t.longValue = n }
    }
    return t
}

@Composable
fun Label(
    text: String, size: Float, color: Color, modifier: Modifier = Modifier,
    bold: Boolean = true, align: TextAlign = TextAlign.Start, lines: Int = 1,
) = BasicText(
    text, modifier, maxLines = lines, overflow = TextOverflow.Ellipsis,
    style = TextStyle(color = color, fontSize = size.sp, fontFamily = Fredoka, textAlign = align, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium),
)

fun Modifier.place(b: Area) = this.offset(b.x.dp, b.y.dp).size(b.w.dp, b.h.dp)

fun Modifier.panel(fill: Color, line: Color, radius: Float = 28f, width: Float = 2f) = drawBehind {
    val r = CornerRadius(radius * density)
    drawRoundRect(fill, cornerRadius = r)
    if (width > 0) drawRoundRect(line, cornerRadius = r, style = Stroke(width * density))
}

/** Kumandada net görünen odak: büyür, parlak çerçeve ve hale alır. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Focusable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    radius: Float = 24f,
    grow: Float = 1.06f,
    requester: FocusRequester? = null,
    /** OK tuşu ya da parmak basılı tutulunca. O basış ayrıca tıklama sayılmaz. */
    onLong: (() -> Unit)? = null,
    content: @Composable (focused: Boolean) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(false) }
    val theme = LocalTheme.current
    val long by rememberUpdatedState(onLong)
    // Tekrar olayı göndermeyen kumandalar için basılı tutma süreyle de anlaşılır
    if (onLong != null) LaunchedEffect(armed) { if (armed) { delay(600); if (armed) { armed = false; long?.invoke() } } }
    androidx.compose.foundation.layout.Box(
        modifier
            .graphicsLayer { val s = if (focused) grow else 1f; scaleX = s; scaleY = s }
            .drawWithCache {
                val d = density
                onDrawWithContent {
                    if (focused) for (i in 3 downTo 1) {
                        val o = i * 5 * d
                        drawRoundRect(theme.focus.copy(alpha = 0.16f), Offset(-o, -o), Size(size.width + 2 * o, size.height + 2 * o), CornerRadius(radius * d + o))
                    }
                    drawContent()
                    if (focused) drawRoundRect(theme.focus, Offset(-2 * d, -2 * d), Size(size.width + 4 * d, size.height + 4 * d), CornerRadius(radius * d + 2 * d), style = Stroke(6 * d))
                }
            }
            .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
            .onFocusChanged { focused = it.isFocused; if (!focused) armed = false }
            // Tuş başka bir pencerede basılıp burada bırakılmışsa tıklama sayma: kumandada basış 100-200 ms sürer
            .onPreviewKeyEvent { e ->
                if (e.key != Key.DirectionCenter && e.key != Key.Enter && e.key != Key.NumPadEnter) false
                else if (e.type == KeyEventType.KeyDown) {
                    if (e.nativeKeyEvent.repeatCount == 0) { armed = true; false }
                    else if (long != null) { if (armed) { armed = false; long?.invoke() }; true } else false
                }
                else if (armed) { armed = false; false } else true
            }
            .combinedClickable(remember { MutableInteractionSource() }, null, enabled = enabled, onLongClick = onLong, onClick = onClick),
        contentAlignment = Alignment.Center, propagateMinConstraints = true,
    ) { content(focused) }
}

@Composable
fun TvButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    /** Görünür kalır ama odak almaz (üstünde pencere açıkken). */
    active: Boolean = true,
    height: Dp = 76.dp,
    size: Float = 32f,
    requester: FocusRequester? = null,
    onLong: (() -> Unit)? = null,
) {
    val t = LocalTheme.current
    Focusable(onClick, modifier.height(height), enabled && active, 26f, requester = requester, onLong = onLong) {
        Row(
            Modifier.height(height).defaultMinSize(minWidth = 90.dp).drawBehind {
                val r = CornerRadius(26 * density)
                if (primary) drawRoundRect(Brush.verticalGradient(listOf(t.accent.lighter(0.18f), t.accent.darker(0.12f))), cornerRadius = r)
                else { drawRoundRect(t.panel, cornerRadius = r); drawRoundRect(t.panelLine, cornerRadius = r, style = Stroke(2.5f * density)) }
            }.graphicsLayer { alpha = if (enabled) 1f else 0.4f }.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
        ) { Label(text, size, if (primary) t.onAccent else t.text) }
    }
}

/** Sabit arka plan. [clock] verilirse yavaşça süzülen toplar da çizer (açılış ekranı). */
@Composable
fun Backdrop(clock: LongState? = null, decor: (androidx.compose.ui.graphics.drawscope.DrawScope.(Long, Float, Float) -> Unit)? = null) {
    val t = LocalTheme.current
    Spacer(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val w = size.width; val h = size.height
        val base = Brush.verticalGradient(listOf(t.bgTop, t.bgBottom))
        val a = Brush.radialGradient(listOf(t.glowA.copy(alpha = 0.38f), Color.Transparent), Offset(w * 0.18f, h * 0.12f), w * 0.5f)
        val b = Brush.radialGradient(listOf(t.glowB.copy(alpha = 0.30f), Color.Transparent), Offset(w * 0.86f, h * 0.9f), w * 0.55f)
        onDrawBehind { drawRect(base); drawRect(a); drawRect(b) }
    })
    if (clock != null && decor != null) Spacer(Modifier.fillMaxSize().drawBehind {
        val d = density
        drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
        decor(clock.longValue, size.width / d, size.height / d)
        drawContext.canvas.restore()
    }) else if (clock != null) Spacer(Modifier.fillMaxSize().drawBehind {
        val ms = clock.longValue
        for (i in 0 until 26) {
            val s = (i * 7919 % 100) / 100f
            val r = size.height * (0.012f + 0.03f * s)
            val y = size.height + r - ((ms * (0.018f + 0.03f * s) * density / 2 + i * 131) % (size.height + 2 * r))
            val x = size.width * ((i * 37 % 100) / 100f) + kotlin.math.sin(ms / 1700f + i) * r
            drawCircle(BALL_COLORS[i % 9].copy(alpha = 0.32f), r, Offset(x, y))
            drawCircle(Color.White.copy(alpha = 0.28f), r * 0.42f, Offset(x, y))
        }
    })
}
