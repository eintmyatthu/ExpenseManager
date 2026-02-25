package com.example.expensemanager.ui.xml

import java.text.DecimalFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Currency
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

fun currencySymbolFor(currency: String): String {
    val code = currency.uppercase(Locale.ROOT)
    return runCatching { Currency.getInstance(code).getSymbol(Locale.getDefault()) }
        .getOrDefault(code)
}

fun money(value: Double, currency: String): String {
    val amount = if (MoneyFormatSettings.numberFormatStyle == "PLAIN") {
        moneyFormatterPlain.format(value)
    } else {
        moneyFormatterComma.format(value)
    }
    val symbol = currencySymbolFor(currency)
    return if (MoneyFormatSettings.currencyPosition == "PREFIX") "$symbol$amount" else "$amount$symbol"
}
