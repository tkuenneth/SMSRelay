package de.thomaskuenneth.smsrelay

import android.content.Context
import androidx.core.content.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class SettingsStoreOnDeviceTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var settingsBeforeTheTest: SmtpSettings

    @Before
    fun rememberWhatIsStored() {
        settingsBeforeTheTest = EncryptedSettingsRepository(context).read()
    }

    @After
    fun putItBack() {
        EncryptedSettingsRepository(context).write(settingsBeforeTheTest)
    }

    @Test
    fun settingsSurviveANewRepository() {
        EncryptedSettingsRepository(context).write(SETTINGS)

        assertEquals(SETTINGS, EncryptedSettingsRepository(context).read())
    }

    @Test
    fun theStoredValuesAreEncryptedOnDisk() {
        EncryptedSettingsRepository(context).write(SETTINGS)

        val file = File(File(context.applicationInfo.dataDir, "shared_prefs"), "$SETTINGS_FILE_NAME.xml")
        assertTrue("${file.absolutePath} does not exist", file.isFile)
        val content = file.readText()
        assertFalse("the password is on disk in clear text", content.contains(SETTINGS.password))
        assertFalse("the host is on disk in clear text", content.contains(SETTINGS.host))
    }

    @Test
    fun anEmptyStoreReadsAsEmptySettings() {
        EncryptedSettingsRepository(context).write(SmtpSettings())

        val read = EncryptedSettingsRepository(context).read()

        assertEquals(SmtpSettings(), read)
        assertFalse(read.isComplete)
    }

    @Test
    fun aStoreThatCannotBeDecryptedStartsOver() {
        EncryptedSettingsRepository(context).write(SETTINGS)

        context.getSharedPreferences(SETTINGS_FILE_NAME, Context.MODE_PRIVATE).edit {
            putString(KEYSET_NAME, "this is not a keyset")
        }

        val repository = EncryptedSettingsRepository(context)

        assertEquals(SmtpSettings(), repository.read())
        repository.write(SETTINGS)
        assertEquals(SETTINGS, EncryptedSettingsRepository(context).read())
    }

    private companion object {
        const val KEYSET_NAME = "__androidx_security_crypto_encrypted_prefs_key_keyset__"

        val SETTINGS = SmtpSettings(
            host = "smtp.example.com",
            port = "587",
            username = "relay",
            password = "a-password-no-one-else-uses",
            from = "relay@example.com",
            to = "inbox@example.com"
        )
    }
}
