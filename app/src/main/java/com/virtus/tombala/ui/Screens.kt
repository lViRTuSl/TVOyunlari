package com.virtus.tombala.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.unit.dp
import com.virtus.tombala.AppModel
import com.virtus.tombala.Screen
import com.virtus.tombala.Settings
import com.virtus.tombala.UpdateState
import com.virtus.tombala.engine.MAX_PLAYERS
import com.virtus.tombala.engine.Mode
import com.virtus.tombala.engine.Roster
import com.virtus.tombala.poly.isTv
import com.virtus.tombala.poly.shareText
import kotlin.math.sin

@Composable
fun App(m: AppModel, onExit: () -> Unit) {
    CompositionLocalProvider(LocalTheme provides Themes.byId(m.settings.theme)) {
        VirtualScreen { w, h ->
            var curtain by remember { mutableStateOf(false) }
            // Geçiş sürerken tuşlar yutulur
            Box(Modifier.fillMaxSize().onPreviewKeyEvent { curtain }) {
                if (m.watching != null) WatchScreen(m, w, h, onExit) else when (m.screen) {
                    Screen.HOME -> Home(m, w, h, !curtain, onExit) { curtain = true; m.startSound() }
                    Screen.ROSTER -> RosterScreen(m, w, h)
                    Screen.GAME -> GameScreen(m, w, h)
                }
                // Kadro yazılırken klavye bölünmez, istek oyun açılınca çıkar
                if (m.watching == null && m.screen != Screen.ROSTER && !curtain) m.knocks.firstOrNull()?.let { (id, name) -> KnockBar(id, name, m.knocks.size - 1) { m.answer(id, it) } }
                if (curtain) {
                    val clock = rememberClock(Unit)
                    LaunchedEffect(Unit) {
                        kotlinx.coroutines.delay(CURTAIN_COVER.toLong()); m.newGame()
                        kotlinx.coroutines.delay((CURTAIN_END - CURTAIN_COVER).toLong()); curtain = false
                    }
                    Curtain { clock.longValue }
                }
            }
        }
    }
}

