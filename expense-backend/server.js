require('dotenv').config();
const express = require('express');
const cors = require('cors');
const { pool, checkDatabaseConnection } = require('./db');

const app = express();

app.use(cors());
app.use(express.json());

const PORT = Number(process.env.PORT || 3001);
const DEFAULT_CURRENCY = 'USD';

const DEFAULT_ACCOUNTS = [
  { name: 'Checking', type: 'CHECKING', currencyCode: 'USD', colorHex: '#4CAF50', icon: 'bank' },
  { name: 'Savings', type: 'SAVINGS', currencyCode: 'USD', colorHex: '#4CAF50', icon: 'wallet' },
  { name: 'Cash', type: 'CASH', currencyCode: 'USD', colorHex: '#4CAF50', icon: 'piggy' },
  { name: 'Credit Card', type: 'CREDIT_CARD', currencyCode: 'USD', colorHex: '#4CAF50', icon: 'card' },
];

const DEFAULT_CATEGORIES = [
  { name: 'Salary', kind: 'INCOME', colorHex: '#4CAF50', icon: 'piggy' },
  { name: 'Bonus', kind: 'INCOME', colorHex: '#2E7D32', icon: 'gift' },
  { name: 'Interest', kind: 'INCOME', colorHex: '#1B5E20', icon: 'wallet' },
  { name: 'Freelance', kind: 'INCOME', colorHex: '#66BB6A', icon: 'work' },
  { name: 'Gift', kind: 'INCOME', colorHex: '#43A047', icon: 'gift' },
  { name: 'Food', kind: 'EXPENSE', colorHex: '#9C27B0', icon: 'food' },
  { name: 'Shopping', kind: 'EXPENSE', colorHex: '#2962FF', icon: 'cart' },
  { name: 'Utilities', kind: 'EXPENSE', colorHex: '#304FFE', icon: 'bill' },
  { name: 'Transportation', kind: 'EXPENSE', colorHex: '#FF7043', icon: 'car' },
  { name: 'Health', kind: 'EXPENSE', colorHex: '#5E35B1', icon: 'health' },
];

async function ensureSchema() {
  await pool.query(`
    CREATE TABLE IF NOT EXISTS app_user (
      user_id BIGSERIAL PRIMARY KEY,
      name TEXT NOT NULL,
      email TEXT NOT NULL UNIQUE,
      password TEXT NOT NULL,
      preferred_currency CHAR(3) NOT NULL DEFAULT 'USD',
      avatar_base64 TEXT,
      avatar_mime_type TEXT,
      created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    );
  `);
  await pool.query(`
    ALTER TABLE app_user
    ADD COLUMN IF NOT EXISTS preferred_currency CHAR(3) NOT NULL DEFAULT 'USD';
  `);
  await pool.query(`
    ALTER TABLE app_user
    ADD COLUMN IF NOT EXISTS avatar_base64 TEXT;
  `);
  await pool.query(`
    ALTER TABLE app_user
    ADD COLUMN IF NOT EXISTS avatar_mime_type TEXT;
  `);

  await pool.query(`
    CREATE TABLE IF NOT EXISTS account (
      account_id BIGSERIAL PRIMARY KEY,
      user_id BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
      name TEXT NOT NULL,
      type TEXT NOT NULL CHECK (type IN ('CHECKING', 'SAVINGS', 'CASH', 'CREDIT_CARD', 'BANK_ACCOUNT', 'CUSTOM')),
      currency_code CHAR(3) NOT NULL DEFAULT 'USD',
      opening_balance NUMERIC(12,2) NOT NULL DEFAULT 0,
      color_hex TEXT,
      icon TEXT,
      is_active BOOLEAN NOT NULL DEFAULT TRUE,
      created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
      UNIQUE (user_id, name)
    );
  `);
  await pool.query(`
    ALTER TABLE account
    ADD COLUMN IF NOT EXISTS color_hex TEXT;
  `);
  await pool.query(`
    ALTER TABLE account
    ADD COLUMN IF NOT EXISTS icon TEXT;
  `);

  await pool.query(`
    CREATE TABLE IF NOT EXISTS category (
      category_id BIGSERIAL PRIMARY KEY,
      user_id BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
      name TEXT NOT NULL,
      kind TEXT NOT NULL CHECK (kind IN ('INCOME', 'EXPENSE')),
      color_hex TEXT,
      icon TEXT,
      created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
      UNIQUE (user_id, kind, name)
    );
  `);

  await pool.query(`
    CREATE TABLE IF NOT EXISTS transaction_item (
      transaction_id BIGSERIAL PRIMARY KEY,
      user_id BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
      account_id BIGINT REFERENCES account(account_id) ON DELETE SET NULL,
      to_account_id BIGINT REFERENCES account(account_id) ON DELETE SET NULL,
      amount NUMERIC(12,2) NOT NULL CHECK (amount > 0),
      type TEXT NOT NULL,
      category TEXT NOT NULL,
      transaction_date DATE NOT NULL,
      transaction_time TIME,
      currency_code CHAR(3) NOT NULL DEFAULT 'USD',
      note TEXT,
      created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    );
  `);
  await pool.query(`
    ALTER TABLE transaction_item
    ADD COLUMN IF NOT EXISTS account_id BIGINT REFERENCES account(account_id) ON DELETE SET NULL;
  `);
  await pool.query(`
    ALTER TABLE transaction_item
    ADD COLUMN IF NOT EXISTS to_account_id BIGINT REFERENCES account(account_id) ON DELETE SET NULL;
  `);
  await pool.query(`
    ALTER TABLE transaction_item
    ADD COLUMN IF NOT EXISTS transaction_time TIME;
  `);
  await pool.query(`
    ALTER TABLE transaction_item
    ADD COLUMN IF NOT EXISTS currency_code CHAR(3) NOT NULL DEFAULT 'USD';
  `);

  await pool.query(`ALTER TABLE transaction_item DROP CONSTRAINT IF EXISTS transaction_item_type_check;`);
  await pool.query(`
    ALTER TABLE transaction_item
    ADD CONSTRAINT transaction_item_type_check
    CHECK (type IN ('INCOME', 'EXPENSE', 'TRANSFER'));
  `).catch(() => null);
  await pool.query(`ALTER TABLE account DROP CONSTRAINT IF EXISTS account_type_check;`);
  await pool.query(`
    ALTER TABLE account
    ADD CONSTRAINT account_type_check
    CHECK (type IN ('CHECKING', 'SAVINGS', 'CASH', 'CREDIT_CARD', 'BANK_ACCOUNT', 'CUSTOM'));
  `).catch(() => null);

  await pool.query(`
    CREATE TABLE IF NOT EXISTS budget (
      budget_id BIGSERIAL PRIMARY KEY,
      user_id BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
      month DATE NOT NULL,
      category TEXT,
      account_id BIGINT REFERENCES account(account_id) ON DELETE SET NULL,
      amount_limit NUMERIC(12,2) NOT NULL CHECK (amount_limit >= 0),
      created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
      updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
      UNIQUE (user_id, month, category, account_id)
    );
  `);

  await pool.query(`
    CREATE INDEX IF NOT EXISTS idx_transaction_user_date
    ON transaction_item(user_id, transaction_date DESC);
  `);

  await pool.query(`
    CREATE INDEX IF NOT EXISTS idx_transaction_filters
    ON transaction_item(user_id, type, account_id, category, transaction_date DESC);
  `);
}

