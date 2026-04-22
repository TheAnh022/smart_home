package com.example.smartphoneiot.model

data class LoginRequest(
    val deviceId: String,
    val rawKey: String,
)

// Response server tra ve sau khi login thanh cong
data class LoginResponse(
    val token: String,  // JWT token
    val deviceId: String,
    val name: String,
)

// Request body khi dieu khien relay
data class ControlRequest(
    val deviceId: String, // "room 1"
    val relay: String, // "relay 1"
    val state: Boolean, // true = bat, false = tat
)

// User auth (account-level, khac device login)
data class UserRegisterRequest(
    val username: String,
    val email: String,
    val password: String,
)

data class UserRegisterResponse(
    val message: String,
    val userId: String,
)

data class UserLoginRequest(
    val email: String,
    val password: String,
    val fcmToken: String? = null,
)

data class UserLoginResponse(
    val token: String,
    val refreshToken: String? = null,
    val refreshExpiresAt: String? = null,
    val userId: String,
    val username: String,
)

data class RefreshRequest(val refreshToken: String)

data class RefreshResponse(
    val token: String,
    val refreshToken: String,
    val refreshExpiresAt: String? = null,
)

data class LogoutRequest(val refreshToken: String? = null)
