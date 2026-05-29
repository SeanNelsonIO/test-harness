package com.example.harness.fixtures;

import com.example.harness.TestContext;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class AssessmentFixture {

    @Builder.Default
    private String assessmentId = UUID.randomUUID().toString();

    private String claimId;

    @Builder.Default
    private String outcome = "AWARDED";

    @Builder.Default
    private String assessedAt = Instant.now().toString();

    public static AssessmentFixture defaults() {
        return AssessmentFixture.builder().build();
    }

    public static AssessmentFixture withContext(TestContext ctx, String claimId) {
        return AssessmentFixture.builder()
                .claimId(claimId)
                .build();
    }
}