function getUserIdFromToken(req) {
  const auth = req.headers.authorization || '';
  const match = auth.match(/^Bearer\s+dev-token-(\d+)$/i);
  if (match) return Number(match[1]);
  return null;
}

async function resolveUserId(req) {
  const fromToken = getUserIdFromToken(req);
  if (fromToken) return fromToken;
  const fallback = await pool.query('SELECT user_id FROM app_user ORDER BY user_id ASC LIMIT 1');
  return fallback.rows[0]?.user_id || null;
}

function parseMonthBounds(month) {
  if (!month || !/^\d{4}-\d{2}$/.test(month)) return null;
  const start = `${month}-01`;
  return { month, start };
}

function normalizeCurrency(value) {
  const normalized = String(value || DEFAULT_CURRENCY).toUpperCase();
  return /^[A-Z]{3}$/.test(normalized) ? normalized : DEFAULT_CURRENCY;
}

function normalizeType(value) {
  return String(value || '').toUpperCase();
}

function parseDateTime(dateValue, timeValue) {
  const date = String(dateValue || '').trim();
  if (!date.match(/^\d{4}-\d{2}-\d{2}$/)) return null;
  let time = null;
  if (timeValue !== undefined && timeValue !== null && String(timeValue).trim() !== '') {
    time = String(timeValue).trim();
    if (!time.match(/^\d{2}:\d{2}(:\d{2})?$/)) return null;
  }
  return { date, time };
}

async function ensureDefaultData(userId) {
  const userPreferredCurrency = await pool.query(
    `SELECT preferred_currency
     FROM app_user
     WHERE user_id = $1
     LIMIT 1`,
    [userId],
  );
  const preferredCurrency = normalizeCurrency(userPreferredCurrency.rows[0]?.preferred_currency);

  for (const account of DEFAULT_ACCOUNTS) {
    await pool.query(
      `INSERT INTO account (user_id, name, type, currency_code, color_hex, icon)
       VALUES ($1, $2, $3, $4, $5, $6)
       ON CONFLICT (user_id, name) DO NOTHING`,
      [userId, account.name, account.type, preferredCurrency, account.colorHex || null, account.icon || null],
    );
  }

  for (const category of DEFAULT_CATEGORIES) {
    await pool.query(
      `INSERT INTO category (user_id, name, kind, color_hex, icon)
       VALUES ($1, $2, $3, $4, $5)
       ON CONFLICT (user_id, kind, name) DO NOTHING`,
      [userId, category.name, category.kind, category.colorHex, category.icon],
    );
  }
}

