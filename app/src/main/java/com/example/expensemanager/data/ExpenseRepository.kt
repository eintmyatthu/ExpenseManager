package com.example.expensemanager.data

import android.content.Context
import com.example.expensemanager.api.ApiClient
import com.example.expensemanager.api.ApiService
import com.example.expensemanager.model.AuthRequest
import com.example.expensemanager.model.AuthResponse
import com.example.expensemanager.model.AccountDto
import com.example.expensemanager.model.BudgetDto
import com.example.expensemanager.model.CategoryDto
import com.example.expensemanager.model.CreateAccountRequest
import com.example.expensemanager.model.CreateCategoryRequest
import com.example.expensemanager.model.CreateTransactionRequest
import com.example.expensemanager.model.MonthlyReportDto
import com.example.expensemanager.model.SummaryDto
import com.example.expensemanager.model.TransactionDto
import com.example.expensemanager.model.UpdateProfileRequest
import com.example.expensemanager.model.UpdateAccountRequest
import com.example.expensemanager.model.UpdateCategoryRequest
import com.example.expensemanager.model.UpsertBudgetRequest
import com.example.expensemanager.model.UserDto
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ExpenseRepository private constructor(context: Context) {
    private val sessionManager = SessionManager(context.applicationContext)
    private val apiService: ApiService = ApiClient.create(sessionManager)

    fun session(): SessionManager = sessionManager

    fun login(email: String, password: String, callback: (Result<AuthResponse>) -> Unit) {
        apiService.login(AuthRequest(email = email, password = password)).enqueue(resultCallback(callback))
    }

    fun signup(name: String, email: String, password: String, callback: (Result<AuthResponse>) -> Unit) {
        apiService.signup(AuthRequest(name = name, email = email, password = password)).enqueue(resultCallback(callback))
    }

    fun getProfile(callback: (Result<UserDto>) -> Unit) {
        apiService.getProfile().enqueue(resultCallback(callback))
    }

    fun updateProfile(request: UpdateProfileRequest, callback: (Result<UserDto>) -> Unit) {
        apiService.updateProfile(request).enqueue(resultCallback(callback))
    }

    fun getTransactions(
        month: String? = null,
        type: String? = null,
        accountId: Long? = null,
        category: String? = null,
        query: String? = null,
        callback: (Result<List<TransactionDto>>) -> Unit,
    ) {
        apiService.getTransactions(month, type, accountId, category, query).enqueue(resultCallback(callback))
    }

    fun createTransaction(request: CreateTransactionRequest, callback: (Result<TransactionDto>) -> Unit) {
        apiService.createTransaction(request).enqueue(resultCallback(callback))
    }

    fun updateTransaction(id: Long, request: CreateTransactionRequest, callback: (Result<TransactionDto>) -> Unit) {
        apiService.updateTransaction(id, request).enqueue(resultCallback(callback))
    }

    fun deleteTransaction(id: Long, callback: (Result<Unit>) -> Unit) {
        apiService.deleteTransaction(id).enqueue(object : Callback<Unit> {
            override fun onResponse(call: Call<Unit>, response: Response<Unit>) {
                if (response.isSuccessful) {
                    callback(Result.success(Unit))
                } else {
                    callback(Result.failure(Exception("HTTP ${response.code()}")))
                }
            }

            override fun onFailure(call: Call<Unit>, t: Throwable) {
                callback(Result.failure(t))
            }
        })
    }

    fun getSummary(month: String, callback: (Result<SummaryDto>) -> Unit) {
        apiService.getSummary(month).enqueue(resultCallback(callback))
    }

    fun getMonthlyReport(month: String, callback: (Result<MonthlyReportDto>) -> Unit) {
        apiService.getMonthlyReport(month).enqueue(resultCallback(callback))
    }

    fun getAccounts(callback: (Result<List<AccountDto>>) -> Unit) {
        apiService.getAccounts().enqueue(resultCallback(callback))
    }

    fun createAccount(request: CreateAccountRequest, callback: (Result<AccountDto>) -> Unit) {
        apiService.createAccount(request).enqueue(resultCallback(callback))
    }

    fun updateAccount(id: Long, request: UpdateAccountRequest, callback: (Result<AccountDto>) -> Unit) {
        apiService.updateAccount(id, request).enqueue(resultCallback(callback))
    }

    fun deleteAccount(id: Long, callback: (Result<Unit>) -> Unit) {
        apiService.deleteAccount(id).enqueue(object : Callback<Unit> {
            override fun onResponse(call: Call<Unit>, response: Response<Unit>) {
                if (response.isSuccessful) {
                    callback(Result.success(Unit))
                } else {
                    callback(Result.failure(Exception("HTTP ${response.code()}")))
                }
            }

            override fun onFailure(call: Call<Unit>, t: Throwable) {
                callback(Result.failure(t))
            }
        })
    }

    fun getCategories(kind: String? = null, callback: (Result<List<CategoryDto>>) -> Unit) {
        apiService.getCategories(kind).enqueue(resultCallback(callback))
    }

    fun createCategory(request: CreateCategoryRequest, callback: (Result<CategoryDto>) -> Unit) {
        apiService.createCategory(request).enqueue(resultCallback(callback))
    }

    fun updateCategory(id: Long, request: UpdateCategoryRequest, callback: (Result<CategoryDto>) -> Unit) {
        apiService.updateCategory(id, request).enqueue(resultCallback(callback))
    }

    fun deleteCategory(id: Long, callback: (Result<Unit>) -> Unit) {
        apiService.deleteCategory(id).enqueue(object : Callback<Unit> {
            override fun onResponse(call: Call<Unit>, response: Response<Unit>) {
                if (response.isSuccessful) {
                    callback(Result.success(Unit))
                } else {
                    callback(Result.failure(Exception("HTTP ${response.code()}")))
                }
            }

            override fun onFailure(call: Call<Unit>, t: Throwable) {
                callback(Result.failure(t))
            }
        })
    }

    fun getBudgets(month: String, callback: (Result<List<BudgetDto>>) -> Unit) {
        apiService.getBudgets(month).enqueue(resultCallback(callback))
    }

    fun upsertBudget(request: UpsertBudgetRequest, callback: (Result<BudgetDto>) -> Unit) {
        apiService.upsertBudget(request).enqueue(resultCallback(callback))
    }

    private fun <T> resultCallback(callback: (Result<T>) -> Unit): Callback<T> {
        return object : Callback<T> {
            override fun onResponse(call: Call<T>, response: Response<T>) {
                if (response.isSuccessful && response.body() != null) {
                    callback(Result.success(response.body()!!))
                } else {
                    callback(Result.failure(buildHttpError(call, response)))
                }
            }

            override fun onFailure(call: Call<T>, t: Throwable) {
                callback(Result.failure(t))
            }
        }
    }

    private fun <T> buildHttpError(call: Call<T>, response: Response<T>): Exception {
        val endpoint = call.request().url.encodedPath
        val body = response.errorBody()?.string()?.trim().orEmpty()
        val detail = if (body.isNotEmpty()) " - $body" else ""
        return Exception("HTTP ${response.code()} at $endpoint$detail")
    }

    companion object {
        @Volatile
        private var INSTANCE: ExpenseRepository? = null

        fun getInstance(context: Context): ExpenseRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ExpenseRepository(context).also { INSTANCE = it }
            }
        }
    }
}
