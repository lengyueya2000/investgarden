package com.investgarden.investgarden.data

import org.junit.Assert.*
import org.junit.Test

class DecorCodecTest {
    @Test
    fun `decor round trip`() {
        val encoded = DecorCodec.encodeDecor(setOf("rug", "sofa"))
        assertEquals(setOf("rug", "sofa"), DecorCodec.decodeDecor(encoded))
    }

    @Test
    fun `layout round trip`() {
        val encoded = DecorCodec.encodeLayout(mapOf("floor_1" to "rug", "wall_2" to "clock"))
        assertEquals(mapOf("floor_1" to "rug", "wall_2" to "clock"), DecorCodec.decodeLayout(encoded))
    }

    @Test
    fun `malformed input yields empty`() {
        assertEquals(emptySet<String>(), DecorCodec.decodeDecor("not-json"))
        assertEquals(emptyMap<String, String>(), DecorCodec.decodeLayout("not-json"))
    }
}