async function backfillMissingAccountLinks(userId) {
  // Legacy/manual rows may miss account_id; map them to a sensible account for balance calculation.
  await pool.query(
    `UPDATE transaction_item t
     SET account_id = COALESCE(
       (
         SELECT a.account_id
         FROM account a
         WHERE a.user_id = t.user_id
           AND a.is_active = TRUE
           AND a.currency_code = t.currency_code
         ORDER BY a.account_id ASC
         LIMIT 1
       ),
       (
         SELECT a.account_id
         FROM account a
         WHERE a.user_id = t.user_id
           AND a.is_active = TRUE
         ORDER BY a.account_id ASC
         LIMIT 1
       )
     )
     WHERE t.user_id = $1
       AND t.type IN ('INCOME', 'EXPENSE')
       AND t.account_id IS NULL`,
    [userId],
  );
}

function mapTransactionRow(row) {
  return {
    id: row.id,
    amount: row.amount,
    type: row.type,
    category: row.category,
    date: row.date,
    note: row.note,
    time: row.time || null,
    currency: row.currency || DEFAULT_CURRENCY,
    accountId: row.account_id || null,
    toAccountId: row.to_account_id || null,
  };
}

function csvEscape(value) {
  if (value === null || value === undefined) return '';
  const str = String(value);
  if (str.includes(',') || str.includes('"') || str.includes('\n')) {
    return `"${str.replace(/"/g, '""')}"`;
  }
  return str;
}

function normalizeMimeType(value) {
  const mime = String(value || '').trim().toLowerCase();
  if (!mime) return null;
  if (!mime.startsWith('image/')) return null;
  return mime;
}

function validatePhotoBase64(photoBase64) {
  if (!photoBase64) return { ok: true, bytes: 0 };
  try {
    const bytes = Buffer.from(photoBase64, 'base64');
    if (!bytes || bytes.length === 0) return { ok: false, message: 'Invalid photo encoding' };
    if (bytes.length > 2 * 1024 * 1024) return { ok: false, message: 'Photo size must be <= 2MB' };
    return { ok: true, bytes: bytes.length };
  } catch (_e) {
    return { ok: false, message: 'Invalid photo encoding' };
  }
}

app.get('/api/health/db', async (_req, res) => {
  try {
    const info = await checkDatabaseConnection();
    return res.json({
      status: 'ok',
      database: info.db,
      serverTime: info.now,
    });
  } catch (e) {
    return res.status(503).json({
      status: 'error',
      message: e.message,
    });
  }
});

