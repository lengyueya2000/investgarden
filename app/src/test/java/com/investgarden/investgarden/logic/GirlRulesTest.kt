package com.investgarden.investgarden.logic

import org.junit.Assert.*
import org.junit.Test

class GirlRulesTest {
    @Test
    fun `recent drink shows drink expression`() {
        assertEquals("drink", GirlRules.expressionFor(12, "drink"))
    }

    @Test
    fun `recent food shows eat expression`() {
        assertEquals("eat", GirlRules.expressionFor(12, "food"))
    }

    @Test
    fun `late night without recent treat is sleepy`() {
        assertEquals("sleepy", GirlRules.expressionFor(23, null))
        assertEquals("sleepy", GirlRules.expressionFor(6, null))
        assertEquals("sleepy", GirlRules.expressionFor(22, null))
    }

    @Test
    fun `sleep hour boundaries are correct`() {
        // Sleepy window is hour <= 6 or hour >= 22.
        assertEquals("sleepy", GirlRules.expressionFor(0, null))
        assertEquals("sleepy", GirlRules.expressionFor(5, null))
        assertEquals("calm", GirlRules.expressionFor(21, null))
        assertEquals("sleepy", GirlRules.expressionFor(22, null))
        assertEquals("sleepy", GirlRules.expressionFor(23, null))
    }

    @Test
    fun `daytime without recent treat is calm`() {
        assertEquals("calm", GirlRules.expressionFor(12, null))
        assertEquals("calm", GirlRules.expressionFor(7, null))
    }

    @Test
    fun `unknown recent value falls back to hour based expression`() {
        assertEquals("calm", GirlRules.expressionFor(12, "wow"))
        assertEquals("sleepy", GirlRules.expressionFor(23, "wow"))
    }

    @Test
    fun `routine done only when both drink and food were consumed`() {
        assertFalse(GirlRules.isRoutineDone(1, 0))
        assertFalse(GirlRules.isRoutineDone(0, 1))
        assertFalse(GirlRules.isRoutineDone(0, 0))
        assertTrue(GirlRules.isRoutineDone(1, 1))
        assertTrue(GirlRules.isRoutineDone(2, 3))
    }
}
