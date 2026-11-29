package com.investgarden.investgarden.data

/** 今日吃喝记录：日期（yyyy-MM-dd 本地日期串）、已喝杯数、已吃份数。 */
data class Intake(val date: String, val drinks: Int, val foods: Int)

/**
 * 今日吃喝的纯字符串编解码，无 Android / org.json 依赖，便于 JVM 单元测试。
 * 日期比较由 AppState 完成，Codec 只做字符串编解码。
 */
object IntakeCodec {
    /** 编码为 `date,drinks,foods`。 */
    fun encode(intake: Intake): String = "${intake.date},${intake.drinks},${intake.foods}"

    /**
     * 解码；畸形输入统一返回 [Intake]("", 0, 0)（空 date 由 AppState 视为当天重置），
     * 负数计数钳制为 0。
     */
    fun decode(raw: String?): Intake {
        if (raw.isNullOrBlank()) return Intake("", 0, 0)
        val parts = raw.split(",")
        if (parts.size != 3) return Intake("", 0, 0)
        val date = parts[0]
        val drinks = parts[1].toIntOrNull() ?: return Intake("", 0, 0)
        val foods = parts[2].toIntOrNull() ?: return Intake("", 0, 0)
        if (date.isBlank()) return Intake("", 0, 0)
        return Intake(date, drinks.coerceAtLeast(0), foods.coerceAtLeast(0))
    }
}