app.post('/api/auth/login', async (req, res) => {
  const { email, password } = req.body || {};
  if (!email || !password) {
    return res.status(400).json({ error: 'Email and password are required' });
  }

  try {
    const q = await pool.query(
      `SELECT user_id AS id,
              name,
              email,
              preferred_currency AS "preferredCurrency",
              avatar_base64 AS "photoBase64",
              avatar_mime_type AS "photoMimeType"
       FROM app_user
       WHERE email=$1 AND password=$2
       LIMIT 1`,
      [email, password],
    );
    if (!q.rows[0]) return res.status(401).json({ error: 'Invalid credentials' });
    const user = q.rows[0];
    await ensureDefaultData(user.id);
    return res.json({ token: `dev-token-${user.id}`, user });
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.post('/api/auth/signup', async (req, res) => {
  const { name, email, password, preferredCurrency } = req.body || {};
  if (!name || !email || !password) {
    return res.status(400).json({ error: 'Name, email, password are required' });
  }

  try {
    const q = await pool.query(
      `INSERT INTO app_user (name, email, password, preferred_currency)
       VALUES ($1,$2,$3,$4)
       RETURNING user_id AS id,
                 name,
                 email,
                 preferred_currency AS "preferredCurrency",
                 avatar_base64 AS "photoBase64",
                 avatar_mime_type AS "photoMimeType"`,
      [name, email, password, normalizeCurrency(preferredCurrency)],
    );
    const user = q.rows[0];
    await ensureDefaultData(user.id);
    return res.status(201).json({ token: `dev-token-${user.id}`, user });
  } catch (e) {
    if (String(e?.message || '').toLowerCase().includes('duplicate')) {
      return res.status(409).json({ error: 'Email already exists' });
    }
    return res.status(500).json({ error: e.message });
  }
});

app.get('/api/auth/me', async (req, res) => {
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });
    const q = await pool.query(
      `SELECT user_id AS id,
              name,
              email,
              preferred_currency AS "preferredCurrency",
              avatar_base64 AS "photoBase64",
              avatar_mime_type AS "photoMimeType"
       FROM app_user
       WHERE user_id = $1
       LIMIT 1`,
      [userId],
    );
    if (!q.rows[0]) return res.status(404).json({ error: 'User not found' });
    return res.json(q.rows[0]);
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.put('/api/auth/me', async (req, res) => {
  const {
    name,
    email,
    password,
    preferredCurrency,
    photoBase64,
    photoMimeType,
    removePhoto,
  } = req.body || {};
  if (!name && !email && !password && !preferredCurrency && !photoBase64 && !removePhoto) {
    return res.status(400).json({ error: 'At least one field is required' });
  }

  const mimeType = normalizeMimeType(photoMimeType);
  if (photoBase64 && !mimeType) {
    return res.status(400).json({ error: 'photoMimeType must be an image MIME type' });
  }
  if (photoBase64) {
    const checked = validatePhotoBase64(photoBase64);
    if (!checked.ok) return res.status(400).json({ error: checked.message });
  }

  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });

    const q = await pool.query(
      `UPDATE app_user
       SET name = COALESCE($2, name),
           email = COALESCE($3, email),
           password = COALESCE($4, password),
           preferred_currency = COALESCE($5, preferred_currency),
           avatar_base64 = CASE WHEN $6 THEN NULL ELSE COALESCE($7, avatar_base64) END,
           avatar_mime_type = CASE WHEN $6 THEN NULL ELSE COALESCE($8, avatar_mime_type) END
       WHERE user_id = $1
       RETURNING user_id AS id,
                 name,
                 email,
                 preferred_currency AS "preferredCurrency",
                 avatar_base64 AS "photoBase64",
                 avatar_mime_type AS "photoMimeType"`,
      [
        userId,
        name ? String(name).trim() : null,
        email ? String(email).trim() : null,
        password ? String(password) : null,
        preferredCurrency ? normalizeCurrency(preferredCurrency) : null,
        Boolean(removePhoto),
        photoBase64 ? String(photoBase64) : null,
        mimeType,
      ],
    );

    if (!q.rows[0]) return res.status(404).json({ error: 'User not found' });
    return res.json(q.rows[0]);
  } catch (e) {
    if (String(e?.message || '').toLowerCase().includes('duplicate')) {
      return res.status(409).json({ error: 'Email already exists' });
    }
    return res.status(500).json({ error: e.message });
  }
});

