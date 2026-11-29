package com.revature;

import com.revature.config.ConnectionFactory;

import java.sql.Connection;
import java.sql.SQLException;

public class App
{
    public static void main( String[] args )
    {
        // Temporary connection check until the console menus exist.
        try (Connection connection = ConnectionFactory.getConnection()) {
            System.out.println("Connected to PostgreSQL " + connection.getMetaData().getDatabaseProductVersion());
        } catch (SQLException e) {
            System.out.println("Could not connect to PostgreSQL: " + e.getMessage());
        }
    }
}
