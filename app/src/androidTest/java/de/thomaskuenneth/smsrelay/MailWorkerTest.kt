package de.thomaskuenneth.smsrelay

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MailWorkerTest {

    private val appContext = InstrumentationRegistry.getInstrumentation().targetContext

    private val repository = EncryptedSettingsRepository(appContext)

    private lateinit var settingsBefore: SmtpSettings

    @Before
    fun useCompleteSettings() {
        settingsBefore = repository.read()
        repository.write(COMPLETE_SETTINGS)
    }

    @After
    fun restoreSettings() {
        repository.write(settingsBefore)
    }

    @Test
    fun theMailCarriesTheTextAndTheSenderOfTheMessage() = runTest {
        val mailer = RecordingMailer()

        val result = workerFor(KIND_MESSAGE, mailer).doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(TEXT, mailer.texts.single())
        assertEquals(
            appContext.getString(R.string.subject_new_message, NUMBER), mailer.subjects.single()
        )
    }

    @Test
    fun aMissedCallIsMailedAsSuch() = runTest {
        val mailer = RecordingMailer()

        workerFor(KIND_CALL, mailer).doWork()

        assertEquals(
            appContext.getString(R.string.subject_missed_call, NUMBER), mailer.subjects.single()
        )
    }

    @Test
    fun aMailThatCouldNotBeSentIsTriedAgain() = runTest {
        val result = workerFor(KIND_MESSAGE, RecordingMailer(sends = false)).doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
    }

    @Test
    fun incompleteSettingsSendNothingAndAreNotTriedAgain() = runTest {
        repository.write(SmtpSettings())
        val mailer = RecordingMailer()

        val result = workerFor(KIND_MESSAGE, mailer).doWork()

        assertEquals(ListenableWorker.Result.failure(), result)
        assertTrue(mailer.subjects.isEmpty())
    }

    private fun workerFor(kind: String, mailer: Mailer) =
        TestListenableWorkerBuilder<MailWorker>(appContext).setInputData(
            workDataOf(KEY_KIND to kind, KEY_ADDRESS to NUMBER, KEY_TEXT to TEXT)
        ).setWorkerFactory(object : WorkerFactory() {
            override fun createWorker(
                appContext: Context, workerClassName: String, workerParameters: WorkerParameters
            ) = MailWorker(appContext, workerParameters, mailer)
        }).build()

    private class RecordingMailer(private val sends: Boolean = true) : Mailer {

        val subjects = mutableListOf<String>()

        val texts = mutableListOf<String>()

        override fun send(
            settings: SmtpSettings,
            subject: String,
            text: String,
            images: List<Pair<ByteArray, String>>
        ): Boolean {
            subjects.add(subject)
            texts.add(text)
            return sends
        }
    }

    private companion object {
        const val NUMBER = "+491709999999"
        const val TEXT = "the message that has to arrive"
        val COMPLETE_SETTINGS = SmtpSettings(
            host = "smtp.example.com",
            port = "587",
            username = "relay",
            password = "secret",
            from = "relay@example.com",
            to = "inbox@example.com"
        )
    }
}
