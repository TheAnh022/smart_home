package com.example.smartphoneiot.model

data class Scene(
    val _id: String,
    val name: String,
    val icon: String,
    val actions: List<Map<String, Any?>>,
)

data class CreateSceneRequest(
    val name: String,
    val icon: String? = null,
    val actions: List<Map<String, Any?>>,
)
