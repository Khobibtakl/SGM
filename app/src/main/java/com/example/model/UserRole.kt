package com.example.model

enum class UserRole {
    ADMIN,
    MANAGER,
    CUSTOMER
}

data class CurrentUser(
    val id: Long = 0,
    val name: String,
    val role: UserRole,
    val loginCode: String = "",
    val phone: String = ""
)