/** Başka evin tombalası: kuran evin ekranı canlı gelir, buradan yalnız izlenir. */
@Composable
private fun WatchScreen(m: AppModel, w: Float, h: Float, onExit: () -> Unit) {
    val note = m.watchNote; val t = LocalTheme.current
    BackHandler(onBack = onExit)
    if (m.game != null) GameScreen(m, w, h) else Backdrop(rememberClock(Unit), m.concept.home)
    if (m.game == null || note != null) Box(Modifier.fillMaxSize(), if (m.game == null) Alignment.Center else Alignment.BottomCenter) {
        Column(Modifier.padding(bottom = 30.dp).panel(t.bgTop, t.panelLine, 36f, 3f).padding(horizontal = 50.dp, vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label(m.watching.orEmpty(), 50f, t.accent2); Label(note ?: "Bekleniyor", 38f, t.text, Modifier.padding(top = 8.dp, bottom = 20.dp), bold = false)
            TvButton("Çık", onExit, Modifier.width(300.dp), true, height = 84.dp, size = 38f, requester = rememberFocus(m.watchPin == null))
        }
    }
    m.watchPin?.let { x -> PinPad("Bu oyun şifreli", x, null, false) { m.sendPin(it) } }
}

/** Birisi izlemek istiyor: oyun durmaz, cevap kumandayla ya da dokunarak verilir. */
@Composable
private fun KnockBar(id: Int, name: String, more: Int, onAnswer: (Boolean) -> Unit) {
    val t = LocalTheme.current; val f = rememberFocus(id)
    Box(Modifier.fillMaxSize().padding(top = 26.dp), Alignment.TopCenter) {
        Row(Modifier.panel(t.bgTop, t.gold, 36f, 4f).padding(horizontal = 34.dp, vertical = 20.dp), Arrangement.spacedBy(22.dp), Alignment.CenterVertically) {
            Column { Label("$name izlemek istiyor", 42f, t.text); if (more > 0) Label("$more kişi daha bekliyor", 28f, t.textDim, bold = false) }
            TvButton("İçeri al", { onAnswer(true) }, Modifier.width(250.dp), true, height = 82.dp, size = 38f, requester = f)
            TvButton("Alma", { onAnswer(false) }, Modifier.width(190.dp), height = 82.dp, size = 38f)
        }
    }
}

/** "482913" → "482 913" */
fun codeText(k: String) = k.take(3) + " " + k.drop(3)

/** Tombalanın daveti: karekod, kod, paylaşma ve isteğe bağlı şifre. */
@Composable
private fun InviteDialog(m: AppModel, v: AppModel.Invite, onClose: () -> Unit) {
    val c = LocalContext.current; val tv = remember { isTv(c) }; var lock by remember { mutableStateOf(false) }; BackHandler { if (lock) lock = false else onClose() }
    if (lock) return PinPad("Şifre koy", "4 ile 8 rakam. İzlemek isteyen önce bunu yazar.", null, false) { m.lock(it); lock = false }
    Dialog("Arkadaşını çağır", 1250f) {
        Row(horizontalArrangement = Arrangement.spacedBy(44.dp), verticalAlignment = Alignment.CenterVertically) {
            if (v.link != null) QrCode(v.link, Modifier.size(430.dp))
            Column(Modifier.width(620.dp), Arrangement.spacedBy(18.dp)) {
                Label(if (v.link != null) "Başka evden televizyon ya da telefon, kodu okutup oyununu canlı izler." else "İnternet bağlantısı yok. Bağlanınca kod burada çıkar.", 34f, LocalTheme.current.textDim, bold = false, lines = 3)
                if (v.link != null) Label("Kod ${codeText(v.code)}", 54f, LocalTheme.current.gold)
                if (!tv && v.link != null) TvButton("Davet gönder", { shareText(c, "Tombala oynuyoruz, sen de izle!\nKod: ${codeText(v.code)}\n${v.link}") }, Modifier.width(560.dp), true, height = 84.dp, size = 38f)
                TvButton(if (v.lock.isEmpty()) "Şifre koy" else "Şifreyi kaldır (${v.lock})", { if (v.lock.isEmpty()) lock = true else m.lock("") }, Modifier.width(560.dp), height = 84.dp, size = 38f)
                TvButton("Kapat", onClose, Modifier.width(560.dp), height = 84.dp, size = 38f, requester = rememberFocus(Unit))
            }
        }
    }
}

@Composable
fun rememberFocus(vararg keys: Any?): FocusRequester {
    val f = remember { FocusRequester() }
    LaunchedEffect(*keys) { runCatching { f.requestFocus() } }
    return f
}

@Composable
private fun Home(m: AppModel, w: Float, h: Float, live: Boolean, onExit: () -> Unit, onStart: () -> Unit) {
    var settings by remember { mutableStateOf(false) }
    var looks by remember { mutableStateOf(false) }
    var stats by remember { mutableStateOf(false) }
    var rules by remember { mutableStateOf(false) }
    var invite by remember { mutableStateOf(false) }
    if (rules) { GuideScreen(Guides.TOMBALA, w, h) { rules = false }; return }
    if (stats) { StatsScreen(m, w, h) { stats = false }; return }
    if (looks) { LooksScreen(m, w, h) { looks = false }; return }
    val clock = rememberClock(Unit)
    var exit by remember { mutableStateOf(false) }
    val update = if (settings || exit || invite) null else m.updater.state
    val first = rememberFocus(settings, exit, update == null, invite, m.knocks.isEmpty())
    BackHandler { exit = !exit }
    val t = LocalTheme.current
    Backdrop(clock, m.concept.home)
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Logo("TOMBALA", clock, Modifier.size(1500.dp, if (m.canResume) 270.dp else 310.dp))
        Label("20 kişiye kadar, tek ekranda", 38f, t.textDim, bold = false)
        Spacer(Modifier.height(40.dp))
        val b = Modifier.width(942.dp)
        if (m.canResume) {
            TvButton("Kaldığın yerden devam et", m::resume, b, primary = true, active = !settings && !exit && !invite && update == null, height = 96.dp, size = 42f, requester = first)
            Spacer(Modifier.height(24.dp))
        }
        TvButton("Oyunu başlat", { if (live) onStart() }, b, primary = !m.canResume, active = !settings && !exit && !invite && update == null, height = 96.dp, size = 42f, requester = if (m.canResume) null else first)
        Spacer(Modifier.height(24.dp))
        TvButton("Nasıl oynanır", { rules = true }, b, active = !settings && !exit && !invite && update == null, height = 96.dp, size = 42f)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            TvButton("İstatistik", { stats = true }, Modifier.width((if (m.invite != null) 217 else 298).dp), active = !settings && !exit && !invite && update == null, height = 96.dp, size = if (m.invite != null) 36f else 42f)
            TvButton("Temalar", { looks = true }, Modifier.width((if (m.invite != null) 217 else 298).dp), active = !settings && !exit && !invite && update == null, height = 96.dp, size = if (m.invite != null) 36f else 42f)
            if (m.invite != null) TvButton("Davet et", { invite = true }, Modifier.width(217.dp), active = !settings && !exit && !invite && update == null, height = 96.dp, size = 36f)
            TvButton("Ayarlar", { settings = true }, Modifier.width((if (m.invite != null) 217 else 298).dp), active = !settings && !exit && !invite && update == null, height = 96.dp, size = if (m.invite != null) 36f else 42f)
        }
    }
    // Kuranın ekranında kod hep görünür
    val v = m.invite
    if (v?.link != null && w > 1650f) Column(Modifier.fillMaxSize().padding(end = 44.dp, bottom = 40.dp), Arrangement.Bottom, Alignment.End) { Column(horizontalAlignment = Alignment.CenterHorizontally) { QrCode(v.link, Modifier.size(260.dp)); Label("Uzaktan izle", 28f, t.textDim, Modifier.padding(top = 8.dp), bold = false); Label(codeText(v.code), 44f, t.gold) } }
    if (invite && v != null) InviteDialog(m, v) { invite = false }
    if (settings) SettingsPanel(m) { settings = false }
    if (update != null) UpdateDialog(update, m.updater::start, m.updater::later)
    if (exit) ExitQuestion("Oyun seçimine dönülecek.", "Hayır, kal", first, { exit = false }) { exit = false; onExit() }
}

