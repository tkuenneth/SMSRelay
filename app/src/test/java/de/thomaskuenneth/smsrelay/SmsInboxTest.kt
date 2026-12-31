package de.thomaskuenneth.smsrelay

import org.junit.Assert.assertEquals
import org.junit.Test

class SmsInboxTest {

    private val inbox = SmsInbox()

    @Test
    fun `one message is reported with its sender`() {
        inbox.add(SENDER, 1, "hello")

        assertEquals(listOf(SENDER to "hello"), inbox.drain())
    }

    @Test
    fun `the parts of one message are joined in the order the sender gave them`() {
        inbox.add(SENDER, 2, "second")
        inbox.add(SENDER, 1, "first")
        inbox.add(SENDER, 3, "third")

        assertEquals(listOf(SENDER to "first, second, third"), inbox.drain())
    }

    @Test
    fun `messages of different senders stay apart`() {
        inbox.add(SENDER, 1, "for you")
        inbox.add(OTHER_SENDER, 1, "and from me")

        assertEquals(
            setOf(SENDER to "for you", OTHER_SENDER to "and from me"),
            inbox.drain().toSet()
        )
    }

    @Test
    fun `what has been drained is not reported again`() {
        inbox.add(SENDER, 1, "hello")
        inbox.drain()

        assertEquals(emptyList<Pair<String, String>>(), inbox.drain())
    }

    @Test
    fun `an empty inbox reports nothing`() {
        assertEquals(emptyList<Pair<String, String>>(), inbox.drain())
    }

    @Test
    fun `a message that arrives after a drain is reported on its own`() {
        inbox.add(SENDER, 1, "first message")
        inbox.drain()

        inbox.add(SENDER, 1, "second message")

        assertEquals(listOf(SENDER to "second message"), inbox.drain())
    }

    private companion object {
        const val SENDER = "+491701234567"
        const val OTHER_SENDER = "+491709999999"
    }
}
