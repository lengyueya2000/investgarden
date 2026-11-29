package com.investgarden.investgarden.logic

import org.junit.Assert.*
import org.junit.Test

class TreatCatalogTest {
    @Test
    fun `catalog has 12 treats split evenly across two categories`() {
        assertEquals(12, TreatCatalog.items.size)
        assertEquals(6, TreatCatalog.items.count { it.category == TreatCategory.DRINK })
        assertEquals(6, TreatCatalog.items.count { it.category == TreatCategory.FOOD })
    }

    @Test
    fun `every treat id is unique and codec-safe`() {
        val ids = TreatCatalog.items.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { Regex("[A-Za-z0-9_]+").matches(it) })
    }

    @Test
    fun `byId returns the exact item and null for an unknown id`() {
        assertEquals("珍珠奶茶", TreatCatalog.byId("boba")?.name)
        assertEquals(TreatCategory.DRINK, TreatCatalog.byId("boba")?.category)
        assertEquals(8, TreatCatalog.byId("boba")?.price)
        assertEquals("曲奇", TreatCatalog.byId("cookie")?.name)
        assertEquals(TreatCategory.FOOD, TreatCatalog.byId("cookie")?.category)
        assertEquals(7, TreatCatalog.byId("cookie")?.price)
        assertNull(TreatCatalog.byId("不存在"))
    }

    @Test
    fun `byCategory filters each group to six items`() {
        assertEquals(6, TreatCatalog.byCategory(TreatCategory.DRINK).size)
        assertEquals(6, TreatCatalog.byCategory(TreatCategory.FOOD).size)
        assertTrue(TreatCatalog.byCategory(TreatCategory.DRINK).all { it.category == TreatCategory.DRINK })
        assertTrue(TreatCatalog.byCategory(TreatCategory.FOOD).all { it.category == TreatCategory.FOOD })
    }

    @Test
    fun `catalog entries match the spec table`() {
        val expected = listOf(
            Triple("boba", "珍珠奶茶", 8),
            Triple("shake", "草莓奶昔", 10),
            Triple("juice", "鲜橙汁", 9),
            Triple("matcha", "抹茶拿铁", 12),
            Triple("soda", "柠檬气泡", 8),
            Triple("cocoa", "热可可", 11),
            Triple("cake", "草莓蛋糕", 15),
            Triple("donut", "甜甜圈", 12),
            Triple("icecream", "冰淇淋", 10),
            Triple("pudding", "布丁", 9),
            Triple("sandwich", "三明治", 14),
            Triple("cookie", "曲奇", 7),
        )
        assertEquals(expected, TreatCatalog.items.map { Triple(it.id, it.name, it.price) })
    }
}
