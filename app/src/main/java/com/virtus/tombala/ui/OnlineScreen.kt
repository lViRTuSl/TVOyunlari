package com.virtus.tombala.ui

import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.virtus.tombala.poly.Online
import com.virtus.tombala.poly.OnlineError
import com.virtus.tombala.poly.OnlineRoom
import com.virtus.tombala.poly.ScanActivity
import com.virtus.tombala.poly.isTv
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Ask { NONE, CODE, PIN }

/** Oyuna katılma: kodla, karekodla ya da açık oyunlar listesinden. [start]: davet bağlantısıyla gelen kod. [onJoin]: oyun ve adres eki; [onLink]: kodu olmayan karekodun ekranı. */
@Composable
fun OnlineScreen(w: Float, h: Float, start: String?, onStarted: () -> Unit, onBack: () -> Unit, onLink: (Intent) -> Unit, onJoin: (OnlineRoom, String) -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var near by remember { mutableStateOf<List<OnlineRoom>>(emptyList()) }; var far by remember { mutableStateOf<List<OnlineRoom>?>(null) }; var error by remember { mutableStateOf<String?>(null) }
    var ask by remember { mutableStateOf(Ask.NONE) }; var room by remember { mutableStateOf<OnlineRoom?>(null) }; var wrong by remember { mutableStateOf<String?>(null) }; var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { near = runCatching { Online.near() }.getOrDefault(emptyList()); delay(3000) } }
    LaunchedEffect(Unit) { while (Online.ready) { runCatching { Online.rooms(c) }.onSuccess { far = it; error = null }.onFailure { far = far ?: emptyList(); error = (it as? OnlineError)?.text ?: "İnternetteki oyunlara ulaşılamadı" }; delay(6000) } }
    fun go(f: suspend () -> Pair<OnlineRoom, String>) {
        if (busy) return; busy = true; wrong = null
        scope.launch { try { val (r, q) = f(); if (r.old && q.isEmpty()) { room = r; ask = Ask.PIN } else { ask = Ask.NONE; onJoin(r, q) } } catch (e: OnlineError) { wrong = if (e.wait > 0) "${e.text} (${if (e.wait > 90) "${(e.wait + 59) / 60} dk" else "${e.wait} sn"})" else e.text } catch (e: Exception) { wrong = "Oyuna ulaşılamadı, bağlantına bak" } finally { busy = false } }
    }
    fun code(k: String) { ask = Ask.CODE; go { Online.byCode(c, k) } }
    LaunchedEffect(start) { if (start != null) { code(start); onStarted() } }
    val camera = remember { !isTv(c) && c.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    val scan = if (!camera) null else rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val t = r.data?.getStringExtra("kod") ?: return@rememberLauncherForActivityResult; val k = Online.codeIn(t); val l = if (k == null) Online.direct(c, t) else null
        if (k != null) code(k) else if (l != null) onLink(l) else error = "Bu bir oyun kodu değil"
    }
    BackHandler { if (ask == Ask.NONE) onBack() else { ask = Ask.NONE; wrong = null } }
    OnlineView(w, h, if (far == null && near.isEmpty() && Online.ready) null else Online.merge(near, far.orEmpty()), error, ask == Ask.NONE, onBack, { wrong = null; ask = Ask.CODE }, scan?.let { s -> { s.launch(Intent(c, ScanActivity::class.java)) } }) { r ->
        if (r.lan != null) onJoin(r, "") else if (r.old) { room = r; wrong = null; ask = Ask.PIN } else { error = null; go { r to Online.enter(c, r) } }
    }
    when (ask) {
        Ask.CODE -> PinPad("Oyun kodunu yaz", if (busy) "Oyun aranıyor" else "Kuranın ekranında yazan 6 rakam", wrong, busy, len = 6) { k -> code(k) }
        Ask.PIN -> room?.let { r -> PinPad(r.name, "Oyunun parolasını yaz", wrong, busy) { pin -> go { r to Online.enter(c, r, pin) } } }
        Ask.NONE -> Unit
    }
}

