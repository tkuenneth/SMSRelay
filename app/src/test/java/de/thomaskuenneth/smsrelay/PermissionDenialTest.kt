package de.thomaskuenneth.smsrelay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionDenialTest {

    @Test
    fun `granted permissions never open the settings`() {
        val results = mapOf(RECEIVE_SMS to true, READ_CONTACTS to true)

        assertFalse(shouldOpenAppDetails(results) { true })
        assertFalse(shouldOpenAppDetails(results) { false })
    }

    @Test
    fun `a denial the user can be asked about again stays in the app`() {
        val results = mapOf(RECEIVE_SMS to true, READ_CONTACTS to false)

        assertFalse(shouldOpenAppDetails(results) { true })
    }

    @Test
    fun `a denial that cannot be asked about again opens the settings`() {
        val results = mapOf(RECEIVE_SMS to true, READ_CONTACTS to false)

        assertTrue(shouldOpenAppDetails(results) { permission -> permission != READ_CONTACTS })
    }

    @Test
    fun `an empty result never opens the settings`() {
        assertFalse(shouldOpenAppDetails(emptyMap()) { false })
    }

    private companion object {
        const val RECEIVE_SMS = "android.permission.RECEIVE_SMS"
        const val READ_CONTACTS = "android.permission.READ_CONTACTS"
    }
}
