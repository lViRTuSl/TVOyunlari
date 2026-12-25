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

        // Oyundayken kapanan uygulama doğrudan oyunda açılır; kendisi çıktıysa ana ekran devam etmeyi önerir
        AppModel(app).let { assertEquals(Screen.GAME, it.screen); assertEquals("Ayşe", it.roster.label(0)); assertTrue(it.roster.locked); it.go(Screen.HOME) }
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
        val m = AppModel(app); m.change(m.settings.copy(gags = false))
        assertFalse(m.settings.auto)
        m.newGame(); m.addPlayer(); m.addPlayer(); m.startGame()
        val drawn = { m.game!!.drawnCount }
        wait(40); assertEquals(0, drawn())
        m.mainButton(); m.mainButton(); wait(40); assertEquals(1, drawn())

        m.setInterval(10); wait(28); assertEquals(4, drawn())
        m.mainButton(); wait(40); val paused = drawn(); assertTrue(paused in 4..5); assertFalse(m.running)
        m.setInterval(0); wait(40); assertEquals(paused, drawn())
        m.mainButton(); wait(9); assertEquals(paused + 1, drawn())
        // 5 saniyede bir: üç çekiliş arka arkaya, animasyonlar üst üste binmeden
        for (c in listOf("standard", "xmas")) { m.chooseConcept(c); val n = drawn(); m.setInterval(5); wait(16); assertEquals(n + 3, drawn()); m.setInterval(0); wait(9) }
        m.setInterval(20); m.onStop()
        assertEquals(20, AppModel(app).settings.interval)
    }

    /** Şaka yalnız görüntüdür: sıra değişmez, ortasında çıkılırsa çekiliş geri alınır. */
    @Test fun prankKeepsTheDraw() {
        fun wait(sec: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(sec))
        val m = AppModel(app); m.odds = 1f to 1f; m.newGame(); repeat(3) { m.addPlayer() }; m.startGame()
        val order = m.game!!.order
        repeat(2) { m.mainButton(); wait(30); assertNull(m.anim?.gag) }
        m.mainButton(); wait(2); assertTrue(m.anim?.gag != null); m.onStop(); wait(30); assertEquals(2, m.game!!.drawnCount)
        repeat(4) { m.mainButton(); wait(30) }
        m.mainButton(); wait(2); assertTrue(m.anim?.gag != null); wait(30)
        assertEquals(7, m.game!!.drawnCount); assertEquals(order, m.game!!.order)
    }

    @Test fun reopensWhereItWasLeft() {
        fun wait(sec: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(sec))
        val m = AppModel(app); m.newGame(); m.rename(m.addPlayer()!!, "Ayşe")
        AppModel(app).let { assertEquals(Screen.ROSTER, it.screen); assertTrue(it.asking); assertEquals("Ayşe", it.roster.label(0)) }
        repeat(4) { m.addPlayer() }; m.startGame()
        repeat(5) { m.mainButton(); wait(30) }
        m.mainButton(); wait(1); m.onStop() // top havadayken Ana ekran tuşu
        wait(60); assertEquals(5, m.game!!.drawnCount)
        val back = AppModel(app)
        assertEquals(m.game!!.order, back.game!!.order); assertEquals(5, back.game!!.drawnCount)
        assertEquals(m.roster, back.roster); assertFalse(back.running)
        wait(60); assertEquals(5, back.game!!.drawnCount)

        // Biten oyunun sonuç ekranı da geri gelir, istatistik ikinci kez yazılmaz
        while (!back.results) { back.mainButton(); wait(30) }
        val end = AppModel(app)
        assertTrue(end.results); assertEquals(Screen.GAME, end.screen); assertEquals(back.game!!.awards, end.game!!.awards)
        assertEquals(5, end.stats.sumOf { it.games }); assertFalse(end.canResume)
    }

    @Test fun jokeModeTalksWithoutHoldingTheDraw() {
        fun wait(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        val quiet = AppModel(app); assertFalse(quiet.settings.jokes)
        val m = AppModel(app); m.change(m.settings.copy(jokes = true)); m.newGame(); repeat(5) { m.addPlayer() }; m.startGame()
        wait(1500); assertNotNull(m.joke); wait(8000); assertNull(m.joke)
        wait(17000); assertNotNull(m.joke) // kimse çekmeyince takılır
        m.mainButton(); wait(3000); assertNull(m.joke) // yeni sayı okununca susar
        assertNotNull(m.exitJoke())
        var party = 0; var said = 0
        while (!m.results) { m.mainButton(); repeat(20) { wait(250); if (m.joke != null) said++; m.party?.let { party++; if (it.place == 1) assertNotNull(it.joke) } } }
        assertTrue(party > 0 && said > 0); assertNotNull(m.endJoke)
    }
}
