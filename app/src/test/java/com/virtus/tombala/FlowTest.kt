package com.virtus.tombala

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.virtus.tombala.engine.Mode
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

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

    @Test fun drawsOnlyWhenPressedUnlessAutoIsChosen() {
        fun wait(sec: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(sec))
        // 1.1.0'dan kalan hızlı ayar taşınmaz
        app.getSharedPreferences("tombala", Context.MODE_PRIVATE).edit().putInt("interval", 2).commit()
        val m = AppModel(app)
        assertFalse(m.settings.auto)
        m.newGame(); m.addPlayer(); m.addPlayer(); m.startGame()
        val drawn = { m.game!!.drawnCount }
        wait(40); assertEquals(0, drawn())
        m.mainButton(); m.mainButton(); wait(40); assertEquals(1, drawn())

        m.setInterval(10); wait(28); assertEquals(4, drawn())
        m.mainButton(); wait(40); val paused = drawn(); assertTrue(paused in 4..5); assertFalse(m.running)
        m.setInterval(0); wait(40); assertEquals(paused, drawn())
        m.mainButton(); wait(9); assertEquals(paused + 1, drawn())
        m.setInterval(20); m.onStop()
        assertEquals(20, AppModel(app).settings.interval)
    }
}
