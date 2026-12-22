package com.suvadhari.adminapi.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.config.AppProperties;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/** Sends the verification and password-reset e-mails (HTML templates in resources/templates/mail). */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender mailSender;
    private final AppProperties properties;

    public MailService(JavaMailSender mailSender, AppProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    public void sendRegistrationCode(String to, String firstName, String roleName, String code) {
        String html = render("registration-code.html", Map.of(
                "firstName", firstName, "role", roleName, "code", code));
        send(to, "Suvadhari Health", "Verification Code: " + code + " - Suvadhari Health", html, code);
    }

    public void sendPasswordResetCode(String to, String firstName, String code) {
        String html = render("password-reset-code.html", Map.of("firstName", firstName, "code", code));
        send(to, "Suvadhari Security", "Password Reset Code: " + code + " - Suvadhari", html, code);
    }

    private void send(String to, String fromName, String subject, String html, String code) {
        if (!properties.mail().enabled()) {
            // Local development without SMTP credentials: never enable this in production.
            log.warn("MAIL_ENABLED=false - not sending '{}' to {}. Code: {}", subject.replace(code, "******"), to, code);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setFrom(properties.mail().fromAddress(), fromName);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("Sent '{}' e-mail to {}", subject.replace(code, "******"), to);
        } catch (MailException | MessagingException | UnsupportedEncodingException e) {
            log.error("Failed to send e-mail to {}", to, e);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "We couldn't send the email right now. Please try again in a moment.");
        }
    }

    private static String render(String template, Map<String, String> values) {
        String html;
        try (InputStream in = new ClassPathResource("templates/mail/" + template).getInputStream()) {
            html = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Missing mail template " + template, e);
        }
        for (Map.Entry<String, String> entry : values.entrySet()) {
            html = html.replace("{{" + entry.getKey() + "}}", HtmlUtils.htmlEscape(entry.getValue()));
        }
        return html;
    }
}
