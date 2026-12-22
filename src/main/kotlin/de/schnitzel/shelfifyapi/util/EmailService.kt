package de.schnitzel.shelfifyapi.util

import de.schnitzel.shelfifyapi.entities.ProductEntity
import de.schnitzel.shelfifyapi.entities.UserEntity
import de.schnitzel.shelfifyapi.repositories.EanMappingRepository
import jakarta.mail.internet.MimeMessage
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.javamail.JavaMailSenderImpl
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service

@Service
class EmailService (
    val eanMappingRepository: EanMappingRepository,
    @Value("\${spring.mail.host}") private val host: String,
    @Value("\${spring.mail.port}") private val port: Int,
    @Value("\${spring.mail.username}") private val username: String,
    @Value("\${spring.mail.password}") private val password: String
) {
    @Async
    fun sendVerificationEmail(email: String, code: String) {

        val html = """
            <p>Hallo,</p>
            <p>vielen Dank für deine Registrierung bei Shelfify.</p>
            <p>Bitte bestätige deine E-Mail-Adresse, indem du den folgenden Verifizierungscode in der Shelfify-App eingibst:</p>
            <p style="font-size:18px; font-weight:italic; color:#6E0C19;">$code</p>
            <p>Viele Grüße,<br/>Dein Shelfify-Team</p>
        """.trimIndent()

        sendHtmlMail(email, "Verifizierung deines Kontos", html)
    }

    fun sendInvitationEmail(email: String, code: String) {
        val html = """
            <p>Hallo,</p>
        <p>du wurdest eingeladen, eine Gemeinsame Gruppe zu nutzen.</p>
        <p>Wenn sie beitreten wollen, geben sie folgenden Einladungscode in der Shelfify-App ein:</p>
        <p style="font-size:18px; font-style:italic; color:#6E0C19;">$code</p>
        <p>Wenn Sie diese Einladung nicht angesprochen haben, sollten Sie diese E-Mail einfach ignorieren.</p>
        <p>Wenn Sie keine Einladungen von dieser Datengruppe mehr erhalten möchten, können Sie sie in der Shelfify-App unter den Gruppen-Einstellungen blockieren. Geben Sie dazu den Code oben ein und tippen Sie auf <b>Gruppe blockieren</b>.</p>
        <p>Viele Grüße,<br/>Dein Shelfify-Team</p>
        """.trimIndent()

        sendHtmlMail(email, "Einladung zu Shelfify", html)
    }

    fun sendExpirationAlert(user: UserEntity, expired: List<ProductEntity>, expiring: List<ProductEntity>) {
        val body = StringBuilder()
        val expiredMapped = eanToName(user.datagroup, expired, eanMappingRepository)
        val expiringMapped = eanToName(user.datagroup, expiring, eanMappingRepository)

        val total = expiredMapped.size + expiringMapped.size
        val subject = "Ablaufcheck: $total Abgelaufene & bald fällige Lebensmittel"

        body.append("<p>Hallo,</p>\n")

        if (expiredMapped.isNotEmpty()) {
            body.append("<p><strong>ABGELAUFENE PRODUKTE:</strong><br>\n")
            body.append("====================<br>\n")
            for ((name, menge, ablaufdatum) in expiredMapped) {
                body.append("- $name x $menge ist am $ablaufdatum<br>\n")
            }
            body.append("</p>\n")
        }

        if (expiringMapped.isNotEmpty()) {
            body.append("<p><strong>BALD ABLAUFENDE PRODUKTE:</strong><br>\n")
            body.append("========================<br>\n")
            for ((name, menge, ablaufdatum) in expiringMapped) {
                body.append("- $name x $menge ist am $ablaufdatum<br>\n")
            }
            body.append("</p>\n")
        }

        sendHtmlMail(user.email!!, subject, body.toString())
    }

    fun sendHtmlMail(to: String, subject: String, html: String) {
        try {
            val mailSender = getMailSender()
            val mimeMessage: MimeMessage = mailSender.createMimeMessage()
            val helper = MimeMessageHelper(mimeMessage, true, "UTF-8")

            helper.setFrom(username)
            helper.setTo(to)
            helper.setSubject(subject)
            helper.setText(html, true) // true = HTML

            mailSender.send(mimeMessage)
        } catch (e: Exception) {
            throw RuntimeException("Fehler beim E-Mail-Versand: ${e.message}", e)
        }
    }

    fun getMailSender(): JavaMailSenderImpl {
        val mailSender = JavaMailSenderImpl()
        mailSender.host = host
        mailSender.port = port
        mailSender.username = username
        mailSender.password = password

        val props = mailSender.javaMailProperties
        props["mail.transport.protocol"] = "smtp"
        props["mail.smtp.auth"] = "true"
        props["mail.smtp.starttls.enable"] = "true"
        props["mail.smtp.starttls.required"] = "true"
        props["mail.smtp.connectiontimeout"] = "10000"
        props["mail.smtp.timeout"] = "10000"
        props["mail.smtp.writetimeout"] = "10000"
        props["mail.debug"] = "true"

        props["mail.smtp.ssl.checkserveridentity"] = "true"

        return mailSender
    }
}