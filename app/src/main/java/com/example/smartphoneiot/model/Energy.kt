package com.example.smartphoneiot.model

data class EnergyStatsResponse(
    val month: String,
    val totalConsumedKwh: Double,
    val topConsumingDevices: List<EnergyDevice>,
    val recommendation: String,
)

data class EnergyDevice(
    val deviceId: String,
    val name: String,
    val consumedKwh: Double,
    val percentage: String,
)
