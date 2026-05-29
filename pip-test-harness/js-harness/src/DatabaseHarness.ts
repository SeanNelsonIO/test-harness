import { Pool, PoolConfig } from 'pg';

export interface SeedRecord {
  tableName: string;
  columns: Record<string, unknown>;
}

/**
 * Test harness for seeding and tearing down PostgreSQL state.
 * Every seeded table must have a test_id column.
 */
export class DatabaseHarness {
  private readonly pool: Pool;

  constructor(configOrPool: PoolConfig | Pool) {
    this.pool = configOrPool instanceof Pool ? configOrPool : new Pool(configOrPool);
  }

  /**
   * Insert seed records into the database.
   * The test_id is expected to already be included in columns.
   */
  async seed(records: SeedRecord[]): Promise<void> {
    const client = await this.pool.connect();
    try {
      for (const record of records) {
        const keys = Object.keys(record.columns);
        const values = Object.values(record.columns);
        const placeholders = keys.map((_, i) => `$${i + 1}`).join(', ');
        const sql = `INSERT INTO ${record.tableName} (${keys.join(', ')}) VALUES (${placeholders})`;
        await client.query(sql, values);
      }
    } finally {
      client.release();
    }
  }

  /**
   * Delete all rows with the given testId from the specified tables. Idempotent.
   */
  async teardown(testId: string, tables: string[]): Promise<void> {
    const client = await this.pool.connect();
    try {
      for (const table of tables) {
        await client.query(`DELETE FROM ${table} WHERE test_id = $1`, [testId]);
      }
    } catch {
      // Idempotent — ignore errors during teardown
    } finally {
      client.release();
    }
  }

  async end(): Promise<void> {
    await this.pool.end();
  }
}
