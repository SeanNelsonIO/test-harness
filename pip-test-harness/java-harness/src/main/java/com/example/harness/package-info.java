/**
 * PIP Java Test Harness — shared library for component and integration testing.
 *
 * Key classes:
 * - TestContext / TestContextFactory: per-test identity and correlation
 * - WireMockHarness: stub HTTP dependencies via WireMock admin API
 * - DatabaseHarness: seed and teardown PostgreSQL state per test
 * - KafkaTestHarness: publish and assert Kafka messages with testId headers
 * - fixtures.*: builder classes for domain objects with sensible defaults
 */
package com.example.harness;
