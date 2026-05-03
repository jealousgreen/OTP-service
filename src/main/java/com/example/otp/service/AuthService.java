package com.example.otp.service;

import com.example.otp.dao.UserDao;
import com.example.otp.dto.RegisterRequest;
import com.example.otp.exception.AppException;
import com.example.otp.model.Role;
import com.example.otp.model.User;
import com.example.otp.util.PasswordUtil;

public class AuthService {
    private final UserDao userDao;
    private final TokenService tokenService;

    public AuthService(UserDao userDao, TokenService tokenService) {
        this.userDao = userDao;
        this.tokenService = tokenService;
    }

    public long register(RegisterRequest request) {
        validateRegisterRequest(request);

        Role role = parseRole(request.role);
        if (role == Role.ADMIN && userDao.adminExists()) {
            throw new AppException(409, "Administrator already exists");
        }
        if (userDao.findByLogin(request.login).isPresent()) {
            throw new AppException(409, "User already exists");
        }

        String passwordHash = PasswordUtil.hash(request.password);
        return userDao.create(
                request.login.trim(),
                passwordHash,
                role,
                blankToNull(request.email),
                blankToNull(request.phone),
                blankToNull(request.telegramChatId)
        );
    }

    public TokenService.TokenResult login(String login, String password) {
        if (login == null || password == null) {
            throw new AppException(400, "Login and password are required");
        }
        User user = userDao.findByLogin(login.trim())
                .orElseThrow(() -> new AppException(401, "Invalid login or password"));

        if (!PasswordUtil.matches(password, user.getPasswordHash())) {
            throw new AppException(401, "Invalid login or password");
        }

        return tokenService.issueToken(user);
    }

    private void validateRegisterRequest(RegisterRequest request) {
        if (request == null || isBlank(request.login) || isBlank(request.password) || isBlank(request.role)) {
            throw new AppException(400, "login, password and role are required");
        }
        if (request.login.length() > 100) {
            throw new AppException(400, "Login is too long");
        }
        if (request.password.length() < 6) {
            throw new AppException(400, "Password must contain at least 6 characters");
        }
    }

    private Role parseRole(String rawRole) {
        try {
            return Role.valueOf(rawRole.trim().toUpperCase());
        } catch (Exception e) {
            throw new AppException(400, "Role must be ADMIN or USER");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
