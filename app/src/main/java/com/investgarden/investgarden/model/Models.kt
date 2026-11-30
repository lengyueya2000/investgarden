package com.investgarden.investgarden.model

import org.json.JSONArray
import org.json.JSONObject

/** 一笔每日投资记录（单位：人民币 ¥） */
data class InvestRecord(
    val id: String,
    val dateMillis: Long,
    val assets: Double,
    val profit: Double,
    val note: String,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("date", dateMillis)
        put("assets", assets)
        put("profit", profit)
        put("note", note)
    }

    companion object {
        /** 缺失/非法日期的固定哨兵值：0L（1970-01-01），不会随读取时间变化。 */
        const val MISSING_DATE: Long = 0L

        /**
         * 从 JSON 还原记录。缺失或非法的 `date` 一律使用固定哨兵 [MISSING_DATE]（0L），
         * 而不是 System.currentTimeMillis()：后者会让损坏的旧记录每次读取都被重新"盖章"为当天，
         * 使数据看起来每天都更新、掩盖真实损坏并污染按日期的统计。
         */
        fun fromJson(o: JSONObject): InvestRecord = InvestRecord(
            id = o.optString("id", ""),
            dateMillis = o.optLong("date", MISSING_DATE),
            assets = o.optDouble("assets", 0.0),
            profit = o.optDouble("profit", 0.0),
            note = o.optString("note", ""),
        )
    }
}

/** 勋章定义 */
data class BadgeDef(val id: String, val name: String, val description: String)

val BADGES = listOf(
    BadgeDef("first", "初次相遇", "完成第一笔记录"),
    BadgeDef("streak7", "七日之约", "连续记录 7 天"),
    BadgeDef("profit", "小小丰收", "累计收益为正"),
    BadgeDef("days30", "月度伙伴", "累计记录 30 天"),
)

/** 用户养成档案 */
data class Profile(
    val level: Int = 1,
    val exp: Int = 0,
    val coins: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastRecordDay: Long? = null,
    val badges: Set<String> = emptySet(),
    val soundOn: Boolean = false,
    val darkMode: Boolean = false,
) {
    val expToNext: Int get() = level * 100
    /** 先钳制 exp，避免损坏数据（exp 超出升级阈值）取模后进度条回绕到 0。 */
    val levelProgress: Float get() = if (expToNext == 0) 0f else (exp.coerceAtMost(expToNext) % expToNext) / expToNext.toFloat()

    fun toJson(): JSONObject = JSONObject().apply {
        put("level", level)
        put("exp", exp)
        put("coins", coins)
        put("streak", streak)
        put("bestStreak", bestStreak)
        if (lastRecordDay != null) put("lastRecordDay", lastRecordDay) else put("lastRecordDay", JSONObject.NULL)
        val arr = JSONArray()
        badges.forEach { arr.put(it) }
        put("badges", arr)
        put("soundOn", soundOn)
        put("darkMode", darkMode)
    }

    companion object {
        fun fromJson(o: JSONObject): Profile {
            val badges = mutableSetOf<String>()
            val arr = o.optJSONArray("badges")
            if (arr != null) for (i in 0 until arr.length()) badges.add(arr.optString(i))
            val rawLast = o.opt("lastRecordDay")
            val last = if (rawLast == null || rawLast === JSONObject.NULL) null else o.optLong("lastRecordDay")
            return Profile(
                level = o.optInt("level", 1),
                exp = o.optInt("exp", 0),
                coins = o.optInt("coins", 0),
                streak = o.optInt("streak", 0),
                bestStreak = o.optInt("bestStreak", 0),
                lastRecordDay = last,
                badges = badges,
                soundOn = o.optBoolean("soundOn", false),
                darkMode = o.optBoolean("darkMode", false),
            )
        }
    }
}

/** 一次完成的结算结果，供庆祝动画使用 */
data class RecordResult(
    val expGained: Int,
    val coinsGained: Int,
    val streak: Int,
    val leveledUp: Boolean,
    val newLevel: Int,
    val message: String,
    val todayCount: Int,
)
