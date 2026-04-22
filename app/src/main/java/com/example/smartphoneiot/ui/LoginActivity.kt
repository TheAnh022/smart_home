package com.example.smartphoneiot.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.model.LoginRequest
import com.example.smartphoneiot.utils.SessionManager
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var etDeviceId: EditText
    private lateinit var etApiKey: EditText
    private lateinit var btnLogin: Button
    private lateinit var tvError: TextView
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        // Khoi tao SessionManager
        session = SessionManager(this)

        // Neu da co token thi bo qua man login, vao thang MainActivity
        if (session.getToken() != null){
            goToMain()
            return
        }

        // Tim view theo ID trong XML
        etDeviceId = findViewById(R.id.etDeviceId)
        etApiKey = findViewById(R.id.etApiKey)
        btnLogin = findViewById(R.id.btnLogin)
        tvError = findViewById(R.id.tvError)

        btnLogin.setOnClickListener {
            val deviceId = etDeviceId.text.toString().trim()
            val rawKey = etApiKey.text.toString().trim()

            if (deviceId.isEmpty() || rawKey.isEmpty()){
                showError("Vui long nhap day du thong tin")
                return@setOnClickListener
            }

            login(deviceId, rawKey)
        }
    }

    private fun login(deviceId: String, rawKey: String){
        btnLogin.isEnabled = false
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.login(
                    LoginRequest(deviceId, rawKey)
                )
                if (response.isSuccessful){
                    val body = response.body()!!
                    session.saveToken(body.token)
                    session.saveDeviceId(body.deviceId)
                    goToMain()
                }else{
                    showError("Sai Device ID hoac API Key")
                }
            } catch (e: Exception){
                showError("Khong ket noi duoc server: ${e.message}")
            }

            btnLogin.isEnabled = true
        }
    }

    private fun showError(msg: String){
        tvError.text = msg
        tvError.visibility = View.VISIBLE
    }

    private fun goToMain(){
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}