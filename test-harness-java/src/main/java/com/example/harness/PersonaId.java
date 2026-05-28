package com.example.harness;

import java.util.UUID;

public final class PersonaId {
    private PersonaId() {}

    public static String id(String persona) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return persona + "_" + suffix;
    }
}
