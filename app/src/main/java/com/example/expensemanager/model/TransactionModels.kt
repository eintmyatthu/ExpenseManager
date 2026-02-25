package com.example.expensemanager.model

data class TransactionDto(
    val id: Long,
    val amount: Double,
    val type: String,
    val category: String,
    val date: String,
    val note: String?,
    val time: String? = null,
    val currency: String? = null,
    val accountId: Long? = null,
    val toAccountId: Long? = null
)

data class CreateTransactionRequest(
    val amount: Double,
    val type: String,
    val category: String? = null,
    val date: String,
    val note: String? = null,
    val time: String? = null,
    val currency: String? = null,
    val accountId: Long? = null,
    val fromAccountId: Long? = null,
    val toAccountId: Long? = null
)
