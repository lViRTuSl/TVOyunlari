package com.virtus.tombala

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.focus.FocusRequester
import android.view.View
import com.virtus.tombala.engine.*
import com.virtus.tombala.scene.*
import com.virtus.tombala.ui.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/** Ekranları 1920x1080 olarak çizip build/shots içine kaydeder; göz denetimi içindir. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()
    private val names = listOf("Ayşe", "Mehmet", "Zeynep", "Can", "Elif", "", "Babaanne", "Çağrı", "Gülşah", "İrem", "Oğuzhan", "Dede", "", "Şule", "Burak", "Ece Nur", "Kerem", "Defne", "Ümit", "Işıl")

    private fun roster(n: Int, seed: Int = 5, mode: Mode = Mode.TOMBALA): Roster {
        val r = Random(seed); var o = Roster(mode)
        repeat(n) { o = o.add(r); o = o.rename(o.players.last().id, names[it]) }
        return o
    }

    private fun shot(name: String, ms: Long = 0, theme: GameTheme = Themes.NEON, content: @Composable (Float, Float) -> Unit) {
        lateinit var view: View
        rule.mainClock.autoAdvance = false
        rule.setContent { view = LocalView.current; CompositionLocalProvider(LocalTheme provides theme) { VirtualScreen(portrait = true, content = content) } }
        rule.mainClock.advanceTimeBy(ms + 32)
        rule.runOnIdle {
            val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(b))
            File("build/shots").mkdirs()
            File("build/shots/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun game(n: Int, draws: Int, at: Long, name: String, seed: Int = 5, mode: Mode = Mode.TOMBALA, theme: GameTheme = Themes.NEON, heat: HeatEffect = FlameHeat, concept: Concept = STANDARD, joke: String? = null) {
        val r = roster(n, seed, mode); var g = Game.start(Rules(mode), r.players.map { it.card }, Random(seed))
        repeat(draws) { if (!g.finished) g = g.draw().first }
        val (after, res) = g.draw()
        val tm = concept.scene.timing
        val landed = at >= tm.total
        val clock = mutableLongStateOf(at)
        shot(name, 700, theme) { w, h ->
            GameView(r, if (landed) after else g, DrawAnim(1, res.number, res.hits, tm), !landed, clock, concept, heat, boardLayout(n, w, h, mode), w, h, joke) {
                Controls(if (n == 8) 10 else 0, true, FocusRequester(), true, false, {}, {}, {})
            }
        }
    }

    /** Ekran görüntüsündeki indirme kodu, uzaktan görülür gibi küçültülünce de doğru adresi veriyor mu? */
    private fun scan(name: String) {
        val full = android.graphics.BitmapFactory.decodeFile("build/shots/$name.png")
        for (k in listOf(1f, 0.67f, 0.5f)) {
            val b = Bitmap.createScaledBitmap(full, (full.width * k).toInt(), (full.height * k).toInt(), true)
            val px = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
            val src = com.google.zxing.RGBLuminanceSource(b.width, b.height, px)
            val hints = mapOf(com.google.zxing.DecodeHintType.TRY_HARDER to true)
            val t = com.google.zxing.qrcode.QRCodeReader().decode(com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(src)), hints).text
            org.junit.Assert.assertEquals("$name x$k", BuildConfig.DOWNLOAD_URL, t)
        }
    }
    @Test fun picker() { shot("secim", 900) { w, h -> PickerView(w, h, rememberClock(Unit), true, true, rememberFocus(), onOnline = {}) {} }; scan("secim") }
    private val rooms = listOf(com.virtus.tombala.poly.OnlineRoom("", "okey", "Ayşe", 3, "PLAY", "482913", lan = "http://192.168.1.5:8810/"), com.virtus.tombala.poly.OnlineRoom("b", "poly", "Can", 1, "LOBBY", "715204", true))
    @Test fun online() { shot("online", 900) { w, h -> OnlineView(w, h, rooms, null, true, {}, {}, null) {} } }
    @Test fun onlinePin() { shot("online_parola", 900) { w, h -> OnlineView(w, h, rooms, null, false, {}, {}, null) {}; PinPad("Oyun kodunu yaz", "Kuranın ekranında yazan 6 rakam", null, false, len = 6) {} } }
    @Test @Config(qualifiers = "w411dp-h914dp-port-xxhdpi") fun onlinePhone() = shot("online_telefon", 900) { w, h -> OnlineView(w, h, rooms, null, true, {}, {}, {}) {} }
    @Test @Config(qualifiers = "w411dp-h914dp-port-xxhdpi") fun pickerPhone() = shot("secim_telefon", 900) { w, h -> PickerView(w, h, rememberClock(Unit), false, true, rememberFocus(), onOnline = {}) {} }
    @Test fun game20spin() = game(20, 22, 700, "oyun20_karisma")
    @Test fun game20fly() = game(20, 30, 2800, "oyun20_ucus")
    @Test fun game20late() = game(20, 62, 3300, "oyun20_gec")
    private fun lists(n: Int, mode: Mode = Mode.TOMBALA, concept: Concept = STANDARD) {
        val r = roster(n, 5, mode); var g = Game.start(Rules(mode), r.players.map { it.card }, Random(5)); var last = g
        while (!g.finished) { last = g; g = g.draw().first }
        game(n, last.drawnCount - 1, 5000, "liste$n${if (concept === XMAS) "_yilbasi" else ""}", mode = mode, theme = if (concept === XMAS) Themes.XMAS else Themes.NEON, concept = concept)
    }
    @Test fun lists20() = lists(20)
    @Test fun lists16() = lists(16)
    @Test fun lists16x() = lists(16, concept = XMAS)
    @Test fun lists12() = lists(12)
    @Test fun lists8() = lists(8)
    @Test fun lists3() = lists(3)
    @Test fun carnival() = game(12, 48, 2200, "tema_karnaval", theme = Themes.CARNIVAL, heat = BombHeat)
    @Test fun ocean() = game(16, 48, 2200, "tema_okyanus", theme = Themes.OCEAN, heat = ElectricHeat)
    @Test fun sunset() = game(8, 48, 1500, "tema_gunbatimi", theme = Themes.SUNSET)
    @Test fun candy() = game(20, 48, 2200, "tema_seker", theme = Themes.CANDY)
    @Test fun looks() = shot("gorunum", 900) { w, h -> LooksView("neon", "flame", "standard", w, h, rememberFocus(), {}, {}, {}, {}) }
    @Test fun looksCandy() = shot("gorunum_seker", 1300, Themes.CANDY) { w, h -> LooksView("candy", "bomb", "xmas", w, h, rememberFocus(), {}, {}, {}, {}) }
    @Test fun rosterCandy() = shot("kadro_seker", 0, Themes.CANDY) { w, h -> RosterView(roster(5), w, h, true, FocusRequester(), {}, {}, {}, {}) }
    @Test fun bingo20() = game(20, 14, 2800, "bingo20", mode = Mode.BINGO)
    @Test fun bingo8() = game(8, 14, 3300, "bingo8", mode = Mode.BINGO, heat = ElectricHeat)
    @Test fun bingo4() = game(4, 18, 2200, "bingo4", mode = Mode.BINGO)
    @Test fun stats() = shot("istatistik") { w, h ->
        val r = Random(4); val n = names.filter { it.isNotEmpty() }.take(11); var s = emptyList<Stat>()
        repeat(14) { var g = Game.start(Rules(), CardFactory.create(Mode.TOMBALA, 11, r), r); while (!g.finished) g = g.draw().first; s = Stats.add(s, n, g) }
        StatsView(s, w, h, true, rememberFocus(), {}, {})
    }
    @Test fun rosterBingo() = shot("kadro_bingo") { w, h -> RosterView(roster(9, mode = Mode.BINGO), w, h, true, FocusRequester(), {}, {}, {}, {}) }
    @Test fun santaSpin() = game(20, 25, 900, "yilbasi20", theme = Themes.XMAS, concept = XMAS)
    @Test fun santaUp() = game(8, 40, 2100, "yilbasi8", theme = Themes.XMAS, concept = XMAS)
    @Test fun santaFly() = game(3, 40, 2900, "yilbasi3", theme = Themes.XMAS, concept = XMAS)
    @Test fun gift16() = game(16, 25, 1850, "dogumgunu16", theme = Themes.BIRTHDAY, concept = BIRTHDAY)
    @Test fun gift6() = game(6, 40, 700, "dogumgunu6", theme = Themes.BIRTHDAY, concept = BIRTHDAY)
    @Test fun partyXmas() = party("kutlama_yilbasi", Goal.FULL, listOf(4), XMAS)
    @Test fun partyBirthday() = party("kutlama_dogumgunu", Goal.FULL, listOf(6), BIRTHDAY)
    @Test fun homes() = shot("acilis_yilbasi", 1500, Themes.XMAS) { _, _ -> val c = rememberClock(Unit); Backdrop(c, XMAS.home); androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.place(Area(210f, 60f, 1500f, 330f))) { Logo("TOMBALA", c, androidx.compose.ui.Modifier.place(Area(0f, 0f, 1500f, 330f))) } }
    @Test fun homeBirthday() = shot("acilis_dogumgunu", 1500, Themes.BIRTHDAY) { _, _ -> val c = rememberClock(Unit); Backdrop(c, BIRTHDAY.home) }
    private fun guide(n: String, g: Guide, i: Int) = shot("kilavuz_$n${i + 1}", 300) { w, h -> GuideView(g, i, w, h, rememberFocus(), {}, {}) }
    @Test fun download() { shot("indir", 300) { w, h -> DownloadView(w, h, rememberFocus()) {} }; scan("indir") }
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun downloadPhone() { shot("indir_telefon", 300) { w, h -> DownloadView(w, h, rememberFocus()) {} }; scan("indir_telefon") }
    @Test fun guideTombala() = guide("tombala", Guides.TOMBALA, 0)
    @Test fun guideTombala2() = guide("tombala", Guides.TOMBALA, 1)
    @Test fun guideTombala5() = guide("tombala", Guides.TOMBALA, 4)
    @Test fun guidePoly() = guide("multipoly", Guides.MULTIPOLY, 0)
    @Test fun guidePoly2() = guide("multipoly", Guides.MULTIPOLY, 1)
    @Test fun guideQuiz() = guide("bilgi", Guides.BILGI, 0)
    @Test fun guidePoly3() = guide("multipoly", Guides.MULTIPOLY, 2)
    @Test fun guideQuiz2() = guide("bilgi", Guides.BILGI, 1)
    @Test fun guideUno4() = guide("tvuno", Guides.TVUNO, 3)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun guidePhone6() = guide("telefon_tek", Guides.MULTIPOLY, 1)
    @Test fun guideUno() = guide("tvuno", Guides.TVUNO, 0)
    @Test fun guideUno2() = guide("tvuno", Guides.TVUNO, 1)
    @Test fun guideUno3() = guide("tvuno", Guides.TVUNO, 2)
    @Test fun guideScrub1() = guide("scrub", Guides.SCRUB, 0)
    @Test fun guideScrub3() = guide("scrub", Guides.SCRUB, 2)
    @Test fun guideScrub4() = guide("scrub", Guides.SCRUB, 3)
    @Test fun guideScrub5() = guide("scrub", Guides.SCRUB, 4)
    @Test fun guideScrub6() = guide("scrub", Guides.SCRUB, 5)
    @Test fun guideScrubEn5() = guide("scruben", Guides.SCRUB_EN, 4)
    @Test fun guideScrubEn7() = guide("scruben", Guides.SCRUB_EN, 6)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun guidePhoneScrub() = guide("telefon_scrub", Guides.SCRUB_EN, 4)
    @Test fun guideOkey() = guide("okey", Guides.OKEY, 0)
    @Test fun guideOkey2() = guide("okey", Guides.OKEY, 1)
    @Test fun guideOkey3() = guide("okey", Guides.OKEY, 2)
    @Test fun guideOkey4() = guide("okey", Guides.OKEY, 3)
    @Test fun guideOkey6() = guide("okey", Guides.OKEY, 5)
    @Test fun guideOkey5() = guide("okey", Guides.OKEY, 4)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun guidePhoneOkey() = guide("telefon_okey", Guides.OKEY, 2)
    @Test fun guideTabu() = guide("tabutv", Guides.TABU, 0)
    @Test fun guideTabu2() = guide("tabutv", Guides.TABU, 1)
    @Test fun guideTabu3() = guide("tabutv", Guides.TABU, 2)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun guidePhoneTabu() = guide("telefon_tabutv", Guides.TABU, 2)
    @Test fun guideBatak() = guide("batak", Guides.BATAK, 0)
    @Test fun guideBatak3() = guide("batak", Guides.BATAK, 2)
    @Test fun guidePis2() = guide("pis", Guides.PIS, 1)
    @Test fun guidePis3() = guide("pis", Guides.PIS, 2)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun guidePhoneBatak() = guide("telefon_batak", Guides.BATAK, 1)
    @Test fun guideApp3() = guide("uygulama", Guides.APP, 2)
    @Test fun guideApp() = guide("uygulama", Guides.APP, 0)
    // Dik telefon, en dar oran (9:16)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun pickerSmall() = shot("secim_telefon_dar", 900) { w, h -> PickerView(w, h, rememberClock(Unit), true, true, rememberFocus()) {} }
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun guidePhone5() = guide("telefon_dar_uygulama", Guides.APP, 0)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun guidePhone() = guide("telefon_tvuno", Guides.TVUNO, 1)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun guidePhone2() = guide("telefon_multipoly", Guides.MULTIPOLY, 1)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun guidePhone3() = guide("telefon_tombala", Guides.TOMBALA, 1)
    @Test @Config(qualifiers = "w411dp-h914dp-port-xxhdpi") fun guidePhone4() = guide("telefon_uygulama", Guides.APP, 0)
    @Test fun curtain1() = shot("gecis1") { _, _ -> Backdrop(); Curtain { 420L } }
    @Test fun curtain2() = shot("gecis2") { w, h -> RosterView(roster(0), w, h, false, null, {}, {}, {}, {}); AddQuestion(roster(0), false, rememberFocus(), {}, {}, {}); Curtain { 830L } }
    @Test fun curtain3() = shot("gecis3") { w, h -> RosterView(roster(0), w, h, false, null, {}, {}, {}, {}); AddQuestion(roster(0), false, rememberFocus(), {}, {}, {}); Curtain { 1250L } }
    @Test fun autoOptions() = shot("otomatik") { _, _ -> Backdrop(); AutoOptions(0, rememberFocus()) {} }
    private fun gag(name: String, k: Gag, c: Concept, theme: GameTheme, at: Long) {
        val r = roster(6); var g = Game.start(Rules(Mode.TOMBALA), r.players.map { it.card }, Random(5)); repeat(30) { g = g.draw().first }
        val clock = mutableLongStateOf(at)
        shot(name, 700, theme) { w, h -> GameView(r, g, DrawAnim(1, 41, emptyList(), Gag.timing(c.scene.timing), k), true, clock, c, FlameHeat, boardLayout(6, w, h, Mode.TOMBALA), w, h, null) { Controls(5, true, FocusRequester(), true, false, {}, {}, {}) } }
    }
    @Test fun gagXmas() = gag("saka_yilbasi", Gag.RABBIT, XMAS, Themes.XMAS, 3300)
    @Test fun gagXmasUp() = gag("saka_el", Gag.CARROT, XMAS, Themes.XMAS, 2050)
    @Test fun gagGlobe() = gag("saka_kure", Gag.PIGEON, STANDARD, Themes.NEON, 2600)
    @Test fun gagAll() = shot("saka_hepsi") { w, _ -> Backdrop(); androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.place(Area(0f, 0f, w, 1080f))) { Gag.entries.forEachIndexed { i, k -> gag(k, androidx.compose.ui.geometry.Offset(size.width * (0.14f + 0.24f * (i % 4)), size.height * (0.27f + 0.46f * (i / 4))), size.width * 0.09f, 700f) } } }
    @Test fun gagSettings() = shot("saka_ayarlar") { _, _ -> com.virtus.tombala.ui.SettingsPanel(AppModel(androidx.test.core.app.ApplicationProvider.getApplicationContext())) {} }
    @Test fun game14() = game(14, 40, 2200, "oyun14")
    @Test fun game10() = game(10, 45, 3300, "oyun10")
    @Test fun game6() = game(6, 30, 2800, "oyun6")
    @Test fun game2() = game(2, 50, 2200, "oyun2")

    @Test fun rosterEmpty() = shot("kadro0") { w, h -> RosterView(Roster(Mode.TOMBALA), w, h, true, FocusRequester(), {}, {}, {}, {}) }
    @Test fun roster7() = shot("kadro7") { w, h -> RosterView(roster(7), w, h, true, rememberFocus(), {}, {}, {}, {}) }
    @Test fun roster20() = shot("kadro20") { w, h -> RosterView(roster(20), w, h, true, FocusRequester(), {}, {}, {}, {}) }
    @Test fun keyboard() = shot("klavye") { _, _ -> Backdrop(); NameKeyboard("Oyuncu 3 ismini yaz", "Oyuncu 3", "Işıl", PLAYER_COLORS[2]) { } }
    @Test fun ask0() = shot("soru0") { w, h -> RosterView(roster(0), w, h, false, null, {}, {}, {}, {}); AddQuestion(roster(0), false, rememberFocus(), {}, {}, {}) }
    @Test fun ask4() = shot("soru4") { w, h -> RosterView(roster(4), w, h, false, null, {}, {}, {}, {}); AddQuestion(roster(4), false, rememberFocus(), {}, {}, {}) }
    @Test fun ask8() = shot("soru8") { w, h -> RosterView(roster(8), w, h, false, null, {}, {}, {}, {}); AddQuestion(roster(8), true, rememberFocus(), {}, {}, {}) }

    private fun party(name: String, goal: Goal, winners: List<Int>, c0: Concept = STANDARD) = shot(name, 2600, Themes.byId(c0.themeId)) { w, h ->
        val r = roster(20); val b = boardLayout(20, w, h, Mode.TOMBALA)
        var g = Game.start(Rules(), r.players.map { it.card }, Random(5)); repeat(80) { if (!g.finished) g = g.draw().first }
        Backdrop()
        val c = rememberClock(Unit)
        c0.party.Show(PartyEvent(1, goal, 1, winners.map { AppModel.lookOf(r, g, it) }, winners.map { b.slots[it] }), { c.longValue }, w, h)
    }
    @Test fun partyOne() = party("kutlama_tombala", Goal.FULL, listOf(4))
    @Test fun partyTwo() = party("kutlama_ikili", Goal.CINKO1, listOf(1, 7))

    // Beş kişi aynı sayıyla tamamlıyor
    private fun tied(n: Int, goal: Goal): Pair<Roster, Game> {
        val r = roster(n).let { o -> o.copy(players = o.players.mapIndexed { i, p -> if (i < 5) p.copy(card = o.players[0].card) else p }) }
        return r to (1..500).firstNotNullOf { seed ->
            var g = Game.start(Rules(), r.players.map { it.card }, Random(seed)); while (g.award(goal) == null) g = g.draw().first
            g.takeIf { it.award(goal)!!.winners.size == 5 }
        }
    }
    @Test fun tiedParty3() = party("esit_kutlama3", Goal.CINKO1, listOf(1, 7, 10))
    @Test fun tiedParty5() = party("esit_kutlama5", Goal.FULL, listOf(1, 7, 10, 15, 19))
    @Test fun tiedParty12() = party("esit_kutlama12", Goal.CINKO2, (0..11).toList())
    @Test fun tiedGame() = shot("esit_oyun", 700) { w, h ->
        val (r, g) = tied(20, Goal.CINKO1)
        GameView(r, g, null, false, mutableLongStateOf(0), STANDARD, FlameHeat, boardLayout(20, w, h, Mode.TOMBALA), w, h) { Controls(20, false, FocusRequester(), true, false, {}, {}, {}) }
    }
    @Test fun tiedResults() = shot("esit_sonuc", 1600) { w, h ->
        val (r, g0) = tied(8, Goal.FULL); var g = g0; while (!g.finished) g = g.draw().first
        Backdrop(); Results(r, g, w, h, rememberFocus(), {}, {}) {}
    }
    private fun ended(name: String, n: Int, mode: Mode = Mode.TOMBALA, first: Boolean = false, theme: GameTheme = Themes.NEON) = shot(name, 2600, theme) { w, h ->
        val r = roster(n, mode = mode); var g = Game.start(Rules(mode, first), r.players.map { it.card }, Random(9)); while (!g.finished) g = g.draw().first
        Backdrop(); Results(r, g, w, h, rememberFocus(), {}, {}, joke = if (n == 5) "Oyun bitti, küsmek yok. Çayı kaybedenler koyuyor." else null) {}
    }
    @Test fun results20() = ended("sonuc20", 20)
    @Test fun results5() = ended("sonuc5", 5)
    @Test fun results2() = ended("sonuc2", 2)
    @Test fun resultsFirst() = ended("sonuc12_ilk", 12, first = true, theme = Themes.CANDY)
    @Test fun resultsBingo() = ended("sonuc_bingo", 9, Mode.BINGO, theme = Themes.XMAS)
    @Test fun joke20() = game(20, 30, 5000, "saka20", joke = "Bir sayı kaldı ve Gülşah çinkonun ziline bastı, kapının açılmasını bekliyor.")
    @Test fun joke6() = game(6, 30, 5000, "saka6_yilbasi", theme = Themes.XMAS, concept = XMAS, joke = "Ho ho ho! Geyikler park etti, başlayalım.")
    @Test fun jokeBingo() = game(8, 14, 5000, "saka_bingo", mode = Mode.BINGO, theme = Themes.CANDY, joke = "Kimsede yok mu? Top utandı, torbaya geri dönmek istiyor.")
    @Test fun jokeExit() = shot("saka_cikis") { _, _ -> Backdrop(); ExitQuestion("Oyun saklanır, ana ekrandan kaldığın yerden sürer.", "Hayır, oyunda kal", rememberFocus(), {}, "Tam da şimdi mi? Toplar arkandan bakıyor.") {} }
    @Test fun jokeParty() = shot("saka_kutlama", 2600) { w, h ->
        val r = roster(20); val b = boardLayout(20, w, h, Mode.TOMBALA); var g = Game.start(Rules(), r.players.map { it.card }, Random(5)); repeat(80) { if (!g.finished) g = g.draw().first }
        Backdrop(); val c = rememberClock(Unit)
        StandardParty.Show(PartyEvent(1, Goal.FULL, 1, listOf(AppModel.lookOf(r, g, 4)), listOf(b.slots[4]), "Elif kazandı! \"Ben demiştim\" deme hakkı bir saat geçerlidir."), { c.longValue }, w, h)
    }
    @Test fun settings() = shot("ayarlar") { _, _ -> Backdrop(); SettingsPanel(remember { AppModel(androidx.test.core.app.ApplicationProvider.getApplicationContext()) }) {} }
    private val rel = Release("1.6.0", "", 0, null)
    @Test fun updateFound() = shot("guncelleme") { _, _ -> Backdrop(); UpdateDialog(UpdateState.Found(rel), {}, {}) }
    @Test fun updateLoading() = shot("guncelleme_iniyor") { _, _ -> Backdrop(); UpdateDialog(UpdateState.Loading(rel, 40), {}, {}) }
    @Test fun exitQuestion() = shot("cikis") { _, _ -> Backdrop(); ExitQuestion("Oyun saklanır, ana ekrandan kaldığın yerden sürer.", "Hayır, oyunda kal", rememberFocus(), {}) {} }
}
