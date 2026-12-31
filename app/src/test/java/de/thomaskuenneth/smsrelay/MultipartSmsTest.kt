package de.thomaskuenneth.smsrelay

import org.junit.Assert.assertEquals
import org.junit.Test

class MultipartSmsTest {

    @Test
    fun `the parts of one message are joined into the text that was sent`() {
        assertEquals(FIRST_PART + SECOND_PART, textOf(listOf(FIRST_PART, SECOND_PART)))
    }

    @Test
    fun `the parts are joined in the order they arrived in`() {
        assertEquals(SECOND_PART + FIRST_PART, textOf(listOf(SECOND_PART, FIRST_PART)))
    }

    @Test
    fun `a message of one part is reported as it is`() {
        assertEquals(FIRST_PART, textOf(listOf(FIRST_PART)))
    }

    private companion object {
        const val FIRST_PART = "Please bring milk, bread and the parcel"
        const val SECOND_PART = " from the post office before six."
    }
}
