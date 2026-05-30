import request from 'supertest';
import { createApp } from '../src/app';
import { Pool } from 'pg';
import { createTestContext, WireMockHarness } from '@pip/js-harness';
import { claimantIdFor, claimRequestBody } from './fixtures';

async function runIsolatedScenario(
  app: ReturnType<typeof createApp>,
  pool: Pool,
  wm: WireMockHarness,
): Promise<void> {
  const ctx = createTestContext();
  const claimantId = claimantIdFor(ctx);

  // Each test has a UUID-derived claimantId, so stubs, DB rows, and Kafka events
  // are naturally scoped to this test with zero overlap against concurrent tests.
  await wm.stub({
    method: 'GET',
    urlPath: `/claim/${claimantId}`,
    responseStatus: 200,
    responseBody: { claimantId, status: 'AWARDED' },
    testId: ctx.testId,
  });

  const getResp = await request(app)
    .get(`/claim/${claimantId}`)
    .set(ctx.toHeaderMap());

  expect(getResp.status).toBe(200);
  expect(getResp.body.claimantId).toBe(claimantId);

  const postResp = await request(app)
    .post('/claim')
    .set(ctx.toHeaderMap())
    .set('Content-Type', 'application/json')
    .send(claimRequestBody(claimantId));

  expect(postResp.status).toBe(201);

  // DB: every row for this testId must reference exactly this claimantId
  const { rows } = await pool.query(
    'SELECT claimant_id FROM claims WHERE test_id = $1',
    [ctx.testId],
  );
  expect(rows.length).toBeGreaterThan(0);
  expect(rows.every((r: { claimant_id: string }) => r.claimant_id === claimantId)).toBe(true);

  await wm.teardownByTestId(ctx.testId);
  await pool.query('DELETE FROM claims WHERE test_id = $1', [ctx.testId]);
}

describe('Parallel isolation', () => {
  let pool: Pool;
  let app: ReturnType<typeof createApp>;
  let wm: WireMockHarness;

  beforeAll(() => {
    const wireMockBaseUrl = process.env.WIREMOCK_BASE_URL ?? 'http://localhost:8080';
    pool = new Pool({
      host: process.env.PGHOST,
      port: Number(process.env.PGPORT),
      database: process.env.PGDATABASE,
      user: process.env.PGUSER,
      password: process.env.PGPASSWORD,
    });
    app = createApp(wireMockBaseUrl, pool);
    wm = new WireMockHarness(wireMockBaseUrl);
  });

  afterAll(async () => {
    await pool.end();
  });

  test('scenario A — unique testId, no bleed from B', () =>
    runIsolatedScenario(app, pool, wm));

  test('scenario B — unique testId, no bleed from A', () =>
    runIsolatedScenario(app, pool, wm));
});
