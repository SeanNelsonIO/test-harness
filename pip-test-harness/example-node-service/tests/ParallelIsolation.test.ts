import request from 'supertest';
import { createApp } from '../src/app';
import { Pool } from 'pg';
import { createTestContext, WireMockHarness, ResponseTemplates } from '@pip/js-harness';

// Jest runs test files in parallel workers (maxWorkers config).
// Each test in this file creates its own TestContext with unique testId,
// preventing any data overlap.

async function runIsolatedScenario(
  app: ReturnType<typeof createApp>,
  pool: Pool,
  wm: WireMockHarness,
): Promise<void> {
  const ctx = createTestContext();

  // Register stub for this context's unique claimantId
  await wm.stub({
    method: 'GET',
    urlPath: `/claim/${ctx.claimantId}`,
    responseStatus: 200,
    responseBody: ResponseTemplates.ok({
      claimantId: ctx.claimantId,
      status: 'AWARDED',
    }),
    testId: ctx.testId,
  });

  // GET claim — assert correct response for this context only
  const getResp = await request(app)
    .get(`/claim/${ctx.claimantId}`)
    .set(ctx.toHeaderMap());

  expect(getResp.status).toBe(200);
  expect(getResp.body.claimantId).toBe(ctx.claimantId);

  // POST claim — assert DB isolation
  const postResp = await request(app)
    .post('/claim')
    .set(ctx.toHeaderMap())
    .set('Content-Type', 'application/json')
    .send({ claimantId: ctx.claimantId, nino: ctx.nino });

  expect(postResp.status).toBe(201);

  // Assert DB: only this testId's rows reference this claimantId
  const { rows } = await pool.query(
    'SELECT claimant_id FROM claims WHERE test_id = $1',
    [ctx.testId],
  );
  expect(rows.length).toBeGreaterThan(0);
  expect(rows.every((r: { claimant_id: string }) => r.claimant_id === ctx.claimantId)).toBe(true);

  // Teardown this test's data only
  await wm.teardownByTestId(ctx.testId);
  await pool.query('DELETE FROM claims WHERE test_id = $1', [ctx.testId]);
}

describe('Test 4: Parallel isolation', () => {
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
