package com.example.otp.service.notification;

import com.example.otp.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

public class FileNotificationService implements NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(FileNotificationService.class);
    private final Path filePath;

    public FileNotificationService() {
        this(Path.of("otp-codes.txt"));
    }

    public FileNotificationService(Path filePath) {
        this.filePath = filePath;
    }

    @Override
    public void sendCode(User user, String operationId, String code) {
        String line = String.format(
                "time=%s userId=%d login=%s operationId=%s code=%s%n",
                LocalDateTime.now(),
                user.getId(),
                user.getLogin(),
                operationId,
                code
        );
        try {
            Files.writeString(filePath, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            logger.info("OTP code saved to file for userId={} operationId={}", user.getId(), operationId);
        } catch (IOException e) {
            logger.error("Failed to write OTP code to file", e);
            throw new RuntimeException("Failed to write OTP code to file", e);
        }
    }
}
