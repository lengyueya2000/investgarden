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
        // 评审 B3：往返测试只使用 TreatCatalog 中真实存在的商品 id。
        // Codec 本身是纯数据结构层，不依赖 logic 目录的目录清单（保持 JVM 可测）。
        val map = mapOf(
            "boba" to 2, "shake" to 1, "juice" to 3, "matcha" to 4,
            "soda" to 1, "cocoa" to 2, "cake" to 1, "donut" to 5,
            "icecream" to 2, "pudding" to 1, "sandwich" to 3, "cookie" to 4,
        )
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
    fun `duplicate ids are last wins`() {
        // 编码时 Map 天然去重；这里直接对原始串验证解码的 last-wins 行为，
        // 明确"同 id 多次出现以最后一次为准"的契约。
        assertEquals(mapOf("boba" to 3), PantryCodec.decodePantry("boba=1,boba=2,boba=3"))
    }

    @Test
    fun `unknown but well formed ids are preserved by codec`() {
        // 不变量：Codec 只做形状校验（字母数字下划线），不过滤目录是否存在。
        // 保证"只写入 TreatCatalog 中的 id"是 AppState/UI 的职责，不是数据层的职责。
        assertEquals(mapOf("not_in_catalog" to 7), PantryCodec.decodePantry("not_in_catalog=7"))
    }

    @Test
    fun `non positive counts are filtered`() {
        val raw = "boba=-1,cookie=0,shake=3"
        assertEquals(mapOf("shake" to 3), PantryCodec.decodePantry(raw))
    }
}
