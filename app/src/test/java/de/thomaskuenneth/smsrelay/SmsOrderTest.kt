package de.thomaskuenneth.smsrelay

import org.junit.Assert.assertEquals
import org.junit.Test

class SmsOrderTest {

    @Test
    fun `the order of a part is the sequence number the sender put into the header`() {
        val userData = ByteArray(8) { 0 }
        userData[SEQUENCE_NUMBER_INDEX] = 3

        assertEquals(3L, orderOf(userData, FALLBACK))
    }

    @Test
    fun `a message without a header keeps the order it arrived in`() {
        assertEquals(FALLBACK, orderOf(null, FALLBACK))
    }

    @Test
    fun `a header too short to hold a sequence number keeps the arrival order`() {
        assertEquals(FALLBACK, orderOf(ByteArray(SEQUENCE_NUMBER_INDEX), FALLBACK))
    }

    private companion object {
        const val SEQUENCE_NUMBER_INDEX = 5
        const val FALLBACK = 4711L
    }
}
