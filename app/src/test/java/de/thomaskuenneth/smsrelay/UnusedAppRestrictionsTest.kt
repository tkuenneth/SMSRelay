package de.thomaskuenneth.smsrelay

import androidx.core.content.UnusedAppRestrictionsConstants
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnusedAppRestrictionsTest {

    @Test
    fun `the three restricted states ask the user`() {
        assertTrue(isUnusedAppRestricted(UnusedAppRestrictionsConstants.API_30_BACKPORT))
        assertTrue(isUnusedAppRestricted(UnusedAppRestrictionsConstants.API_30))
        assertTrue(isUnusedAppRestricted(UnusedAppRestrictionsConstants.API_31))
    }

    @Test
    fun `a device that does not restrict asks nothing`() {
        assertFalse(isUnusedAppRestricted(UnusedAppRestrictionsConstants.FEATURE_NOT_AVAILABLE))
    }

    @Test
    fun `settings the user has already turned off ask nothing`() {
        assertFalse(isUnusedAppRestricted(UnusedAppRestrictionsConstants.DISABLED))
    }

    @Test
    fun `a status that could not be read asks nothing`() {
        assertFalse(isUnusedAppRestricted(UnusedAppRestrictionsConstants.ERROR))
    }
}
