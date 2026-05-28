package com.example.harness;

import org.testcontainers.containers.WireMockContainer;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

public class WireMockHarness implements AutoCloseable {
    private static final String DEFAULT_WIREMOCK_IMAGE = "wiremock/wiremock:2.35.0";

    private final Path personaBase;
    private final WireMockContainer container;
    private final HttpClient client = HttpClient.newHttpClient();
    private final AtomicBoolean started = new AtomicBoolean(false);
    private String activePersona;

    private WireMockHarness(Path personaBase, String wireMockImage) {
        this.personaBase = personaBase.toAbsolutePath();
        DockerImageName imageName = DockerImageName.parse(wireMockImage).asCompatibleSubstituteFor("wiremock/wiremock");
        this.container = new WireMockContainer(imageName)
                .withFileSystemBind(this.personaBase.toString(), "/home/wiremock/personas");
    }

    public static WireMockHarness create(String personaBasePath) {
        return new WireMockHarness(Path.of(personaBasePath), DEFAULT_WIREMOCK_IMAGE);
    }

    public static WireMockHarness create(String personaBasePath, String wireMockImage) {
        return new WireMockHarness(Path.of(personaBasePath), wireMockImage);
    }

    public void start() {
        if (started.compareAndSet(false, true)) {
            container.start();
            System.out.println("[harness] WireMock started at " + baseUrl());
        }
    }

    public void usePersona(String personaTag) {
        if (!started.get()) {
            throw new IllegalStateException("Harness must be started before usePersona");
        }
        Path personaPath = personaBase.resolve(personaTag);
        if (!Files.isDirectory(personaPath)) {
            throw new IllegalArgumentException("Persona not found: " + personaTag);
        }
        activePersona = personaTag;
        try {
            String command = String.join(" && ",
                    "rm -rf /home/wiremock/__files /home/wiremock/mappings",
                    "cp -r /home/wiremock/personas/" + personaTag + "/__files /home/wiremock/__files",
                    "cp -r /home/wiremock/personas/" + personaTag + "/mappings /home/wiremock/mappings"
            );
            container.execInContainer("sh", "-c", command);
            resetMappings();
            System.out.println("[harness] persona loaded: " + personaTag);
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException("Failed to load persona " + personaTag, e);
        }
    }

    public String activePersona() {
        return activePersona;
    }

    public String baseUrl() {
        return String.format("http://%s:%d", container.getHost(), container.getMappedPort(8080));
    }

    public URI adminUri() {
        return URI.create(baseUrl() + "/__admin");
    }

    public void postMapping(String mappingJson) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(adminUri().resolve("/mappings"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mappingJson))
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                throw new RuntimeException("WireMock mapping registration failed: " + response.body());
            }
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException("Failed to register mapping", e);
        }
    }

    private void resetMappings() {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(adminUri().resolve("/mappings/reset"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        try {
            client.send(request, HttpResponse.BodyHandlers.discarding());
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException("Failed to reset WireMock mappings", e);
        }
    }

    @Override
    public void close() {
        if (started.get()) {
            container.stop();
        }
    }
}
