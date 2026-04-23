package com.example.smartphoneiot.model

data class RegisterDeviceRequest(
    val name: String,
    val location: String? = null,
)

data class RegisterDeviceResponse(
    val deviceId: String,
    val rawKey: String,
    val name: String,
)

data class UpdateDeviceRequest(
    val name: String? = null,
    val location: String? = null,
    val roomId: String? = null,
    val userId: String? = null,
    val powerConsumptionRate: Double? = null,
)
