package com.example.otp.util;

import java.io.InputStream;
import java.util.Properties;

public final class AppProperties {
    private AppProperties() {
    }

    public static Properties load(String fileName) {
        try (InputStream input = AppProperties.class.getClassLoader().getResourceAsStream(fileName)) {
            if (input == null) {
                throw new IllegalStateException("Configuration file not found: " + fileName);
            }
            Properties properties = new Properties();
            properties.load(input);
            return properties;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load configuration: " + fileName, e);
        }
    }
}
