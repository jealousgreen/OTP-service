package com.example.otp.api;

import com.example.otp.dto.OtpConfigRequest;
import com.example.otp.exception.AppException;
import com.example.otp.model.OtpConfig;
import com.example.otp.model.Role;
import com.example.otp.service.AdminService;
import com.example.otp.service.TokenService;
import com.sun.net.httpserver.HttpExchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

public class AdminHandler extends BaseHandler {
    private static final Logger logger = LoggerFactory.getLogger(AdminHandler.class);
    private final AdminService adminService;

    public AdminHandler(AdminService adminService, TokenService tokenService) {
        super(tokenService);
        this.adminService = adminService;
    }

    @Override
    protected void doHandle(HttpExchange exchange) throws Exception {
        requireRole(exchange, Role.ADMIN);
        String path = exchange.getRequestURI().getPath();

        if (path.equals("/api/admin/otp-config")) {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 200, adminService.getConfig());
                return;
            }
            requireMethod(exchange, "PUT");
            OtpConfigRequest request = readBody(exchange, OtpConfigRequest.class);
            OtpConfig updated = adminService.updateConfig(request.codeLength, request.lifetimeSeconds);
            logger.info("OTP configuration updated: codeLength={}, lifetimeSeconds={}",
                    updated.getCodeLength(), updated.getLifetimeSeconds());
            sendJson(exchange, 200, updated);
            return;
        }

        if (path.equals("/api/admin/users")) {
            requireMethod(exchange, "GET");
            sendJson(exchange, 200, Map.of("users", adminService.listUsers()));
            return;
        }

        if (path.startsWith("/api/admin/users/")) {
            requireMethod(exchange, "DELETE");
            String rawId = path.substring("/api/admin/users/".length());
            long id = parseId(rawId);
            adminService.deleteUser(id);
            logger.info("User deleted: id={}", id);
            sendJson(exchange, 200, Map.of("message", "User deleted"));
            return;
        }

        throw new AppException(404, "Endpoint not found");
    }
}
