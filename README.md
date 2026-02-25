# Expense Manager

Expense Manager is an Android personal finance app with a PostgreSQL backend API.
It helps users manage accounts, transactions, categories, budgets, and analytics in one place.

## Features

- Authentication: Login and Signup
- Profile management
- Account management (Saving, Cash, Credit Card, custom)
- Transaction management (income, expense, transfer)
- Category management (icon + color)
- Budget tracking
- Analysis dashboard (summary + period metrics + bar chart)
- Currency preference support

## Tech Stack

### Android App
- Kotlin
- XML UI (with some Compose module usage)
- Material 3
- ViewBinding
- RecyclerView
- Retrofit

### Backend
- Node.js
- Express
- pg

### Database
- PostgreSQL

## Project Structure

- `app/` Android application
- `expense-backend/` REST API server
- `expense-backend/sql/init_schema.sql` database schema bootstrap

## Prerequisites

- Android Studio
- JDK 11+
- Node.js 18+
- PostgreSQL 14+
- Android SDK + emulator/device

## Setup Guide

## 1) Clone and open project

Open this folder in Android Studio:

`ExpenseManager`

## 2) Configure backend

```bash
cd expense-backend
npm install
```

Create `expense-backend/.env`:

```env
PORT=3001
DATABASE_URL=postgresql://<db_user>:<db_password>@localhost:5432/expense_manager
```

Initialize schema:

```bash
psql "$DATABASE_URL" -f sql/init_schema.sql
```

Run backend:

```bash
npm run dev
# or
npm start
```

## 3) Configure Android API base URL

`app/build.gradle.kts` now reads API URL from Gradle property `API_BASE_URL` (fallback: `http://10.0.2.2:3001/`).

Set URL in your project `local.properties`:

```properties
# Emulator
API_BASE_URL=http://10.0.2.2:3001/
```

For physical device, use your computer LAN IP instead of `10.0.2.2`:

```properties
# Physical device example
API_BASE_URL=http://192.168.1.20:3001/
```

## 4) Build and run Android app

```bash
./gradlew :app:assembleDebug
```

Run from Android Studio, or install manually:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell monkey -p com.example.expensemanager -c android.intent.category.LAUNCHER 1
```

## Common Troubleshooting

### No connected devices / No target device found

```bash
adb start-server
adb devices
```

Make sure your emulator/device appears as `device`.

### Login/Signup connection error

- Check backend is running on `PORT=3001`
- Check Android `API_BASE_URL` matches backend port
- Use `10.0.2.2` for emulator access
- Use your computer LAN IP for physical device access

### Build succeeds but app not installing

- Wait for emulator full boot
- Retry install
- If needed, uninstall old app and reinstall

## API Contract (high level)

Backend handles:
- Auth
- Accounts
- Categories
- Transactions
- Budgets
- Summary/analysis data

For endpoint details, refer to:
- `BACKEND_API_CONTRACT.md`
- `expense-backend/server.js`

## Notes

- This project uses PostgreSQL as the source of truth.
- UI and analytics values should reflect backend/database data.
