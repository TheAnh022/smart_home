package com.example.smartphoneiot.model

data class Telemetry (
    val deviceId: String,
    val timestamp: String,
    val data: SensorData,
)

data class SensorData(
    val temperature: Double,
    val humidity: Double,
)