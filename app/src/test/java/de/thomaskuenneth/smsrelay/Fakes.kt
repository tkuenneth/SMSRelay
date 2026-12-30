package de.thomaskuenneth.smsrelay

class FakeSettingsRepository(private var stored: SmtpSettings = SmtpSettings()) :
    SettingsRepository {

    val written = mutableListOf<SmtpSettings>()

    override fun read() = stored

    override fun write(settings: SmtpSettings) {
        stored = settings
        written.add(settings)
    }
}

class FakeMailer(private val result: Boolean = true) : Mailer {

    val sent = mutableListOf<SentMail>()

    override fun send(
        settings: SmtpSettings,
        subject: String,
        text: String,
        images: List<Pair<ByteArray, String>>
    ): Boolean {
        sent.add(SentMail(settings, subject, text))
        return result
    }
}

data class SentMail(val settings: SmtpSettings, val subject: String, val text: String)

val completeSettings = SmtpSettings(
    host = "smtp.example.com",
    port = "587",
    username = "relay",
    password = "secret",
    from = "relay@example.com",
    to = "inbox@example.com"
)
