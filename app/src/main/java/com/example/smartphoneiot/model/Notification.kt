package com.example.smartphoneiot.model

data class NotificationDto(
    val _id: String,
    val userId: String,
    val title: String,
    val message: String,
    val type: String,
    val isRead: Boolean,
    val createdAt: String,
)

data class UnreadCount(val count: Int)
