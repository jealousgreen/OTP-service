package com.example.otp.scheduler;

import com.example.otp.dao.OtpCodeDao;
import com.example.otp.dao.TokenDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class OtpExpirationScheduler {
    private static final Logger logger = LoggerFactory.getLogger(OtpExpirationScheduler.class);

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final OtpCodeDao otpCodeDao;
    private final TokenDao tokenDao;
    private final long intervalSeconds;

    public OtpExpirationScheduler(OtpCodeDao otpCodeDao, TokenDao tokenDao, long intervalSeconds) {
        this.otpCodeDao = otpCodeDao;
        this.tokenDao = tokenDao;
        this.intervalSeconds = intervalSeconds;
    }

    public void start() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                int expired = otpCodeDao.expireOldCodes();
                int deletedTokens = tokenDao.deleteExpiredTokens();
                if (expired > 0 || deletedTokens > 0) {
                    logger.info("Scheduler finished: expiredOtpCodes={}, deletedExpiredTokens={}", expired, deletedTokens);
                }
            } catch (Exception e) {
                logger.error("Scheduler failed", e);
            }
        }, 0, intervalSeconds, TimeUnit.SECONDS);
    }
}
