package com.example.otp.dao;

import com.example.otp.model.Role;
import com.example.otp.model.User;
import com.example.otp.util.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

public class TokenDao {
    public void save(long userId, String token, LocalDateTime expiresAt) {
        String sql = "INSERT INTO auth_tokens(user_id, token, expires_at) VALUES (?, ?, ?)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, token);
            statement.setTimestamp(3, Timestamp.valueOf(expiresAt));
            statement.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to save token", e);
        }
    }

    public Optional<User> findUserByValidToken(String token) {
        String sql = """
                SELECT u.*
                FROM auth_tokens t
                JOIN users u ON u.id = t.user_id
                WHERE t.token = ? AND t.expires_at > now()
                LIMIT 1
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, token);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    Timestamp createdAt = rs.getTimestamp("created_at");
                    return Optional.of(new User(
                            rs.getLong("id"),
                            rs.getString("login"),
                            rs.getString("password_hash"),
                            Role.valueOf(rs.getString("role")),
                            rs.getString("email"),
                            rs.getString("phone"),
                            rs.getString("telegram_chat_id"),
                            createdAt == null ? null : createdAt.toLocalDateTime()
                    ));
                }
                return Optional.empty();
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to find user by token", e);
        }
    }

    public int deleteExpiredTokens() {
        String sql = "DELETE FROM auth_tokens WHERE expires_at <= now()";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            return statement.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete expired tokens", e);
        }
    }
}
