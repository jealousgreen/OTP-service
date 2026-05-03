package com.example.otp.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class Database {
    private static final Properties PROPERTIES = AppProperties.load("application.properties");
    private static final String URL = PROPERTIES.getProperty("db.url");
    private static final String USER = PROPERTIES.getProperty("db.user");
    private static final String PASSWORD = PROPERTIES.getProperty("db.password");

    private Database() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
