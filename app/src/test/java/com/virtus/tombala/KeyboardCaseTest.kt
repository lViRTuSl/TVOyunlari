package com.virtus.tombala

import com.virtus.tombala.ui.nameCase
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardCaseTest {
    @Test fun turkishCase() {
        assertEquals("Işıl", nameCase("IŞIL")); assertEquals("İrem Nur", nameCase("İREM NUR"))
        assertEquals("Çiğdem", nameCase("ÇİĞDEM"))
    }
}
