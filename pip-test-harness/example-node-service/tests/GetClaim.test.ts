import request from 'supertest';
import path from 'path';
import { createApp } from '../src/app';
import { Pool } from 'pg';
import { createTestContext, WireMockHarness } from '@pip/js-harness';
import { claimantIdFor } from './fixtures';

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

  test('200: stub loaded from JSON file — QA edits __stubs__/get-claim-awarded.json, not this test', async () => {
    const ctx = createTestContext();
    const claimantId = claimantIdFor(ctx);

    await wm.stubFromFile(
      path.join(__dirname, '__stubs__/get-claim-awarded.json'),
      ctx.testId,
      { claimantId },
    );

    try {
      const resp = await request(app)
        .get(`/claim/${claimantId}`)
        .set(ctx.toHeaderMap());

      expect(resp.status).toBe(200);
      expect(resp.body.claimantId).toBe(claimantId);
      expect(resp.body.status).toBe('AWARDED');
    } finally {
      await wm.teardownByTestId(ctx.testId);
    }
  });

  test('404: programmatic stub — demonstrates the inline API as an alternative', async () => {
    const ctx = createTestContext();
    const claimantId = claimantIdFor(ctx);

    await wm.stub({
      method: 'GET',
      urlPath: `/claim/${claimantId}`,
      responseStatus: 404,
      responseBody: { error: 'NOT_FOUND', message: 'Claim not found' },
      testId: ctx.testId,
    });

    try {
      const resp = await request(app)
        .get(`/claim/${claimantId}`)
        .set(ctx.toHeaderMap());

      expect(resp.status).toBe(404);
      expect(resp.body.error).toBe('NOT_FOUND');
    } finally {
      await wm.teardownByTestId(ctx.testId);
    }
  });
});
