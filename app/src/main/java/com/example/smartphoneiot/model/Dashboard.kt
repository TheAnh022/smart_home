package com.example.smartphoneiot.model

data class DashboardResponse(
    val totalDevicesOnline: Int,
    val sensors: SensorSnapshot,
    val activeRelays: List<ActiveRelay>,
)

data class SensorSnapshot(
    val temperature: Double,
    val humidity: Double,
    val pm25: Double,
)

data class ActiveRelay(
    val deviceId: String,
    val relay: String,
    val name: String,
)
