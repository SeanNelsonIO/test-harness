package com.example.harness;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

public class WireMockHarness {
    private final Path personaBase;
    private final AtomicBoolean started = new AtomicBoolean(false);
    private String activePersona;

    private WireMockHarness(Path personaBase) {
        this.personaBase = personaBase;
    }

    public static WireMockHarness create(String personaBasePath) {
        return new WireMockHarness(Path.of(personaBasePath));
    }

    public void start() {
        if (started.compareAndSet(false, true)) {
            System.out.println("[harness] starting WireMock from " + personaBase);
        }
    }

    public void usePersona(String personaTag) {
        if (!started.get()) {
            throw new IllegalStateException("Harness must be started before usePersona");
        }
        this.activePersona = personaTag;
        System.out.println("[harness] persona loaded: " + personaTag);
    }

    public String activePersona() {
        return activePersona;
    }
}
