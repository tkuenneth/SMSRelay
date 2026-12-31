package de.thomaskuenneth.smsrelay

import java.util.Properties
import javax.mail.Message
import javax.mail.Session
import javax.mail.internet.MimeMultipart
import org.junit.Assert.assertEquals
import org.junit.Test

class MailMessageTest {

    private val session: Session = Session.getInstance(Properties())

    @Test
    fun `the message goes from the sender to the recipient of the settings`() {
        val message = mailMessage(session, SETTINGS, "a subject", "a text", emptyList())

        assertEquals(SETTINGS.from, message.from.single().toString())
        assertEquals(
            SETTINGS.to,
            message.getRecipients(Message.RecipientType.TO).single().toString()
        )
        assertEquals("a subject", message.subject)
    }

    @Test
    fun `the text of the message is its first part`() {
        val message = mailMessage(session, SETTINGS, "a subject", "a text", emptyList())

        val multipart = message.content as MimeMultipart
        assertEquals(1, multipart.count)
        assertEquals("a text", multipart.getBodyPart(0).content)
    }

    @Test
    fun `pictures are attached after the text and numbered from one`() {
        val message = mailMessage(
            session, SETTINGS, "a subject", "a text",
            listOf(PICTURE to "image/jpeg", PICTURE to "image/png")
        )

        val multipart = message.content as MimeMultipart
        assertEquals(3, multipart.count)
        assertEquals("image_1.jpeg", multipart.getBodyPart(1).fileName)
        assertEquals("image_2.png", multipart.getBodyPart(2).fileName)
    }

    @Test
    fun `an attached picture keeps its bytes and its type`() {
        val message = mailMessage(session, SETTINGS, "a subject", "a text", listOf(PICTURE to "image/png"))

        val part = (message.content as MimeMultipart).getBodyPart(1)
        assertEquals("image/png", part.dataHandler.contentType)
        assertEquals(PICTURE.toList(), part.inputStream.readBytes().toList())
    }

    private companion object {
        val SETTINGS = SmtpSettings(
            host = "smtp.example.com",
            port = "587",
            username = "relay",
            password = "secret",
            from = "relay@example.com",
            to = "inbox@example.com"
        )
        val PICTURE = byteArrayOf(1, 2, 3, 4, 5)
    }
}