@Composable
fun Logo(text: String, clock: LongState?, modifier: Modifier) {
    val pens = LocalPens.current
    Spacer(modifier.drawBehind {
        val n = text.length; val step = size.width / (n + 0.2f); val r = step * 0.47f
        val ms = clock?.longValue ?: 0L
        text.forEachIndexed { i, ch ->
            val drop = if (clock == null) 1f else outBack((ms - i * 90) / 600f)
            val y = mix(-size.height, size.height / 2, drop) + sin(ms / 420f + i * 0.8f) * r * 0.09f
            val c = Offset(step * (i + 0.6f), y); val col = BALL_COLORS[(i * 2) % 9]
            bigBall(pens.bold, null, c, r, col)
            drawCircle(Color.White, r * 0.64f, c)
            drawCircle(col.darker(0.2f), r * 0.64f, c, style = Stroke(r * 0.05f))
            pens.bold.draw(this, ch.toString(), c.x, c.y, r * 1.02f, PAPER_INK)
        }
    })
}

@Composable
fun Dialog(title: String, width: Float = 900f, content: @Composable () -> Unit) {
    val t = LocalTheme.current
    Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black.copy(alpha = 0.62f)) }, Alignment.Center) {
        Column(Modifier.width(width.dp).panel(t.bgTop, t.panelLine, 40f, 3f).padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label(title, 54f, t.text)
            Spacer(Modifier.height(32.dp))
            content()
        }
    }
}

/** Yeni sürüm sorusu; yalnız ana ekranda çıkar, oyunu bölmez. */
@Composable
fun UpdateDialog(s: UpdateState, onStart: () -> Unit, onLater: () -> Unit) {
    val t = LocalTheme.current; val loading = s is UpdateState.Loading
    BackHandler(onBack = onLater)
    val f = rememberFocus(loading, s is UpdateState.Failed)
    Dialog("Yeni sürüm var: ${s.release.version}", 1150f) {
        Label(
            when (s) {
                is UpdateState.Found -> "İndirip kurmak ister misin? Oyunun ve istatistiklerin silinmez."
                is UpdateState.Loading -> "İndiriliyor… %${s.percent}"
                is UpdateState.Ready -> "İndirildi. Açılan Android ekranında Güncelle'yi seç."
                is UpdateState.Failed -> "İndirilemedi. İnternet bağlantısını kontrol edip yeniden dene."
            }, 36f, t.text, Modifier.padding(bottom = 30.dp), bold = false,
        )
        if (s is UpdateState.Loading) Spacer(Modifier.fillMaxWidth().padding(bottom = 36.dp).height(26.dp).drawBehind {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(t.panel, cornerRadius = r)
            drawRoundRect(t.accent, size = size.copy(width = maxOf(size.height, size.width * s.percent / 100f)), cornerRadius = r)
        })
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            if (!loading) TvButton(if (s is UpdateState.Ready) "Kurulumu aç" else if (s is UpdateState.Failed) "Yeniden dene" else "Güncelle", onStart, Modifier.width(460.dp), true, height = 96.dp, size = 42f, requester = f)
            TvButton(if (loading) "Vazgeç" else "Sonra", onLater, Modifier.width(360.dp), height = 96.dp, size = 40f, requester = if (loading) f else null)
        }
    }
}

