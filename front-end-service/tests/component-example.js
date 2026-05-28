import { personaId, WireMockHarness, RuntimeStubs, Events, AwaitAssertions } from 'test-harness-js';

async function run() {
  const id = personaId('bob');
  const harness = new WireMockHarness({ personaBase: './personas' });
  await harness.start();
  await harness.usePersona('bob');

  const stub = new RuntimeStubs('bob');
  stub.citizenApi(id).returns(200);

  const events = new Events('./personas');
  const payload = await events.publish('bob', 'award-granted', id);
  console.log('published payload:', payload);

  await AwaitAssertions.consumed('payment-scheduled', id);
  await AwaitAssertions.persisted('schedules', id);

  console.log('front-end service component example complete', { id });
}

run().catch((error) => {
  console.error(error);
  process.exit(1);
});
