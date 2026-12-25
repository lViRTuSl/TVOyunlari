package com.virtus.tombala.scene

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.virtus.tombala.Fx
import com.virtus.tombala.engine.Goal
import com.virtus.tombala.engine.Mode
import com.virtus.tombala.ui.CardColors
import com.virtus.tombala.ui.CardLook
import com.virtus.tombala.ui.Area
import com.virtus.tombala.ui.GameTheme
import com.virtus.tombala.ui.Pens

/**
 * Değiştirilebilir görsellik. Oyun motoru bunların hiçbirini bilmez; bir konsept (standart, Yılbaşı, doğum günü)
 * bu parçaları bir araya getirir. Yeni konsept eklemek için yeni bir [Concept] yazıp listeye koymak yeter.
 */
class Concept(
    val id: String, val title: String, val scene: DrawScene, val party: PartyScene,
    /** Konsept seçilince gelen renkler; kullanıcı sonra başka tema seçebilir. */
    val themeId: String = "neon",
    val spinFx: Fx = Fx.SPIN,
    val fullFx: Fx = Fx.TOMBALA,
    /** Kazanan okunmadan önce söylenen söz. */
    val cheer: String = "",
    /** Kartların arkasındaki hareketli süs. */
    val ambient: (DrawScope.(ms: Long, w: Float, h: Float) -> Unit)? = null,
    /** Açılış ekranının süsü. */
    val home: (DrawScope.(ms: Long, w: Float, h: Float) -> Unit)? = null,
)

/** Bir çekilişin süreleri (ms). Sırayla: karışma, topun çıkışı, sayının okunması, kartlara uçuş. */
data class Timing(val spin: Int, val reveal: Int, val hold: Int, val fly: Int) {
    val flyAt get() = spin + reveal + hold
    val total get() = flyAt + fly
    fun scaled(f: Float) = Timing((spin * f).toInt(), (reveal * f).toInt(), (hold * f).toInt(), (fly * f).toInt())
}

class StageState(
    val mode: Mode,
    /** Şu an çekilen (ya da son çekilmiş) sayı. */
    val number: Int?,
    /** Önceki sayılar, en yenisi başta. */
    val history: List<Int>,
    /** Torbada kalan top sayısı. */
    val left: Int,
    val timing: Timing,
    /** Çekilişin başından beri geçen süre. Yalnız çizim aşamasında okunmalı. */
    val time: () -> Long,
    val drawId: Int,
    val busy: Boolean,
    /** Şaka: top yerine çıkan nesne. */
    val gag: Gag? = null,
    /** Şakadan sonraki gerçek top: önceki sayılar yerlerine çoktan geçti. */
    val again: Boolean = false,
)

/** Çekilişin yapıldığı sahne. */
interface DrawScene {
    val timing: Timing
    /** Sahne alanı içinde, kartlara uçacak topun merkezi ve yarıçapı. */
    fun ballSpot(w: Float, h: Float): Pair<Offset, Float>
    @Composable fun Stage(s: StageState, modifier: Modifier)
    /** Sahnenin duran tek karesi; seçim ekranındaki örnek için. */
    fun DrawScope.still(s: StageState, pens: Pens, theme: GameTheme)
}

data class PartyEvent(val id: Int, val goal: Goal, val place: Int, val winners: List<CardLook>, val slots: List<Area>, /** Şakacı modun sözü. */ val joke: String? = null)

/** Çinko ve tombala kutlaması. */
interface PartyScene {
    fun duration(goal: Goal): Int
    @Composable fun Show(e: PartyEvent, time: () -> Long, w: Float, h: Float)
}

/** Az kalan kartların heyecan efekti. [level] 1: iki sayı kaldı, 2: tek sayı kaldı. */
interface HeatEffect {
    val id: String
    val title: String
    /** Kart alanının içinde ve az dışında çizer; [w], [h] kartın ölçüsüdür. */
    fun DrawScope.paint(level: Int, w: Float, h: Float, ms: Long, colors: CardColors, seed: Int)
    fun shake(level: Int, ms: Long): Offset = Offset.Zero
    fun scale(level: Int, ms: Long): Float = 1f
}
