package com.example.harness;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class TestContextFactory {

    // Position 1: exclude D, F, I, Q, U, V and BG/GB/NK/KN/NT/TN/ZZ prefixes; use safe subset
    private static final char[] P1_POOL = "ACEGHJKLMNPRSTWXY".toCharArray();
    // Position 2: exclude D, F, I, O, Q, U, V
    private static final char[] P2_POOL = "ACEGHJKLMNPRSTWXY".toCharArray();
    private static final char[] NINO_SUFFIXES = {'A', 'B', 'C', 'D'};

    public static TestContext create() {
        String testId = UUID.randomUUID().toString();
        String shortId = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String claimantId = "CLM-" + shortId;
        String nino = generateNino();
        String correlationId = UUID.randomUUID().toString();
        return new TestContext(testId, claimantId, nino, correlationId);
    }

    private static String generateNino() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        char c1 = P1_POOL[r.nextInt(P1_POOL.length)];
        char c2 = P2_POOL[r.nextInt(P2_POOL.length)];
        int digits = 100000 + r.nextInt(900000);
        char suffix = NINO_SUFFIXES[r.nextInt(NINO_SUFFIXES.length)];
        return "" + c1 + c2 + digits + suffix;
    }
}
