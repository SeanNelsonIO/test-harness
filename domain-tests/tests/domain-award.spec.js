import { personaId, WireMockHarness, RuntimeStubs, Events, AwaitAssertions } from 'test-harness-js';

async function testAwardGrantsPayment() {
  const id = personaId('bob');
  const harness = new WireMockHarness({ personaBase: './personas' });
  await harness.start();
  await harness.usePersona('bob');

  const stub = new RuntimeStubs('bob');
  stub.citizenApi(id).returns(500);

  const events = new Events('./personas');
  const eventPayload = await events.publish('bob', 'award-granted', id);
  console.log('event payload published:', eventPayload);

  await AwaitAssertions.consumed('payment-scheduled', id);
  await AwaitAssertions.persisted('schedules', id);

  console.log('domain test complete', { id });
}

void testAwardGrantsPayment().catch((error) => {
  console.error(error);
  process.exit(1);
});
