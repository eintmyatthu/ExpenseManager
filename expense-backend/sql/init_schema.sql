-- Expense Manager PostgreSQL schema bootstrap
-- Usage example:
-- psql "$DATABASE_URL" -f sql/init_schema.sql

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

CREATE TABLE IF NOT EXISTS account (
  account_id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
  name TEXT NOT NULL,
  type TEXT NOT NULL CHECK (type IN ('CHECKING', 'SAVINGS', 'CASH', 'CREDIT_CARD', 'CUSTOM')),
  currency_code CHAR(3) NOT NULL DEFAULT 'USD',
  opening_balance NUMERIC(12,2) NOT NULL DEFAULT 0,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (user_id, name)
);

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

CREATE TABLE IF NOT EXISTS transaction_item (
  transaction_id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
  account_id BIGINT REFERENCES account(account_id) ON DELETE SET NULL,
  to_account_id BIGINT REFERENCES account(account_id) ON DELETE SET NULL,
  amount NUMERIC(12,2) NOT NULL CHECK (amount > 0),
  type TEXT NOT NULL CHECK (type IN ('INCOME', 'EXPENSE', 'TRANSFER')),
  category TEXT NOT NULL,
  transaction_date DATE NOT NULL,
  transaction_time TIME,
  currency_code CHAR(3) NOT NULL DEFAULT 'USD',
  note TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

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

CREATE INDEX IF NOT EXISTS idx_transaction_user_date
  ON transaction_item(user_id, transaction_date DESC);

CREATE INDEX IF NOT EXISTS idx_transaction_filters
  ON transaction_item(user_id, type, account_id, category, transaction_date DESC);
