# Backend API Contract for Android Client

Base URL is configured in Android `BuildConfig.API_BASE_URL`.
Default: `http://10.0.2.2:3001/`

## Auth

### POST `/api/auth/login`
Request
```json
{
  "email": "user@example.com",
  "password": "secret"
}
```
Response
```json
{
  "token": "jwt-token",
  "user": {
    "id": 1,
    "name": "User",
    "email": "user@example.com",
    "preferredCurrency": "USD",
    "photoBase64": null,
    "photoMimeType": null
  }
}
```

### POST `/api/auth/signup`
Request
```json
{
  "name": "User",
  "email": "user@example.com",
  "password": "secret",
  "preferredCurrency": "USD"
}
```

### GET `/api/auth/me`
Response
```json
{
  "id": 1,
  "name": "User",
  "email": "user@example.com",
  "preferredCurrency": "USD",
  "photoBase64": null,
  "photoMimeType": null
}
```

### PUT `/api/auth/me`
Request
```json
{
  "name": "Updated User",
  "email": "updated@example.com",
  "password": "new-secret",
  "preferredCurrency": "EUR",
  "photoBase64": "iVBORw0KGgoAAAANSUhEUgAA...",
  "photoMimeType": "image/png",
  "removePhoto": false
}
```
Response
```json
{
  "id": 1,
  "name": "Updated User",
  "email": "updated@example.com",
  "preferredCurrency": "EUR",
  "photoBase64": "iVBORw0KGgoAAAANSUhEUgAA...",
  "photoMimeType": "image/png"
}
```

## Transactions

### GET `/api/transactions?month=YYYY-MM`
Supported optional filters:
- `type`: `INCOME` | `EXPENSE` | `TRANSFER`
- `accountId`: account id (matches either source or destination account for transfers)
- `category`: exact category name
- `q`: search in note/category

Response
```json
[
  {
    "id": 10,
    "amount": 1000.0,
    "type": "INCOME",
    "category": "Salary",
    "date": "2026-02-01",
    "time": "09:30",
    "note": "Monthly pay",
    "currency": "USD",
    "accountId": 1,
    "toAccountId": null
  }
]
```

### POST `/api/transactions`
Request
```json
{
  "amount": 120.5,
  "type": "EXPENSE",
  "category": "Food",
  "date": "2026-02-20",
  "time": "12:30",
  "note": "Lunch",
  "currency": "USD",
  "accountId": 1
}
```

Transfer request
```json
{
  "amount": 150.0,
  "type": "TRANSFER",
  "date": "2026-02-20",
  "time": "18:10",
  "note": "Move to savings",
  "currency": "USD",
  "fromAccountId": 1,
  "toAccountId": 2
}
```
Response
```json
{
  "id": 11,
  "amount": 120.5,
  "type": "EXPENSE",
  "category": "Food",
  "date": "2026-02-20",
  "time": "12:30",
  "note": "Lunch",
  "currency": "USD",
  "accountId": 1,
  "toAccountId": null
}
```

### DELETE `/api/transactions/{id}`
Response status: `200` or `204`

### PUT `/api/transactions/{id}`
Updates an existing transaction.

### GET `/api/transactions/export.csv?month=YYYY-MM`
Exports transaction data in CSV format.

## Dashboard

### GET `/api/dashboard/summary?month=YYYY-MM`
Response
```json
{
  "month": "2026-02",
  "incomeTotal": 3000.0,
  "expenseTotal": 1200.0,
  "balance": 1800.0,
  "recentTransactions": [
    {
      "id": 10,
      "amount": 1000.0,
      "type": "INCOME",
      "category": "Salary",
      "date": "2026-02-01",
      "note": "Monthly pay"
    }
  ]
}
```

## Reports

### GET `/api/reports/monthly?month=YYYY-MM`
Response
```json
{
  "month": "2026-02",
  "incomeTotal": 3000.0,
  "expenseTotal": 1200.0,
  "balance": 1800.0,
  "breakdown": [
    {
      "category": "Food",
      "total": 400.0,
      "percentage": 33.33
    }
  ]
}
```

## Accounts

### GET `/api/accounts`
Returns active accounts for the user with computed current balance.

### POST `/api/accounts`
Request
```json
{
  "name": "Wallet",
  "type": "CUSTOM",
  "currency": "USD",
  "openingBalance": 250.0
}
```

### PATCH `/api/accounts/{id}`
Request
```json
{
  "name": "Wallet Personal",
  "isActive": true
}
```

## Categories

### GET `/api/categories?kind=EXPENSE`
`kind` is optional (`INCOME` or `EXPENSE`).

### POST `/api/categories`
Request
```json
{
  "name": "Entertainment",
  "kind": "EXPENSE",
  "color": "#E91E63",
  "icon": "gamepad"
}
```

## Budgets

### GET `/api/budgets?month=YYYY-MM`
Returns budgets with actual spend values.

### POST `/api/budgets`
Creates or upserts a monthly budget entry.
```json
{
  "month": "2026-02",
  "category": "Food",
  "accountId": null,
  "amountLimit": 500
}
```

## Headers

For protected endpoints, send:
`Authorization: Bearer <token>`

## Health

### GET `/api/health/db`
Checks PostgreSQL connectivity.
Response
```json
{
  "status": "ok",
  "database": "expense_manager",
  "serverTime": "2026-02-21 17:40:11.176812+00"
}
```
