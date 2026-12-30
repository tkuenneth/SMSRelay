package de.thomaskuenneth.smsrelay

import android.util.Log
import java.io.ByteArrayInputStream
import java.util.Properties
import javax.activation.DataHandler
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeBodyPart
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeMultipart
import javax.mail.util.ByteArrayDataSource

interface Mailer {
    fun send(
        settings: SmtpSettings,
        subject: String,
        text: String,
        images: List<Pair<ByteArray, String>>
    ): Boolean
}

object JavaMailMailer : Mailer {

    private val TAG = JavaMailMailer::class.java.simpleName

    override fun send(
        settings: SmtpSettings,
        subject: String,
        text: String,
        images: List<Pair<ByteArray, String>>
    ): Boolean {
        val props = Properties()
        props["mail.smtp.host"] = settings.host
        props["mail.smtp.port"] = settings.port
        props["mail.smtp.auth"] = true
        props["mail.smtp.starttls.enable"] = true
        props["mail.smtp.socketFactory.class"] = "javax.net.ssl.SSLSocketFactory"
        val auth = object : Authenticator() {
            override fun getPasswordAuthentication(): PasswordAuthentication {
                return PasswordAuthentication(
                    settings.username, settings.password
                )
            }
        }
        return try {
            MimeMessage(Session.getInstance(props, auth)).run {
                setFrom(InternetAddress(settings.from))
                setRecipients(
                    Message.RecipientType.TO, InternetAddress.parse(settings.to)
                )
                setSubject(subject)
                val multipart = MimeMultipart()
                val bodyPart = MimeBodyPart()
                bodyPart.setText(text)
                multipart.addBodyPart(bodyPart)
                images.forEachIndexed { index, pair ->
                    ByteArrayInputStream(pair.first).use { stream ->
                        val messageBodyPart = MimeBodyPart()
                        val mimeType = pair.second
                        val ext = mimeType.split("/")[1]
                        messageBodyPart.setDataHandler(
                            DataHandler(
                                ByteArrayDataSource(
                                    stream, mimeType
                                )
                            )
                        )
                        messageBodyPart.fileName = "image_${1 + index}.$ext"
                        multipart.addBodyPart(messageBodyPart)
                    }
                }
                setContent(multipart)
                Transport.send(this)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "send()", e)
            false
        }
    }
}
