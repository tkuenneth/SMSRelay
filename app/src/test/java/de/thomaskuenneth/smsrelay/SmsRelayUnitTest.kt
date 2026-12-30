package de.thomaskuenneth.smsrelay

import org.junit.Assert.assertEquals
import org.junit.Test

private const val NUMBER_WITH_BLANKS = "+49 170 1234567"
private val NUMBER_WITHOUT_BLANKS = NUMBER_WITH_BLANKS.filterNot(Char::isWhitespace)

class SmsRelayUnitTest {

    @Test
    fun `verify that removeBlanks removes blanks`() {
        assertEquals(
            NUMBER_WITH_BLANKS.contains(" "), true
        )
        assertEquals(
            NUMBER_WITHOUT_BLANKS.contains(" "), false
        )
        assertEquals(
            NUMBER_WITH_BLANKS.removeBlanks(), NUMBER_WITHOUT_BLANKS
        )
    }
}
