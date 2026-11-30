package com.investgarden.investgarden.logic

import com.investgarden.investgarden.model.InvestRecord
import com.investgarden.investgarden.model.Profile
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class GamificationTest {
    private fun localMillis(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun record(millis: Long, profit: Double = 0.0) = InvestRecord(
        id = "r-$millis-$profit",
        dateMillis = millis,
        assets = 1000.0,
        profit = profit,
        note = "",
    )

    @Test
    fun `applyRecord adds 10 exp and 5 coins`() {
        val now = localMillis(2026, 11, 30)
        val result = applyRecord(Profile(), record(now), now)

        assertEquals(10, result.exp)
        assertEquals(5, result.coins)
    }

    @Test
    fun `same day repeated record does not increase streak`() {
        val morning = localMillis(2026, 11, 30, 9)
        val evening = localMillis(2026, 11, 30, 20)
        val first = applyRecord(Profile(), record(morning), morning)
        val second = applyRecord(first, record(evening), evening)

        assertEquals(1, first.streak)
        assertEquals(1, second.streak)
        assertEquals(dayOf(morning), second.lastRecordDay)
    }

    @Test
    fun `next day increases streak by one`() {
        val day1 = localMillis(2026, 11, 29)
        val day2 = localMillis(2026, 11, 30)
        val first = applyRecord(Profile(), record(day1), day1)
        val second = applyRecord(first, record(day2), day2)

        assertEquals(2, second.streak)
        assertEquals(2, second.bestStreak)
    }

    @Test
    fun `gap resets streak to one but keeps best streak`() {
        val day1 = localMillis(2026, 11, 27)
        val day3 = localMillis(2026, 11, 30)
        val first = applyRecord(Profile(), record(day1), day1)
        val third = applyRecord(first, record(day3), day3)

        assertEquals(1, third.streak)
        assertEquals(1, third.bestStreak)
    }

    @Test
    fun `level up math at thresholds`() {
        val now = localMillis(2026, 11, 30)
        // level 1 needs 100 exp: 9 records => 90 exp, 10th => level 2 with 0 exp.
        var p = Profile()
        repeat(9) { p = applyRecord(p, record(now), now) }
        assertEquals(1, p.level)
        assertEquals(90, p.exp)

        p = applyRecord(p, record(now), now)
        assertEquals(2, p.level)
        assertEquals(0, p.exp)

        // level 2 needs 200 exp: below threshold stays, at/above levels up.
        p = Profile(level = 2, exp = 189)
        p = applyRecord(p, record(now), now)
        assertEquals(2, p.level)
        assertEquals(199, p.exp)

        p = Profile(level = 2, exp = 190)
        p = applyRecord(p, record(now), now)
        assertEquals(3, p.level)
        assertEquals(0, p.exp)

        p = Profile(level = 2, exp = 199)
        p = applyRecord(p, record(now), now)
        assertEquals(3, p.level)
        assertEquals(9, p.exp)
    }

    @Test
    fun `badges first streak7 and profit are awarded`() {
        val now = localMillis(2026, 11, 30)
        val withFirst = applyRecord(Profile(), record(now), now)
        assertTrue(withFirst.badges.contains("first"))
        assertFalse(withFirst.badges.contains("streak7"))
        assertFalse(withFirst.badges.contains("profit"))

        val withStreak = applyRecord(
            Profile(streak = 6, bestStreak = 6, lastRecordDay = dayOf(localMillis(2026, 11, 29))),
            record(now),
            now,
        )
        assertEquals(7, withStreak.streak)
        assertTrue(withStreak.badges.contains("streak7"))

        val withProfit = applyRecord(Profile(), record(now, profit = 12.5), now)
        assertTrue(withProfit.badges.contains("profit"))

        val withLoss = applyRecord(Profile(), record(now, profit = -3.0), now)
        assertFalse(withLoss.badges.contains("profit"))
    }

    @Test
    fun `recordsTodayCount counts only records from today`() {
        val todayMorning = localMillis(2026, 11, 30, 9)
        val todayEvening = localMillis(2026, 11, 30, 22)
        val yesterday = localMillis(2026, 11, 29, 18)
        val records = listOf(record(todayMorning), record(yesterday), record(todayEvening))

        assertEquals(2, recordsTodayCount(records, todayEvening))
        assertEquals(1, recordsTodayCount(records, yesterday))
    }

    @Test
    fun `uniqueDays counts distinct local days only`() {
        val sameDay1 = localMillis(2026, 11, 30, 8)
        val sameDay2 = localMillis(2026, 11, 30, 20)
        assertEquals(1, uniqueDays(listOf(record(sameDay1), record(sameDay2))))

        val yesterday = localMillis(2026, 11, 29)
        assertEquals(2, uniqueDays(listOf(record(sameDay1), record(sameDay2), record(yesterday))))
    }
}
