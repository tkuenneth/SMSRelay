package de.thomaskuenneth.smsrelay

import androidx.annotation.MainThread
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val testMailResult: TestMailResult = TestMailResult.None,
    val showSettings: Boolean = true
) {
    fun canSendTestMail(settings: SmtpSettings) =
        settings.isComplete && testMailResult != TestMailResult.Sending
}

enum class TestMailResult { None, Sending, Sent, Failed }

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val mailer: Mailer,
    private val mailDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    val fields = SettingsFields(repository.read())

    private val _uiState = MutableStateFlow(
        SettingsUiState(showSettings = !fields.settings().isComplete)
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var initialized = false

    @MainThread
    fun initialize() {
        if (initialized) return
        initialized = true
        viewModelScope.launch {
            snapshotFlow { fields.settings() }.drop(1).collect { settings ->
                repository.write(settings)
                _uiState.update { it.copy(testMailResult = TestMailResult.None) }
            }
        }
    }

    fun showMainUi() {
        _uiState.update { it.copy(showSettings = false) }
    }

    fun showSettings() {
        _uiState.update { it.copy(showSettings = true) }
    }

    fun sendTestMail(subject: String, text: String) {
        val settings = fields.settings()
        if (!settings.isComplete) return
        _uiState.update { it.copy(testMailResult = TestMailResult.Sending) }
        viewModelScope.launch {
            val sent = withContext(mailDispatcher) {
                mailer.send(settings, subject, text, emptyList())
            }
            _uiState.update {
                it.copy(testMailResult = if (sent) TestMailResult.Sent else TestMailResult.Failed)
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY]) { "no application" }
                SettingsViewModel(EncryptedSettingsRepository(application), JavaMailMailer)
            }
        }
    }
}
