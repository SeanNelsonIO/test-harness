import request from 'supertest';
import { createApp } from '../src/app';
import { Pool } from 'pg';
import { createTestContext } from '@pip/js-harness';
import { claimantIdFor, claimRequestBody } from './fixtures';

describe('POST /claim', () => {
  let pool: Pool;
  let app: ReturnType<typeof createApp>;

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
  });

  afterAll(async () => {
    await pool.end();
  });

  test('POST /claim persists row tagged with test_id for later teardown', async () => {
    const ctx = createTestContext();
    const claimantId = claimantIdFor(ctx);

    const resp = await request(app)
      .post('/claim')
      .set(ctx.toHeaderMap())
      .set('Content-Type', 'application/json')
      .send(claimRequestBody(claimantId));

    expect(resp.status).toBe(201);
    expect(resp.body.id).toBeDefined();
    expect(resp.body.claimantId).toBe(claimantId);

    // Assert DB row was tagged with testId for isolated teardown
    const { rows } = await pool.query(
      'SELECT claimant_id, status, test_id FROM claims WHERE test_id = $1',
      [ctx.testId],
    );
    expect(rows).toHaveLength(1);
    expect(rows[0].claimant_id).toBe(claimantId);
    expect(rows[0].status).toBe('SUBMITTED');

    await pool.query('DELETE FROM claims WHERE test_id = $1', [ctx.testId]);
  });
});
