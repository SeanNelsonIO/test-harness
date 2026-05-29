# Java Test Harness

Shared Maven library providing test infrastructure for Spring Boot microservices.

## How to Use

Add to your `pom.xml`:
```xml
<dependency>
  <groupId>com.example</groupId>
  <artifactId>java-harness</artifactId>
  <version>1.0.0</version>
  <scope>test</scope>
</dependency>
```

Run from the monorepo root first to install: `mvn install -pl java-harness`

## Modules

### TestContext / TestContextFactory
```java
TestContext ctx = TestContextFactory.create();
Map<String, String> headers = ctx.toHeaderMap(); // X-Test-Id, X-Claimant-Id, X-Correlation-Id
```

### WireMockHarness
```java
WireMockHarness wm = new WireMockHarness(wireMockServer.baseUrl());
wm.forClaimant(ctx.getClaimantId())
  .onGet("/claim/" + ctx.getClaimantId())
  .returns(WireMockResponseTemplates.claimAwarded(), 200)
  .withTestId(ctx.getTestId())
  .register();

// In @AfterEach:
wm.teardownByTestId(ctx.getTestId());
```

### DatabaseHarness
```java
DatabaseHarness db = new DatabaseHarness(dataSource);
db.seed(ctx, List.of(ClaimantSeedRecord.forContext(ctx)));
// In @AfterEach:
db.teardown(ctx.getTestId(), "claims");
```

### KafkaTestHarness
```java
KafkaTestHarness kafka = new KafkaTestHarness(bootstrapServers);
kafka.publish("claim-events", payload, ctx);
ConsumerRecord<String, String> msg = kafka.waitForMessage("claim-events", ctx.getTestId(), Duration.ofSeconds(10));
```

### Fixture Builders
```java
ClaimantFixture claimant = ClaimantFixture.defaults();
ClaimantFixture fromCtx = ClaimantFixture.withContext(ctx);
ClaimFixture claim = ClaimFixture.builder().status(ClaimStatus.AWARDED).build();
```

## Extending Fixture Builders

Add a new fixture by creating a class with `@Builder` and a `defaults()` static method:
```java
@Getter @Builder
public class MyFixture {
    @Builder.Default private String field = "default";
    public static MyFixture defaults() { return MyFixture.builder().build(); }
    public static MyFixture withContext(TestContext ctx) {
        return MyFixture.builder().testId(ctx.getTestId()).build();
    }
}
```
