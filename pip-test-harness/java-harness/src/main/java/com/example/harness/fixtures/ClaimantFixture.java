package com.example.harness.fixtures;

import com.example.harness.TestContext;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Builder
public class ClaimantFixture {

    @Builder.Default
    private String claimantId = "CLM-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);

    @Builder.Default
    private String nino = "AB123456C";

    @Builder.Default
    private String firstName = "Jane";

    @Builder.Default
    private String lastName = "Doe";

    @Builder.Default
    private LocalDate dateOfBirth = LocalDate.of(1985, 6, 15);

    @Builder.Default
    private int mobilityScore = 8;

    @Builder.Default
    private int dailyLivingScore = 10;

    private String testId;

    /**
     * Create a fixture with all default values and no testId.
     */
    public static ClaimantFixture defaults() {
        return ClaimantFixture.builder().build();
    }

    /**
     * Create a fixture with ID fields populated from the TestContext.
     */
    public static ClaimantFixture withContext(TestContext ctx) {
        return ClaimantFixture.builder()
                .claimantId(ctx.getClaimantId())
                .nino(ctx.getNino())
                .testId(ctx.getTestId())
                .build();
    }
}
