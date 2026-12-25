package com.virtus.tombala

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.virtus.tombala.ui.Guides
import com.virtus.tombala.ui.Root
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Kumandayla: oyunun altındaki düğme kılavuzu açar, son sayfa kapatır, odak aynı düğmeye döner. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
class GuideTest {
    @get:Rule val rule = createComposeRule()
    private fun key(vararg l: Key) = l.forEach { k -> rule.onRoot().performKeyInput { pressKey(k) }; rule.mainClock.advanceTimeBy(300) }
    private fun seen(t: String) = assertEquals(t, 1, rule.onAllNodesWithText(t).fetchSemanticsNodes().size)

    @Test fun remote() {
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        val m = AppModel(ApplicationProvider.getApplicationContext())
        rule.mainClock.autoAdvance = false
        rule.setContent { Root(m) }; rule.mainClock.advanceTimeBy(500)
        for ((i, g) in Guides.ALL.withIndex()) {
            // Her seferinde kılavuz iki kez açılır: ikincisi odağın düğmede kaldığını gösterir
            if (i == 0) key(Key.DirectionDown) else if (i < 4) key(Key.DirectionRight) else key(Key.DirectionDown)
            repeat(2) {
                key(Key.DirectionCenter); seen(g.name)
                for (p in g.pages) { seen(p.title); key(Key.DirectionCenter) }
                seen("Hangi oyunu oynayalım?")
            }
        }
    }
}
