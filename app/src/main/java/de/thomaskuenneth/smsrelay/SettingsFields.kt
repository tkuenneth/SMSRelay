package de.thomaskuenneth.smsrelay

import androidx.compose.foundation.text.input.TextFieldState

class SettingsFields(settings: SmtpSettings = SmtpSettings()) {

    val host = TextFieldState(settings.host)
    val port = TextFieldState(settings.port)
    val username = TextFieldState(settings.username)
    val password = TextFieldState(settings.password)
    val from = TextFieldState(settings.from)
    val to = TextFieldState(settings.to)

    fun settings() = SmtpSettings(
        host = host.text.toString(),
        port = port.text.toString(),
        username = username.text.toString(),
        password = password.text.toString(),
        from = from.text.toString(),
        to = to.text.toString()
    )
}
