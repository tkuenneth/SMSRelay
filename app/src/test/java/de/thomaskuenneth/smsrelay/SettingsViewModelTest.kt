package de.thomaskuenneth.smsrelay

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `the stored settings reach the fields`() = runTest {
        val viewModel = viewModel(FakeSettingsRepository(completeSettings))

        assertEquals(completeSettings, viewModel.fields.settings())
    }

    @Test
    fun `complete settings open the main ui`() = runTest {
        val viewModel = viewModel(FakeSettingsRepository(completeSettings))

        assertFalse(viewModel.uiState.value.showSettings)
    }

    @Test
    fun `incomplete settings open the settings`() = runTest {
        val viewModel = viewModel(FakeSettingsRepository(completeSettings.copy(password = "")))

        assertTrue(viewModel.uiState.value.showSettings)
    }

    @Test
    fun `the user can move on to the main ui and back`() = runTest {
        val viewModel = viewModel(FakeSettingsRepository(completeSettings.copy(host = "")))

        viewModel.showMainUi()
        assertFalse(viewModel.uiState.value.showSettings)

        viewModel.showSettings()
        assertTrue(viewModel.uiState.value.showSettings)
    }

    @Test
    fun `every edit is written to the store`() = runTest {
        val repository = FakeSettingsRepository()
        val viewModel = viewModel(repository)
        viewModel.initialize()

        with(viewModel.fields) {
            host.setTextAndPlaceCursorAtEnd(completeSettings.host)
            port.setTextAndPlaceCursorAtEnd(completeSettings.port)
            username.setTextAndPlaceCursorAtEnd(completeSettings.username)
            password.setTextAndPlaceCursorAtEnd(completeSettings.password)
            from.setTextAndPlaceCursorAtEnd(completeSettings.from)
            to.setTextAndPlaceCursorAtEnd(completeSettings.to)
        }
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertEquals(completeSettings, repository.read())
    }

    @Test
    fun `nothing is stored before the view model is initialized`() = runTest {
        val repository = FakeSettingsRepository()
        val viewModel = viewModel(repository)

        viewModel.fields.host.setTextAndPlaceCursorAtEnd("smtp.example.com")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertEquals(emptyList<SmtpSettings>(), repository.written)
        assertEquals(SmtpSettings(), repository.read())
    }

    @Test
    fun `the stored settings are not written again on start`() = runTest {
        val repository = FakeSettingsRepository(completeSettings)
        viewModel(repository).initialize()

        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertEquals(emptyList<SmtpSettings>(), repository.written)
    }

    @Test
    fun `incomplete settings cannot send a test mail`() = runTest {
        val mailer = FakeMailer()
        val viewModel = viewModel(FakeSettingsRepository(completeSettings.copy(to = "")), mailer)

        viewModel.sendTestMail("subject", "text")
        advanceUntilIdle()

        assertTrue(mailer.sent.isEmpty())
        assertEquals(TestMailResult.None, viewModel.uiState.value.testMailResult)
    }

    @Test
    fun `a test mail carries the settings in the fields`() = runTest {
        val mailer = FakeMailer()
        val viewModel = viewModel(FakeSettingsRepository(completeSettings), mailer)

        viewModel.sendTestMail("subject", "text")
        advanceUntilIdle()

        assertEquals(
            listOf(SentMail(completeSettings, "subject", "text")),
            mailer.sent
        )
        assertEquals(TestMailResult.Sent, viewModel.uiState.value.testMailResult)
    }

    @Test
    fun `a test mail uses what the user has just typed`() = runTest {
        val mailer = FakeMailer()
        val viewModel = viewModel(FakeSettingsRepository(completeSettings), mailer)

        viewModel.fields.to.setTextAndPlaceCursorAtEnd("other@example.com")
        viewModel.sendTestMail("subject", "text")
        advanceUntilIdle()

        assertEquals(
            listOf(SentMail(completeSettings.copy(to = "other@example.com"), "subject", "text")),
            mailer.sent
        )
    }

    @Test
    fun `a failed test mail is reported`() = runTest {
        val viewModel =
            viewModel(FakeSettingsRepository(completeSettings), FakeMailer(result = false))

        viewModel.sendTestMail("subject", "text")
        advanceUntilIdle()

        assertEquals(TestMailResult.Failed, viewModel.uiState.value.testMailResult)
    }

    @Test
    fun `nothing is sent before the mail dispatcher runs`() = runTest {
        val mailer = FakeMailer()
        val viewModel = viewModel(FakeSettingsRepository(completeSettings), mailer)

        viewModel.sendTestMail("subject", "text")

        assertTrue(mailer.sent.isEmpty())
        assertEquals(TestMailResult.Sending, viewModel.uiState.value.testMailResult)
    }

    @Test
    fun `an edit clears an earlier test mail result`() = runTest {
        val repository = FakeSettingsRepository(completeSettings)
        val viewModel = viewModel(repository)
        viewModel.initialize()

        viewModel.sendTestMail("subject", "text")
        advanceUntilIdle()
        assertEquals(TestMailResult.Sent, viewModel.uiState.value.testMailResult)

        viewModel.fields.host.setTextAndPlaceCursorAtEnd("smtp.other.example.com")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertEquals(TestMailResult.None, viewModel.uiState.value.testMailResult)
    }

    @Test
    fun `a test mail cannot be sent twice at once`() = runTest {
        val viewModel = viewModel(FakeSettingsRepository(completeSettings))

        assertTrue(viewModel.uiState.value.canSendTestMail(completeSettings))

        viewModel.sendTestMail("subject", "text")

        assertFalse(viewModel.uiState.value.canSendTestMail(completeSettings))
    }

    private fun TestScope.viewModel(
        repository: SettingsRepository,
        mailer: Mailer = FakeMailer()
    ) = SettingsViewModel(repository, mailer, StandardTestDispatcher(testScheduler))
}
