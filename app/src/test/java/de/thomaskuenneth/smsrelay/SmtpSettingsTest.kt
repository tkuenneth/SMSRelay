package de.thomaskuenneth.smsrelay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmtpSettingsTest {

    @Test
    fun `empty settings are incomplete`() {
        assertFalse(SmtpSettings().isComplete)
    }

    @Test
    fun `every single missing value makes the settings incomplete`() {
        assertTrue(completeSettings.isComplete)
        assertFalse(completeSettings.copy(host = " ").isComplete)
        assertFalse(completeSettings.copy(port = "").isComplete)
        assertFalse(completeSettings.copy(username = " ").isComplete)
        assertFalse(completeSettings.copy(password = "").isComplete)
        assertFalse(completeSettings.copy(from = "").isComplete)
        assertFalse(completeSettings.copy(to = "").isComplete)
    }

    @Test
    fun `the port is a number within the range of a port`() {
        assertTrue(completeSettings.copy(port = "1").isPortValid)
        assertTrue(completeSettings.copy(port = "65535").isPortValid)
        assertFalse(completeSettings.copy(port = "0").isPortValid)
        assertFalse(completeSettings.copy(port = "65536").isPortValid)
        assertFalse(completeSettings.copy(port = "587 ").isPortValid)
        assertFalse(completeSettings.copy(port = "").isPortValid)
    }

    @Test
    fun `an address needs a name, an at sign and a domain with a dot`() {
        assertTrue(completeSettings.copy(from = "relay@example.com").isFromValid)
        assertTrue(completeSettings.copy(to = "first.last@mail.example.co.uk").isToValid)
        assertFalse(completeSettings.copy(from = "relay").isFromValid)
        assertFalse(completeSettings.copy(from = "relay@example").isFromValid)
        assertFalse(completeSettings.copy(from = "@example.com").isFromValid)
        assertFalse(completeSettings.copy(from = "relay@@example.com").isFromValid)
        assertFalse(completeSettings.copy(to = "inbox@exa mple.com").isToValid)
        assertFalse(completeSettings.copy(to = "").isToValid)
    }
}
