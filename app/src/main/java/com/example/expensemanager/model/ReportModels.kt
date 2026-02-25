package com.example.expensemanager.model

data class SummaryDto(
    val month: String,
    val incomeTotal: Double,
    val expenseTotal: Double,
    val balance: Double,
    val recentTransactions: List<TransactionDto>
)

data class ReportItemDto(
    val category: String,
    val total: Double,
    val percentage: Double
)

data class MonthlyReportDto(
    val month: String,
    val incomeTotal: Double,
    val expenseTotal: Double,
    val balance: Double,
    val breakdown: List<ReportItemDto>
)
