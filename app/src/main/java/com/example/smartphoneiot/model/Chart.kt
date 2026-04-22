package com.example.smartphoneiot.model

data class ChartResponse(
    val deviceId: String,
    val range: String,
    val bucketHours: Int,
    val dataPoints: List<ChartPoint>,
)

data class ChartPoint(
    val timestamp: String,
    val temperature: Double?,
    val humidity: Double?,
    val pm25: Double?,
    val count: Int?,
)
