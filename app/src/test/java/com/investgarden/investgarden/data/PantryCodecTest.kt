package com.investgarden.investgarden.data

import org.junit.Assert.*
import org.junit.Test

class PantryCodecTest {
    @Test
    fun `encode pantry is sorted and stable`() {
        assertEquals("boba=2,cookie=1", PantryCodec.encodePantry(mapOf("boba" to 2, "cookie" to 1)))
        // 输入顺序不同，编码结果一致
        assertEquals(
            "boba=2,cookie=1,shake=3",
            PantryCodec.encodePantry(linkedMapOf("shake" to 3, "cookie" to 1, "boba" to 2))
        )
    }

    @Test
    fun `pantry round trip`() {
        val map = mapOf("boba" to 2, "cookie" to 1, "matcha_1" to 4)
        assertEquals(map, PantryCodec.decodePantry(PantryCodec.encodePantry(map)))
    }

    @Test
    fun `empty and null input decode to empty`() {
        assertEquals(emptyMap<String, Int>(), PantryCodec.decodePantry(null))
        assertEquals(emptyMap<String, Int>(), PantryCodec.decodePantry(""))
        assertEquals(emptyMap<String, Int>(), PantryCodec.decodePantry("   "))
    }

    @Test
    fun `malformed parts are ignored`() {
        // 非数字 count、非法字符 id、缺少 =、空片段一律忽略
        val raw = "boba=2,bad=abc,x-y=3,noequals,=5,,cookie=1"
        assertEquals(mapOf("boba" to 2, "cookie" to 1), PantryCodec.decodePantry(raw))
    }

    @Test
    fun `non positive counts are filtered`() {
        val raw = "boba=-1,cookie=0,shake=3"
        assertEquals(mapOf("shake" to 3), PantryCodec.decodePantry(raw))
    }
}
