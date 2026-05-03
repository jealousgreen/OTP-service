package com.example.otp.dao;

import com.example.otp.model.OtpCode;
import com.example.otp.model.OtpStatus;
import com.example.otp.util.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

public class OtpCodeDao {
    public long save(long userId, String operationId, String codeHash, LocalDateTime expiresAt) {
        String sql = """
                INSERT INTO otp_codes(user_id, operation_id, code_hash, expires_at)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, userId);
            statement.setString(2, operationId);
            statement.setString(3, codeHash);
            statement.setTimestamp(4, Timestamp.valueOf(expiresAt));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new RuntimeException("Failed to save OTP code");
        } catch (Exception e) {
            throw new RuntimeException("Failed to save OTP code", e);
        }
    }

    public Optional<OtpCode> findLatestActiveByUserAndOperation(long userId, String operationId) {
        String sql = """
                SELECT * FROM otp_codes
                WHERE user_id = ? AND operation_id = ? AND status = 'ACTIVE'
                ORDER BY created_at DESC
                LIMIT 1
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, operationId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapOtp(rs));
                }
                return Optional.empty();
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to find OTP code", e);
        }
    }

    public void updateStatus(long id, OtpStatus status) {
        String sql = "UPDATE otp_codes SET status = ?::otp_status WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to update OTP status", e);
        }
    }

    public void markUsed(long id) {
        String sql = "UPDATE otp_codes SET status = 'USED', used_at = now() WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to mark OTP as used", e);
        }
    }

    public int expireOldCodes() {
        String sql = """
                UPDATE otp_codes
                SET status = 'EXPIRED'
                WHERE status = 'ACTIVE' AND expires_at < now()
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            return statement.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to expire old OTP codes", e);
        }
    }

    private OtpCode mapOtp(ResultSet rs) throws Exception {
        Timestamp createdAt = rs.getTimestamp("created_at");
        Timestamp expiresAt = rs.getTimestamp("expires_at");
        Timestamp usedAt = rs.getTimestamp("used_at");
        return new OtpCode(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("operation_id"),
                rs.getString("code_hash"),
                OtpStatus.valueOf(rs.getString("status")),
                createdAt == null ? null : createdAt.toLocalDateTime(),
                expiresAt == null ? null : expiresAt.toLocalDateTime(),
                usedAt == null ? null : usedAt.toLocalDateTime()
        );
    }
}
