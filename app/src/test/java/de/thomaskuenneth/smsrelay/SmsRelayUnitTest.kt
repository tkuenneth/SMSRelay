package de.thomaskuenneth.smsrelay

import org.junit.Assert.assertEquals
import org.junit.Test

private const val NUMBER_WITH_BLANKS = "+49 170 1234567"
private val NUMBER_WITHOUT_BLANKS = NUMBER_WITH_BLANKS.filterNot(Char::isWhitespace)
private const val UNKNOWN = "unknown"
private const val NOTHING_STORED = ""

class SmsRelayUnitTest {

    @Test
    fun `verify that removeBlanks removes blanks`() {
        assertEquals(NUMBER_WITHOUT_BLANKS, NUMBER_WITH_BLANKS.removeBlanks())
    }

    @Test
    fun `a call with a number is reported with that number`() {
        assertEquals(
            NUMBER_WITH_BLANKS, ringingNumber(NUMBER_WITH_BLANKS, NOTHING_STORED, UNKNOWN)
        )
    }

    @Test
    fun `a delivery without a number keeps the number of the other one`() {
        assertEquals(NUMBER_WITH_BLANKS, ringingNumber(null, NUMBER_WITH_BLANKS, UNKNOWN))
        assertEquals(NUMBER_WITH_BLANKS, ringingNumber("", NUMBER_WITH_BLANKS, UNKNOWN))
    }

    @Test
    fun `a call that never carried a number is reported as unknown`() {
        assertEquals(UNKNOWN, ringingNumber(null, NOTHING_STORED, UNKNOWN))
    }
}