fun intervalText(s: Int) = if (s == 0) "Elle, her basışta bir sayı" else "Otomatik, $s saniyede bir"

/** Geri tuşunun sorusu. Güvenli cevap seçili gelir; ikinci bir Geri de kalmak demektir. */
@Composable
fun ExitQuestion(text: String, stay: String, focus: FocusRequester, onStay: () -> Unit, joke: String? = null, onExit: () -> Unit) = Dialog("Çıkmak istiyor musunuz?", 1150f) {
    if (joke != null) Label(joke, 42f, LocalTheme.current.gold, Modifier.padding(bottom = 16.dp))
    Label(text, 38f, LocalTheme.current.textDim, Modifier.padding(bottom = 36.dp), bold = false)
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        TvButton(stay, onStay, Modifier.width(520.dp), true, height = 96.dp, size = 42f, requester = focus)
        TvButton("Evet, çık", onExit, Modifier.width(360.dp), height = 96.dp, size = 40f)
    }
}

@Composable
fun SettingsPanel(m: AppModel, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val first = rememberFocus(Unit)
    Dialog("Ayarlar", 1250f) {
        SettingRow("Çekiliş", intervalText(m.settings.interval), first) {
            val l = Settings.INTERVALS; m.setInterval(l[(l.indexOf(m.settings.interval) + 1) % l.size])
        }
        SettingRow("Oyun ne zaman biter?", if (m.settings.stopAtFirst) "İlk tombalada" else "1., 2. ve 3. belli olunca") { m.change(m.settings.copy(stopAtFirst = !m.settings.stopAtFirst)) }
        SettingRow("Ses efektleri", if (m.settings.effects) "Açık" else "Kapalı") { m.change(m.settings.copy(effects = !m.settings.effects)); m.preview(com.virtus.tombala.Fx.OUT) }
        SettingRow("Seslendirme", if (m.settings.voice) "Açık" else "Kapalı") { m.change(m.settings.copy(voice = !m.settings.voice)) }
        SettingRow("Şakacı mod", if (m.settings.jokes) "Açık" else "Kapalı") { m.change(m.settings.copy(jokes = !m.settings.jokes)) }
        SettingRow("Çekiliş şakaları", if (m.settings.gags) "Açık" else "Kapalı") { m.change(m.settings.copy(gags = !m.settings.gags)) }
        SettingRow("Güncelleme", m.updater.note) { m.updater.check(byHand = true) }
        Label("Görüntü ${com.virtus.tombala.Quality.drawn}", 30f, LocalTheme.current.textDim, Modifier.padding(top = 10.dp), bold = false)
        // Yeni sürüm bulununca soru ana ekranda çıkar
        val found = m.updater.state != null; LaunchedEffect(found) { if (found) onClose() }
        Spacer(Modifier.height(14.dp))
        TvButton("Tamam", onClose, Modifier.width(420.dp), primary = true, height = 88.dp, size = 38f)
    }
}

