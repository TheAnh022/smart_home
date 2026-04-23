package com.example.smartphoneiot

import android.app.Application
import com.example.smartphoneiot.api.RetrofitClient

class SmartHomeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RetrofitClient.init(this)
    }
}
