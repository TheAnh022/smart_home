package com.example.smartphoneiot.model

data class Room(
    val roomId: String,
    val name: String,
    val icon: String,
    val deviceCount: Int,
)

data class CreateRoomRequest(
    val name: String,
    val icon: String? = null,
)
