package com.example.smartphoneiot.fcm

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.smartphoneiot.utils.SessionManager
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging

object FcmHelper {

    const val PERMISSION_REQ_CODE = 4242
    private const val TAG = "FcmHelper"

    fun ensureNotificationPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val perm = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(activity, perm) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(activity, arrayOf(perm), PERMISSION_REQ_CODE)
        }
    }

    fun fetchToken(context: Context, onSaved: ((String) -> Unit)? = null) {
        if (FirebaseApp.getApps(context).isEmpty()) {
            Log.w(TAG, "Firebase chua duoc cau hinh (thieu google-services.json) - bo qua")
            return
        }
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    Log.w(TAG, "Lay FCM token that bai", task.exception)
                    return@addOnCompleteListener
                }
                val token = task.result ?: return@addOnCompleteListener
                SessionManager(context).saveFcmToken(token)
                Log.d(TAG, "FCM token saved")
                onSaved?.invoke(token)
            }
        } catch (e: Exception) {
            Log.w(TAG, "FCM khong san sang: ${e.message}")
        }
    }
}
