package com.virtus.tombala.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import com.virtus.tombala.BuildConfig
import kotlin.math.floor

/** Uygulamayı indiren adresin karekodu; oyuna katılma kodu değildir, onu oyunların sayfası çizer. */
@Composable
fun DownloadQr(modifier: Modifier) = QrCode(BuildConfig.DOWNLOAD_URL, modifier)

/** Beyaz zemin ve kenar boşluğuyla kod. Kareler tam piksele oturur, uzaktan okuyan kamera bulanık kenar görmez. */
@Composable
fun QrCode(text: String, modifier: Modifier) { val m = remember(text) { Encoder.encode(text, ErrorCorrectionLevel.L).matrix }; Spacer(modifier.drawBehind {
    val n = m.width
    drawRoundRect(Color.White, cornerRadius = CornerRadius(size.minDimension * 0.05f))
    val u = floor(size.minDimension / (n + 6)).coerceAtLeast(1f)
    val x0 = floor((size.width - n * u) / 2); val y0 = floor((size.height - n * u) / 2)
    for (y in 0 until n) {
        var x = 0
        while (x < n) {
            if (m.get(x, y).toInt() != 1) { x++; continue }
            val s = x; while (x < n && m.get(x, y).toInt() == 1) x++
            drawRect(Color.Black, Offset(x0 + s * u, y0 + y * u), Size((x - s) * u, u))
        }
    }
}) }

/** Kodun büyüğü ve ne yapılacağı. */
@Composable
fun DownloadScreen(w: Float, h: Float, onClose: () -> Unit) { BackHandler(onBack = onClose); DownloadView(w, h, rememberFocus(Unit), onClose) }

@Composable
fun DownloadView(w: Float, h: Float, focus: FocusRequester, onClose: () -> Unit) {
    val t = LocalTheme.current; val tall = h > w
    Backdrop()
    val text: @Composable () -> Unit = {
        Label("Uygulamayı indir", if (tall) 76f else 72f, t.text)
        Step(Icon.DOWN, "Android telefon", "Kodu kamerayla okut, son sürüm iner. İnen dosyayı aç, telefon sorarsa kuruluma izin ver.")
        Step(Icon.PHONE, "iPhone", "Uygulama gerekmez. Oyunu televizyonda aç, oyunun kendi QR kodunu okut, tarayıcıdan katıl.")
        TvButton("Tamam", onClose, Modifier.width(420.dp), true, height = 90.dp, size = 42f, requester = focus)
    }
    if (tall) Column(Modifier.fillMaxSize().padding(50.dp), Arrangement.spacedBy(44.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { DownloadQr(Modifier.size(700.dp)); text() }
    else Row(Modifier.fillMaxSize().padding(horizontal = 90.dp), Arrangement.spacedBy(80.dp), Alignment.CenterVertically) {
        DownloadQr(Modifier.size(860.dp))
        Column(Modifier.weight(1f), Arrangement.spacedBy(44.dp)) { text() }
    }
}

@Composable
private fun Step(i: Icon, title: String, text: String) {
    val t = LocalTheme.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(28.dp)) {
        Spacer(Modifier.size(76.dp).drawBehind { icon(i, t.accent2) })
        Column { Label(title, 50f, t.accent2); Label(text, 40f, t.text, Modifier.padding(top = 4.dp), bold = false, lines = 5) }
    }
}

/** Ana ekranda televizyondan doğrudan okutulan kod. Seçilince büyür. */
@Composable
fun DownloadCard(size: Float, active: Boolean, requester: FocusRequester?, onClick: () -> Unit) {
    val t = LocalTheme.current
    Focusable(onClick, Modifier, active, 34f, grow = 1.04f, requester = requester) {
        Row(Modifier.panel(t.panel, t.panelLine, 34f, 3f).padding(16.dp), Arrangement.spacedBy(28.dp), Alignment.CenterVertically) {
            DownloadQr(Modifier.size(size.dp))
            Column(Modifier.width(400.dp)) {
                Label("Uygulamayı indir", 46f, t.text)
                Label("Android telefonun kamerasıyla okut", 32f, t.accent2, Modifier.padding(top = 4.dp), bold = false, lines = 2)
                Label("iPhone'a gerekmez, oyundaki kodu okutur", 28f, t.textDim, Modifier.padding(top = 10.dp), bold = false, lines = 2)
            }
        }
    }
}