app.get('/api/transactions', async (req, res) => {
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });

    const month = parseMonthBounds(req.query.month);
    const type = normalizeType(req.query.type);
    const accountId = req.query.accountId ? Number(req.query.accountId) : null;
    const category = req.query.category ? String(req.query.category).trim() : null;
    const queryText = req.query.q ? `%${String(req.query.q).trim()}%` : null;

    const params = [userId];
    let whereClause = 'WHERE user_id = $1';

    if (month) {
      params.push(month.start);
      whereClause += ` AND DATE_TRUNC('month', transaction_date) = DATE_TRUNC('month', $2::date)`;
    }
    if (type && ['INCOME', 'EXPENSE', 'TRANSFER'].includes(type)) {
      params.push(type);
      whereClause += ` AND type = $${params.length}`;
    }
    if (accountId) {
      params.push(accountId);
      whereClause += ` AND (account_id = $${params.length} OR to_account_id = $${params.length})`;
    }
    if (category) {
      params.push(category);
      whereClause += ` AND category = $${params.length}`;
    }
    if (queryText) {
      params.push(queryText);
      whereClause += ` AND (note ILIKE $${params.length} OR category ILIKE $${params.length})`;
    }

    const q = await pool.query(
      `SELECT transaction_id AS id,
              amount::float8 AS amount,
              type,
              category,
              TO_CHAR(transaction_date, 'YYYY-MM-DD') AS date,
              TO_CHAR(transaction_time, 'HH24:MI') AS time,
              note,
              currency_code AS currency,
              account_id,
              to_account_id
       FROM transaction_item
       ${whereClause}
       ORDER BY transaction_date DESC, transaction_id DESC`,
      params,
    );

    return res.json(q.rows.map(mapTransactionRow));
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.post('/api/transactions', async (req, res) => {
  const {
    amount,
    type,
    category,
    date,
    time,
    note,
    accountId,
    fromAccountId,
    toAccountId,
    currency,
  } = req.body || {};

  if (!amount || !type || !date) {
    return res.status(400).json({ error: 'amount, type, date are required' });
  }

  const normalizedType = String(type).toUpperCase();
  if (!['INCOME', 'EXPENSE', 'TRANSFER'].includes(normalizedType)) {
    return res.status(400).json({ error: 'type must be INCOME, EXPENSE, or TRANSFER' });
  }

  const parsedDateTime = parseDateTime(date, time);
  if (!parsedDateTime) {
    return res.status(400).json({ error: 'Invalid date/time format' });
  }

  const normalizedCurrency = normalizeCurrency(currency);
  const normalizedCategory =
    normalizedType === 'TRANSFER'
      ? 'Transfer'
      : String(category || '').trim();
  if ((normalizedType === 'INCOME' || normalizedType === 'EXPENSE') && !normalizedCategory) {
    return res.status(400).json({ error: 'category is required for income/expense' });
  }

  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });

    let sourceAccountId = accountId ? Number(accountId) : null;
    let destinationAccountId = null;

    if (normalizedType === 'TRANSFER') {
      sourceAccountId = Number(fromAccountId);
      destinationAccountId = Number(toAccountId);
      if (!sourceAccountId || !destinationAccountId || sourceAccountId === destinationAccountId) {
        return res.status(400).json({ error: 'fromAccountId and toAccountId are required and must differ' });
      }
    } else if (!sourceAccountId) {
      const fallbackAccount = await pool.query(
        `SELECT account_id
         FROM account
         WHERE user_id = $1 AND is_active = TRUE
         ORDER BY account_id ASC
         LIMIT 1`,
        [userId],
      );
      sourceAccountId = fallbackAccount.rows[0]?.account_id || null;
    }

    const q = await pool.query(
      `INSERT INTO transaction_item
          (user_id, account_id, to_account_id, amount, type, category, transaction_date, transaction_time, note, currency_code)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10)
       RETURNING transaction_id AS id,
                 amount::float8 AS amount,
                 type,
                 category,
                 TO_CHAR(transaction_date, 'YYYY-MM-DD') AS date,
                 TO_CHAR(transaction_time, 'HH24:MI') AS time,
                 note,
                 currency_code AS currency,
                 account_id,
                 to_account_id`,
      [
        userId,
        sourceAccountId,
        destinationAccountId,
        amount,
        normalizedType,
        normalizedCategory,
        parsedDateTime.date,
        parsedDateTime.time,
        note || null,
        normalizedCurrency,
      ],
    );

    return res.status(201).json(mapTransactionRow(q.rows[0]));
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.put('/api/transactions/:id', async (req, res) => {
  const {
    amount,
    type,
    category,
    date,
    time,
    note,
    accountId,
    fromAccountId,
    toAccountId,
    currency,
  } = req.body || {};

  if (!amount || !type || !date) {
    return res.status(400).json({ error: 'amount, type, date are required' });
  }

  const normalizedType = String(type).toUpperCase();
  if (!['INCOME', 'EXPENSE', 'TRANSFER'].includes(normalizedType)) {
    return res.status(400).json({ error: 'type must be INCOME, EXPENSE, or TRANSFER' });
  }

  const parsedDateTime = parseDateTime(date, time);
  if (!parsedDateTime) return res.status(400).json({ error: 'Invalid date/time format' });

  const normalizedCurrency = normalizeCurrency(currency);
  const normalizedCategory = normalizedType === 'TRANSFER' ? 'Transfer' : String(category || '').trim();
  if ((normalizedType === 'INCOME' || normalizedType === 'EXPENSE') && !normalizedCategory) {
    return res.status(400).json({ error: 'category is required for income/expense' });
  }

  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });

    let sourceAccountId = accountId ? Number(accountId) : null;
    let destinationAccountId = null;

    if (normalizedType === 'TRANSFER') {
      sourceAccountId = Number(fromAccountId);
      destinationAccountId = Number(toAccountId);
      if (!sourceAccountId || !destinationAccountId || sourceAccountId === destinationAccountId) {
        return res.status(400).json({ error: 'fromAccountId and toAccountId are required and must differ' });
      }
    }

    const q = await pool.query(
      `UPDATE transaction_item
       SET account_id = $3,
           to_account_id = $4,
           amount = $5,
           type = $6,
           category = $7,
           transaction_date = $8::date,
           transaction_time = $9,
           note = $10,
           currency_code = $11
       WHERE transaction_id = $1 AND user_id = $2
       RETURNING transaction_id AS id,
                 amount::float8 AS amount,
                 type,
                 category,
                 TO_CHAR(transaction_date, 'YYYY-MM-DD') AS date,
                 TO_CHAR(transaction_time, 'HH24:MI') AS time,
                 note,
                 currency_code AS currency,
                 account_id,
                 to_account_id`,
      [
        Number(req.params.id),
        userId,
        sourceAccountId,
        destinationAccountId,
        amount,
        normalizedType,
        normalizedCategory,
        parsedDateTime.date,
        parsedDateTime.time,
        note || null,
        normalizedCurrency,
      ],
    );

    if (!q.rows[0]) return res.status(404).json({ error: 'Transaction not found' });
    return res.json(mapTransactionRow(q.rows[0]));
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.delete('/api/transactions/:id', async (req, res) => {
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });

    const q = await pool.query(
      'DELETE FROM transaction_item WHERE transaction_id = $1 AND user_id = $2 RETURNING transaction_id',
      [Number(req.params.id), userId],
    );

    if (!q.rows[0]) return res.status(404).json({ error: 'Transaction not found' });
    return res.status(204).send();
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.get('/api/dashboard/summary', async (req, res) => {
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });

    const month = parseMonthBounds(req.query.month);
    if (!month) return res.status(400).json({ error: 'month query required in YYYY-MM format' });

    const totals = await pool.query(
      `SELECT
          COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0)::float8 AS income_total,
          COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0)::float8 AS expense_total
       FROM transaction_item
       WHERE user_id = $1
         AND DATE_TRUNC('month', transaction_date) = DATE_TRUNC('month', $2::date)`,
      [userId, month.start],
    );

    const recent = await pool.query(
      `SELECT transaction_id AS id,
              amount::float8 AS amount,
              type,
              category,
              TO_CHAR(transaction_date, 'YYYY-MM-DD') AS date,
              TO_CHAR(transaction_time, 'HH24:MI') AS time,
              note,
              currency_code AS currency,
              account_id,
              to_account_id
       FROM transaction_item
       WHERE user_id = $1
         AND DATE_TRUNC('month', transaction_date) = DATE_TRUNC('month', $2::date)
       ORDER BY transaction_date DESC, transaction_id DESC
       LIMIT 10`,
      [userId, month.start],
    );

    const incomeTotal = totals.rows[0].income_total || 0;
    const expenseTotal = totals.rows[0].expense_total || 0;

    return res.json({
      month: month.month,
      incomeTotal,
      expenseTotal,
      balance: incomeTotal - expenseTotal,
      recentTransactions: recent.rows.map(mapTransactionRow),
    });
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.get('/api/reports/monthly', async (req, res) => {
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });

    const month = parseMonthBounds(req.query.month);
    if (!month) return res.status(400).json({ error: 'month query required in YYYY-MM format' });

    const totals = await pool.query(
      `SELECT
          COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0)::float8 AS income_total,
          COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0)::float8 AS expense_total
       FROM transaction_item
       WHERE user_id = $1
         AND DATE_TRUNC('month', transaction_date) = DATE_TRUNC('month', $2::date)`,
      [userId, month.start],
    );

    const breakdown = await pool.query(
      `SELECT
          category,
          COALESCE(SUM(amount), 0)::float8 AS total
       FROM transaction_item
       WHERE user_id = $1
         AND type = 'EXPENSE'
         AND DATE_TRUNC('month', transaction_date) = DATE_TRUNC('month', $2::date)
       GROUP BY category
       ORDER BY total DESC`,
      [userId, month.start],
    );

    const expenseTotal = totals.rows[0].expense_total || 0;
    const mappedBreakdown = breakdown.rows.map((row) => ({
      category: row.category,
      total: row.total,
      percentage: expenseTotal > 0 ? (row.total / expenseTotal) * 100 : 0,
    }));

    const incomeTotal = totals.rows[0].income_total || 0;

    return res.json({
      month: month.month,
      incomeTotal,
      expenseTotal,
      balance: incomeTotal - expenseTotal,
      breakdown: mappedBreakdown,
    });
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.get('/api/accounts', async (req, res) => {
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });
    await ensureDefaultData(userId);
    await backfillMissingAccountLinks(userId);

    const q = await pool.query(
      `SELECT
          a.account_id AS id,
          a.name,
          a.type,
          a.currency_code AS currency,
          a.opening_balance::float8 AS "openingBalance",
          a.color_hex AS color,
          a.icon,
          a.is_active AS "isActive",
          (
            a.opening_balance
            + COALESCE(SUM(CASE
                WHEN t.type = 'INCOME' AND t.account_id = a.account_id THEN t.amount
                WHEN t.type = 'TRANSFER' AND t.to_account_id = a.account_id THEN t.amount
                ELSE 0
              END), 0)
            - COALESCE(SUM(CASE
                WHEN t.type = 'EXPENSE' AND t.account_id = a.account_id THEN t.amount
                WHEN t.type = 'TRANSFER' AND t.account_id = a.account_id THEN t.amount
                ELSE 0
              END), 0)
          )::float8 AS "currentBalance"
       FROM account a
       LEFT JOIN transaction_item t ON t.user_id = a.user_id AND (t.account_id = a.account_id OR t.to_account_id = a.account_id)
       WHERE a.user_id = $1 AND a.is_active = TRUE
       GROUP BY a.account_id
       ORDER BY a.account_id ASC`,
      [userId],
    );

    return res.json(q.rows);
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.post('/api/accounts', async (req, res) => {
  const { name, type, currency, openingBalance, color, icon } = req.body || {};
  if (!name || !type) {
    return res.status(400).json({ error: 'name and type are required' });
  }
  const normalizedType = String(type).toUpperCase();
  if (!['CHECKING', 'SAVINGS', 'CASH', 'CREDIT_CARD', 'BANK_ACCOUNT', 'CUSTOM'].includes(normalizedType)) {
    return res.status(400).json({ error: 'invalid account type' });
  }
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });
    const q = await pool.query(
      `INSERT INTO account (user_id, name, type, currency_code, opening_balance, color_hex, icon)
       VALUES ($1, $2, $3, $4, $5, $6, $7)
       RETURNING account_id AS id,
                 name,
                 type,
                 currency_code AS currency,
                 opening_balance::float8 AS "openingBalance",
                 color_hex AS color,
                 icon,
                 is_active AS "isActive"`,
      [userId, String(name).trim(), normalizedType, normalizeCurrency(currency), Number(openingBalance || 0), color || null, icon || null],
    );
    return res.status(201).json(q.rows[0]);
  } catch (e) {
    if (String(e?.message || '').toLowerCase().includes('duplicate')) {
      return res.status(409).json({ error: 'Account name already exists' });
    }
    return res.status(500).json({ error: e.message });
  }
});

