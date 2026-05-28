package com.example.harness;

public class AwaitAssertions {
    public static void consumed(String topic, String id) {
        System.out.printf("[harness] await consumed topic=%s id=%s%n", topic, id);
    }

    public static void persisted(String table, String id) {
        System.out.printf("[harness] await persisted table=%s id=%s%n", table, id);
    }
}
