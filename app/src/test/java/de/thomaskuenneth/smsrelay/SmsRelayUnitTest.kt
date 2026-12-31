package de.thomaskuenneth.smsrelay

import org.junit.Assert.assertEquals
import org.junit.Test

private const val NUMBER_WITH_BLANKS = "+49 170 1234567"
private val NUMBER_WITHOUT_BLANKS = NUMBER_WITH_BLANKS.filterNot(Char::isWhitespace)
private const val UNKNOWN = "unknown"

class SmsRelayUnitTest {

    @Test
    fun `verify that removeBlanks removes blanks`() {
        assertEquals(NUMBER_WITHOUT_BLANKS, NUMBER_WITH_BLANKS.removeBlanks())
    }

    @Test
    fun `a call without a number is reported as unknown`() {
        assertEquals(UNKNOWN, ringingNumber(null, UNKNOWN))
        assertEquals(UNKNOWN, ringingNumber("", UNKNOWN))
    }

    @Test
    fun `a call with a number is reported with that number`() {
        assertEquals(NUMBER_WITH_BLANKS, ringingNumber(NUMBER_WITH_BLANKS, UNKNOWN))
    }
}