app.patch('/api/accounts/:id', async (req, res) => {
  const { name, isActive, type, currency, openingBalance, color, icon } = req.body || {};
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });
    const normalizedType = type ? String(type).toUpperCase() : null;
    if (normalizedType && !['CHECKING', 'SAVINGS', 'CASH', 'CREDIT_CARD', 'BANK_ACCOUNT', 'CUSTOM'].includes(normalizedType)) {
      return res.status(400).json({ error: 'invalid account type' });
    }
    const q = await pool.query(
      `UPDATE account
       SET name = COALESCE($3, name),
           is_active = COALESCE($4, is_active),
           type = COALESCE($5, type),
           currency_code = COALESCE($6, currency_code),
           opening_balance = COALESCE($7, opening_balance),
           color_hex = COALESCE($8, color_hex),
           icon = COALESCE($9, icon)
       WHERE account_id = $1 AND user_id = $2
       RETURNING account_id AS id,
                 name,
                 type,
                 currency_code AS currency,
                 opening_balance::float8 AS "openingBalance",
                 color_hex AS color,
                 icon,
                 is_active AS "isActive"`,
      [
        Number(req.params.id),
        userId,
        name ? String(name).trim() : null,
        typeof isActive === 'boolean' ? isActive : null,
        normalizedType,
        currency ? normalizeCurrency(currency) : null,
        openingBalance !== undefined && openingBalance !== null ? Number(openingBalance) : null,
        color || null,
        icon || null,
      ],
    );
    if (!q.rows[0]) return res.status(404).json({ error: 'Account not found' });
    return res.json(q.rows[0]);
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.delete('/api/accounts/:id', async (req, res) => {
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });

    const q = await pool.query(
      `UPDATE account
       SET is_active = FALSE
       WHERE account_id = $1 AND user_id = $2 AND is_active = TRUE
       RETURNING account_id`,
      [Number(req.params.id), userId],
    );

    if (!q.rows[0]) return res.status(404).json({ error: 'Account not found' });
    return res.status(204).send();
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.get('/api/categories', async (req, res) => {
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });
    await ensureDefaultData(userId);
    const kind = String(req.query.kind || '').toUpperCase();
    const q = await pool.query(
      `SELECT
          category_id AS id,
          name,
          kind,
          color_hex AS color,
          icon
       FROM category
       WHERE user_id = $1
         AND ($2 = '' OR kind = $2)
       ORDER BY kind, name`,
      [userId, ['INCOME', 'EXPENSE'].includes(kind) ? kind : ''],
    );
    return res.json(q.rows);
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.post('/api/categories', async (req, res) => {
  const { name, kind, color, icon } = req.body || {};
  if (!name || !kind) return res.status(400).json({ error: 'name and kind are required' });
  const normalizedKind = String(kind).toUpperCase();
  if (!['INCOME', 'EXPENSE'].includes(normalizedKind)) {
    return res.status(400).json({ error: 'kind must be INCOME or EXPENSE' });
  }
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });
    const q = await pool.query(
      `INSERT INTO category (user_id, name, kind, color_hex, icon)
       VALUES ($1, $2, $3, $4, $5)
       RETURNING category_id AS id, name, kind, color_hex AS color, icon`,
      [userId, String(name).trim(), normalizedKind, color || null, icon || null],
    );
    return res.status(201).json(q.rows[0]);
  } catch (e) {
    if (String(e?.message || '').toLowerCase().includes('duplicate')) {
      return res.status(409).json({ error: 'Category already exists' });
    }
    return res.status(500).json({ error: e.message });
  }
});

