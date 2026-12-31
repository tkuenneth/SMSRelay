package de.thomaskuenneth.smsrelay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.content.Intent
import android.telephony.TelephonyManager
import androidx.core.content.edit
import kotlin.concurrent.thread

const val KEY_INCOMING_NUMBER = "incomingNumber"

@Suppress("DEPRECATION")
class PhoneStateBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (TelephonyManager.ACTION_PHONE_STATE_CHANGED != intent?.action) return
        val prefs = context.getSharedPreferences(MainActivity.TAG, MODE_PRIVATE)
        when (intent.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_RINGING -> prefs.edit {
                putString(
                    KEY_INCOMING_NUMBER,
                    ringingNumber(
                        intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER),
                        context.getString(R.string.unknown)
                    )
                )
            }

            TelephonyManager.EXTRA_STATE_IDLE -> {
                val incoming = prefs.getString(KEY_INCOMING_NUMBER, "").orEmpty()
                prefs.edit { putString(KEY_INCOMING_NUMBER, "") }
                if (incoming.isNotEmpty()) {
                    val result = goAsync()
                    thread {
                        try {
                            context.sendEmail(
                                subject = context.getSubject(
                                    R.string.subject_missed_call, incoming
                                ),
                                text = "",
                                images = emptyList()
                            )
                        } finally {
                            result.finish()
                        }
                    }
                }
            }

            else -> {}
        }
    }
}

fun ringingNumber(incoming: String?, unknown: String) =
    if (incoming.isNullOrEmpty()) unknown else incoming
