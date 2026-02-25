package com.example.expensemanager

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.expensemanager.data.SessionManager
import com.example.expensemanager.ui.xml.MoneyFormatSettings

class ExpenseManagerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val session = SessionManager(applicationContext)
        AppCompatDelegate.setDefaultNightMode(session.getThemeMode())
        MoneyFormatSettings.currencyPosition = session.getCurrencyPosition()
        MoneyFormatSettings.numberFormatStyle = if (session.getNumberFormatStyle() == "PLAIN") "PLAIN" else "COMMA"
    }
}
