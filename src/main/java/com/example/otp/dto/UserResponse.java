package com.example.otp.dto;

import com.example.otp.model.User;

public class UserResponse {
    public long id;
    public String login;
    public String role;
    public String email;
    public String phone;
    public String telegramChatId;
    public String createdAt;

    public static UserResponse from(User user) {
        UserResponse response = new UserResponse();
        response.id = user.getId();
        response.login = user.getLogin();
        response.role = user.getRole().name();
        response.email = user.getEmail();
        response.phone = user.getPhone();
        response.telegramChatId = user.getTelegramChatId();
        response.createdAt = user.getCreatedAt() == null ? null : user.getCreatedAt().toString();
        return response;
    }
}
