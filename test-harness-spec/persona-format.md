# Persona Format

Personas are stored as disk data and mounted into WireMock or a stubbed HTTP runtime.

Directory layout:

```
personas/
  bob/
    __files/
      api/
        eligibility.json
    events/
      award-granted.json
```

- `__files/` contains request/response fixtures and static HTTP response bodies.
- `events/` contains event payloads used by the harness to publish to Kafka or message queues.
- `bob` is the persona tag. Tests refer to this tag when loading the persona.

The harness uses the persona tag to route requests and inject IDs consistently.