@Composable
fun SettingRow(title: String, value: String, requester: FocusRequester? = null, onClick: () -> Unit) {
    val t = LocalTheme.current
    Focusable(onClick, Modifier.fillMaxWidth().padding(vertical = 6.dp).height(80.dp), radius = 26f, grow = 1.03f, requester = requester) {
        Row(Modifier.fillMaxSize().panel(t.panel, t.panelLine, 26f).padding(horizontal = 36.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label(title, 36f, t.textDim, bold = false)
            Label(value, 38f, t.accent2)
        }
    }
}

@Composable
private fun RosterScreen(m: AppModel, w: Float, h: Float) {
    var editing by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    var menu by remember { mutableStateOf<Int?>(null) }
    var sure by remember { mutableStateOf(false) }
    val roster = m.roster
    val asking = m.asking && editing == null && menu == null && !sure
    var exit by remember { mutableStateOf(false) }
    val free = editing == null && menu == null && !sure && !asking && !exit
    val addFocus = rememberFocus(free)
    BackHandler(free || exit) { exit = !exit }
    fun add() { m.addPlayer()?.let { editing = it to true } }
    RosterView(roster, w, h, active = free, addFocus = addFocus, onAdd = ::add,
        onTile = { menu = it }, onStart = { sure = true }, onClear = m::clearRoster, onMode = m::switchMode, onHome = { m.go(Screen.HOME) })
    if (exit) ExitQuestion("Oyuncu listesi saklanır.", "Hayır, kal", rememberFocus(Unit), { exit = false }) { m.go(Screen.HOME) }
    if (asking) {
        // Geri tuşu soruyu kapatır; isim değiştirmek ya da çıkarmak için kartlar seçilebilir olur
        BackHandler { m.ask(false) }
        AddQuestion(roster, m.restored, rememberFocus(roster.players.size), ::add, { sure = true }) { m.clearRoster() }
    }
    if (sure) {
        BackHandler { sure = false }
        val f = rememberFocus(Unit)
        Dialog("Emin misin?", 1100f) {
            Label("Oyun ${roster.players.size} oyuncuyla başlayacak.", 40f, LocalTheme.current.text, bold = false)
            Label("Başladıktan sonra oyuncu eklenemez.", 34f, LocalTheme.current.textDim, Modifier.padding(top = 6.dp, bottom = 34.dp), bold = false)
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                TvButton("Evet, oyunu başlat", { sure = false; m.startGame() }, Modifier.width(480.dp), true, height = 96.dp, size = 42f, requester = f)
                TvButton("Hayır, geri dön", { sure = false }, Modifier.width(420.dp), height = 96.dp, size = 40f)
            }
        }
    }
    menu?.let { id ->
        val i = roster.players.indexOfFirst { it.id == id }
        if (i < 0) menu = null else {
            BackHandler { menu = null }
            val f = rememberFocus(id)
            Dialog(roster.label(i)) {
                val b = Modifier.width(640.dp)
                TvButton("İsmini değiştir", { menu = null; editing = id to false }, b, true, height = 92.dp, size = 40f, requester = f)
                Spacer(Modifier.height(22.dp))
                TvButton("Oyundan çıkar", { menu = null; m.removePlayer(id) }, b, height = 92.dp, size = 40f)
                Spacer(Modifier.height(22.dp))
                TvButton("Vazgeç", { menu = null }, b, height = 92.dp, size = 40f)
            }
        }
    }
    editing?.let { (id, adding) ->
        val i = roster.players.indexOfFirst { it.id == id }
        if (i < 0) editing = null else {
            NameKeyboard("Oyuncu ${i + 1} ismini yaz, boş bırakırsan Oyuncu ${i + 1} olur", "Oyuncu ${i + 1}", roster.players[i].name, PLAYER_COLORS[roster.players[i].color]) { name ->
                m.rename(id, name)
                editing = null
                // Ekleme bitince sıradaki oyuncu sorulur
                if (adding) m.ask(true)
            }
        }
    }
}

/** Oyuncu ekleme döngüsünün sorusu. Kartlar görünsün diye ekranın altında durur. */
@Composable
fun AddQuestion(roster: Roster, restored: Boolean, focus: FocusRequester, onAdd: () -> Unit, onFinish: () -> Unit, onClear: () -> Unit) {
    val t = LocalTheme.current; val n = roster.players.size
    Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black.copy(alpha = 0.35f)) }, Alignment.BottomCenter) {
        Column(Modifier.padding(bottom = 26.dp).width(1500.dp).panel(t.bgTop, t.accent, 40f, 4f).padding(horizontal = 44.dp, vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label(if (roster.canAdd) "${n + 1}. oyuncuyu eklemek istiyor musun?" else "$MAX_PLAYERS oyuncu tamam", 54f, t.text)
            Label(
                when {
                    n < 2 -> "Oyun için en az 2 oyuncu gerekiyor"
                    restored -> "Geçen oyundaki $n oyuncu duruyor. Geri tuşuyla kartları düzenleyebilirsin"
                    else -> "$n oyuncu eklendi. Geri tuşuyla kartları düzenleyebilirsin"
                }, 32f, t.textDim, Modifier.padding(top = 4.dp, bottom = 24.dp), bold = false,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                if (roster.canAdd) TvButton("Evet, ekle", onAdd, Modifier.width(420.dp), true, height = 92.dp, size = 42f, requester = focus)
                TvButton("Oyuna başla", onFinish, Modifier.width(420.dp), !roster.canAdd, enabled = roster.canStart, height = 92.dp, size = 42f, requester = if (roster.canAdd) null else focus)
                if (restored && n > 0) TvButton("Listeyi temizle", onClear, Modifier.width(380.dp), height = 92.dp, size = 38f)
            }
        }
    }
}

