package com.example.harness;

public class Events {
    public static void publish(String persona, String eventType, String id) {
        System.out.printf("[harness] publishing event %s for persona=%s id=%s%n", eventType, persona, id);
    }
}
