package com.investgarden.investgarden.data

/** 装扮数据的纯字符串编解码，无 Android / org.json 依赖，便于 JVM 单元测试 */
object DecorCodec {
    // 家具 ID 仅由字母、数字、下划线组成（见 RoomCatalog）；据此过滤畸形输入。
    private val VALID_ID = Regex("[A-Za-z0-9_]+")

    fun encodeDecor(ids: Set<String>): String = ids.sorted().joinToString(",") { it.replace(",", "") }
    fun decodeDecor(raw: String?): Set<String> =
        if (raw.isNullOrBlank()) emptySet()
        else raw.split(",").filter { VALID_ID.matches(it) }.toSet()

    fun encodeLayout(map: Map<String, String>): String =
        map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}=${it.value}" }
    fun decodeLayout(raw: String?): Map<String, String> =
        if (raw.isNullOrBlank()) emptyMap()
        else raw.split(",").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx > 0) part.substring(0, idx) to part.substring(idx + 1) else null
        }.toMap()
}
