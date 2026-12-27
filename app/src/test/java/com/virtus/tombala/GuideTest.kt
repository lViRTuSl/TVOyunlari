package com.virtus.tombala

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.virtus.tombala.ui.Guides
import com.virtus.tombala.ui.Root
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Deneme ortamı kendini dokunmatik sayar; kumandalı televizyon gibi davranması için. */
@OptIn(ExperimentalComposeUiApi::class)
private object Remote : InputModeManager { override val inputMode = InputMode.Keyboard; override fun requestInputMode(inputMode: InputMode) = true }

/** Kumandayla: oyunun altındaki düğme kılavuzu açar, son sayfa kapatır, odak aynı düğmeye döner. */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
class GuideTest {
    @get:Rule val rule = createComposeRule()
    private fun key(k: Key) { rule.onRoot().performKeyInput { pressKey(k) }; repeat(2) { rule.waitForIdle(); rule.mainClock.advanceTimeBy(200) } }
    private fun focus() = rule.onAllNodes(isFocused()).fetchSemanticsNodes().map { n -> "${n.boundsInRoot} ${n.config}" }
    private fun texts() = rule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().map { it.config.getOrNull(SemanticsProperties.Text)?.joinToString() }
    private fun seen(t: String) = assertTrue("$t görünmüyor. Odak: ${focus()}; ekran: ${texts()}", rule.onAllNodesWithText(t).fetchSemanticsNodes().isNotEmpty())

    @Test fun remote() {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        rule.mainClock.autoAdvance = false
        rule.setContent { CompositionLocalProvider(LocalInputModeManager provides Remote) { Root(m) } }; rule.mainClock.advanceTimeBy(500)
        println("Odak başta: ${focus()}"); val cols = Guides.ALL.size / 2
        for ((i, g) in Guides.ALL.withIndex()) {
            // Her seferinde kılavuz iki kez açılır: ikincisi odağın düğmede kaldığını gösterir
            // Oyunlar iki sıradır; uygulama kılavuzu üstte, indirme kodunun solundadır
            if (i == 0) key(Key.DirectionDown) else if (i == Guides.ALL.lastIndex) { repeat(4) { key(Key.DirectionUp) }; repeat(3) { key(Key.DirectionLeft) }; if (com.virtus.tombala.poly.Online.ready) key(Key.DirectionRight) } else if (i == cols) { key(Key.DirectionDown); key(Key.DirectionDown); repeat(cols - 1) { key(Key.DirectionLeft) } } else key(Key.DirectionRight)
            repeat(2) {
                val before = focus(); key(Key.DirectionCenter); assertTrue("$i açılmadı, odak: $before", texts().contains("Önceki") || texts().contains("Anladım")); seen(g.name)
                for (p in g.pages) { seen(p.title); key(Key.DirectionCenter) }
                seen("Hangi oyunu oynayalım?")
            }
        }
        // Kılavuzun sağındaki indirme kodu büyür, kapanınca odak ona döner
        key(Key.DirectionRight)
        repeat(2) { val before = focus(); key(Key.DirectionCenter); assertTrue("İndirme açılmadı, odak: $before", texts().contains("Android telefon")); key(Key.DirectionCenter); seen("Hangi oyunu oynayalım?") }
    }
}
