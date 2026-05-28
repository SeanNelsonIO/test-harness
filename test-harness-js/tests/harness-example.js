import { personaId, WireMockHarness, RuntimeStubs, Events, AwaitAssertions } from '../src/index.js';

async function run() {
  const id = personaId('bob');
  const harness = new WireMockHarness({ personaBase: '../test-harness-spec/personas' });
  await harness.start();
  await harness.usePersona('bob');

  const stub = new RuntimeStubs('bob');
  stub.citizenApi(id).returns(503);

  const events = new Events('../test-harness-spec/personas');
  await events.publish('bob', 'award-granted', id);
  await AwaitAssertions.consumed('payment-scheduled', id);
  await AwaitAssertions.persisted('schedules', id);

  console.log('example run complete', { id });
}

run().catch((error) => {
  console.error(error);
  process.exit(1);
});
