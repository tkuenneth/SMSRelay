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

class SmsReceivedBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Telephony.Sms.Intents.SMS_RECEIVED_ACTION -> context.handleSms(intent)
            Telephony.Sms.Intents.WAP_PUSH_RECEIVED_ACTION -> context.enqueueMmsMail()

            else -> Log.e(TAG, "unexpected action: ${intent?.action}")
        }
    }

    private fun Context.handleSms(intent: Intent) {
        val messages = getMessagesFromIntent(intent).orEmpty().filterNotNull()
        val address = messages.firstNotNullOfOrNull { message -> message.originatingAddress }
        if (address == null) {
            Log.e(TAG, "handleSms(): no originating address")
            return
        }
        enqueueMail(
            kind = KIND_MESSAGE,
            address = address,
            text = textOf(messages.map { message -> message.messageBody.orEmpty() })
        )
    }

    companion object {
        val TAG: String = SmsReceivedBroadcastReceiver::class.java.simpleName
    }
}

fun textOf(parts: List<String>) = parts.joinToString("")

fun Context.getLatestMMS(callback: (String, String, List<Pair<ByteArray, String>>) -> Unit) {
    var text = getString(R.string.unknown)
    var subject = getString(R.string.unknown)
    val images = mutableListOf<Pair<ByteArray, String>>()
    contentResolver.query(
        Mms.Inbox.CONTENT_URI, arrayOf(Mms._ID), null, null, Mms.Inbox.DEFAULT_SORT_ORDER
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
    try {
        contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI, projection, null, null, null
        )?.use { cursor ->
            val indexNumber =
                cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val indexName =
                cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val normalizedCurrent = normalizePhoneNumber(cursor.getString(indexNumber))
                if (normalizedIncoming.contains(normalizedCurrent) ||
                    normalizedCurrent.contains(normalizedIncoming)
                ) {
                    return cursor.getString(indexName)
                }
            }
        }
    } catch (e: SecurityException) {
        Log.e(TAG, "getName(): reading the contacts is not allowed", e)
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
