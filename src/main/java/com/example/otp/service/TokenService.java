package com.example.otp.service;

import com.example.otp.dao.TokenDao;
import com.example.otp.exception.AppException;
import com.example.otp.model.User;
import com.example.otp.util.AppProperties;

import java.time.LocalDateTime;
import java.util.Properties;
import java.util.UUID;

public class TokenService {
    private final TokenDao tokenDao;
    private final long tokenTtlMinutes;

    public TokenService(TokenDao tokenDao) {
        this.tokenDao = tokenDao;
        Properties properties = AppProperties.load("application.properties");
        this.tokenTtlMinutes = Long.parseLong(properties.getProperty("token.ttl.minutes", "60"));
    }

    public TokenResult issueToken(User user) {
        String token = UUID.randomUUID().toString();
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(tokenTtlMinutes);
        tokenDao.save(user.getId(), token, expiresAt);
        return new TokenResult(token, expiresAt);
    }

    public User authenticate(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new AppException(401, "Missing Authorization header");
        }
        String token = authHeader.substring("Bearer ".length()).trim();
        if (token.isBlank()) {
            throw new AppException(401, "Empty token");
        }
        return tokenDao.findUserByValidToken(token)
                .orElseThrow(() -> new AppException(401, "Invalid or expired token"));
    }

    public record TokenResult(String token, LocalDateTime expiresAt) {
    }
}
