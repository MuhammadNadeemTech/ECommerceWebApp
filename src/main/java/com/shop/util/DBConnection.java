package com.shop.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Gives a JDBC connection to MySQL.
 * Settings come from src/main/resources/db.properties.
 * Environment variables DB_URL, DB_USER, DB_PASSWORD (and DB_DRIVER) override the file,
 * so a real password does not have to be saved in the code.
 */
public final class DBConnection {

    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;

    // runs once, when the class is first used
    static {
        Properties props = new Properties();
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Could not read db.properties: " + e.getMessage());
        }

        URL = setting("DB_URL", props.getProperty("db.url"));
        USER = setting("DB_USER", props.getProperty("db.user"));
        PASSWORD = setting("DB_PASSWORD", props.getProperty("db.password"));
        String driver = setting("DB_DRIVER", props.getProperty("db.driver", "com.mysql.cj.jdbc.Driver"));

        try {
            // load the driver class (needed inside Tomcat web apps)
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("JDBC driver not found: " + driver);
        }
    }

    private DBConnection() {
    }

    /** Caller must close it, best with try-with-resources. */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private static String setting(String envName, String fileValue) {
        String env = System.getenv(envName);
        return (env != null && !env.isBlank()) ? env : fileValue;
    }
}
