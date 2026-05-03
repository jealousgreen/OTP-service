package com.example.otp.util;

import org.mindrot.jbcrypt.BCrypt;

public final class PasswordUtil {
    private PasswordUtil() {
    }

    public static String hash(String value) {
        return BCrypt.hashpw(value, BCrypt.gensalt(12));
    }

    public static boolean matches(String raw, String hash) {
        return raw != null && hash != null && BCrypt.checkpw(raw, hash);
    }
}
