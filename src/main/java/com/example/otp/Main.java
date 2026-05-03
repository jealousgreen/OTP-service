package com.example.otp;

import com.example.otp.api.AdminHandler;
import com.example.otp.api.AuthHandler;
import com.example.otp.api.UserOtpHandler;
import com.example.otp.dao.OtpCodeDao;
import com.example.otp.dao.OtpConfigDao;
import com.example.otp.dao.TokenDao;
import com.example.otp.dao.UserDao;
import com.example.otp.model.NotificationChannel;
import com.example.otp.scheduler.OtpExpirationScheduler;
import com.example.otp.service.AdminService;
import com.example.otp.service.AuthService;
import com.example.otp.service.OtpService;
import com.example.otp.service.TokenService;
import com.example.otp.service.notification.EmailNotificationService;
import com.example.otp.service.notification.FileNotificationService;
import com.example.otp.service.notification.NotificationService;
import com.example.otp.service.notification.SmsNotificationService;
import com.example.otp.service.notification.TelegramNotificationService;
import com.example.otp.util.AppProperties;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Executors;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        Properties properties = AppProperties.load("application.properties");
        int port = Integer.parseInt(properties.getProperty("server.port", "8080"));
        long schedulerIntervalSeconds = Long.parseLong(
                properties.getProperty("scheduler.expire.interval.seconds", "60")
        );

        UserDao userDao = new UserDao();
        OtpConfigDao otpConfigDao = new OtpConfigDao();
        OtpCodeDao otpCodeDao = new OtpCodeDao();
        TokenDao tokenDao = new TokenDao();

        TokenService tokenService = new TokenService(tokenDao);
        AuthService authService = new AuthService(userDao, tokenService);
        AdminService adminService = new AdminService(userDao, otpConfigDao);

        Map<NotificationChannel, NotificationService> notificationServices = Map.of(
                NotificationChannel.EMAIL, new EmailNotificationService(),
                NotificationChannel.SMS, new SmsNotificationService(),
                NotificationChannel.TELEGRAM, new TelegramNotificationService(),
                NotificationChannel.FILE, new FileNotificationService()
        );
        OtpService otpService = new OtpService(otpConfigDao, otpCodeDao, notificationServices);

        OtpExpirationScheduler expirationScheduler = new OtpExpirationScheduler(
                otpCodeDao,
                tokenDao,
                schedulerIntervalSeconds
        );
        expirationScheduler.start();

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/auth", new AuthHandler(authService, tokenService));
        server.createContext("/api/admin", new AdminHandler(adminService, tokenService));
        server.createContext("/api/user/otp", new UserOtpHandler(otpService, tokenService));
        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();

        logger.info("OTP service started on port {}", port);
        System.out.println("OTP service started on port " + port);
    }
}
