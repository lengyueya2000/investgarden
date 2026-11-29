package com.investgarden.investgarden.logic

import org.junit.Assert.*
import org.junit.Test

class RoomCatalogTest {
    @Test
    fun `catalog has 12 furniture across 3 categories`() {
        assertEquals(12, RoomCatalog.furniture.size)
        assertEquals(5, RoomCatalog.furniture.count { it.category == DecorCategory.FLOOR })
        assertEquals(3, RoomCatalog.furniture.count { it.category == DecorCategory.WALL })
        assertEquals(4, RoomCatalog.furniture.count { it.category == DecorCategory.DESK })
    }

    @Test
    fun `catalog has 9 slots and lookup works`() {
        assertEquals(9, RoomCatalog.slots.size)
        assertEquals(4, RoomCatalog.slotsFor(DecorCategory.FLOOR).size)
        assertEquals(3, RoomCatalog.slotsFor(DecorCategory.WALL).size)
        assertEquals(2, RoomCatalog.slotsFor(DecorCategory.DESK).size)
        assertEquals("圆地毯", RoomCatalog.byId("rug")?.name)
        assertNull(RoomCatalog.byId("not_exist"))
    }

    @Test
    fun `every furniture id is unique`() {
        val ids = RoomCatalog.furniture.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }
}
