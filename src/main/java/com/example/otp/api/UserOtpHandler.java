package com.example.otp.api;

import com.example.otp.dto.GenerateOtpRequest;
import com.example.otp.dto.ValidateOtpRequest;
import com.example.otp.exception.AppException;
import com.example.otp.model.NotificationChannel;
import com.example.otp.model.Role;
import com.example.otp.model.User;
import com.example.otp.service.OtpService;
import com.example.otp.service.TokenService;
import com.sun.net.httpserver.HttpExchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

public class UserOtpHandler extends BaseHandler {
    private static final Logger logger = LoggerFactory.getLogger(UserOtpHandler.class);
    private final OtpService otpService;

    public UserOtpHandler(OtpService otpService, TokenService tokenService) {
        super(tokenService);
        this.otpService = otpService;
    }

    @Override
    protected void doHandle(HttpExchange exchange) throws Exception {
        User user = requireRole(exchange, Role.USER);
        String path = exchange.getRequestURI().getPath();

        if (path.equals("/api/user/otp/generate")) {
            requireMethod(exchange, "POST");
            GenerateOtpRequest request = readBody(exchange, GenerateOtpRequest.class);
            NotificationChannel channel = parseChannel(request.channel);
            otpService.generate(user, request.operationId, channel);
            logger.info("OTP generated: userId={}, operationId={}, channel={}",
                    user.getId(), request.operationId, channel);
            sendJson(exchange, 200, Map.of("message", "OTP code generated and sent"));
            return;
        }

        if (path.equals("/api/user/otp/validate")) {
            requireMethod(exchange, "POST");
            ValidateOtpRequest request = readBody(exchange, ValidateOtpRequest.class);
            boolean valid = otpService.validate(user, request.operationId, request.code);
            logger.info("OTP validation result: userId={}, operationId={}, valid={}",
                    user.getId(), request.operationId, valid);
            sendJson(exchange, 200, Map.of("valid", valid));
            return;
        }

        throw new AppException(404, "Endpoint not found");
    }

    private NotificationChannel parseChannel(String rawChannel) {
        if (rawChannel == null || rawChannel.isBlank()) {
            throw new AppException(400, "channel is required");
        }
        try {
            return NotificationChannel.valueOf(rawChannel.trim().toUpperCase());
        } catch (Exception e) {
            throw new AppException(400, "channel must be EMAIL, SMS, TELEGRAM or FILE");
        }
    }
}
