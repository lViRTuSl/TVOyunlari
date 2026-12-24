package com.virtus.tombala

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.virtus.tombala.engine.Mode
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FlowTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    @Test fun startAsksForPlayersThenResumesUnfinishedGame() {
        val m = AppModel(app)
        assertEquals(Screen.HOME, m.screen); assertFalse(m.asking)
        m.newGame()
        assertEquals(Screen.ROSTER, m.screen); assertTrue(m.asking); assertFalse(m.restored)
        val a = m.addPlayer()!!; m.rename(a, "Ayşe")
        assertFalse(m.roster.canStart)
        m.rename(m.addPlayer()!!, "")
        assertEquals(listOf("Ayşe", "Oyuncu 2"), m.roster.players.indices.map { m.roster.label(it) })
        m.startGame()
        assertEquals(Screen.GAME, m.screen); assertNull(m.addPlayer())
        m.onStop()

        // Yarım oyun varken ana ekran devam etmeyi önerir, "Oyunu başlat" kadroyu koruyup sormaya devam eder
        val again = AppModel(app)
        assertEquals(Screen.HOME, again.screen); assertTrue(again.canResume)
        again.newGame()
        assertTrue(again.asking && again.restored)
        assertEquals("Ayşe", again.roster.label(0)); assertEquals(Mode.TOMBALA, again.roster.mode)
        again.resume()
        assertEquals(Screen.GAME, again.screen)
    }
}
