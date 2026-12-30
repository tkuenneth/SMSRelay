package de.thomaskuenneth.smsrelay

data class SmtpSettings(
    val host: String = "",
    val port: String = "",
    val username: String = "",
    val password: String = "",
    val from: String = "",
    val to: String = ""
) {
    val isPortValid: Boolean
        get() = port.toIntOrNull()?.let { it in PORT_RANGE } == true

    val isFromValid: Boolean
        get() = from.isValidAddress()

    val isToValid: Boolean
        get() = to.isValidAddress()

    val isComplete: Boolean
        get() = host.isNotBlank() && isPortValid && username.isNotBlank() &&
                password.isNotBlank() && isFromValid && isToValid
}

private fun String.isValidAddress() = isNotBlank() && matches(ADDRESS)

private val ADDRESS = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")

internal val PORT_RANGE = 1..65535

internal val PORT_MAX_LENGTH = PORT_RANGE.last.toString().length
