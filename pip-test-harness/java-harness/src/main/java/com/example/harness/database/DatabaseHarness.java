package com.example.harness.database;

import com.example.harness.TestContext;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Test harness for seeding and tearing down database state.
 * Requires every seeded table to have a test_id column.
 */
public class DatabaseHarness {

    private final DataSource dataSource;
    private final List<String> registeredTables = new ArrayList<>();

    public DatabaseHarness(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Insert seed records into the database, adding test_id to each row from the TestContext.
     */
    public void seed(TestContext ctx, List<SeedRecord> records) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            for (SeedRecord record : records) {
                Map<String, Object> cols = record.getColumns();
                // Ensure test_id is always set from context
                Map<String, Object> effectiveCols = new java.util.LinkedHashMap<>(cols);
                effectiveCols.putIfAbsent("test_id", ctx.getTestId());

                String colList = String.join(", ", effectiveCols.keySet());
                String placeholders = "?, ".repeat(effectiveCols.size())
                        .stripTrailing().replaceAll(",$", "");
                String sql = "INSERT INTO " + record.getTableName() +
                        " (" + colList + ") VALUES (" + placeholders + ")";

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    int i = 1;
                    for (Object val : effectiveCols.values()) {
                        ps.setObject(i++, val);
                    }
                    ps.executeUpdate();
                }

                if (!registeredTables.contains(record.getTableName())) {
                    registeredTables.add(record.getTableName());
                }
            }
        }
    }

    /**
     * Delete all rows seeded by this test from all previously seeded tables.
     * Idempotent — safe to call even if no rows match.
     */
    public void teardown(String testId) throws SQLException {
        teardown(testId, registeredTables.toArray(new String[0]));
    }

    /**
     * Delete rows with the given testId from the specified tables.
     * Idempotent — safe to call even if no rows match.
     */
    public void teardown(String testId, String... tables) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            for (String table : tables) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM " + table + " WHERE test_id = ?")) {
                    ps.setString(1, testId);
                    ps.executeUpdate();
                }
            }
        }
    }
}