app.get('/api/budgets', async (req, res) => {
  const month = parseMonthBounds(req.query.month);
  if (!month) return res.status(400).json({ error: 'month query required in YYYY-MM format' });
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });
    const q = await pool.query(
      `SELECT
          b.budget_id AS id,
          TO_CHAR(b.month, 'YYYY-MM') AS month,
          b.category,
          b.account_id AS "accountId",
          b.amount_limit::float8 AS "amountLimit",
          COALESCE(SUM(t.amount), 0)::float8 AS spent
       FROM budget b
       LEFT JOIN transaction_item t
         ON t.user_id = b.user_id
        AND t.type = 'EXPENSE'
        AND DATE_TRUNC('month', t.transaction_date) = DATE_TRUNC('month', b.month)
        AND (b.category IS NULL OR t.category = b.category)
        AND (b.account_id IS NULL OR t.account_id = b.account_id)
       WHERE b.user_id = $1
         AND DATE_TRUNC('month', b.month) = DATE_TRUNC('month', $2::date)
       GROUP BY b.budget_id
       ORDER BY b.category NULLS LAST, b.account_id NULLS LAST`,
      [userId, month.start],
    );
    return res.json(q.rows);
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.post('/api/budgets', async (req, res) => {
  const { month, category, accountId, amountLimit } = req.body || {};
  const monthParsed = parseMonthBounds(month);
  if (!monthParsed) return res.status(400).json({ error: 'month is required in YYYY-MM format' });
  if (amountLimit === undefined || Number(amountLimit) < 0) {
    return res.status(400).json({ error: 'amountLimit must be >= 0' });
  }

  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });
    const normalizedCategory = category ? String(category).trim() : null;
    const normalizedAccountId = accountId ? Number(accountId) : null;
    const q = await pool.query(
      `WITH updated AS (
         UPDATE budget
         SET amount_limit = $5, updated_at = NOW()
         WHERE user_id = $1
           AND DATE_TRUNC('month', month) = DATE_TRUNC('month', $2::date)
           AND category IS NOT DISTINCT FROM $3
           AND account_id IS NOT DISTINCT FROM $4
         RETURNING budget_id, month, category, account_id, amount_limit
       ),
       inserted AS (
         INSERT INTO budget (user_id, month, category, account_id, amount_limit, updated_at)
         SELECT $1, $2::date, $3, $4, $5, NOW()
         WHERE NOT EXISTS (SELECT 1 FROM updated)
         RETURNING budget_id, month, category, account_id, amount_limit
       )
       SELECT budget_id AS id,
              TO_CHAR(month, 'YYYY-MM') AS month,
              category,
              account_id AS "accountId",
              amount_limit::float8 AS "amountLimit"
       FROM updated
       UNION ALL
       SELECT budget_id AS id,
              TO_CHAR(month, 'YYYY-MM') AS month,
              category,
              account_id AS "accountId",
              amount_limit::float8 AS "amountLimit"
       FROM inserted`,
      [userId, monthParsed.start, normalizedCategory, normalizedAccountId, Number(amountLimit)],
    );
    return res.status(201).json(q.rows[0]);
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

