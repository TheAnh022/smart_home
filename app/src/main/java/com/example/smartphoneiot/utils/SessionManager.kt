package com.example.smartphoneiot.utils

import android.content.Context

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("SmartHome", Context.MODE_PRIVATE)

    // Luu token sau khi login thanh cong
    fun saveToken(token: String){
        prefs.edit().putString("jwt_token", token).apply()
    }

    // Lay token de gui kem API call
    // Tra ve "Bearer ..." hoac null neu chua login
    fun getToken(): String? {
        val token = prefs.getString("jwt_token", null)
        return if(token != null) "Bearer $token" else null
    }

    //Lay deviceId dang dung
    fun saveDeviceId(deviceId: String){
        prefs.edit().putString("device_id", deviceId).apply()
    }

    fun getDeviceId(): String? = prefs.getString("device_id",null)

    // User account info
    fun saveUser(userId: String, username: String) {
        prefs.edit()
            .putString("user_id", userId)
            .putString("username", username)
            .apply()
    }

    fun getUserId(): String? = prefs.getString("user_id", null)
    fun getUsername(): String? = prefs.getString("username", null)

    fun saveFcmToken(token: String) {
        prefs.edit().putString("fcm_token", token).apply()
    }

    fun getFcmToken(): String? = prefs.getString("fcm_token", null)

    fun saveRefreshToken(token: String?) {
        prefs.edit().putString("refresh_token", token).apply()
    }

    fun getRefreshToken(): String? = prefs.getString("refresh_token", null)

    // Dang xuat - xoa toan bo du lieu da luu
    fun logout(){
        prefs.edit().clear().apply()
    }
}