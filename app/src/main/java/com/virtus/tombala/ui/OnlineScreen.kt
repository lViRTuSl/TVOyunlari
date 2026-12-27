package com.virtus.tombala.ui

import androidx.activity.compose.BackHandler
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private enum class Ask { NONE, GAME, NAME, PIN, ENTER }

/** Açık online oyunlar ve yeni online oyun. [onHost]: oyun, ad, parola; [onJoin]: oyun ve parolayla alınan adres eki. */
@Composable
fun OnlineScreen(w: Float, h: Float, onBack: () -> Unit, onHost: (String, String, String) -> Unit, onJoin: (OnlineRoom, String) -> Unit) {
    val c = LocalContext.current; val scope = rememberCoroutineScope()
    var rooms by remember { mutableStateOf<List<OnlineRoom>?>(null) }; var error by remember { mutableStateOf<String?>(null) }
    var ask by remember { mutableStateOf(Ask.NONE) }; var game by remember { mutableStateOf("") }; var name by remember { mutableStateOf("") }
    var room by remember { mutableStateOf<OnlineRoom?>(null) }; var wrong by remember { mutableStateOf<String?>(null) }; var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { runCatching { Online.rooms(c) }.onSuccess { rooms = it; error = null }.onFailure { error = (it as? OnlineError)?.text ?: "Online sunucuya ulaşılamadı" }; delay(6000) } }
    BackHandler { when (ask) { Ask.NONE -> onBack(); Ask.PIN -> ask = Ask.NAME; Ask.NAME -> ask = Ask.GAME; else -> ask = Ask.NONE } }
    OnlineView(w, h, rooms, error, ask == Ask.NONE, onBack, { ask = Ask.GAME }) { room = it; wrong = null; ask = Ask.ENTER }
    when (ask) {
        Ask.GAME -> Dialog("Hangi oyunu kuralım?", minOf(1150f, w - 60f)) {
            val f = rememberFocus(Unit); val cw = (minOf(1150f, w - 60f) - 96f - 24f) / 2
            GAMES.filter { it.online != null }.chunked(2).forEachIndexed { r, l ->
                Row(Modifier.padding(bottom = 18.dp), Arrangement.spacedBy(24.dp)) { l.forEachIndexed { i, g -> TvButton(g.title, { game = g.online!!; name = ""; ask = Ask.NAME }, Modifier.width(cw.dp), height = 88.dp, size = 38f, requester = if (r + i == 0) f else null) } }
            }
            Label("TabuTV aynı odada oynandığı için online kurulmaz.", 28f, LocalTheme.current.textDim, bold = false)
        }
        Ask.NAME -> NameKeyboard("Oyuna bir ad ver, listede böyle görünür", "Bizim ev", name, LocalTheme.current.accent) { name = it.trim().ifEmpty { "Bizim ev" }; ask = Ask.PIN }
        Ask.PIN -> PinPad("Parola belirle", "Başka evdekiler bu parolayla girer. En az 4 rakam.", null, false, remember { Random.nextInt(1000, 10000).toString() }) { ask = Ask.NONE; onHost(game, name, it) }
        Ask.ENTER -> room?.let { r -> PinPad(r.name, "Oyunun parolasını yaz", wrong, busy) { pin ->
            busy = true; scope.launch {
                try { val q = Online.enter(c, r, pin); ask = Ask.NONE; onJoin(r, q) } catch (e: OnlineError) { wrong = if (e.wait > 0) "${e.text} (${if (e.wait > 90) "${(e.wait + 59) / 60} dk" else "${e.wait} sn"})" else e.text } catch (e: Exception) { wrong = "Online sunucuya ulaşılamadı" } finally { busy = false }
            }
        } }
        Ask.NONE -> Unit
    }
}

