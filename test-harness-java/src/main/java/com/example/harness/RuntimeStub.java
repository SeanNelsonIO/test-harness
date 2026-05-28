package com.example.harness;

public class RuntimeStub {
    private final String persona;

    public RuntimeStub(String persona) {
        this.persona = persona;
    }

    public RuntimeStubResponse citizenApi(String id) {
        return new RuntimeStubResponse("GET", "/citizen/" + id);
    }

    public static class RuntimeStubResponse {
        private final String method;
        private final String path;

        RuntimeStubResponse(String method, String path) {
            this.method = method;
            this.path = path;
        }

        public void returns(int status) {
            System.out.printf("[harness] runtime stub: %s %s -> %d (persona=%s)%n", method, path, status, persona);
        }
    }
}
