package de.thomaskuenneth.smsrelay

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import dev.spght.encryptedprefs.EncryptedSharedPreferences
import dev.spght.encryptedprefs.MasterKey
import java.io.IOException
import java.security.GeneralSecurityException

interface SettingsRepository {
    fun read(): SmtpSettings
    fun write(settings: SmtpSettings)
}

internal const val SETTINGS_FILE_NAME = "smtp_settings"
private const val KEY_HOST = "host"
private const val KEY_PORT = "port"
private const val KEY_USERNAME = "username"
private const val KEY_PASSWORD = "password"
private const val KEY_FROM = "from"
private const val KEY_TO = "to"
private val TAG = EncryptedSettingsRepository::class.java.simpleName

private fun encryptedPreferences(context: Context): SharedPreferences = EncryptedSharedPreferences(
    context = context,
    fileName = SETTINGS_FILE_NAME,
    masterKey = MasterKey(context = context)
)

private fun startOver(context: Context, cause: Exception): SharedPreferences {
    Log.e(TAG, "the settings could not be decrypted, starting over", cause)
    context.deleteSharedPreferences(SETTINGS_FILE_NAME)
    return encryptedPreferences(context)
}

class EncryptedSettingsRepository(context: Context) : SettingsRepository {

    private val prefs: SharedPreferences = try {
        encryptedPreferences(context)
    } catch (e: GeneralSecurityException) {
        startOver(context, e)
    } catch (e: IOException) {
        startOver(context, e)
    }

    override fun read() = SmtpSettings(
        host = prefs.getString(KEY_HOST, "").orEmpty(),
        port = prefs.getString(KEY_PORT, "").orEmpty(),
        username = prefs.getString(KEY_USERNAME, "").orEmpty(),
        password = prefs.getString(KEY_PASSWORD, "").orEmpty(),
        from = prefs.getString(KEY_FROM, "").orEmpty(),
        to = prefs.getString(KEY_TO, "").orEmpty()
    )

    override fun write(settings: SmtpSettings) {
        prefs.edit {
            putString(KEY_HOST, settings.host)
            putString(KEY_PORT, settings.port)
            putString(KEY_USERNAME, settings.username)
            putString(KEY_PASSWORD, settings.password)
            putString(KEY_FROM, settings.from)
            putString(KEY_TO, settings.to)
        }
    }
}
