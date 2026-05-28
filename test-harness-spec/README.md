# test-harness-spec

This repository contains the language-agnostic spec and shared persona conventions.

## Intent

The spec is the only versioned source of truth. It defines:

- `persona-format.md` — how persona data is structured on disk.
- `id-convention.md` — how test IDs are minted.
- `runtime-stub-schema.json` — the JSON schema for runtime stubs sent to WireMock.
- `wiremock-image.version` — the pinned WireMock image version.

## Example usage

- Java and JavaScript harness clients validate against the same schema.
- Service tests use the harness methods, not the raw WireMock, Kafka, or HTTP client APIs.
- Persona definitions are shared data, not executable code.
