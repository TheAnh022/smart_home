package com.example.smartphoneiot.fcm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.smartphoneiot.R
import com.example.smartphoneiot.ui.NotificationsActivity
import com.example.smartphoneiot.utils.SessionManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class AppFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        SessionManager(this).saveFcmToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val notif = message.notification ?: return
        showNotification(notif.title ?: "Thông báo", notif.body ?: "")
    }

    private fun showNotification(title: String, body: String) {
        val channelId = "iot_default"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(channelId, "IoT Notifications", NotificationManager.IMPORTANCE_HIGH)
            nm.createNotificationChannel(ch)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, NotificationsActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
        nm.notify(System.currentTimeMillis().toInt(), builder.build())
    }
}
