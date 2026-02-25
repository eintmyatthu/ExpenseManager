package com.example.expensemanager.ui.xml

import androidx.annotation.DrawableRes
import com.example.expensemanager.R

fun availableIconKeys(): List<String> = listOf(
    "wallet",
    "bank",
    "card",
    "piggy",
    "chart",
    "graph",
    "book",
    "star",
    "search",
    "home",
    "transfer",
    "category",
    "cart",
    "food",
    "gift",
    "salary",
    "rent",
    "loan",
    "investment",
    "other",
    "chevron_right",
    "add",
    "check",
    "settings",
)

@DrawableRes
fun iconResForKey(icon: String?): Int {
    return when (icon?.lowercase()) {
        "bank", "bank_account" -> R.drawable.business
        "card", "credit", "credit_card" -> R.drawable.outline_account_balance_wallet_24
        "piggy", "cash" -> R.drawable.outline_account_balance_wallet_24
        "wallet" -> R.drawable.outline_account_balance_wallet_24
        "book" -> R.drawable.outline_book_2_24
        "chart" -> R.drawable.baseline_insert_chart_outlined_24
        "graph" -> R.drawable.ic_graph
        "star" -> R.drawable.baseline_star_rate_24
        "search" -> R.drawable.baseline_search_24
        "home" -> R.drawable.ic_home
        "transfer" -> R.drawable.ic_transfer
        "category" -> R.drawable.ic_category
        "cart" -> R.drawable.ic_category
        "food" -> R.drawable.outline_book_2_24
        "gift" -> R.drawable.baseline_star_rate_24
        "salary" -> R.drawable.salary
        "rent" -> R.drawable.rent
        "loan" -> R.drawable.loan
        "investment" -> R.drawable.investment
        "other" -> R.drawable.other
        "chevron_right" -> R.drawable.baseline_chevron_right_24
        "add" -> R.drawable.outline_add_24
        "check" -> R.drawable.baseline_check_24
        "settings" -> R.drawable.ic_settings_beauty
        else -> R.drawable.outline_account_balance_wallet_24
    }
}

fun defaultCategoryColor(index: Int): String {
    val palette = listOf(
        "#F44336", "#E91E63", "#9C27B0", "#673AB7", "#3F51B5",
        "#2196F3", "#00BCD4", "#4CAF50", "#FF9800", "#795548",
    )
    return palette[index % palette.size]
}
