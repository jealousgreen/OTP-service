package com.example.otp.api;

import com.example.otp.dto.LoginRequest;
import com.example.otp.dto.RegisterRequest;
import com.example.otp.exception.AppException;
import com.example.otp.service.AuthService;
import com.example.otp.service.TokenService;
import com.sun.net.httpserver.HttpExchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

public class AuthHandler extends BaseHandler {
    private static final Logger logger = LoggerFactory.getLogger(AuthHandler.class);
    private final AuthService authService;

    public AuthHandler(AuthService authService, TokenService tokenService) {
        super(tokenService);
        this.authService = authService;
    }

    @Override
    protected void doHandle(HttpExchange exchange) throws Exception {
        String path = exchange.getRequestURI().getPath();

        if (path.equals("/api/auth/register")) {
            requireMethod(exchange, "POST");
            RegisterRequest request = readBody(exchange, RegisterRequest.class);
            long userId = authService.register(request);
            logger.info("User registered: id={}, login={}", userId, request.login);
            sendJson(exchange, 201, Map.of("id", userId, "message", "User registered"));
            return;
        }

        if (path.equals("/api/auth/login")) {
            requireMethod(exchange, "POST");
            LoginRequest request = readBody(exchange, LoginRequest.class);
            TokenService.TokenResult token = authService.login(request.login, request.password);
            logger.info("User logged in: login={}", request.login);
            sendJson(exchange, 200, Map.of(
                    "token", token.token(),
                    "expiresAt", token.expiresAt().toString()
            ));
            return;
        }

        throw new AppException(404, "Endpoint not found");
    }
}
