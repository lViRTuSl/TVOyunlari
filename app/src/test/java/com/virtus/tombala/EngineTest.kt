package com.virtus.tombala

import com.virtus.tombala.engine.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class EngineTest {
    private val rnd = Random(42)

    @Test fun tombalaCardsFollowTheRules() {
        for (card in CardFactory.create(Mode.TOMBALA, 3000, rnd)) {
            assertEquals(15, card.numbers.toSet().size)
            for (r in 0 until 3) assertEquals(5, (0 until 9).count { card.cells[r * 9 + it] > 0 })
            for (c in 0 until 9) {
                val col = (0 until 3).map { card.cells[it * 9 + c] }.filter { it > 0 }
                assertTrue(col.isNotEmpty())
                assertTrue(col.all { it in CardFactory.tombalaColumn(c) })
                assertEquals(col.sorted(), col)
            }
        }
    }

    @Test fun bingoCardsFollowTheRules() {
        for (card in CardFactory.create(Mode.BINGO, 1000, rnd)) {
            assertEquals(Card.FREE, card.cells[12])
            assertEquals(24, card.numbers.toSet().size)
            for (i in 0 until 25) if (i != 12) assertTrue(card.cells[i] in (i % 5) * 15 + 1..(i % 5) * 15 + 15)
            assertEquals(12, card.lines.size)
        }
    }

    @Test fun cardsAreUnique() {
        val cards = CardFactory.create(Mode.TOMBALA, 2000, rnd)
        assertEquals(2000, cards.map { it.numbers.toSet() }.toSet().size)
    }

    private fun play(g0: Game): List<Pair<Game, DrawResult>> {
        val out = ArrayList<Pair<Game, DrawResult>>(); var g = g0
        while (!g.finished) { val s = g.draw(); out += s; g = s.first }
        return out
    }

    @Test fun awardsComeInOrderAndMatchTheCards() {
        repeat(400) {
            val n = 2 + it % 19
            val g = Game.start(Rules(), CardFactory.create(Mode.TOMBALA, n, rnd), rnd)
            val steps = play(g); val end = steps.last().first
            val c1 = end.award(Goal.CINKO1)!!; val c2 = end.award(Goal.CINKO2)!!; val t = end.award(Goal.FULL)!!
            assertTrue(c1.drawIndex < c2.drawIndex && c2.drawIndex < t.drawIndex)
            // Ödülden hemen önce kimse o hedefi tutturmamış, o anda tutturanların tamamı kazanan olmalı.
            for ((a, need) in listOf(c1 to 1, c2 to 2)) {
                val before = g.order.take(a.drawIndex).toSet(); val after = before + a.number
                assertTrue(g.cards.none { c -> c.fullLines(before).size >= need })
                assertEquals(g.cards.indices.filter { i -> g.cards[i].fullLines(after).size >= need }, a.winners)
            }
            val full = end.awards.filter { a -> a.goal == Goal.FULL }.flatMap { a -> a.winners }
            assertEquals(full.size, full.toSet().size)
            assertTrue(full.size >= end.target)
            assertEquals(g.cards.indices.filter { i -> g.cards[i].missingTotal(end.drawn) == 0 }.toSet(), full.toSet())
        }
    }

    @Test fun tieSharesThePrizeAndSkipsTheNextPlace() {
        // İki kart aynı sayılara sahip: her ödülü paylaşırlar, üçüncü kart 3. olur.
        val a = CardFactory.create(Mode.TOMBALA, 2, rnd)
        val g = Game.start(Rules(), listOf(a[0], a[0], a[1]), rnd)
        val end = play(g).last().first
        val full = end.awards.filter { it.goal == Goal.FULL }
        val shared = full.first { it.winners.size == 2 }
        assertEquals(listOf(0, 1), shared.winners)
        if (shared.place == 1) assertEquals(3, full[1].place) else assertEquals(2, shared.place)
        for (x in end.awards.filter { it.goal != Goal.FULL && 0 in it.winners }) assertTrue(1 in x.winners)
    }

    @Test fun stopAtFirstEndsAtFirstFullCard() {
        repeat(50) {
            val end = play(Game.start(Rules(stopAtFirst = true), CardFactory.create(Mode.TOMBALA, 10, rnd), rnd)).last().first
            assertEquals(1, end.awards.count { it.goal == Goal.FULL })
        }
    }

    @Test fun twoPlayersEndAtFirstTombala() {
        val end = play(Game.start(Rules(), CardFactory.create(Mode.TOMBALA, 2, rnd), rnd)).last().first
        assertEquals(1, end.awards.count { it.goal == Goal.FULL })
    }

    @Test fun distanceReachesOneBeforeEveryAward() {
        repeat(100) {
            var g = Game.start(Rules(), CardFactory.create(Mode.TOMBALA, 12, rnd), rnd)
            while (!g.finished) {
                val (n, res) = g.draw()
                for (a in res.awards) for (w in a.winners) assertEquals(1, g.distance(w))
                for (i in g.cards.indices) g.distance(i)?.let { d -> assertTrue(d >= 1) }
                g = n
            }
        }
    }

    @Test fun restoreGivesTheSameGame() {
        val g = Game.start(Rules(), CardFactory.create(Mode.TOMBALA, 8, rnd), rnd)
        for ((s, _) in play(g)) {
            val r = Game.restore(s.rules, s.cards, s.order, s.drawnCount)
            assertEquals(s.awards, r.awards); assertEquals(s.drawn, r.drawn)
        }
    }

    @Test fun firstTombalaComesAroundDraw76WithTenPlayers() {
        val avg = (1..1500).map {
            play(Game.start(Rules(stopAtFirst = true), CardFactory.create(Mode.TOMBALA, 10, rnd), rnd)).last().first.drawnCount
        }.average()
        assertTrue("ortalama $avg", avg in 74.0..78.0)
    }

    @Test fun bingoEndsWithLines() {
        repeat(100) {
            val end = play(Game.start(Rules(Mode.BINGO), CardFactory.create(Mode.BINGO, 9, rnd), rnd)).last().first
            assertTrue(end.awards.all { a -> a.goal == Goal.FULL && a.winners.all { w -> end.cards[w].fullLines(end.drawn).isNotEmpty() } })
        }
    }

    @Test fun rosterAddsRenamesRemovesAndLocks() {
        var r = Roster(Mode.TOMBALA)
        assertFalse(r.canStart)
        repeat(25) { r = r.add(rnd) }
        assertEquals(20, r.players.size)
        assertEquals(20, r.players.map { it.color }.toSet().size)
        assertEquals(20, r.players.map { it.card }.toSet().size)
        assertEquals("Oyuncu 7", r.label(6))
        r = r.rename(r.players[6].id, "  Ayşegül  ")
        assertEquals("Ayşegül", r.label(6))
        val gone = r.players[2]
        r = r.remove(gone.id)
        assertEquals("Oyuncu 3", r.label(2))
        r = r.add(rnd)
        assertEquals(gone.color, r.players.last().color)

        val locked = r.lock()
        assertEquals(locked, locked.add(rnd)); assertEquals(locked, locked.remove(locked.players[0].id))
        assertEquals(locked, locked.rename(locked.players[0].id, "X")); assertEquals(locked, locked.clear())
        assertFalse(locked.canAdd); assertFalse(locked.canStart)

        val again = locked.redeal(rnd)
        assertEquals(locked.players.map { it.id to it.color }, again.players.map { it.id to it.color })
        assertNotEquals(locked.players.map { it.card }, again.players.map { it.card })
    }

    @Test fun oneNumberCanCompleteManyCards() {
        for (mode in Mode.entries) for (n in listOf(3, 5, 20)) {
            val card = CardFactory.create(mode, 1, rnd).single()
            var g = Game.start(Rules(mode), List(n) { card }, rnd)
            while (!g.finished) {
                val before = g.drawn
                val (next, res) = g.draw(); g = next
                if (res.number in card.numbers) assertEquals((0 until n).toList(), res.hits)
                assertEquals(before + res.number, g.drawn)
            }
            assertEquals(if (mode == Mode.BINGO) 1 else 3, g.awards.size)
            for (a in g.awards) { assertEquals(1, a.place); assertEquals((0 until n).toList(), a.winners) }
            for (s in Stats.add(emptyList(), List(n) { "O$it" }, g)) assertEquals(1, s.first)
        }
        // İki birinci varsa sıradaki üçüncü olur; iki ikinci varsa üçüncü sıra boş kalır
        repeat(300) {
            val (a, b) = CardFactory.create(Mode.TOMBALA, 2, rnd)
            var g = Game.start(Rules(), listOf(a, a, b, b), rnd); while (!g.finished) g = g.draw().first
            val full = g.awards.filter { it.goal == Goal.FULL }
            assertEquals(if (full[0].winners.size == 4) listOf(1) else listOf(1, 3), full.map { it.place })
        }
    }

    @Test fun standingsListEveryoneOnce() {
        for (mode in Mode.entries) for (n in listOf(2, 5, 20)) for (first in listOf(true, false)) {
            var g = Game.start(Rules(mode, first), CardFactory.create(mode, n, rnd), rnd); while (!g.finished) g = g.draw().first
            val s = g.standings()
            assertEquals((0 until n).toList(), s.map { it.card }.sorted())
            assertEquals(s.map { it.rank }.sorted(), s.map { it.rank })
            for (x in s) if (x.award != null) assertEquals(g.placeOf(x.card), x.rank) else assertTrue(x.left > 0)
            for ((a, b) in s.filter { it.award == null }.zipWithNext()) assertTrue(a.left < b.left && a.rank < b.rank || a.left == b.left && a.rank == b.rank)
        }
    }

    @Test fun everyoneWhoReachesAGoalIsListedInOrder() {
        for (seed in 1..40) {
            val r = Random(seed); var g = Game.start(Rules(), CardFactory.create(Mode.TOMBALA, 20, r), r)
            var one = emptyList<Int>(); var two = emptyList<Int>()
            while (!g.finished) {
                g = g.draw().first
                val a = g.reached(Goal.CINKO1); val b = g.reached(Goal.CINKO2); val f = g.reached(Goal.FULL)
                fun full(k: Int) = g.cards.indices.filter { g.cards[it].fullLines(g.drawn).size >= k }.toSet()
                assertEquals(full(1), a.toSet()); assertEquals(full(2), b.toSet()); assertEquals(full(3), f.toSet())
                assertTrue(a.containsAll(b) && b.containsAll(f))
                // Listeye giren adın yeri değişmez, yeni gelen sona eklenir
                assertEquals(one, a.take(one.size)); assertEquals(two, b.take(two.size)); one = a; two = b
                g.award(Goal.CINKO1)?.let { assertEquals(it.winners, a.take(it.winners.size)) }
                g.award(Goal.CINKO2)?.let { assertEquals(it.winners, b.take(it.winners.size)) }
            }
        }
    }
}
