# Expense Backend (PostgreSQL)

## 1) Configure environment

```bash
cd expense-backend
cp .env.example .env
```

Set either `DATABASE_URL` or the `PG*` fields in `.env`.

## 2) Create database (if not created)

```sql
CREATE DATABASE expense_manager;
```

## 3) Initialize schema manually (optional)

```bash
psql "$DATABASE_URL" -f sql/init_schema.sql
```

The API also auto-creates schema on startup via `ensureSchema()`.

## 4) Verify DB connection

```bash
npm run db:check
```

## 5) Start API

```bash
npm start
```

DB health endpoint:

```http
GET /api/health/db
```
