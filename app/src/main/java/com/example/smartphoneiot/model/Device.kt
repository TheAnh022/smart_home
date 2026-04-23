package com.example.smartphoneiot.model

data class Device (
    val deviceId: String, // "room 1"
    val name: String, // "phong khach"
    val location: String = "", // "Tang 1"
    val isOnline: Boolean, // true/false
    val relayState: RelayState,
)

data class RelayState(
    val relay1: Boolean, // true = dang bat
    val relay2: Boolean,
    val relay3: Boolean,
    val relay4: Boolean
)