app.get('/api/transactions/export.csv', async (req, res) => {
  try {
    const userId = await resolveUserId(req);
    if (!userId) return res.status(401).json({ error: 'No user found' });

    const month = parseMonthBounds(req.query.month);
    const params = [userId];
    let whereClause = 'WHERE user_id = $1';
    if (month) {
      params.push(month.start);
      whereClause += ` AND DATE_TRUNC('month', transaction_date) = DATE_TRUNC('month', $2::date)`;
    }

    const q = await pool.query(
      `SELECT
          transaction_id AS id,
          TO_CHAR(transaction_date, 'YYYY-MM-DD') AS date,
          TO_CHAR(transaction_time, 'HH24:MI') AS time,
          type,
          category,
          amount::float8 AS amount,
          currency_code AS currency,
          account_id,
          to_account_id,
          note
       FROM transaction_item
       ${whereClause}
       ORDER BY transaction_date DESC, transaction_id DESC`,
      params,
    );

    const headers = ['id', 'date', 'time', 'type', 'category', 'amount', 'currency', 'accountId', 'toAccountId', 'note'];
    const rows = q.rows.map((row) =>
      [
        row.id,
        row.date,
        row.time || '',
        row.type,
        row.category,
        row.amount,
        row.currency,
        row.account_id || '',
        row.to_account_id || '',
        row.note || '',
      ]
        .map(csvEscape)
        .join(','),
    );

    const payload = [headers.join(','), ...rows].join('\n');
    res.setHeader('Content-Type', 'text/csv; charset=utf-8');
    res.setHeader('Content-Disposition', `attachment; filename="transactions-${req.query.month || 'all'}.csv"`);
    return res.status(200).send(payload);
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
});

ensureSchema()
  .then(() => {
    app.listen(PORT, () => {
      console.log(`API running on port ${PORT}`);
    });
  })
  .catch((error) => {
    console.error('Failed to initialize schema:', error);
    process.exit(1);
  });
