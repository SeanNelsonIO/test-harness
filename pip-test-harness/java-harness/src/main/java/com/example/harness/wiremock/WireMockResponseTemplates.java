package com.example.harness.wiremock;

/**
 * Pre-built JSON response bodies for common WireMock stub scenarios.
 */
public class WireMockResponseTemplates {

    private WireMockResponseTemplates() {}

    public static String claimAwarded() {
        return """
                {"status":"AWARDED","message":"Claim has been awarded"}
                """.strip();
    }

    public static String claimNotFound() {
        return """
                {"error":"NOT_FOUND","message":"Claim not found"}
                """.strip();
    }

    public static String serverError() {
        return """
                {"error":"INTERNAL_SERVER_ERROR","message":"An unexpected error occurred"}
                """.strip();
    }
}
