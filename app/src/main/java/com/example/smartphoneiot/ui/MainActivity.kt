package com.example.smartphoneiot.ui

import com.example.smartphoneiot.model.Device
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.model.ControlRequest
import com.example.smartphoneiot.model.LogoutRequest
import com.example.smartphoneiot.socket.SocketManager
import com.example.smartphoneiot.utils.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvTemperature: TextView
    private lateinit var tvHumidity: TextView
    private lateinit var switchRelay1: Switch
    private lateinit var switchRelay2: Switch
    private lateinit var switchRelay3: Switch
    private lateinit var switchRelay4: Switch

    private lateinit var session: SessionManager
    private var isUpdatingSwitch = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        session = SessionManager(this)

        // Anh xa view
        tvStatus = findViewById(R.id.tvStatus)
        tvTemperature = findViewById(R.id.tvTemperature)
        tvHumidity = findViewById(R.id.tvHumidity)
        switchRelay1 = findViewById(R.id.switchRelay1)
        switchRelay2 = findViewById(R.id.switchRelay2)
        switchRelay3 = findViewById(R.id.switchRelay3)
        switchRelay4 = findViewById(R.id.switchRelay4)

        findViewById<Button>(R.id.btnDashboard).setOnClickListener {
            startActivity(Intent(this, DashboardActivity::class.java))
        }
        findViewById<Button>(R.id.btnRooms).setOnClickListener {
            startActivity(Intent(this, RoomsActivity::class.java))
        }
        findViewById<Button>(R.id.btnScenes).setOnClickListener {
            startActivity(Intent(this, ScenesActivity::class.java))
        }
        findViewById<Button>(R.id.btnDevices).setOnClickListener {
            startActivity(Intent(this, DevicesActivity::class.java))
        }
        findViewById<Button>(R.id.btnEnergy).setOnClickListener {
            startActivity(Intent(this, EnergyActivity::class.java))
        }
        findViewById<Button>(R.id.btnChart).setOnClickListener {
            startActivity(Intent(this, ChartActivity::class.java))
        }
        findViewById<Button>(R.id.btnNotifications).setOnClickListener {
            startActivity(Intent(this, NotificationsActivity::class.java))
        }
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            val token = session.getToken()
            val refresh = session.getRefreshToken()
            session.logout()
            if (token != null) {
                lifecycleScope.launch {
                    try { RetrofitClient.instance.logout(token, LogoutRequest(refresh)) } catch (_: Exception) {}
                }
            }
            startActivity(Intent(this, UserLoginActivity::class.java))
            finish()
        }

        // Load trang thai thiet bi tu server
        loadDeviceState()

        // Ket noi Socket.IO nhan realtime
        connectSocket()

        // Gan su kien cho cac Switch
        setupSwitchListeners()
    }

    // Load trang thai relay hien tai khi mo app
    private fun loadDeviceState(){
        val token = session.getToken() ?: return

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getDevices(token)
                if (response.isSuccessful){
                    val devices = response.body() ?: return@launch
                    if (devices.isEmpty()) return@launch

                    // Uu tien deviceId da luu, fallback device dau tien
                    val savedId = session.getDeviceId()
                    val device = devices.find { it.deviceId == savedId } ?: devices.first()
                    if (savedId == null) session.saveDeviceId(device.deviceId)

                    withContext(Dispatchers.Main){
                        updateDeviceUI(device)
                    }
                }
            } catch (e: Exception){

            }
        }
    }

    private fun updateDeviceUI(device: Device){
        // Trang thai online
        if(device.isOnline){
            tvStatus.text = "Online"
            tvStatus.setTextColor(getColor(android.R.color.holo_green_dark))
        }else{
            tvStatus.text = "Offline"
            tvStatus.setTextColor(getColor(android.R.color.holo_red_dark))
        }

        isUpdatingSwitch = true
        switchRelay1.isChecked = device.relayState.relay1
        switchRelay2.isChecked = device.relayState.relay2
        switchRelay3.isChecked = device.relayState.relay3
        switchRelay4.isChecked = device.relayState.relay4
        isUpdatingSwitch = false
    }

    // Gan listener cho 4 switch relay
    private fun setupSwitchListeners(){
        val switches = mapOf(
            "relay1" to switchRelay1,
            "relay2" to switchRelay2,
            "relay3" to switchRelay3,
            "relay4" to switchRelay4
        )

        switches.forEach { relayName,  switch ->
            switch.setOnCheckedChangeListener { _, isChecked ->
                // Bo qua neu dang update switch tu code (khong phai nguoi dung gat)
                if (isUpdatingSwitch) return@setOnCheckedChangeListener
                sendControlCommand(relayName, isChecked)
            }
        }
    }

    // Gui lenh bat/tat relay len server
    private fun sendControlCommand(relay: String, state: Boolean){
        val  token = session.getToken() ?: return
        val deviceId = session.getDeviceId() ?: return

        lifecycleScope.launch {
            try {
                RetrofitClient.instance.sendControl(
                    token = token,
                    body = ControlRequest(deviceId, relay, state)
                )
            } catch (e: Exception){
             // Neu loi, dao lai switch ve trang thai cu
                withContext(Dispatchers.Main){
                    isUpdatingSwitch = true
                    when (relay){
                        "relay1" -> switchRelay1.isChecked = !state
                        "relay2" -> switchRelay2.isChecked = !state
                        "relay3" -> switchRelay3.isChecked = !state
                        "relay4" -> switchRelay4.isChecked = !state
                    }
                    isUpdatingSwitch = false
                }
            }
        }
    }

    // Ket noi Socket.IO va lang nghe su kien realtime
    private fun connectSocket(){
        SocketManager.connect()

        // Nhan du lieu cam bien moi tu ESP32
        SocketManager.onSensorData { deviceId, temp, hum ->
            if (deviceId == session.getDeviceId()){
                runOnUiThread {
                    tvTemperature.text = "Temperature: ${"%.1f".format(temp)}°C"
                    tvHumidity.text = "Humidity: ${"%.1f".format(hum)}%"
                }
            }
        }

        // Nhan cap nhat relay tu dien thoai khac
        SocketManager.onRelayUpdate { deviceId, relay, state ->
            if (deviceId == session.getDeviceId()){
                runOnUiThread {
                    isUpdatingSwitch = true
                    when(relay){
                        "relay1" -> switchRelay1.isChecked = state
                        "relay2" -> switchRelay2.isChecked = state
                        "relay3" -> switchRelay3.isChecked = state
                        "relay4" -> switchRelay4.isChecked = state
                    }
                    isUpdatingSwitch = false
                }
            }
        }

        // Nhan cap nhat trang thai on/off
        SocketManager.onDeviceStatus { deviceId, isOnline ->
            if (deviceId == session.getDeviceId()){
                runOnUiThread {
                    if (isOnline) {
                        tvStatus.text = "On"
                        tvStatus.setTextColor(getColor(android.R.color.holo_green_dark))

                    } else {
                        tvStatus.text = "Off"
                        tvStatus.setTextColor(getColor(android.R.color.holo_red_dark))
                    }
                }

            }
        }
    }

    // Ngat Socket.IO khi thoat app - tranh memory leak
    override fun onDestroy() {
        super.onDestroy()
        SocketManager.disconnect()
    }
}