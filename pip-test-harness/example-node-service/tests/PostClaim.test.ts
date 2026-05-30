import request from 'supertest';
import { createApp } from '../src/app';
import { Pool } from 'pg';
import { createTestContext } from '@pip/js-harness';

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

  test('Test 3 (Node): POST /claim persists row with correct test_id', async () => {
    const ctx = createTestContext();

    const resp = await request(app)
      .post('/claim')
      .set(ctx.toHeaderMap())
      .set('Content-Type', 'application/json')
      .send({ claimantId: ctx.claimantId, nino: ctx.nino });

    expect(resp.status).toBe(201);
    expect(resp.body.id).toBeDefined();
    expect(resp.body.claimantId).toBe(ctx.claimantId);

    // Assert DB row
    const { rows } = await pool.query(
      'SELECT claimant_id, status, test_id FROM claims WHERE test_id = $1',
      [ctx.testId],
    );
    expect(rows).toHaveLength(1);
    expect(rows[0].claimant_id).toBe(ctx.claimantId);
    expect(rows[0].status).toBe('SUBMITTED');
    expect(rows[0].test_id).toBe(ctx.testId);

    // Teardown
    await pool.query('DELETE FROM claims WHERE test_id = $1', [ctx.testId]);
  });
});
