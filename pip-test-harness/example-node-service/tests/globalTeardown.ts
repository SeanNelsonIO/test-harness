import http from 'http';
import { Pool } from 'pg';
import { StartedTestContainer } from 'testcontainers';

export default async function globalTeardown(): Promise<void> {
  console.log('[globalTeardown] Stopping test infrastructure...');

  const server = global.__HTTP_SERVER__ as http.Server | undefined;
  const pool = global.__DB_POOL__ as Pool | undefined;
  const wiremock = global.__WIREMOCK_CONTAINER__ as StartedTestContainer | undefined;
  const postgres = global.__POSTGRES_CONTAINER__ as StartedTestContainer | undefined;

  if (server) {
    await new Promise<void>((resolve) => server.close(() => resolve()));
  }

  if (pool) {
    await pool.end().catch(() => undefined);
  }

  if (wiremock) {
    await wiremock.stop().catch(() => undefined);
  }

  if (postgres) {
    await postgres.stop().catch(() => undefined);
  }

  console.log('[globalTeardown] Done.');
}
