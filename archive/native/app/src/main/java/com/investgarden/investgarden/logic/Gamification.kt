package com.investgarden.investgarden.logic

import com.investgarden.investgarden.model.InvestRecord
import com.investgarden.investgarden.model.Profile
import java.util.Calendar

const val EXP_PER_RECORD = 10
const val COINS_PER_RECORD = 5

/**
 * 取某个时间戳对应的自然日（本地时区），返回当天 00:00 的 epoch 毫秒。
 *
 * 使用 Calendar 而非 java.time，保证 minSdk 23（无 desugaring）设备上可用；
 * 返回值与历史上 day.atStartOfDay().toInstant().toEpochMilli() 完全一致，
 * 因此已持久化的 lastRecordDay 仍可直接比较。
 */
fun dayOf(millis: Long): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = millis
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

/**
 * 两个「当天 00:00 epoch 毫秒」之间相差的自然日数。
 *
 * 直接做 (to - from) / 86400000 会在夏令时切换的月份多算或少算一天；
 * 这里把两端的 UTC 偏移差补回去，还原为「墙上时钟」的整日差，跨 DST 也精确。
 */
private fun daysBetweenLocalDays(fromDayStart: Long, toDayStart: Long): Long {
    val from = Calendar.getInstance()
    from.timeInMillis = fromDayStart
    val to = Calendar.getInstance()
    to.timeInMillis = toDayStart
    val fromOffset = from.get(Calendar.ZONE_OFFSET) + from.get(Calendar.DST_OFFSET)
    val toOffset = to.get(Calendar.ZONE_OFFSET) + to.get(Calendar.DST_OFFSET)
    val wallClockDiff = (toDayStart - fromDayStart) + (toOffset - fromOffset)
    return Math.round(wallClockDiff / 86_400_000.0)
}

/** 记录后的新档案：经验 +10、金币 +5、连击更新、升级、勋章 */
fun applyRecord(p: Profile, record: InvestRecord, now: Long = System.currentTimeMillis()): Profile {
    val day = dayOf(now)
    var newStreak = 1
    if (p.lastRecordDay != null) {
        val last = dayOf(p.lastRecordDay!!)
        val diff = daysBetweenLocalDays(last, day)
        newStreak = when {
            diff == 0L -> if (p.streak == 0) 1 else p.streak // 同日重复不加连击
            diff == 1L -> p.streak + 1
            else -> 1 // 断签重置
        }
    }
    val newBest = maxOf(p.bestStreak, newStreak)

    var level = p.level
    var exp = p.exp + EXP_PER_RECORD
    while (exp >= level * 100) {
        exp -= level * 100
        level += 1
    }

    val badges = p.badges.toMutableSet()
    badges.add("first")
    if (newStreak >= 7) badges.add("streak7")
    if (record.profit > 0) badges.add("profit")

    return p.copy(
        level = level,
        exp = exp,
        coins = p.coins + COINS_PER_RECORD,
        streak = newStreak,
        bestStreak = newBest,
        lastRecordDay = day,
        badges = badges,
    )
}

/** 累计记录天数维度补勋章 */
fun applyDayCountBadges(badges: Set<String>, uniqueDays: Int): Set<String> {
    val result = badges.toMutableSet()
    if (uniqueDays >= 30) result.add("days30")
    return result
}

/** 今天的记录数 */
fun recordsTodayCount(records: List<InvestRecord>, now: Long = System.currentTimeMillis()): Int {
    val day = dayOf(now)
    return records.count { dayOf(it.dateMillis) == day }
}

/** 唯一记录天数 */
fun uniqueDays(records: List<InvestRecord>): Int = records.map { dayOf(it.dateMillis) }.toSet().size

/** 累计收益 */
fun totalProfit(records: List<InvestRecord>): Double = records.fold(0.0) { s, r -> s + r.profit }
