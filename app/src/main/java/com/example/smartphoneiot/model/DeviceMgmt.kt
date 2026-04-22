package com.example.smartphoneiot.model

data class RegisterDeviceRequest(
    val deviceId: String,
    val name: String,
    val location: String? = null,
    val rawKey: String,
)

data class UpdateDeviceRequest(
    val name: String? = null,
    val location: String? = null,
    val roomId: String? = null,
    val userId: String? = null,
    val powerConsumptionRate: Double? = null,
)
