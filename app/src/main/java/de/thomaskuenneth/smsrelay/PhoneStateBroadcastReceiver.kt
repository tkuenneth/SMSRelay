package de.thomaskuenneth.smsrelay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.content.Intent
import android.telephony.TelephonyManager
import androidx.core.content.edit

const val KEY_INCOMING_NUMBER = "incomingNumber"

@Suppress("DEPRECATION")
class PhoneStateBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (TelephonyManager.ACTION_PHONE_STATE_CHANGED != intent?.action) return
        val prefs = context.getSharedPreferences(MainActivity.TAG, MODE_PRIVATE)
        val stored = prefs.getString(KEY_INCOMING_NUMBER, "").orEmpty()
        when (intent.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_RINGING -> prefs.edit {
                putString(
                    KEY_INCOMING_NUMBER, ringingNumber(
                        intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER),
                        stored,
                        context.getString(R.string.unknown)
                    )
                )
            }

            TelephonyManager.EXTRA_STATE_OFFHOOK -> prefs.edit {
                putString(KEY_INCOMING_NUMBER, "")
            }

            TelephonyManager.EXTRA_STATE_IDLE -> {
                prefs.edit { putString(KEY_INCOMING_NUMBER, "") }
                if (stored.isNotEmpty()) {
                    context.enqueueMail(kind = KIND_CALL, address = stored, text = "")
                }
            }

            else -> {}
        }
    }
}

fun ringingNumber(incoming: String?, stored: String, unknown: String) = when {
    !incoming.isNullOrEmpty() -> incoming
    stored.isNotEmpty() -> stored
    else -> unknown
}
