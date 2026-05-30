package com.example.harness;

import java.util.UUID;

public class TestContextFactory {

    public static TestContext create() {
        return new TestContext(
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString()
        );
    }
}
