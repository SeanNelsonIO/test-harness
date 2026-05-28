import { personaId, WireMockHarness, RuntimeStubs, Events, AwaitAssertions, PersistenceStore } from '../src/index.js';

async function run() {
  const id = personaId('bob');
  const harness = new WireMockHarness({ personaBase: '../test-harness-spec/personas' });
  await harness.usePersona('bob');

  const stub = new RuntimeStubs(harness, 'bob');
  await stub.citizenApi(id).returns(503);

  const events = new Events({ personaBase: '../test-harness-spec/personas' });
  await events.connect();
  await events.publish('bob', 'award-granted', id);
  await events.disconnect();

  const persistence = new PersistenceStore('./harness-store.db');
  persistence.record('schedules', id);

  const assertions = new AwaitAssertions();
  await assertions.consumed('award-granted', id);
  await assertions.persisted('schedules', id);

  console.log('example run complete', { id });
}

run().catch((error) => {
  console.error(error);
  process.exit(1);
});
