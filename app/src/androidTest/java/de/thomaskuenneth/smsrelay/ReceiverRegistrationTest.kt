package de.thomaskuenneth.smsrelay

import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import android.telephony.TelephonyManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReceiverRegistrationTest {

    private val appContext = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun theSystemFindsTheReceiverOfAnIncomingMessage() {
        assertTrue(
            receiversFor(Telephony.Sms.Intents.SMS_RECEIVED_ACTION).contains(MESSAGE_RECEIVER)
        )
    }

    @Test
    fun theSystemFindsTheReceiverOfAnIncomingMultimediaMessage() {
        assertTrue(
            receiversFor(Telephony.Sms.Intents.WAP_PUSH_RECEIVED_ACTION, WAP_PUSH_TYPE).contains(
                MESSAGE_RECEIVER
            )
        )
    }

    @Test
    fun theSystemFindsTheReceiverOfACall() {
        assertTrue(
            receiversFor(TelephonyManager.ACTION_PHONE_STATE_CHANGED).contains(CALL_RECEIVER)
        )
    }

    private fun receiversFor(action: String, type: String? = null) =
        appContext.packageManager.queryBroadcastReceivers(
            Intent(action).setPackage(appContext.packageName).setType(type),
            PackageManager.ResolveInfoFlags.of(0L)
        ).map { resolved -> resolved.activityInfo.name }

    private companion object {
        const val WAP_PUSH_TYPE = "application/vnd.wap.mms-message"
        val MESSAGE_RECEIVER: String = SmsReceivedBroadcastReceiver::class.java.name
        val CALL_RECEIVER: String = PhoneStateBroadcastReceiver::class.java.name
    }
}
