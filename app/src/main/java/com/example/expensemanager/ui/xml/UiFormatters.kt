package com.example.expensemanager.ui.xml

import java.text.DecimalFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
private val moneyFormatterComma = DecimalFormat("#,##0.00")
private val moneyFormatterPlain = DecimalFormat("0.00")

object MoneyFormatSettings {
    var currencyPosition: String = "SUFFIX" // PREFIX | SUFFIX
    var numberFormatStyle: String = "COMMA" // COMMA | PLAIN
}

fun currentMonthKey(): String = YearMonth.now().toString()

fun currentMonthLabel(): String = YearMonth.now().format(monthFormatter)

private fun currencySymbol(currency: String): String {
    return when (currency.uppercase()) {
        "USD" -> "$"
        "EUR" -> "€"
        "THB" -> "฿"
        "MMK" -> "Ks"
        "SGD" -> "S$"
        else -> currency.uppercase()
    }
}

fun money(value: Double, currency: String): String {
    val amount = if (MoneyFormatSettings.numberFormatStyle == "PLAIN") {
        moneyFormatterPlain.format(value)
    } else {
        moneyFormatterComma.format(value)
    }
    val symbol = currencySymbol(currency)
    return if (MoneyFormatSettings.currencyPosition == "PREFIX") "$symbol$amount" else "$amount$symbol"
}