@Composable
fun OnlineView(w: Float, h: Float, rooms: List<OnlineRoom>?, error: String?, active: Boolean, onBack: () -> Unit, onCode: () -> Unit, onScan: (() -> Unit)?, onRoom: (OnlineRoom) -> Unit) {
    val t = LocalTheme.current; val tall = h > w; val pw = minOf(w - 100f, 1500f); val f = rememberFocus(active)
    Backdrop(rememberClock(Unit))
    Column(Modifier.fillMaxSize().padding(horizontal = 50.dp, vertical = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Label("Oyuna katıl", 76f, t.text)
        Label(if (onScan != null) "Kodu yaz, QR okut ya da listeden seç" else "Kodu yaz ya da listeden seç", if (tall) 34f else 38f, t.textDim, Modifier.padding(bottom = 26.dp), bold = false, align = TextAlign.Center)
        val n = if (onScan == null) 2 else 3; val bw = minOf((w - 100f - 24f * (n - 1)) / n, 460f)
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            TvButton("Kodu yaz", onCode, Modifier.width(bw.dp), true, active = active, height = 96.dp, size = 40f, requester = f)
            if (onScan != null) TvButton("QR okut", onScan, Modifier.width(bw.dp), active = active, height = 96.dp, size = 40f)
            TvButton("Geri", onBack, Modifier.width(bw.dp), active = active, height = 96.dp, size = 40f)
        }
        Spacer(Modifier.height(26.dp))
        val note = error ?: if (rooms == null) "Açık oyunlara bakılıyor" else if (rooms.isEmpty()) "Şu an açık oyun yok. Ana ekrandan bir oyun aç, arkadaşların burada görsün." else null
        if (note != null) Label(note, 38f, if (error != null) t.accent2 else t.textDim, Modifier.padding(top = (if (rooms.isNullOrEmpty()) 60 else 0).dp, bottom = 10.dp), bold = false, align = TextAlign.Center, lines = 2)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            for (r in rooms.orEmpty()) Focusable({ onRoom(r) }, Modifier.padding(10.dp).size(pw.dp, 124.dp), active, 32f, grow = 1.02f) {
                Row(Modifier.fillMaxSize().panel(t.panel, if (r.lan != null) t.accent2 else t.panelLine, 32f).padding(horizontal = 36.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Label(GAMES.firstOrNull { it.online == r.game }?.title ?: r.game, 44f, t.accent2); Label(r.name.ifEmpty { "Televizyon" } + (if (r.lan != null) " · evinde" else "") + if (r.lock || r.old) " · şifreli" else "", 36f, t.text, bold = false) }
                    Column(horizontalAlignment = Alignment.End) { Label(when (r.step) { "LOBBY" -> "Oyuncu bekliyor"; "OVER" -> "Oyun bitti"; else -> "Oynanıyor" }, 36f, t.text); Label(if (r.people == 0) "Henüz kimse yok" else "${r.people} kişi", 32f, t.textDim, bold = false) }
                }
            }
        }
    }
}

/** Kumandayla ve dokunarak rakam girişi; bağlı klavyenin rakamları da çalışır. */
@Composable
fun PinPad(title: String, info: String, error: String?, busy: Boolean, start: String = "", /** Kesin uzunluk; 0 ise 4 ile 8 arası. */ len: Int = 0, onDone: (String) -> Unit) {
    val t = LocalTheme.current; var pin by remember(title) { mutableStateOf(start) }; val f = rememberFocus(Unit); val fresh = remember(title) { mutableStateOf(start.isNotEmpty()) }
    fun digit(d: String) { if (fresh.value) { pin = ""; fresh.value = false }; if (pin.length < (if (len > 0) len else 8)) pin += d; if (len > 0 && pin.length == len && !busy) onDone(pin) }
    LaunchedEffect(error) { if (error != null) pin = "" }
    Box(Modifier.onPreviewKeyEvent { e -> val ch = e.utf16CodePoint.toChar(); if (e.type != KeyEventType.KeyDown) false else if (ch in '0'..'9') { digit(ch.toString()); true } else if (e.key == Key.Backspace) { fresh.value = false; pin = pin.dropLast(1); true } else false }) {
        Dialog(title, 780f) {
            Label(error ?: info, 32f, if (error != null) t.gold else t.textDim, Modifier.padding(bottom = 18.dp), bold = false, align = TextAlign.Center, lines = 2)
            Box(Modifier.size(520.dp, 96.dp).drawBehind { round(Area(0f, 0f, size.width, size.height), 26 * density, t.panel) }, Alignment.Center) { Label(pin.ifEmpty { if (len > 0) "• ".repeat(len).trim() else "• • • •" }, 60f, if (pin.isEmpty()) t.textDim else t.text) }
            Spacer(Modifier.height(20.dp))
            for (row in listOf("123", "456", "789", "<0>")) Row(Modifier.padding(bottom = 14.dp), Arrangement.spacedBy(16.dp)) {
                for (k in row) TvButton(when (k) { '<' -> "Sil"; '>' -> "Tamam"; else -> k.toString() }, { when (k) { '<' -> { fresh.value = false; pin = pin.dropLast(1) }; '>' -> if (pin.length >= maxOf(4, len) && !busy) onDone(pin); else -> digit(k.toString()) } },
                    Modifier.width(190.dp), k == '>', enabled = k != '>' || pin.length >= maxOf(4, len), height = 82.dp, size = 38f, requester = if (k == (if (start.isEmpty()) '1' else '>')) f else null)
            }
        }
    }
}
