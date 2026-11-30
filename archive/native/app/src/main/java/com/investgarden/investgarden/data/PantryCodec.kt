package com.investgarden.investgarden.data

/** 食品库存的纯字符串编解码，无 Android / org.json 依赖，便于 JVM 单元测试 */
object PantryCodec {
    // 商品 id 仅由字母、数字、下划线组成（见 TreatCatalog）；据此过滤畸形输入。
    private val VALID_ID = Regex("[A-Za-z0-9_]+")

    /** 编码为 `id=count,id=count`，按 key 排序；非法 id 与非正数 count 不入串。 */
    fun encodePantry(map: Map<String, Int>): String =
        map.entries
            .filter { VALID_ID.matches(it.key) && it.value > 0 }
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}=${it.value}" }

    /** 解码时忽略非法 id、非整数或非正数的 count 以及格式错误的片段。 */
    fun decodePantry(raw: String?): Map<String, Int> =
        if (raw.isNullOrBlank()) emptyMap()
        else raw.split(",").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx > 0) {
                val id = part.substring(0, idx)
                val count = part.substring(idx + 1).toIntOrNull()
                if (VALID_ID.matches(id) && count != null && count > 0) id to count else null
            } else null
        }.toMap()
}
