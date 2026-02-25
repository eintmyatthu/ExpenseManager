package com.example.expensemanager.model

data class AccountDto(
    val id: Long,
    val name: String,
    val type: String,
    val currency: String,
    val openingBalance: Double,
    val color: String? = null,
    val icon: String? = null,
    val isActive: Boolean,
    val currentBalance: Double? = null
)

data class CreateAccountRequest(
    val name: String,
    val type: String,
    val currency: String? = null,
    val openingBalance: Double? = null,
    val color: String? = null,
    val icon: String? = null
)

data class UpdateAccountRequest(
    val name: String? = null,
    val isActive: Boolean? = null,
    val type: String? = null,
    val currency: String? = null,
    val openingBalance: Double? = null,
    val color: String? = null,
    val icon: String? = null
)

data class CategoryDto(
    val id: Long,
    val name: String,
    val kind: String,
    val color: String? = null,
    val icon: String? = null
)

data class CreateCategoryRequest(
    val name: String,
    val kind: String,
    val color: String? = null,
    val icon: String? = null
)

data class UpdateCategoryRequest(
    val name: String? = null,
    val kind: String? = null,
    val color: String? = null,
    val icon: String? = null
)

data class BudgetDto(
    val id: Long,
    val month: String,
    val category: String? = null,
    val accountId: Long? = null,
    val amountLimit: Double,
    val spent: Double? = null
)

data class UpsertBudgetRequest(
    val month: String,
    val category: String? = null,
    val accountId: Long? = null,
    val amountLimit: Double
)
