package com.example.expensemanager.data

import android.content.Context

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSession(token: String, userName: String, email: String, preferredCurrency: String = "USD") {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_USER_NAME, userName)
            .putString(KEY_EMAIL, email)
            .putString(KEY_PREFERRED_CURRENCY, preferredCurrency)
            .apply()
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "") ?: ""

    fun getEmail(): String = prefs.getString(KEY_EMAIL, "") ?: ""

    fun getPreferredCurrency(): String = prefs.getString(KEY_PREFERRED_CURRENCY, "USD") ?: "USD"

    fun saveThemeMode(mode: Int) {
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply()
    }

    fun getThemeMode(): Int = prefs.getInt(KEY_THEME_MODE, -1)

    fun saveCurrencyPosition(position: String) {
        prefs.edit().putString(KEY_CURRENCY_POSITION, position).apply()
    }

    fun getCurrencyPosition(): String = prefs.getString(KEY_CURRENCY_POSITION, "SUFFIX") ?: "SUFFIX"

    fun saveNumberFormatStyle(style: String) {
        prefs.edit().putString(KEY_NUMBER_FORMAT_STYLE, style).apply()
    }

    fun getNumberFormatStyle(): String = prefs.getString(KEY_NUMBER_FORMAT_STYLE, "COMMA") ?: "COMMA"

    fun isLoggedIn(): Boolean = !getToken().isNullOrBlank()

    companion object {
        private const val PREFS_NAME = "expense_session"
        private const val KEY_TOKEN = "token"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_EMAIL = "email"
        private const val KEY_PREFERRED_CURRENCY = "preferred_currency"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_CURRENCY_POSITION = "currency_position"
        private const val KEY_NUMBER_FORMAT_STYLE = "number_format_style"
    }
}
