package com.example.otp.service;

import com.example.otp.dao.OtpCodeDao;
import com.example.otp.dao.OtpConfigDao;
import com.example.otp.exception.AppException;
import com.example.otp.model.NotificationChannel;
import com.example.otp.model.OtpCode;
import com.example.otp.model.OtpConfig;
import com.example.otp.model.OtpStatus;
import com.example.otp.model.User;
import com.example.otp.service.notification.NotificationService;
import com.example.otp.util.PasswordUtil;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;

public class OtpService {
    private final OtpConfigDao otpConfigDao;
    private final OtpCodeDao otpCodeDao;
    private final Map<NotificationChannel, NotificationService> notificationServices;
    private final SecureRandom secureRandom = new SecureRandom();

    public OtpService(OtpConfigDao otpConfigDao,
                      OtpCodeDao otpCodeDao,
                      Map<NotificationChannel, NotificationService> notificationServices) {
        this.otpConfigDao = otpConfigDao;
        this.otpCodeDao = otpCodeDao;
        this.notificationServices = notificationServices;
    }

    public void generate(User user, String operationId, NotificationChannel channel) {
        if (operationId == null || operationId.isBlank()) {
            throw new AppException(400, "operationId is required");
        }
        if (channel == null) {
            throw new AppException(400, "channel is required");
        }

        NotificationService notificationService = notificationServices.get(channel);
        if (notificationService == null) {
            throw new AppException(400, "Unsupported notification channel");
        }

        OtpConfig config = otpConfigDao.getConfig();
        String code = generateNumericCode(config.getCodeLength());
        String codeHash = PasswordUtil.hash(code);
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(config.getLifetimeSeconds());

        otpCodeDao.save(user.getId(), operationId.trim(), codeHash, expiresAt);
        notificationService.sendCode(user, operationId.trim(), code);
    }

    public boolean validate(User user, String operationId, String code) {
        if (operationId == null || operationId.isBlank() || code == null || code.isBlank()) {
            throw new AppException(400, "operationId and code are required");
        }

        OtpCode otp = otpCodeDao.findLatestActiveByUserAndOperation(user.getId(), operationId.trim())
                .orElseThrow(() -> new AppException(404, "Active OTP code not found"));

        if (otp.getExpiresAt().isBefore(LocalDateTime.now())) {
            otpCodeDao.updateStatus(otp.getId(), OtpStatus.EXPIRED);
            return false;
        }

        if (!PasswordUtil.matches(code.trim(), otp.getCodeHash())) {
            return false;
        }

        otpCodeDao.markUsed(otp.getId());
        return true;
    }

    private String generateNumericCode(int length) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < length; i++) {
            builder.append(secureRandom.nextInt(10));
        }
        return builder.toString();
    }
}
