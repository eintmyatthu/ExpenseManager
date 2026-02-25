require('dotenv').config();
const { checkDatabaseConnection, pool } = require('../db');

async function run() {
  try {
    const info = await checkDatabaseConnection();
    console.log(`Database connection OK: db=${info.db} at ${info.now}`);
    process.exit(0);
  } catch (error) {
    const reason = error?.message || error?.detail || error?.code || JSON.stringify(error);
    console.error('Database connection failed:', reason);
    if (error?.code) console.error('Postgres code:', error.code);
    if (error?.detail) console.error('Detail:', error.detail);
    if (error?.hint) console.error('Hint:', error.hint);
    process.exit(1);
  } finally {
    await pool.end().catch(() => null);
  }
}

run();
