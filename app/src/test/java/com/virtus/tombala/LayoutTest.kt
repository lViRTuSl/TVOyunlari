package com.virtus.tombala

import com.virtus.tombala.engine.Mode
import com.virtus.tombala.ui.*
import org.junit.Assert.*
import org.junit.Test

class LayoutTest {
    @Test fun cardsNeverOverlapAndStayOnScreen() {
        for (mode in Mode.values()) for ((w, h) in listOf(1920f to 1080f, 1920f to 1200f, 2520f to 1080f)) for (n in 1..20) {
            val b = boardLayout(n, w, h, mode)
            assertEquals(n, b.slots.size)
            val all = b.slots + b.center
            for (i in all.indices) {
                val s = all[i]
                assertTrue("$mode $n $s", s.x >= 0 && s.y >= 0 && s.right <= w + .5f && s.bottom <= h + .5f)
                for (j in 0 until i) assertTrue("$mode $n $i $j $s ${all[j]}", !s.overlaps(all[j]))
            }
            assertTrue("$mode $n ${b.center}", b.center.w >= 600 && b.center.h >= 520)
        }
    }

    @Test fun bingoNumbersStayReadableWithTwentyPlayers() {
        val s = boardLayout(20, 1920f, 1080f, Mode.BINGO).slots[0]
        val g = CardGeometry(s.w, s.h, Mode.BINGO)
        assertTrue("${g.cellW} x ${g.cellH}", g.cellW >= 33 && g.cellH >= 33)
    }

    @Test fun numbersStayReadableWithTwentyPlayers() {
        val s = boardLayout(20, 1920f, 1080f, Mode.TOMBALA).slots[0]
        val g = CardGeometry(s.w, s.h, Mode.TOMBALA)
        assertTrue("${g.cellW} x ${g.cellH}", g.cellW >= 38 && g.cellH >= 32)
    }

    @Test fun everyNameFitsInTheAwardBoxes() {
        for (n in 2..20) {
            val c = boardLayout(n, 1920f, 1080f, Mode.TOMBALA).center
            for (a in 0..n) for (b in 0..a) for (f in 0..minOf(b, 5)) {
                val x = AwardBoxes(listOf(a, b, f), n, c.w - 12, c.h > 900)
                listOf(a, b, f).forEachIndexed { k, count ->
                    val chips = x.chips(k, count)
                    assertEquals(count, chips.size)
                    for (i in chips.indices) {
                        val s = chips[i]
                        assertTrue("$n $a $b $f $s", s.w >= 95 && s.h >= 23 && s.right <= x.widths[k] - 6 && s.bottom <= x.height)
                        for (j in 0 until i) assertTrue(!s.overlaps(chips[j]))
                    }
                }
                assertTrue("$n ${x.height}", c.h - x.height - (if (c.h - x.height < 560f) 180 else if (c.w / c.h > 1.2f) 216 else 360) - 110 >= 200)
            }
        }
    }
}
