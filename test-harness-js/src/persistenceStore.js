import Database from 'better-sqlite3';

export class PersistenceStore {
  constructor(dbPath = './harness-store.db') {
    this.db = new Database(dbPath);
  }

  record(table, id) {
    this.db.exec(`CREATE TABLE IF NOT EXISTS ${table} (id TEXT PRIMARY KEY)`);
    const statement = this.db.prepare(`INSERT OR IGNORE INTO ${table} (id) VALUES (?)`);
    statement.run(id);
  }

  exists(table, id) {
    this.db.exec(`CREATE TABLE IF NOT EXISTS ${table} (id TEXT PRIMARY KEY)`);
    const statement = this.db.prepare(`SELECT COUNT(*) AS count FROM ${table} WHERE id = ?`);
    const row = statement.get(id);
    return row?.count > 0;
  }

  async awaitRecord(table, id, timeoutMs = 15000) {
    const deadline = Date.now() + timeoutMs;
    while (Date.now() < deadline) {
      if (this.exists(table, id)) {
        return true;
      }
      await new Promise((resolve) => setTimeout(resolve, 250));
    }
    return false;
  }
}
