package com.example.smartphoneiot.socket

import com.example.smartphoneiot.BuildConfig
import com.example.smartphoneiot.model.Device
import com.example.smartphoneiot.model.SensorData
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONObject

object SocketManager {

    private val SERVER_URL = BuildConfig.SOCKET_URL
    private var socket: Socket? = null

    // Ket noi toi server
    fun connect() {
        if (socket?.connected() == true) return
        socket = IO.socket(SERVER_URL)
        socket?.connect()
    }

    // Lang nghe du lieu cam bien realtime tu ESP32
    // onData la ham callback - duoc goi moi khi co du lieu moi
    fun onSensorData(onData: (deviceId: String, temp: Double, hum: Double) -> Unit){
        socket?.on("sensor-data"){
            args ->
            val json = args[0] as JSONObject
            val deviceId = json.getString("deviceId")
            val temp = json.getDouble("temperature")
            val  hum = json.getDouble("humidity")
            onData(deviceId, temp,hum)
        }
    }

    // Lang nghe thay doi trang thai relay
    fun onRelayUpdate(onUpdate: (deviceId: String, relay: String, state: Boolean) -> Unit){
        socket?.on("relay-update"){
            args ->
            val json = args[0] as JSONObject
            val deviceId = json.getString("deviceId")
            val relay = json.getString("relay")
            val state = json.getBoolean("state")
            onUpdate(deviceId,relay,state)
        }
    }

    // Lang nghe trang thai on/off cua thiet bi
    fun onDeviceStatus(onStatus: (deviceId: String, isOnline: Boolean) -> Unit){
        socket?.on("device-status"){
            args ->
            val json = args[0] as JSONObject
            val deviceId = json.getString("deviceId")
            val isOnline = json.getBoolean("isOnline")
            onStatus(deviceId,isOnline)
        }
    }

    // Lang nghe notification rieng cua user (event: notification-${userId})
    fun onNotification(userId: String, onNotif: (json: JSONObject) -> Unit) {
        socket?.on("notification-$userId") { args ->
            val json = args[0] as JSONObject
            onNotif(json)
        }
    }

    fun off(event: String) {
        socket?.off(event)
    }

    // Ngat ket noi khi thoat app
    fun  disconnect(){
        socket?.disconnect()
        socket = null
    }
}