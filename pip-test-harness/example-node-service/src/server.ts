import { createApp } from './app';
import { Pool } from 'pg';
import http from 'http';

const pool = new Pool({
  host: process.env.PGHOST ?? 'localhost',
  port: Number(process.env.PGPORT ?? 5432),
  database: process.env.PGDATABASE ?? 'claims',
  user: process.env.PGUSER ?? 'claims',
  password: process.env.PGPASSWORD ?? 'claims',
});

const app = createApp(
  process.env.DOWNSTREAM_BASE_URL ?? 'http://localhost:8089',
  pool,
);

const port = Number(process.env.PORT ?? 3000);
const server = http.createServer(app);

server.listen(port, () => {
  console.log(`Example Node service running on port ${port}`);
});

process.on('SIGTERM', () => {
  server.close(() => {
    void pool.end();
    process.exit(0);
  });
});
