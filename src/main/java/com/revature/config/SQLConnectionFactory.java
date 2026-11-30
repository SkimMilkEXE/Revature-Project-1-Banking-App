package com.revature.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens PostgreSQL connections using the settings in application.properties.
 */
public final class SQLConnectionFactory {
    private static final String POSTGRES_SCHEMA = "Revature Banking App";

    private static Properties properties;

    private SQLConnectionFactory() {
    }

    /**
     * Opens a new connection. The caller must close it (use try-with-resources).
     */
    // shortcut: a new connection per call, no pool; fine for a console app, add HikariCP if it ever gets slow.
    public static Connection getConnection() throws SQLException {
        Properties props = properties();
        Connection connection = DriverManager.getConnection(
                props.getProperty("db.postgres.url"),
                props.getProperty("db.postgres.username"),
                props.getProperty("db.postgres.password"));
        try {
            connection.setSchema(POSTGRES_SCHEMA);
            return connection;
        } catch (SQLException e) {
            try {
                connection.close();
            } catch (SQLException closeError) {
                e.addSuppressed(closeError);
            }
            throw e;
        }
    }

    private static synchronized Properties properties() {
        if (properties == null) {
            try (InputStream in = SQLConnectionFactory.class.getClassLoader()
                    .getResourceAsStream("application.properties")) {
                if (in == null) {
                    throw new IllegalStateException("application.properties not found. Copy "
                            + "src/main/resources/application.properties.example to application.properties "
                            + "and fill in your database settings.");
                }
                Properties loaded = new Properties();
                loaded.load(in);
                properties = loaded;
            } catch (IOException e) {
                throw new UncheckedIOException("Could not read application.properties", e);
            }
        }
        return properties;
    }
}
