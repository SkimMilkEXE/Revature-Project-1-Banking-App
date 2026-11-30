package com.revature.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

/**
 * Owns a reusable MongoDB client. Close the factory when the application exits.
 */
public final class MongoConnectionFactory implements AutoCloseable {
    private final MongoClient client;
    private final MongoDatabase database;
    private boolean closed;

    public MongoConnectionFactory() {
        Properties properties = loadProperties();
        String uri = required(properties, "db.mongo.uri");
        String databaseName = required(properties, "db.mongo.database");
        client = MongoClients.create(uri);
        database = client.getDatabase(databaseName);
    }

    public MongoDatabase getDatabase() {
        if (closed) {
            throw new IllegalStateException("MongoDB client is closed.");
        }
        return database;
    }

    public void verifyConnection() {
        getDatabase().runCommand(new Document("ping", 1));
    }

    @Override
    public void close() {
        if (!closed) {
            client.close();
            closed = true;
        }
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required setting '" + key
                    + "' in application.properties.");
        }
        return value.trim();
    }

    private static Properties loadProperties() {
        try (InputStream input = MongoConnectionFactory.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (input == null) {
                throw new IllegalStateException("application.properties not found. Copy "
                        + "src/main/resources/application.properties.example to application.properties "
                        + "and fill in your database settings.");
            }
            Properties properties = new Properties();
            properties.load(input);
            return properties;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read application.properties", e);
        }
    }
}
