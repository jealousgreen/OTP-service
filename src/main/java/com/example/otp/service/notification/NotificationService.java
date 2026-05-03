package com.example.otp.service.notification;

import com.example.otp.model.User;

public interface NotificationService {
    void sendCode(User user, String operationId, String code);
}