@Composable
fun OnlineView(w: Float, h: Float, rooms: List<OnlineRoom>?, error: String?, active: Boolean, onBack: () -> Unit, onNew: () -> Unit, onRoom: (OnlineRoom) -> Unit) {
    val t = LocalTheme.current; val tall = h > w; val pw = minOf(w - 100f, 1500f); val f = rememberFocus(active)
    Backdrop(rememberClock(Unit))
    Column(Modifier.fillMaxSize().padding(horizontal = 50.dp, vertical = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Label("Online oyunlar", 76f, t.text)
        Label("İki ev aynı masada: biri kurar, öteki parolayla girer", if (tall) 34f else 38f, t.textDim, Modifier.padding(bottom = 26.dp), bold = false, align = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            TvButton("Online oyun kur", onNew, Modifier.width((if (tall) 560f else 620f).dp), true, active = active, height = 96.dp, size = 42f, requester = f)
            TvButton("Geri", onBack, Modifier.width((if (tall) 280f else 300f).dp), active = active, height = 96.dp, size = 40f)
        }
        Spacer(Modifier.height(26.dp))
        val note = error ?: if (rooms == null) "Açık oyunlara bakılıyor" else if (rooms.isEmpty()) "Şu an açık online oyun yok. İlkini sen kur." else null
        if (note != null) Label(note, 38f, if (error != null) t.accent2 else t.textDim, Modifier.padding(top = 60.dp), bold = false, align = TextAlign.Center, lines = 2)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            for (r in rooms.orEmpty()) Focusable({ onRoom(r) }, Modifier.padding(10.dp).size(pw.dp, 124.dp), active, 32f, grow = 1.02f) {
                Row(Modifier.fillMaxSize().panel(t.panel, t.panelLine, 32f).padding(horizontal = 36.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Label(GAMES.firstOrNull { it.online == r.game }?.title ?: r.game, 44f, t.accent2); Label(r.name, 36f, t.text, bold = false) }
                    Column(horizontalAlignment = Alignment.End) { Label(when (r.step) { "LOBBY" -> "Oyuncu bekliyor"; "OVER" -> "Oyun bitti"; else -> "Oynanıyor" }, 36f, t.text); Label(if (r.people == 0) "Henüz kimse yok" else "${r.people} kişi", 32f, t.textDim, bold = false) }
                }
            }
        }
    }
}

/** Kumandayla ve dokunarak rakam girişi; bağlı klavyenin rakamları da çalışır. */
@Composable
fun PinPad(title: String, info: String, error: String?, busy: Boolean, start: String = "", onDone: (String) -> Unit) {
    val t = LocalTheme.current; var pin by remember(title) { mutableStateOf(start) }; val f = rememberFocus(Unit); val fresh = remember(title) { mutableStateOf(start.isNotEmpty()) }
    fun digit(d: String) { if (fresh.value) { pin = ""; fresh.value = false }; if (pin.length < 8) pin += d }
    LaunchedEffect(error) { if (error != null) pin = "" }
    Box(Modifier.onPreviewKeyEvent { e -> val ch = e.utf16CodePoint.toChar(); if (e.type != KeyEventType.KeyDown) false else if (ch in '0'..'9') { digit(ch.toString()); true } else if (e.key == Key.Backspace) { fresh.value = false; pin = pin.dropLast(1); true } else false }) {
        Dialog(title, 780f) {
            Label(error ?: info, 32f, if (error != null) t.gold else t.textDim, Modifier.padding(bottom = 18.dp), bold = false, align = TextAlign.Center, lines = 2)
            Box(Modifier.size(520.dp, 96.dp).drawBehind { round(Area(0f, 0f, size.width, size.height), 26 * density, t.panel) }, Alignment.Center) { Label(pin.ifEmpty { "• • • •" }, 60f, if (pin.isEmpty()) t.textDim else t.text) }
            Spacer(Modifier.height(20.dp))
            for (row in listOf("123", "456", "789", "<0>")) Row(Modifier.padding(bottom = 14.dp), Arrangement.spacedBy(16.dp)) {
                for (k in row) TvButton(when (k) { '<' -> "Sil"; '>' -> "Tamam"; else -> k.toString() }, { when (k) { '<' -> { fresh.value = false; pin = pin.dropLast(1) }; '>' -> if (pin.length >= 4 && !busy) onDone(pin); else -> digit(k.toString()) } },
                    Modifier.width(190.dp), k == '>', enabled = k != '>' || pin.length >= 4, height = 82.dp, size = 38f, requester = if (k == (if (start.isEmpty()) '1' else '>')) f else null)
            }
        }
    }
}
