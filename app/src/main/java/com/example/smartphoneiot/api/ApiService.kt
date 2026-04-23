package com.example.smartphoneiot.api

import com.example.smartphoneiot.model.ChartResponse
import com.example.smartphoneiot.model.ControlRequest
import com.example.smartphoneiot.model.CreateRoomRequest
import com.example.smartphoneiot.model.CreateSceneRequest
import com.example.smartphoneiot.model.DashboardResponse
import com.example.smartphoneiot.model.Device
import com.example.smartphoneiot.model.EnergyStatsResponse
import com.example.smartphoneiot.model.LoginRequest
import com.example.smartphoneiot.model.LoginResponse
import com.example.smartphoneiot.model.LogoutRequest
import com.example.smartphoneiot.model.NotificationDto
import com.example.smartphoneiot.model.RefreshRequest
import com.example.smartphoneiot.model.RefreshResponse
import com.example.smartphoneiot.model.RegisterDeviceRequest
import com.example.smartphoneiot.model.RegisterDeviceResponse
import com.example.smartphoneiot.model.Room
import com.example.smartphoneiot.model.Scene
import com.example.smartphoneiot.model.Telemetry
import com.example.smartphoneiot.model.UnreadCount
import com.example.smartphoneiot.model.UpdateDeviceRequest
import com.example.smartphoneiot.model.UserLoginRequest
import com.example.smartphoneiot.model.UserLoginResponse
import com.example.smartphoneiot.model.UserRegisterRequest
import com.example.smartphoneiot.model.UserRegisterResponse
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<LoginResponse>

    @GET("api/devices")
    suspend fun getDevices(@Header("Authorization") token: String): Response<List<Device>>

    @POST("api/control")
    suspend fun sendControl(
        @Header("Authorization") token: String,
        @Body body: ControlRequest
    ): Response<Any>

    @GET("api/telemetry")
    suspend fun getTelemetry(
        @Header("Authorization") token: String,
        @Query("deviceId") deviceId: String,
        @Query("limit") limit: Int = 50
    ): Response<List<Telemetry>>

    // User auth
    @POST("api/auth/register-user")
    suspend fun registerUser(@Body body: UserRegisterRequest): Response<UserRegisterResponse>

    @POST("api/auth/login-user")
    suspend fun loginUser(@Body body: UserLoginRequest): Response<UserLoginResponse>

    @POST("api/auth/refresh")
    suspend fun refreshToken(@Body body: RefreshRequest): Response<RefreshResponse>

    @POST("api/auth/logout")
    suspend fun logout(
        @Header("Authorization") token: String,
        @Body body: LogoutRequest
    ): Response<Map<String, Boolean>>

    // Rooms
    @GET("api/rooms")
    suspend fun getRooms(@Header("Authorization") token: String): Response<List<Room>>

    @POST("api/rooms")
    suspend fun createRoom(
        @Header("Authorization") token: String,
        @Body body: CreateRoomRequest
    ): Response<Room>

    // Scenes
    @GET("api/scenes")
    suspend fun getScenes(@Header("Authorization") token: String): Response<List<Scene>>

    @POST("api/scenes")
    suspend fun createScene(
        @Header("Authorization") token: String,
        @Body body: CreateSceneRequest
    ): Response<Scene>

    @POST("api/scenes/{id}/execute")
    suspend fun executeScene(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Response<Any>

    // Dashboard
    @GET("api/telemetry/dashboard")
    suspend fun getDashboard(@Header("Authorization") token: String): Response<DashboardResponse>

    // Telemetry chart
    @GET("api/telemetry/chart")
    suspend fun getChart(
        @Header("Authorization") token: String,
        @Query("deviceId") deviceId: String,
        @Query("range") range: String = "24h"
    ): Response<ChartResponse>

    // Energy
    @GET("api/energy/stats")
    suspend fun getEnergyStats(
        @Header("Authorization") token: String,
        @Query("month") month: String
    ): Response<EnergyStatsResponse>

    // Notifications
    @GET("api/notifications")
    suspend fun getNotifications(
        @Header("Authorization") token: String,
        @Query("limit") limit: Int = 50,
        @Query("unreadOnly") unreadOnly: Boolean? = null
    ): Response<List<NotificationDto>>

    @GET("api/notifications/unread-count")
    suspend fun getUnreadCount(@Header("Authorization") token: String): Response<UnreadCount>

    @PATCH("api/notifications/{id}/read")
    suspend fun markRead(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Response<NotificationDto>

    @PATCH("api/notifications/read-all")
    suspend fun markAllRead(@Header("Authorization") token: String): Response<Map<String, Int>>

    @DELETE("api/notifications/{id}")
    suspend fun deleteNotification(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Response<Map<String, Boolean>>

    // Device management
    @POST("api/auth/register")
    suspend fun registerDevice(@Body body: RegisterDeviceRequest): Response<RegisterDeviceResponse>

    @PUT("api/devices/{deviceId}")
    suspend fun updateDevice(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Body body: UpdateDeviceRequest
    ): Response<Device>

    @DELETE("api/devices/{deviceId}")
    suspend fun deleteDevice(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<Map<String, Boolean>>
}
