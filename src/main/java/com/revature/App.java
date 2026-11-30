package com.revature;

import com.revature.config.SQLConnectionFactory;
import com.revature.config.MongoConnectionFactory;
import com.mongodb.MongoException;

import java.io.UncheckedIOException;
import java.sql.Connection;
import java.sql.SQLException;

public class App
{
    public static void main( String[] args )
    {
        // Temporary connection check until the console menus exist.
        try (Connection connection = SQLConnectionFactory.getConnection()) {
            System.out.println("Connected to PostgreSQL " + connection.getMetaData().getDatabaseProductVersion());
        } catch (SQLException e) {
            System.out.println("Could not connect to PostgreSQL: " + e.getMessage());
        }

        try (MongoConnectionFactory mongo = new MongoConnectionFactory()) {
            mongo.verifyConnection();
            System.out.println("Connected to MongoDB database " + mongo.getDatabase().getName());
        } catch (MongoException | IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            System.out.println("Could not connect to MongoDB: " + e.getMessage());
        }
    }
}
