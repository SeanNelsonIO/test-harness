package com.example.harness.fixtures;

import com.example.harness.TestContext;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class ClaimFixture {

    @Builder.Default
    private String claimId = UUID.randomUUID().toString();

    private String claimantId;

    @Builder.Default
    private ClaimStatus status = ClaimStatus.SUBMITTED;

    @Builder.Default
    private String submittedAt = Instant.now().toString();

    private String testId;

    public static ClaimFixture defaults() {
        return ClaimFixture.builder().build();
    }

    public static ClaimFixture withContext(TestContext ctx) {
        return ClaimFixture.builder()
                .claimantId(ctx.getClaimantId())
                .testId(ctx.getTestId())
                .build();
    }
}
