package com.virtus.tombala

import org.junit.Assert.assertEquals
import org.junit.Test

class WordsTest {
    @Test fun turkishNumbers() {
        assertEquals("yedi", numberWords(7)); assertEquals("on", numberWords(10)); assertEquals("kırk bir", numberWords(41)); assertEquals("doksan", numberWords(90))
    }
}
