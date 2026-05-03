package com.example.otp.service.notification;

import com.example.otp.exception.AppException;
import com.example.otp.model.User;
import com.example.otp.util.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public class TelegramNotificationService implements NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(TelegramNotificationService.class);

    private final String botToken;
    private final String telegramApiUrlTemplate;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public TelegramNotificationService() {
        Properties config = AppProperties.load("telegram.properties.example");
        this.botToken = config.getProperty("telegram.bot.token");
        this.telegramApiUrlTemplate = config.getProperty(
                "telegram.api.url",
                "https://api.telegram.org/bot%s/sendMessage"
        );
    }

    @Override
    public void sendCode(User user, String operationId, String code) {
        if (user.getTelegramChatId() == null || user.getTelegramChatId().isBlank()) {
            throw new AppException(400, "User telegramChatId is not configured");
        }
        if (botToken == null || botToken.isBlank() || "YOUR_BOT_TOKEN".equals(botToken)) {
            throw new AppException(500, "Telegram bot token is not configured");
        }

        String text = "Operation: " + operationId + "\nYour confirmation code is: " + code;
        String url = String.format(telegramApiUrlTemplate, botToken)
                + "?chat_id=" + urlEncode(user.getTelegramChatId())
                + "&text=" + urlEncode(text);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                logger.error("Telegram API error. Status code={}, body={}", response.statusCode(), response.body());
                throw new RuntimeException("Telegram API error: " + response.statusCode());
            }
            logger.info("OTP Telegram message sent to userId={} operationId={}", user.getId(), operationId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.error("Telegram sending interrupted", e);
            throw new RuntimeException("Telegram sending interrupted", e);
        } catch (IOException e) {
            logger.error("Failed to send Telegram message", e);
            throw new RuntimeException("Failed to send Telegram message", e);
        }
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
