package com.example.otp.service;

import com.example.otp.dao.OtpConfigDao;
import com.example.otp.dao.UserDao;
import com.example.otp.dto.UserResponse;
import com.example.otp.exception.AppException;
import com.example.otp.model.OtpConfig;
import com.example.otp.model.User;

import java.util.List;

public class AdminService {
    private final UserDao userDao;
    private final OtpConfigDao otpConfigDao;

    public AdminService(UserDao userDao, OtpConfigDao otpConfigDao) {
        this.userDao = userDao;
        this.otpConfigDao = otpConfigDao;
    }

    public OtpConfig getConfig() {
        return otpConfigDao.getConfig();
    }

    public OtpConfig updateConfig(int codeLength, int lifetimeSeconds) {
        if (codeLength < 4 || codeLength > 12) {
            throw new AppException(400, "OTP code length must be between 4 and 12");
        }
        if (lifetimeSeconds < 30 || lifetimeSeconds > 86400) {
            throw new AppException(400, "OTP lifetime must be between 30 and 86400 seconds");
        }
        otpConfigDao.updateConfig(codeLength, lifetimeSeconds);
        return otpConfigDao.getConfig();
    }

    public List<UserResponse> listUsers() {
        return userDao.findAllNonAdmins().stream()
                .map(UserResponse::from)
                .toList();
    }

    public void deleteUser(long id) {
        boolean deleted = userDao.deleteById(id);
        if (!deleted) {
            throw new AppException(404, "User not found or cannot delete administrator");
        }
    }
}
