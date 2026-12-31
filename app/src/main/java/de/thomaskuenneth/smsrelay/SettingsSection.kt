package de.thomaskuenneth.smsrelay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.text.isDigitsOnly

@Composable
fun SettingsSection(
    uiState: SettingsUiState,
    fields: SettingsFields,
    callbacks: SettingsCallbacks,
    modifier: Modifier = Modifier
) {
    val settings = fields.settings()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = stringResource(R.string.settings_explanation),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            state = fields.host,
            label = { Text(stringResource(R.string.label_host)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            state = fields.port,
            label = { Text(stringResource(R.string.label_port)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            inputTransformation = PortInput,
            isError = settings.port.isNotEmpty() && !settings.isPortValid,
            supportingText = {
                if (settings.port.isNotEmpty() && !settings.isPortValid) {
                    Text(stringResource(R.string.error_port))
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number, imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            state = fields.username,
            label = { Text(stringResource(R.string.label_username)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedSecureTextField(
            state = fields.password,
            label = { Text(stringResource(R.string.label_password)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            state = fields.from,
            label = { Text(stringResource(R.string.label_from)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            isError = settings.from.isNotEmpty() && !settings.isFromValid,
            supportingText = {
                if (settings.from.isNotEmpty() && !settings.isFromValid) {
                    Text(stringResource(R.string.error_address))
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email, imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            state = fields.to,
            label = { Text(stringResource(R.string.label_to)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            isError = settings.to.isNotEmpty() && !settings.isToValid,
            supportingText = {
                if (settings.to.isNotEmpty() && !settings.isToValid) {
                    Text(stringResource(R.string.error_address))
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email, imeAction = ImeAction.Done
            ),
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = callbacks.onSendTestMail,
                enabled = uiState.canSendTestMail(settings),
                shapes = ButtonDefaults.shapes()
            ) {
                Text(stringResource(R.string.button_test_mail))
            }
            FilledTonalButton(
                onClick = callbacks.onContinue,
                enabled = settings.isComplete,
                shapes = ButtonDefaults.shapes()
            ) {
                Text(stringResource(R.string.button_continue))
            }
        }
        when (uiState.testMailResult) {
            TestMailResult.None -> {}
            TestMailResult.Sending -> TestMailText(R.string.test_mail_sending)
            TestMailResult.Sent -> TestMailText(R.string.test_mail_sent)
            TestMailResult.Failed -> TestMailText(R.string.test_mail_failed)
        }
    }
}

@Composable
private fun TestMailText(resId: Int) {
    Text(
        text = stringResource(resId),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
}

private val PortInput = InputTransformation.maxLengthReject(PORT_MAX_LENGTH).then {
    if (!asCharSequence().isDigitsOnly()) {
        revertAllChanges()
    }
}

data class SettingsCallbacks(
    val onSendTestMail: () -> Unit,
    val onContinue: () -> Unit
)

@Preview(showBackground = true)
@Composable
private fun SettingsSectionEmptyPreview() {
    MaterialTheme {
        SettingsSection(
            uiState = SettingsUiState(),
            fields = SettingsFields(),
            callbacks = previewCallbacks
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsSectionFilledPreview() {
    MaterialTheme {
        SettingsSection(
            uiState = SettingsUiState(),
            fields = SettingsFields(
                SmtpSettings(
                    host = "smtp.example.com",
                    port = "587",
                    username = "relay",
                    password = "secret",
                    from = "relay@example.com",
                    to = "inbox@example.com"
                )
            ),
            callbacks = previewCallbacks
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsSectionInvalidPreview() {
    MaterialTheme {
        SettingsSection(
            uiState = SettingsUiState(testMailResult = TestMailResult.Failed),
            fields = SettingsFields(SmtpSettings(port = "99999", to = "inbox")),
            callbacks = previewCallbacks
        )
    }
}

private val previewCallbacks = SettingsCallbacks({}, {})
