package com.investgarden.investgarden.data

import org.junit.Assert.*
import org.junit.Test

class IntakeCodecTest {
    @Test
    fun `encode intake`() {
        assertEquals("2026-11-29,2,1", IntakeCodec.encode(Intake("2026-11-29", 2, 1)))
    }

    @Test
    fun `intake round trip`() {
        val intake = Intake("2026-11-29", 3, 4)
        assertEquals(intake, IntakeCodec.decode(IntakeCodec.encode(intake)))
    }

    @Test
    fun `decode valid intake`() {
        assertEquals(Intake("2026-11-30", 0, 5), IntakeCodec.decode("2026-11-30,0,5"))
    }

    @Test
    fun `malformed input returns empty reset intake`() {
        // Controller ruling: 畸形串一律返回 Intake("", 0, 0)，由 AppState 视为当天重置
        assertEquals(Intake("", 0, 0), IntakeCodec.decode(null))
        assertEquals(Intake("", 0, 0), IntakeCodec.decode(""))
        assertEquals(Intake("", 0, 0), IntakeCodec.decode("   "))
        assertEquals(Intake("", 0, 0), IntakeCodec.decode("not-json"))
        assertEquals(Intake("", 0, 0), IntakeCodec.decode("2026-11-29,2"))
        assertEquals(Intake("", 0, 0), IntakeCodec.decode("2026-11-29,2,1,extra"))
        assertEquals(Intake("", 0, 0), IntakeCodec.decode("2026-11-29,abc,1"))
    }

    @Test
    fun `invalid date shape returns empty reset intake`() {
        // 评审 B3：非 8 位 yyyyMMdd（及兼容的 yyyy-MM-dd）形状的垃圾日期一律畸形
        assertEquals(Intake("", 0, 0), IntakeCodec.decode("garbage,1,2"))
        assertEquals(Intake("", 0, 0), IntakeCodec.decode("1234,1,2"))
        assertEquals(Intake("", 0, 0), IntakeCodec.decode(" ,1,2"))
        assertEquals(Intake("", 0, 0), IntakeCodec.decode("2026/11/29,1,2"))
    }

    @Test
    fun `compact 8 digit date is accepted`() {
        assertEquals(Intake("20261129", 1, 2), IntakeCodec.decode("20261129,1,2"))
    }

    @Test
    fun `negative counts clamp to zero`() {
        assertEquals(Intake("2026-11-29", 0, 0), IntakeCodec.decode("2026-11-29,-3,-5"))
        assertEquals(Intake("2026-11-29", 0, 2), IntakeCodec.decode("2026-11-29,-3,2"))
    }
}
