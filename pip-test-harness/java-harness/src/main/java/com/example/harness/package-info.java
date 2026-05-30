/**
 * PIP Java Test Harness — shared library for component and integration testing.
 *
 * Key classes:
 * - TestContext / TestContextFactory: per-test identity (testId, correlationId)
 * - WireMockHarness: stub HTTP dependencies via WireMock admin API; supports
 *   file-based stubs (registerFromFile) and programmatic stubs (stub() builder)
 * - StubContractValidator: CI step to verify stub files match real service behaviour
 * - DatabaseHarness: seed and teardown PostgreSQL state per test
 * - KafkaTestHarness: assert Kafka messages with testId headers
 *
 * Domain-specific fixtures (claimantId, nino, etc.) belong in each service's
 * own test code, not this shared library.
 */
package com.example.harness;