@Composable
fun RosterView(
    roster: Roster, w: Float, h: Float, active: Boolean, addFocus: FocusRequester?,
    onAdd: () -> Unit, onTile: (Int) -> Unit, onStart: () -> Unit, onClear: () -> Unit, onMode: () -> Unit = {}, onHome: () -> Unit = {},
) {
    val t = LocalTheme.current
    Backdrop()
    val n = roster.players.size
    val tiles = n + if (n < MAX_PLAYERS) 1 else 0
    val cols = if (tiles <= 6) 3 else if (tiles <= 12) 4 else 5
    val rows = maxOf(if (cols == 3) 2 else if (cols == 4) 3 else 4, (tiles + cols - 1) / cols)
    val top = 130f; val bottom = 136f; val side = 50f; val gap = 24f
    val cw = minOf((w - 2 * side - (cols - 1) * gap) / cols, ((h - top - bottom - (rows - 1) * gap) / rows) * (if (roster.mode == Mode.BINGO) 1.35f else 2.1f))
    val ch = (h - top - bottom - (rows - 1) * gap) / rows
    val x0 = if (n == 0) (w - cw) / 2 else (w - cols * cw - (cols - 1) * gap) / 2
    fun slot(i: Int) = Area(x0 + (i % cols) * (cw + gap), top + (i / cols) * (ch + gap), cw, ch)
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(top.dp).padding(horizontal = side.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label("Oyuncular", 60f, t.text)
            TvButton(if (roster.mode == Mode.TOMBALA) "Oyun: Tombala, 90 sayı" else "Oyun: Bingo, 75 sayı", onMode, Modifier.width(560.dp), active = active, height = 80.dp, size = 36f)
            Label("$n / $MAX_PLAYERS", 52f, t.accent2)
        }
        roster.players.forEachIndexed { i, p ->
            androidx.compose.runtime.key(p.id) {
                Focusable({ onTile(p.id) }, Modifier.place(slot(i)), active, radius = minOf(cw, ch) * 0.09f, grow = 1.05f) {
                    CardFace(AppModel.lookOf(roster, null, i), Modifier.fillMaxSize())
                }
            }
        }
        if (n < MAX_PLAYERS) Focusable(onAdd, Modifier.place(slot(n)), active, radius = 26f, grow = 1.05f, requester = addFocus) { focused ->
            Column(Modifier.fillMaxSize().drawBehind {
                val d = density
                drawRoundRect(t.accent.copy(alpha = if (focused) 0.85f else 0.28f), cornerRadius = CornerRadius(26 * d))
                drawRoundRect(t.accent, cornerRadius = CornerRadius(26 * d), style = Stroke(4 * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18 * d, 14 * d))))
            }, Arrangement.Center, Alignment.CenterHorizontally) {
                Label("+", minOf(110f, ch * 0.42f), Color.White)
                Label("Oyuncu ekle", minOf(46f, ch * 0.2f), Color.White)
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottom.dp).padding(horizontal = side.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label(
                when {
                    n == 0 -> "Başlamak için en az 2 oyuncu ekle"
                    n == 1 -> "Başlamak için 1 oyuncu daha ekle"
                    else -> "İsim değiştirmek ya da çıkarmak için kartı seç"
                }, 32f, t.textDim, bold = false,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                TvButton("Ana menü", onHome, active = active, height = 88.dp, size = 34f)
                if (n > 0) TvButton("Hepsini çıkar", onClear, active = active, height = 88.dp, size = 34f)
                TvButton("Oyuna başla", onStart, Modifier.width(420.dp), true, enabled = roster.canStart, active = active, height = 88.dp, size = 42f, requester = if (n == MAX_PLAYERS) addFocus else null)
            }
        }
    }
}
