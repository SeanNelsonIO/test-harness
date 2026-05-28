package com.example.harness;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

public class PersistenceHarness {
    private static final PersistenceHarness INSTANCE = new PersistenceHarness();
    private final Connection connection;
    private final Set<String> createdTables = new HashSet<>();

    private PersistenceHarness() {
        try {
            connection = DriverManager.getConnection("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize persistence database", e);
        }
    }

    public static PersistenceHarness instance() {
        return INSTANCE;
    }

    public void record(String table, String id) {
        createTableIfNeeded(table);
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO " + table + " (id) VALUES (?)")) {
            statement.setString(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to record persisted row", e);
        }
    }

    public boolean exists(String table, String id) {
        createTableIfNeeded(table);
        try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM " + table + " WHERE id = ?")) {
            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query persisted row", e);
        }
    }

    public boolean awaitRecord(String table, String id, Duration timeout) {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < deadline) {
            if (exists(table, id)) {
                return true;
            }
            try {
                Thread.sleep(250);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return false;
    }

    private void createTableIfNeeded(String table) {
        if (createdTables.contains(table)) {
            return;
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS " + table + " (id VARCHAR(255) PRIMARY KEY)");
            createdTables.add(table);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create persistence table", e);
        }
    }
}
