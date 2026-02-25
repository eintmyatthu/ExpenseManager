const { Pool } = require('pg');

function parseBoolean(value, fallback = false) {
  if (value === undefined || value === null || value === '') return fallback;
  return ['1', 'true', 'yes', 'on'].includes(String(value).toLowerCase());
}

function createPool() {
  const hasDatabaseUrl = Boolean(process.env.DATABASE_URL);

  if (hasDatabaseUrl) {
    return new Pool({
      connectionString: process.env.DATABASE_URL,
      ssl: parseBoolean(process.env.PGSSL, false) ? { rejectUnauthorized: false } : undefined,
      max: Number(process.env.PGPOOL_MAX || 10),
      idleTimeoutMillis: Number(process.env.PG_IDLE_TIMEOUT_MS || 30000),
    });
  }

  return new Pool({
    host: process.env.PGHOST || '127.0.0.1',
    port: Number(process.env.PGPORT || 5432),
    database: process.env.PGDATABASE || 'expense_manager',
    user: process.env.PGUSER || 'postgres',
    password: process.env.PGPASSWORD || '',
    ssl: parseBoolean(process.env.PGSSL, false) ? { rejectUnauthorized: false } : undefined,
    max: Number(process.env.PGPOOL_MAX || 10),
    idleTimeoutMillis: Number(process.env.PG_IDLE_TIMEOUT_MS || 30000),
  });
}

const pool = createPool();

async function checkDatabaseConnection() {
  const q = await pool.query('SELECT NOW()::text AS now, current_database() AS db');
  return q.rows[0];
}

module.exports = {
  pool,
  checkDatabaseConnection,
};
