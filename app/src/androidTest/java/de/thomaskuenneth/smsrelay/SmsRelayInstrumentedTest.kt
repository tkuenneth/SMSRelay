package de.thomaskuenneth.smsrelay

import android.Manifest
import android.content.ContentProviderOperation
import android.provider.ContactsContract
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SmsRelayInstrumentedTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private val appContext = instrumentation.targetContext

    @get:Rule
    var permissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.READ_CONTACTS)

    @Before
    fun seedContact() {
        removeContact()
        val operations = arrayListOf(
            ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null).build(),
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0).withValue(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                ).withValue(
                    ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, CONTACT_NAME
                ).build(),
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0).withValue(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                ).withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, NUMBER_WITH_BLANKS)
                .withValue(
                    ContactsContract.CommonDataKinds.Phone.TYPE,
                    ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                ).build()
        )
        asShell { appContext.contentResolver.applyBatch(ContactsContract.AUTHORITY, operations) }
    }

    @After
    fun removeContact() {
        asShell {
            appContext.contentResolver.delete(
                ContactsContract.RawContacts.CONTENT_URI,
                "${ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY} = ?",
                arrayOf(CONTACT_NAME)
            )
        }
    }

    private fun <T> asShell(block: () -> T): T {
        instrumentation.uiAutomation.adoptShellPermissionIdentity(Manifest.permission.WRITE_CONTACTS)
        return try {
            block()
        } finally {
            instrumentation.uiAutomation.dropShellPermissionIdentity()
        }
    }

    @Test
    fun numberWithBlanksCanBeMatchedToName() {
        assertEquals(CONTACT_NAME, appContext.getName(NUMBER_WITH_BLANKS))
    }

    @Test
    fun numberWithoutBlanksCanBeMatchedToName() {
        assertEquals(CONTACT_NAME, appContext.getName(NUMBER_WITHOUT_BLANKS))
    }

    @Test
    fun anUnknownNumberIsReportedAsItIs() {
        assertEquals(UNKNOWN_NUMBER, appContext.getName(UNKNOWN_NUMBER))
    }

    private companion object {
        const val CONTACT_NAME = "AaSmsRelay TestContact"
        const val NUMBER_WITH_BLANKS = "+49 170 1234567"
        val NUMBER_WITHOUT_BLANKS = NUMBER_WITH_BLANKS.filterNot(Char::isWhitespace)
        const val UNKNOWN_NUMBER = "+49 160 7654321"
    }
}
