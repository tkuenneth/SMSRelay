package de.thomaskuenneth.smsrelay

import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import androidx.core.content.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@Suppress("DEPRECATION")
@RunWith(AndroidJUnit4::class)
class PhoneStateSequenceTest {

    private val appContext = InstrumentationRegistry.getInstrumentation().targetContext

    private val prefs =
        appContext.getSharedPreferences(MainActivity.TAG, Context.MODE_PRIVATE)

    private val receiver = PhoneStateBroadcastReceiver()

    @Before
    @After
    fun forgetAnyPendingCall() {
        prefs.edit { putString(KEY_INCOMING_NUMBER, "") }
    }

    @Test
    fun answeringACallLeavesNoMissedCallBehind() {
        receiver.onReceive(appContext, phoneState(TelephonyManager.EXTRA_STATE_RINGING, NUMBER))
        receiver.onReceive(appContext, phoneState(TelephonyManager.EXTRA_STATE_OFFHOOK, null))

        assertEquals("", prefs.getString(KEY_INCOMING_NUMBER, ""))
    }

    @Test
    fun theDeliveryWithoutANumberKeepsTheNumberOfTheOtherOne() {
        receiver.onReceive(appContext, phoneState(TelephonyManager.EXTRA_STATE_RINGING, NUMBER))
        receiver.onReceive(appContext, phoneState(TelephonyManager.EXTRA_STATE_RINGING, null))

        assertEquals(NUMBER, prefs.getString(KEY_INCOMING_NUMBER, ""))
    }

    private fun phoneState(state: String, number: String?) =
        Intent(TelephonyManager.ACTION_PHONE_STATE_CHANGED).apply {
            putExtra(TelephonyManager.EXTRA_STATE, state)
            number?.let { putExtra(TelephonyManager.EXTRA_INCOMING_NUMBER, it) }
        }

    private companion object {
        const val NUMBER = "+491701234567"
    }
}
