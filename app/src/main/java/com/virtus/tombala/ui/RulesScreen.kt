package com.virtus.tombala.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.virtus.tombala.engine.Card
import com.virtus.tombala.engine.CardFactory
import com.virtus.tombala.engine.Mode
import com.virtus.tombala.scene.FlameHeat
import com.virtus.tombala.scene.GlobeScene
import com.virtus.tombala.scene.StageState
import kotlin.random.Random

private class Page(val title: String, val lines: List<String>)

private val PAGES = listOf(
    Page("Tombala nedir?", listOf(
        "Kart, torba ve taş gerekmez. Herkes televizyondaki kendi kartını izler.",
        "\"Çekiliş yap\" her basışta bir sayı çeker, sayı kartlara kendiliğinden işlenir.",
        "Basılı tutarsan otomatik çekiliş açılır: 5, 10, 20 ya da 30 saniyede bir.",
        "2 ile 20 kişi oynar. Her şey kumandanın okları, OK ve Geri tuşuyla yapılır.",
    )),
    Page("Kartlar", listOf(
        "Her oyuncunun başka renkte, kendi adını taşıyan bir kartı olur.",
        "Kartta 3 sıra vardır, her sırada 5 sayı bulunur. Toplam 15 sayı.",
        "Sayılar 1 ile 90 arasındadır ve hiçbir kart ötekinin aynısı değildir.",
    )),
    Page("Çinko", listOf(
        "Bir sırasındaki 5 sayının hepsi ilk çıkan oyuncu 1. çinkoyu yapar.",
        "İki sırasını ilk dolduran 2. çinkoyu yapar.",
        "Aynı sayıyla birlikte tamamlayanlar ödülü paylaşır.",
    )),
    Page("Tombala", listOf(
        "15 sayısının hepsi ilk çıkan oyuncu tombala yapar ve birinci olur.",
        "Oyun ikinci ve üçüncü belli olana kadar sürer. İki kişiyle ilk tombalada biter.",
        "Kazananlar istatistiğe yazılır.",
    )),
    Page("Az kaldı!", listOf(
        "Çinkoya ya da tombalaya 2 sayısı kalan kart parlar.",
        "1 sayısı kalan kart alev alır.",
        "Alev yerine bomba ya da elektriği Temalar ekranından seçebilirsin.",
        "Arada top yerine havuç ya da tavşan çıkabilir. Şakadır, gerçek top hemen gelir.",
    )),
    Page("Bingo", listOf(
        "İkinci oyun türüdür. 75 sayı ve 5'e 5 kartla oynanır, ortadaki yıldız bedavadır.",
        "Yatay, dikey ya da çapraz bir sırayı ilk dolduran bingo yapar.",
        "Oyuncu ekleme ekranının üstünden seçilir.",
    )),
)

@Composable
fun RulesScreen(w: Float, h: Float, onClose: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    BackHandler { if (page > 0) page-- else onClose() }
    RulesView(page, w, h, rememberFocus(Unit), { if (page > 0) page-- }) { if (page < PAGES.lastIndex) page++ else onClose() }
}

@Composable
fun RulesView(page: Int, w: Float, h: Float, focus: FocusRequester, onPrev: () -> Unit, onNext: () -> Unit) {
    val t = LocalTheme.current; val p = PAGES[page]
    Backdrop()
    Box(Modifier.fillMaxSize()) {
        Label(p.title, 88f, t.text, Modifier.place(Area(110f, 80f, w - 220f, 110f)))
        val art = Area(110f, 250f, w * 0.44f, h - 480f)
        Art(page, art)
        Column(Modifier.place(Area(art.right + 70f, art.y, w - art.right - 180f, art.h)), Arrangement.spacedBy(34.dp, Alignment.CenterVertically)) {
            for (s in p.lines) Label(s, 44f, t.text, bold = false, lines = 4)
        }
        // Sayfa noktaları
        Spacer(Modifier.place(Area(0f, h - 196f, w, 30f)).drawBehind {
            val d = density
            for (i in PAGES.indices) drawCircle(if (i == page) t.accent2 else t.panelLine, (if (i == page) 11f else 8f) * d, Offset(size.width / 2 + (i - (PAGES.size - 1) / 2f) * 40f * d, size.height / 2))
        })
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 56.dp), Arrangement.spacedBy(24.dp)) {
            TvButton("Önceki", onPrev, Modifier.width(320.dp), enabled = page > 0, height = 90.dp, size = 40f)
            TvButton(if (page < PAGES.lastIndex) "Sonraki" else "Anladım", onNext, Modifier.width(420.dp), true, height = 90.dp, size = 42f, requester = focus)
        }
    }
}

@Composable
private fun Art(page: Int, a: Area) {
    val pens = LocalPens.current; val theme = LocalTheme.current
    if (page == 0) {
        Spacer(Modifier.place(a).drawBehind { with(GlobeScene) { still(StageState(Mode.TOMBALA, 41, listOf(7, 90, 23, 58, 12), 80, timing, { 99999L }, 0, false), pens, theme) } })
        return
    }
    val bingo = page == 5
    val card = remember(bingo) { CardFactory.create(if (bingo) Mode.BINGO else Mode.TOMBALA, 1, Random(8)).single() }
    val look = remember(page) {
        fun row(vararg r: Int) = r.flatMap { card.lines[it] }.map { card.cells[it] }.filter { it != Card.FREE }
        when (page) {
            1 -> CardLook(1, "Ayşe", 0, card, emptySet())
            2 -> CardLook(2, "Mehmet", 1, card, (row(1) + row(0).take(2)).toSet(), listOf(Medal("1.Ç", false)))
            3 -> CardLook(4, "Zeynep", 4, card, card.numbers.toSet(), listOf(Medal("1.", true)))
            4 -> CardLook(5, "Can", 3, card, card.numbers.drop(1).toSet(), left = 1)
            else -> CardLook(6, "Elif", 5, card, (row(10) + row(1).take(2)).toSet(), listOf(Medal("1.", true)))
        }
    }
    val cw = if (bingo) a.h * 0.95f else a.w - 30f; val ch = if (bingo) a.h else minOf(a.h, cw * 0.46f)
    val s = Area(a.cx - cw / 2, a.cy - ch / 2, cw, ch)
    if (page == 4) HotCard(look, s, 2, FlameHeat, 1) else CardFace(look, Modifier.place(s))
}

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
