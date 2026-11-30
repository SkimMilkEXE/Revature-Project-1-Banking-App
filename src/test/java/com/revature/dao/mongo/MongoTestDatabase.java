package com.revature.dao.mongo;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

import java.util.UUID;

final class MongoTestDatabase implements AutoCloseable {
    private final MongoClient client;
    private final MongoDatabase database;

    private MongoTestDatabase(MongoClient client, MongoDatabase database) {
        this.client = client;
        this.database = database;
    }

    static MongoTestDatabase open() {
        String uri = System.getProperty("mongo.test.uri");
        if (uri == null || uri.isBlank()) {
            throw new IllegalStateException(
                    "Set -Dmongo.test.uri to a test MongoDB URI when enabling Mongo integration tests.");
        }
        MongoClient client = MongoClients.create(uri.trim());
        String databaseName = "banking_test_" + UUID.randomUUID().toString().replace("-", "");
        return new MongoTestDatabase(client, client.getDatabase(databaseName));
    }

    MongoDatabase getDatabase() {
        return database;
    }

    @Override
    public void close() {
        try {
            database.drop();
        } finally {
            client.close();
        }
    }
}
