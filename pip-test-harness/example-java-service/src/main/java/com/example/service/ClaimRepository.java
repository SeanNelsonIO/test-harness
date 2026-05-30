package com.example.service;

import com.example.service.model.Claim;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class ClaimRepository {

    private final JdbcTemplate jdbc;

    public ClaimRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Claim save(Claim claim) {
        if (claim.getId() == null) {
            claim.setId(UUID.randomUUID().toString());
        }
        if (claim.getSubmittedAt() == null) {
            claim.setSubmittedAt(Instant.now());
        }
        jdbc.update(
                "INSERT INTO claims (id, claimant_id, status, submitted_at, test_id) " +
                        "VALUES (?, ?, ?, ?, ?)",
                claim.getId(),
                claim.getClaimantId(),
                claim.getStatus(),
                claim.getSubmittedAt().toString(),
                claim.getTestId()
        );
        return claim;
    }

    public List<Claim> findByClaimantId(String claimantId) {
        return jdbc.query(
                "SELECT id, claimant_id, status, submitted_at, test_id FROM claims WHERE claimant_id = ?",
                new ClaimRowMapper(),
                claimantId
        );
    }

    private static class ClaimRowMapper implements RowMapper<Claim> {
        @Override
        public Claim mapRow(ResultSet rs, int rowNum) throws SQLException {
            return Claim.builder()
                    .id(rs.getString("id"))
                    .claimantId(rs.getString("claimant_id"))
                    .status(rs.getString("status"))
                    .submittedAt(Instant.parse(rs.getString("submitted_at")))
                    .testId(rs.getString("test_id"))
                    .build();
        }
    }
}
