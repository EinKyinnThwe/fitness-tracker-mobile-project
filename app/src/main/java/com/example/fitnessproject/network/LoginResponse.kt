package com.example.fitnessproject.network

data class User (
    val id: Int,
    val username: String?,
    val email: String?
)

data class LoginResponse(
    val status: Boolean,
    val message: String,
    val user:User?
)
