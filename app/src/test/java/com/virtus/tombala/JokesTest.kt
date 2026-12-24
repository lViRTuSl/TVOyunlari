package com.virtus.tombala

import com.virtus.tombala.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

class JokesTest {
    private val rnd = Random(11)
    private val file = listOf("src/main/assets/sakalar.tsv", "app/src/main/assets/sakalar.tsv").map(::File).first { it.exists() }.readText()

    @Test fun everyMomentHasLinesAndSpokenTextHasNoName() {
        val j = Jokes(file, rnd)
        assertEquals(j.all.size, j.all.map { it.id }.toSet().size)
        for (x in j.all) { assertTrue(x.id, "{" !in x.spoken); assertTrue(x.id, x.text.length <= 75) }
        for (m in Moment.entries) { j.newGame(); assertTrue(m.key, j.pick(m, Mode.TOMBALA, false, "Ayşe") != null) }
        for (m in Moment.entries - setOf(Moment.CINKO1, Moment.CINKO2, Moment.ALONE, Moment.FULL)) { j.newGame(); assertTrue(m.key, j.pick(m, Mode.BINGO, false, "Ayşe") != null) }
        j.newGame(); assertTrue(j.pick(Moment.START, Mode.TOMBALA, true, null)!!.id.startsWith("noel_"))
    }

    @Test fun neverRepeatsWithinAGameAndKeepsItsDistance() {
        val j = Jokes(file, rnd); val seen = HashMap<Moment, Int>()
        for (n in listOf(2, 5, 12, 20)) repeat(60) {
            j.newGame(); val told = HashSet<String>(); var last = -100
            var g = Game.start(Rules(), CardFactory.create(Mode.TOMBALA, n, rnd), rnd)
            while (!g.finished) {
                val (next, res) = g.draw()
                if (res.awards.isEmpty()) j.after(g, next, res.hits)?.let { (m, who) ->
                    assertTrue(next.drawnCount - last >= 2); last = next.drawnCount
                    if (m == Moment.ALONE) assertTrue(next.cards.indices.all { (next.cards[it].fullLines(next.drawn).isEmpty()) == (it == who) })
                    if (m == Moment.NEAR || m == Moment.ONE) assertEquals(1, next.distance(who!!))
                    j.pick(m, Mode.TOMBALA, false, who?.let { "A" })?.let { assertTrue(told.add(it.id)); seen.merge(m, 1, Int::plus) }
                }
                g = next
            }
        }
        for (m in listOf(Moment.ONE, Moment.NEAR, Moment.ALONE, Moment.LAST, Moment.MISS)) assertTrue("$m", (seen[m] ?: 0) > 10)
        println(seen.mapValues { it.value / 240f })
    }

    @Test fun everyLineIsRecordedInBothVoices() {
        val root = listOf("src/main/assets/ses", "app/src/main/assets/ses").map(::File).first { it.exists() }
        val stage = listOf("cinko1", "cinko2", "tam1", "tam2", "tam3", "yap1", "yap2", "yap3", "tebrik") + (1..90).map { "s$it" }
        val lines = Jokes(file, rnd).all.map { it.id }
        for (x in stage + lines) {
            assertTrue("noel/$x", File(root, "noel/$x.ogg").length() > 2000)
            if (!x.startsWith("noel_")) assertTrue("normal/$x", File(root, "normal/$x.ogg").length() > 2000)
        }
    }
}
