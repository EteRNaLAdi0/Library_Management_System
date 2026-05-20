package com.library.config;

public class AppConfig {
    public final int port;
    public final String dbUrl;
    public final String dbUser;
    public final String dbPassword;

    private AppConfig(int port, String dbUrl, String dbUser, String dbPassword) {
        this.port = port;
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
    }

    public static AppConfig load() {
        int port = intValue("APP_PORT", 8080);
        String dbUrl = value("DB_URL",
                "jdbc:mysql://localhost:3306/library_management?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        String dbUser = value("DB_USER", "root");
        String dbPassword = value("DB_PASSWORD", "");
        return new AppConfig(port, dbUrl, dbUser, dbPassword);
    }

    private static String value(String key, String fallback) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) value = System.getProperty(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static int intValue(String key, int fallback) {
        try {
            return Integer.parseInt(value(key, String.valueOf(fallback)));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
