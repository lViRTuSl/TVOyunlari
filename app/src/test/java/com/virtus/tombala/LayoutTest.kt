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
}
