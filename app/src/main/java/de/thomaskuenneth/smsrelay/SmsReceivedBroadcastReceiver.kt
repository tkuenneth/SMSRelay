package de.thomaskuenneth.smsrelay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import android.provider.Telephony.Mms
import android.provider.Telephony.Sms.Intents.getMessagesFromIntent
import android.telephony.PhoneNumberUtils
import android.util.Log
import androidx.annotation.StringRes
import de.thomaskuenneth.smsrelay.SmsReceivedBroadcastReceiver.Companion.TAG
import java.io.FileNotFoundException
import java.lang.Thread.sleep
import kotlin.concurrent.thread

class SmsReceivedBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val result = goAsync()
        when (intent?.action) {
            Telephony.Sms.Intents.SMS_RECEIVED_ACTION -> context.handleSms(result, intent)
            Telephony.Sms.Intents.WAP_PUSH_RECEIVED_ACTION -> context.handleMms(result)

            else -> {
                Log.e(TAG, "unexpected action: ${intent?.action}")
                result.finish()
            }
        }
    }

    private fun Context.handleSms(result: PendingResult, intent: Intent) {
        getMessagesFromIntent(intent)?.forEach { message ->
            message.originatingAddress?.let { address ->
                inbox.add(address, orderOf(message.userData, System.nanoTime()), message.messageBody)
            }
        }
        thread {
            try {
                sleep(WAIT_FOR_FURTHER_PARTS)
                inbox.drain().forEach { (address, text) ->
                    sendEmail(
                        subject = getSubject(R.string.subject_new_message, address),
                        text = text,
                        images = emptyList()
                    )
                }
            } catch (e: InterruptedException) {
                Log.e(TAG, "handleSms()", e)
            } finally {
                result.finish()
            }
        }
    }

    private fun Context.handleMms(result: PendingResult) {
        // This is hacky; we need to find a way to connect the id from the intent with
        // the content provider
        thread {
            try {
                sleep(WAIT_FOR_FURTHER_PARTS)
                getLatestMMS { subject, text, images ->
                    sendEmail(
                        subject = subject, text = text, images = images
                    )
                }
            } catch (e: InterruptedException) {
                Log.e(TAG, "handleMms()", e)
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        val TAG: String = SmsReceivedBroadcastReceiver::class.java.simpleName

        private const val WAIT_FOR_FURTHER_PARTS = 3000L

        private val inbox = SmsInbox()
    }
}

fun Context.sendEmail(subject: String, text: String, images: List<Pair<ByteArray, String>>) {
    val settings = EncryptedSettingsRepository(this).read()
    if (settings.isComplete) {
        JavaMailMailer.send(settings, subject, text, images)
    } else {
        Log.e(TAG, "sendEmail(): the SMTP settings are incomplete")
    }
}

fun Context.getLatestMMS(callback: (String, String, List<Pair<ByteArray, String>>) -> Unit) {
    var text = getString(R.string.unknown)
    var subject = getString(R.string.unknown)
    val images = mutableListOf<Pair<ByteArray, String>>()
    contentResolver.query(
        Mms.CONTENT_URI, arrayOf(Mms._ID), null, null, Mms.Inbox.DEFAULT_SORT_ORDER
    )?.use { cursorInbox ->
        if (cursorInbox.moveToNext()) {
            val messageId = cursorInbox.getString(0)
            contentResolver.query(
                Mms.Part.CONTENT_URI,
                arrayOf(Mms.Part.MSG_ID, Mms.Part.CONTENT_TYPE, Mms.Part.TEXT),
                "${Mms.Part.MSG_ID} = ? AND ${Mms.Part.CONTENT_TYPE} = ?",
                arrayOf(messageId, "text/plain"),
                null
            )?.use { cursorPart ->
                if (cursorPart.moveToNext()) {
                    val indexText = cursorPart.getColumnIndexOrThrow(Mms.Part.TEXT)
                    text = cursorPart.getString(indexText)
                }
                contentResolver.query(
                    Mms.Addr.getAddrUriForMessage(messageId),
                    arrayOf(Mms.Addr.ADDRESS),
                    null,
                    null,
                    null
                )?.use { cursorAdr ->
                    if (cursorAdr.moveToNext()) {
                        subject = getSubject(R.string.subject_new_message, cursorAdr.getString(0))
                    }
                    contentResolver.query(
                        Mms.Part.CONTENT_URI,
                        arrayOf(Mms._ID, Mms.Part.MSG_ID, Mms.Part.CONTENT_TYPE),
                        "${Mms.Part.MSG_ID} = ? AND ${Mms.Part.CONTENT_TYPE} LIKE ?",
                        arrayOf(messageId, "image/%"),
                        null
                    )?.use { cursorPartImage ->
                        while (cursorPartImage.moveToNext()) {
                            val partId = cursorPartImage.getString(0)
                            val contentType = cursorPartImage.getString(2)
                            try {
                                contentResolver.openInputStream(
                                    Uri.withAppendedPath(
                                        Mms.Part.CONTENT_URI, partId
                                    )
                                ).use {
                                    it?.readBytes()
                                        ?.let { bytes -> images.add(Pair(bytes, contentType)) }
                                }
                            } catch (e: FileNotFoundException) {
                                Log.e(TAG, "openInputStream()", e)
                            }
                        }
                    }
                }
            }
        }
    }
    callback(subject, text, images)
}

fun Context.getSubject(@StringRes subject: Int, address: String?) = getString(
    subject,
    if (address?.isNotEmpty() == true) getName(address) else getString(R.string.unknown_sender)
)

fun Context.getName(phoneNumber: String): String {
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.NUMBER,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
    )
    val normalizedIncoming = normalizePhoneNumber(phoneNumber)
    contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI, projection, null, null, null
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            val number =
                cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
            val normalizedCurrent = normalizePhoneNumber(number)
            if (normalizedIncoming.contains(normalizedCurrent) || normalizedCurrent.contains(
                    normalizedIncoming
                )
            ) {
                return cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME))
            }
        }
    }
    return phoneNumber
}

fun normalizePhoneNumber(phoneNumber: String) =
    PhoneNumberUtils.normalizeNumber(phoneNumber).removeBlanks()

fun String.removeBlanks() = replace(" ", "")

private const val SEQUENCE_NUMBER = 5

fun orderOf(userData: ByteArray?, fallback: Long) =
    if (userData != null && userData.size > SEQUENCE_NUMBER) {
        userData[SEQUENCE_NUMBER].toLong()
    } else {
        fallback
    }
