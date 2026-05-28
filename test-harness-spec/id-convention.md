# ID Convention

The harness creates unique, persona-tagged IDs for each test run.

Example IDs:

- `bob_7f3a-e1c2`
- `alice_52d9-4bfa`

Rules:

- The prefix is the persona name.
- The suffix is a unique random segment.
- This keeps tests isolated while preserving the persona routing key.

Usage in tests:

```java
String id = PersonaId.id("bob");
```

```js
const id = personaId("bob");
```
