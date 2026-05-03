package com.example.otp.service.notification;

import com.example.otp.exception.AppException;
import com.example.otp.model.User;
import com.example.otp.util.AppProperties;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Properties;

public class EmailNotificationService implements NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(EmailNotificationService.class);

    private final String username;
    private final String password;
    private final String fromEmail;
    private final Session session;

    public EmailNotificationService() {
        Properties config = AppProperties.load("email.properties.example");
        this.username = config.getProperty("email.username");
        this.password = config.getProperty("email.password");
        this.fromEmail = config.getProperty("email.from");
        this.session = Session.getInstance(config, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });
    }

    @Override
    public void sendCode(User user, String operationId, String code) {
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new AppException(400, "User email is not configured");
        }

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromEmail));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(user.getEmail()));
            message.setSubject("Your OTP Code");
            message.setText("Operation: " + operationId + "\nYour verification code is: " + code);

            Transport.send(message);
            logger.info("OTP email sent to userId={} operationId={}", user.getId(), operationId);
        } catch (MessagingException e) {
            logger.error("Failed to send OTP email", e);
            throw new RuntimeException("Failed to send email", e);
        }
    }
}
