package com.example.otp.dao;

import com.example.otp.model.Role;
import com.example.otp.model.User;
import com.example.otp.util.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao {
    public long create(String login, String passwordHash, Role role, String email, String phone, String telegramChatId) {
        String sql = """
                INSERT INTO users(login, password_hash, role, email, phone, telegram_chat_id)
                VALUES (?, ?, ?::user_role, ?, ?, ?)
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, login);
            statement.setString(2, passwordHash);
            statement.setString(3, role.name());
            statement.setString(4, email);
            statement.setString(5, phone);
            statement.setString(6, telegramChatId);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new RuntimeException("Failed to create user");
        } catch (Exception e) {
            throw new RuntimeException("Failed to create user", e);
        }
    }

    public Optional<User> findByLogin(String login) {
        String sql = "SELECT * FROM users WHERE login = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, login);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUser(rs));
                }
                return Optional.empty();
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to find user by login", e);
        }
    }

    public Optional<User> findById(long id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUser(rs));
                }
                return Optional.empty();
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to find user by id", e);
        }
    }

    public boolean adminExists() {
        String sql = "SELECT EXISTS(SELECT 1 FROM users WHERE role = 'ADMIN')";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            rs.next();
            return rs.getBoolean(1);
        } catch (Exception e) {
            throw new RuntimeException("Failed to check admin", e);
        }
    }

    public List<User> findAllNonAdmins() {
        String sql = "SELECT * FROM users WHERE role <> 'ADMIN' ORDER BY id";
        List<User> users = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                users.add(mapUser(rs));
            }
            return users;
        } catch (Exception e) {
            throw new RuntimeException("Failed to list users", e);
        }
    }

    public boolean deleteById(long id) {
        String sql = "DELETE FROM users WHERE id = ? AND role <> 'ADMIN'";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete user", e);
        }
    }

    private User mapUser(ResultSet rs) throws Exception {
        Timestamp createdAt = rs.getTimestamp("created_at");
        return new User(
                rs.getLong("id"),
                rs.getString("login"),
                rs.getString("password_hash"),
                Role.valueOf(rs.getString("role")),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("telegram_chat_id"),
                createdAt == null ? null : createdAt.toLocalDateTime()
        );
    }
}
