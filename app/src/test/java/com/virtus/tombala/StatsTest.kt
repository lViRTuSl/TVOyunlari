package com.virtus.tombala

import com.virtus.tombala.engine.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class StatsTest {
    private val rnd = Random(3)
    private fun finished(n: Int): Game { var g = Game.start(Rules(), CardFactory.create(Mode.TOMBALA, n, rnd), rnd); while (!g.finished) g = g.draw().first; return g }

    @Test fun totalsMatchTheAwards() {
        val names = listOf("Ayşe", "Işıl", "Can", "Oyuncu 4", "İrem")
        var s = emptyList<Stat>(); var c = 0; var f = 0
        repeat(40) { val g = finished(5); s = Stats.add(s, names, g); c += g.award(Goal.CINKO1)!!.winners.size; f += g.awards.first { it.goal == Goal.FULL }.winners.size }
        assertEquals(5, s.size); assertTrue(s.all { it.games == 40 })
        assertEquals(c, s.sumOf { it.cinko1 }); assertEquals(f, s.sumOf { it.first })
        val r = Stats.ranked(s); assertTrue(r.zipWithNext().all { (a, b) -> a.first >= b.first })
    }

    @Test fun samePersonIsRecognisedInAnyCase() {
        var s = Stats.add(emptyList(), listOf("IŞIL", "Can"), finished(2)); s = Stats.add(s, listOf("ışıl", "Can"), finished(2))
        assertEquals(2, s.size); assertEquals(2, s.first { it.name == "ışıl" }.games)
    }

    @Test fun unfinishedGameIsNotCounted() {
        val g = Game.start(Rules(), CardFactory.create(Mode.TOMBALA, 3, rnd), rnd).draw().first
        assertEquals(0, Stats.add(emptyList(), listOf("a", "b", "c"), g).size)
    }
}
