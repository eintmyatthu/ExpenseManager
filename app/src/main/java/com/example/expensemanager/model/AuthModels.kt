package com.example.expensemanager.model

data class AuthRequest(
    val name: String? = null,
    val email: String,
    val password: String,
    val preferredCurrency: String? = null
)

data class UserDto(
    val id: Long,
    val name: String,
    val email: String,
    val preferredCurrency: String? = "USD",
    val photoBase64: String? = null,
    val photoMimeType: String? = null
)

data class AuthResponse(
    val token: String,
    val user: UserDto
)

data class UpdateProfileRequest(
    val name: String? = null,
    val email: String? = null,
    val password: String? = null,
    val preferredCurrency: String? = null,
    val photoBase64: String? = null,
    val photoMimeType: String? = null,
    val removePhoto: Boolean? = null
)
