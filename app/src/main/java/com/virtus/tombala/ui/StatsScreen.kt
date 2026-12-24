package com.virtus.tombala.ui

import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.virtus.tombala.AppModel
import com.virtus.tombala.engine.Stat
import com.virtus.tombala.engine.Stats

private const val PER_PAGE = 8

@Composable
fun StatsScreen(m: AppModel, w: Float, h: Float, onClose: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    BackHandler { if (ask) ask = false else onClose() }
    val f = rememberFocus(ask)
    StatsView(m.stats, w, h, !ask, f, { ask = true }, onClose)
    if (ask) Dialog("İstatistikler sıfırlansın mı?", 1000f) {
        Label("Bütün kazanma sayıları silinir, geri alınamaz.", 36f, LocalTheme.current.textDim, Modifier.padding(bottom = 36.dp), bold = false)
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            TvButton("Vazgeç", { ask = false }, Modifier.width(400.dp), true, height = 92.dp, size = 40f, requester = f)
            TvButton("Sıfırla", { m.resetStats(); ask = false }, Modifier.width(400.dp), height = 92.dp, size = 40f)
        }
    }
}

@Composable
fun StatsView(stats: List<Stat>, w: Float, h: Float, active: Boolean, focus: FocusRequester, onReset: () -> Unit, onClose: () -> Unit) {
    val t = LocalTheme.current; val pens = LocalPens.current
    val list = remember(stats) { Stats.ranked(stats) }
    val pages = maxOf(1, (list.size + PER_PAGE - 1) / PER_PAGE)
    var page by remember(stats) { mutableIntStateOf(0) }
    Backdrop()
    Box(Modifier.fillMaxSize()) {
        Spacer(Modifier.fillMaxSize().drawBehind {
            val d = density
            drawContext.canvas.save(); drawContext.transform.scale(d, d, Offset.Zero)
            pens.bold.draw(this, "En çok kazananlar", 70f, 84f, 76f, t.text, align = Paint.Align.LEFT)
            if (list.isEmpty()) pens.medium.draw(this, "Henüz biten oyun yok. İlk oyundan sonra burası dolar.", w / 2, h / 2, 46f, t.textDim)
            else {
                val heads = listOf("1.lik", "2.lik", "3.lük", "1. çinko", "2. çinko", "Oyun")
                val colW = 190f; val x0 = w - 70f - colW * heads.size
                heads.forEachIndexed { i, s -> pens.medium.draw(this, s, x0 + colW * (i + 0.5f), 176f, 38f, t.textDim) }
                list.drop(page * PER_PAGE).take(PER_PAGE).forEachIndexed { r, s ->
                    val rank = page * PER_PAGE + r + 1
                    val a = Area(60f, 208f + r * 88f, w - 120f, 78f)
                    round(a, 24f, t.panel); roundLine(a, 24f, if (rank == 1) t.gold else t.panelLine, if (rank == 1) 5f else 2f)
                    val medal = when (rank) { 1 -> t.gold; 2 -> androidx.compose.ui.graphics.Color(0xFFCFD8DC); 3 -> androidx.compose.ui.graphics.Color(0xFFE09A5B); else -> null }
                    if (medal != null) drawCircle(medal, 28f, Offset(a.x + 52f, a.cy))
                    pens.bold.draw(this, "$rank", a.x + 52f, a.cy, 36f, if (medal != null) PAPER_INK else t.textDim)
                    pens.bold.draw(this, s.name, a.x + 104f, a.cy, 46f, t.text, x0 - a.x - 120f, Paint.Align.LEFT)
                    listOf(s.first, s.second, s.third, s.cinko1, s.cinko2, s.games).forEachIndexed { i, v ->
                        pens.bold.draw(this, "$v", x0 + colW * (i + 0.5f), a.cy, if (i == 0) 52f else 42f, if (v == 0) t.textDim.copy(alpha = 0.45f) else if (i == 0) (if (t.dark) t.gold else t.accent) else t.text)
                    }
                }
            }
            drawContext.canvas.restore()
        })
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 44.dp), Arrangement.spacedBy(24.dp)) {
            TvButton("Tamam", onClose, Modifier.width(360.dp), true, active = active, height = 88.dp, size = 40f, requester = focus)
            if (pages > 1) TvButton("Sayfa ${page + 1} / $pages", { page = (page + 1) % pages }, Modifier.width(320.dp), active = active, height = 88.dp, size = 36f)
            if (list.isNotEmpty()) TvButton("Sıfırla", onReset, Modifier.width(280.dp), active = active, height = 88.dp, size = 36f)
        }
    }
}
