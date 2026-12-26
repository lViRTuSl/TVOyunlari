package com.virtus.tombala.okey

import com.virtus.tombala.poly.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class OkeyTest {
    private fun k(s: String) = "rybk".indexOf(s[0]) * 13 + s.drop(1).toInt() - 1
    /** "r5 r6 j f" → taş numaraları; j okey, f sahte okey. Okey mavi 5. */
    private val w = Wild(k("b5"))
    private fun t(s: String): List<Int> { val used = HashSet<Int>(); return s.split(" ").map { x -> (if (x == "f") listOf(104, 105) else k(if (x == "j") "b5" else x).let { listOf(it * 2, it * 2 + 1) }).first { used.add(it) } } }

    @Test fun groups() {
        assertEquals(27, groupOf(t("r8 r9 r10"), w, false)!!.points); assertNull(groupOf(t("r12 r13 r1"), w, false)); assertNotNull(groupOf(t("r12 r13 r1"), w, true)); assertNull(groupOf(t("r13 r1 r2"), w, true))
        assertEquals(12, groupOf(t("b3 b4 f"), w, false)!!.points); assertEquals(listOf(k("y7"), k("y8"), k("y9")), groupOf(t("y7 j y8"), w, false)!!.kinds)
        assertNull(groupOf(t("r7 r7 b7"), w, false)); assertEquals(Shape.SET, groupOf(t("r7 k7 b7 y7"), w, false)!!.shape); assertNotNull(groupOf(t("r7 j"), w, false, true)); assertNull(groupOf(t("r7 r8"), w, false, true))
    }
    @Test fun solver() {
        val h = t("r9 r10 r11 r12 k13 y13 r13 b3 b4 f y7 y8 j k1 k2 k6 r4 y4 b12 y1 r6 b11"); val s = Solver(w, false, true).solve(h); assertTrue("${s.points}", s.points >= 117); assertEquals(h.size, s.groups.sumOf { it.ids.size } + s.rest.size)
        assertEquals(14, Solver(w, true, false).solve(t("b6 b7 b8 b9 k11 y11 r11 r12 r13 r1 y6 y7 j y9")).covered); assertEquals(7, pairsOf(t("r1 r1 b2 b2 k3 k3 y4 y4 r9 r9 b8 b8 y6 j"), w).first.size)
    }
    /** İlan etmeden de yedi çiftle bitilir; ilan eden seriyle bitiremez. */
    @Test fun pairs() {
        for (on in listOf(true, false)) { val g = Engine(Rules(mapOf("yuzbir" to false, "vow" to on)), 2, Random(3), null, 0); val x = kindOf(g.w.joker * 2); val c = (0 until 52).filter { it != x && it != g.indicator }.take(7)
            assertEquals(2, g.wins(c.flatMap { listOf(it * 2, it * 2 + 1) })); assertEquals(2, g.wins(c.take(6).flatMap { listOf(it * 2, it * 2 + 1) } + c[6] * 2 + x * 2)); assertEquals(0, g.wins(c.take(5).flatMap { listOf(it * 2, it * 2 + 1) } + listOf(c[5], c[6], c[5] + 26, c[6] + 13).map { it * 2 }))
        }
    }
    /** Bilgisayarlar her ayarla baştan sona oynar: taş kaybolmaz, oyun takılmaz, kayıttan aynı sürer. */
    @Test fun plays() {
        val rnd = Random(7); var fin = 0; var empty = 0; val n = 120; val kinds = HashMap<String, Int>()
        for (r in 0 until n) {
            val rules = Rules(Rules.SWITCHES.associate { it.key to rnd.nextBoolean() } + mapOf("yuzbir" to (r % 2 == 0), "level" to r % 3)); val seats = 2 + r % 3; var g = Engine(rules, seats, rnd, null, r % seats); var c = 0; var stuck = 0; var turn = 0
            while (!g.over) {
                val p = g.cur; val b = Brain(g, p, rules.level, rnd); val a = b.move(); val e = if (++stuck > 14) "x" else g.act(p, a); if (e != null) { assertTrue("$e $a", stuck > 14); g.force(if (g.phase == Phase.PLAY) b.worst(false) else -1); kinds["zorla"] = (kinds["zorla"] ?: 0) + 1 } else kinds[a.s("t")] = (kinds[a.s("t")] ?: 0) + 1
                if (g.turns.sum() != turn) { turn = g.turns.sum(); stuck = 0 }
                assertEquals(TILES - 1, g.deck.size + g.hands.sumOf { it.size } + g.tossed.sumOf { it.size } + g.melds.sumOf { it.ids.size }); assertTrue(++c < 3000)
                if (c % 40 == 0) { val s = Json.write(g.save()); g = Engine(rules, seats, rnd, Json.obj(s), g.first); assertEquals(s, Json.write(g.save())) }
            }
            if (g.winner >= 0) fin++ else empty++
            for (m in g.melds) assertNotNull("${m.ids}", groupOf(m.ids, g.w, false, m.shape == Shape.PAIR))
        }
        println("biten $fin, desteyle biten $empty $kinds"); assertTrue("$fin", fin > n / 3); assertTrue("$kinds", (kinds["zorla"] ?: 0) < 30)
    }
}
