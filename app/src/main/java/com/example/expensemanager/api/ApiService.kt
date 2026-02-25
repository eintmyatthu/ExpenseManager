package com.example.expensemanager.api

import com.example.expensemanager.model.AuthRequest
import com.example.expensemanager.model.AuthResponse
import com.example.expensemanager.model.UpdateProfileRequest
import com.example.expensemanager.model.UserDto
import com.example.expensemanager.model.AccountDto
import com.example.expensemanager.model.BudgetDto
import com.example.expensemanager.model.CategoryDto
import com.example.expensemanager.model.CreateAccountRequest
import com.example.expensemanager.model.CreateCategoryRequest
import com.example.expensemanager.model.CreateTransactionRequest
import com.example.expensemanager.model.MonthlyReportDto
import com.example.expensemanager.model.SummaryDto
import com.example.expensemanager.model.TransactionDto
import com.example.expensemanager.model.UpdateAccountRequest
import com.example.expensemanager.model.UpdateCategoryRequest
import com.example.expensemanager.model.UpsertBudgetRequest
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("api/auth/login")
    fun login(@Body request: AuthRequest): Call<AuthResponse>

    @POST("api/auth/signup")
    fun signup(@Body request: AuthRequest): Call<AuthResponse>

    @GET("api/auth/me")
    fun getProfile(): Call<UserDto>

    @PUT("api/auth/me")
    fun updateProfile(@Body request: UpdateProfileRequest): Call<UserDto>

    @GET("api/transactions")
    fun getTransactions(
        @Query("month") month: String? = null,
        @Query("type") type: String? = null,
        @Query("accountId") accountId: Long? = null,
        @Query("category") category: String? = null,
        @Query("q") query: String? = null,
    ): Call<List<TransactionDto>>

    @POST("api/transactions")
    fun createTransaction(@Body request: CreateTransactionRequest): Call<TransactionDto>

    @PUT("api/transactions/{id}")
    fun updateTransaction(@Path("id") id: Long, @Body request: CreateTransactionRequest): Call<TransactionDto>

    @DELETE("api/transactions/{id}")
    fun deleteTransaction(@Path("id") id: Long): Call<Unit>

    @GET("api/dashboard/summary")
    fun getSummary(@Query("month") month: String): Call<SummaryDto>

    @GET("api/reports/monthly")
    fun getMonthlyReport(@Query("month") month: String): Call<MonthlyReportDto>

    @GET("api/accounts")
    fun getAccounts(): Call<List<AccountDto>>

    @POST("api/accounts")
    fun createAccount(@Body request: CreateAccountRequest): Call<AccountDto>

    @PATCH("api/accounts/{id}")
    fun updateAccount(@Path("id") id: Long, @Body request: UpdateAccountRequest): Call<AccountDto>

    @DELETE("api/accounts/{id}")
    fun deleteAccount(@Path("id") id: Long): Call<Unit>

    @GET("api/categories")
    fun getCategories(@Query("kind") kind: String? = null): Call<List<CategoryDto>>

    @POST("api/categories")
    fun createCategory(@Body request: CreateCategoryRequest): Call<CategoryDto>

    @PATCH("api/categories/{id}")
    fun updateCategory(@Path("id") id: Long, @Body request: UpdateCategoryRequest): Call<CategoryDto>

    @DELETE("api/categories/{id}")
    fun deleteCategory(@Path("id") id: Long): Call<Unit>

    @GET("api/budgets")
    fun getBudgets(@Query("month") month: String): Call<List<BudgetDto>>

    @POST("api/budgets")
    fun upsertBudget(@Body request: UpsertBudgetRequest): Call<BudgetDto>
}
