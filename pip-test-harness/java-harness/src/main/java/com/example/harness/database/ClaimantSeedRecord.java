package com.example.harness.database;

import com.example.harness.TestContext;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Domain-specific seed record builder for the claims table.
 */
public class ClaimantSeedRecord {

    private ClaimantSeedRecord() {}

    public static SeedRecord forContext(TestContext ctx) {
        return forContext(ctx, "SUBMITTED");
    }

    public static SeedRecord forContext(TestContext ctx, String status) {
        Map<String, Object> cols = new LinkedHashMap<>();
        cols.put("id", UUID.randomUUID().toString());
        cols.put("claimant_id", ctx.getClaimantId());
        cols.put("status", status);
        cols.put("submitted_at", Instant.now().toString());
        cols.put("test_id", ctx.getTestId());
        return SeedRecord.builder()
                .tableName("claims")
                .columns(cols)
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String claimantId;
        private String status = "SUBMITTED";
        private String submittedAt = Instant.now().toString();
        private String testId;

        public Builder claimantId(String claimantId) {
            this.claimantId = claimantId;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public Builder submittedAt(String submittedAt) {
            this.submittedAt = submittedAt;
            return this;
        }

        public Builder testId(String testId) {
            this.testId = testId;
            return this;
        }

        public SeedRecord build() {
            Map<String, Object> cols = new LinkedHashMap<>();
            cols.put("id", UUID.randomUUID().toString());
            cols.put("claimant_id", claimantId);
            cols.put("status", status);
            cols.put("submitted_at", submittedAt);
            cols.put("test_id", testId);
            return SeedRecord.builder()
                    .tableName("claims")
                    .columns(cols)
                    .build();
        }
    }
}
