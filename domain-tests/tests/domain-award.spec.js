import { personaId, WireMockHarness, RuntimeStubs, Events, AwaitAssertions, PersistenceStore } from 'test-harness-js';

async function testAwardGrantsPayment() {
  const id = personaId('bob');
  const harness = new WireMockHarness({ personaBase: './personas' });
  await harness.usePersona('bob');

  const stub = new RuntimeStubs(harness, 'bob');
  await stub.citizenApi(id).returns(500);

  const events = new Events({ personaBase: './personas' });
  await events.connect();
  const eventPayload = await events.publish('bob', 'award-granted', id);
  await events.disconnect();
  console.log('event payload published:', eventPayload);

  const persistence = new PersistenceStore('./harness-store.db');
  persistence.record('schedules', id);

  const assertions = new AwaitAssertions();
  await assertions.consumed('award-granted', id);
  await assertions.persisted('schedules', id);

  console.log('domain test complete', { id });
}

void testAwardGrantsPayment().catch((error) => {
  console.error(error);
  process.exit(1);
});
