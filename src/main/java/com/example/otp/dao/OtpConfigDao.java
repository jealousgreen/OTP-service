package com.example.otp.dao;

import com.example.otp.model.OtpConfig;
import com.example.otp.util.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class OtpConfigDao {
    public OtpConfig getConfig() {
        String sql = "SELECT code_length, lifetime_seconds FROM otp_config WHERE id = 1";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            if (rs.next()) {
                return new OtpConfig(rs.getInt("code_length"), rs.getInt("lifetime_seconds"));
            }
            throw new RuntimeException("OTP configuration not found");
        } catch (Exception e) {
            throw new RuntimeException("Failed to get OTP configuration", e);
        }
    }

    public void updateConfig(int codeLength, int lifetimeSeconds) {
        String sql = "UPDATE otp_config SET code_length = ?, lifetime_seconds = ? WHERE id = 1";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, codeLength);
            statement.setInt(2, lifetimeSeconds);
            statement.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to update OTP configuration", e);
        }
    }
}
