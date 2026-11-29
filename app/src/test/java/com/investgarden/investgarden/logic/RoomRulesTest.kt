package com.investgarden.investgarden.logic

import org.junit.Assert.*
import org.junit.Test

class RoomRulesTest {
    @Test
    fun `first empty slot for category is returned`() {
        val layout = mapOf("floor_1" to "rug")
        assertEquals("floor_2", RoomRules.firstEmptySlot(DecorCategory.FLOOR, layout))
    }

    @Test
    fun `null when category full`() {
        val layout = mapOf(
            "wall_1" to "clock", "wall_2" to "painting_sun", "wall_3" to "window_flowers"
        )
        assertNull(RoomRules.firstEmptySlot(DecorCategory.WALL, layout))
    }

    @Test
    fun `move only within same category`() {
        assertFalse(RoomRules.canMove("floor_1", "wall_1"))
        assertTrue(RoomRules.canMove("floor_1", "floor_3"))
    }
}
