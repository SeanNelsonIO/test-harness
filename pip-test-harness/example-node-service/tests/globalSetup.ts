import { GenericContainer, StartedTestContainer } from 'testcontainers';
import { Pool } from 'pg';
import { createApp } from '../src/app';
import http from 'http';

declare global {
  // eslint-disable-next-line no-var
  var __WIREMOCK_CONTAINER__: StartedTestContainer;
  // eslint-disable-next-line no-var
  var __POSTGRES_CONTAINER__: StartedTestContainer;
  // eslint-disable-next-line no-var
  var __HTTP_SERVER__: http.Server;
  // eslint-disable-next-line no-var
  var __DB_POOL__: Pool;
  // eslint-disable-next-line no-var
  var __WIREMOCK_BASE_URL__: string;
  // eslint-disable-next-line no-var
  var __DB_CONFIG__: { host: string; port: number; database: string; user: string; password: string };
}

export default async function globalSetup(): Promise<void> {
  console.log('[globalSetup] Starting test infrastructure...');

  // Start PostgreSQL container
  const postgresContainer = await new GenericContainer('postgres:16-alpine')
    .withEnvironment({
      POSTGRES_DB: 'claims',
      POSTGRES_USER: 'claims',
      POSTGRES_PASSWORD: 'claims',
    })
    .withExposedPorts(5432)
    .start();

  const dbConfig = {
    host: postgresContainer.getHost(),
    port: postgresContainer.getMappedPort(5432),
    database: 'claims',
    user: 'claims',
    password: 'claims',
  };

  // Create schema
  const setupPool = new Pool(dbConfig);
  await setupPool.query(`
    CREATE TABLE IF NOT EXISTS claims (
      id          VARCHAR(36)  PRIMARY KEY,
      claimant_id VARCHAR(100) NOT NULL,
      status      VARCHAR(50)  NOT NULL,
      submitted_at VARCHAR(50) NOT NULL,
      test_id     VARCHAR(36)
    )
  `);
  await setupPool.end();

  // Start WireMock container
  const wireMockContainer = await new GenericContainer('wiremock/wiremock:3.5.4')
    .withExposedPorts(8080)
    .withCommand(['--port', '8080', '--verbose'])
    .start();

  const wireMockBaseUrl = `http://${wireMockContainer.getHost()}:${wireMockContainer.getMappedPort(8080)}`;

  // Start Express app
  const pool = new Pool(dbConfig);
  const app = createApp(wireMockBaseUrl, pool);
  const server = http.createServer(app);

  await new Promise<void>((resolve) => server.listen(3000, resolve));

  // Expose to tests via environment and global
  process.env.WIREMOCK_BASE_URL = wireMockBaseUrl;
  process.env.PGHOST = dbConfig.host;
  process.env.PGPORT = String(dbConfig.port);
  process.env.PGDATABASE = dbConfig.database;
  process.env.PGUSER = dbConfig.user;
  process.env.PGPASSWORD = dbConfig.password;
  process.env.APP_BASE_URL = 'http://localhost:3000';

  global.__WIREMOCK_CONTAINER__ = wireMockContainer;
  global.__POSTGRES_CONTAINER__ = postgresContainer;
  global.__HTTP_SERVER__ = server;
  global.__DB_POOL__ = pool;
  global.__WIREMOCK_BASE_URL__ = wireMockBaseUrl;
  global.__DB_CONFIG__ = dbConfig;

  console.log(`[globalSetup] WireMock: ${wireMockBaseUrl}`);
  console.log(`[globalSetup] Postgres: ${dbConfig.host}:${dbConfig.port}`);
  console.log('[globalSetup] App: http://localhost:3000');
}
