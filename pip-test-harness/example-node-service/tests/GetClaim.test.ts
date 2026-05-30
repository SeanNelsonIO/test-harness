import request from 'supertest';
import { createApp } from '../src/app';
import { Pool } from 'pg';
import { createTestContext, WireMockHarness, ResponseTemplates } from '@pip/js-harness';

describe('GET /claim/:claimantId', () => {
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

  test('Test 1: WireMock 200 stub — returns mapped claim data', async () => {
    const ctx = createTestContext();

    await wm.stub({
      method: 'GET',
      urlPath: `/claim/${ctx.claimantId}`,
      responseStatus: 200,
      responseBody: ResponseTemplates.ok({
        claimantId: ctx.claimantId,
        status: 'AWARDED',
        nino: ctx.nino,
      }),
      testId: ctx.testId,
    });

    const resp = await request(app)
      .get(`/claim/${ctx.claimantId}`)
      .set(ctx.toHeaderMap());

    expect(resp.status).toBe(200);
    expect(resp.body.claimantId).toBe(ctx.claimantId);
    expect(resp.body.status).toBe('AWARDED');

    await wm.teardownByTestId(ctx.testId);
  });

  test('Test 2: WireMock 404 stub — service returns 404', async () => {
    const ctx = createTestContext();

    await wm.stub({
      method: 'GET',
      urlPath: `/claim/${ctx.claimantId}`,
      responseStatus: 404,
      responseBody: ResponseTemplates.notFound('Claim not found'),
      testId: ctx.testId,
    });

    const resp = await request(app)
      .get(`/claim/${ctx.claimantId}`)
      .set(ctx.toHeaderMap());

    expect(resp.status).toBe(404);
    expect(resp.body.error).toBe('NOT_FOUND');

    await wm.teardownByTestId(ctx.testId);
  });
});
