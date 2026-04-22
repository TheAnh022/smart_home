package com.example.smartphoneiot.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.fcm.FcmHelper
import com.example.smartphoneiot.model.UserLoginRequest
import com.example.smartphoneiot.utils.SessionManager
import kotlinx.coroutines.launch

class UserLoginActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var btnGoRegister: Button
    private lateinit var tvError: TextView
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_login)

        session = SessionManager(this)

        FcmHelper.ensureNotificationPermission(this)
        FcmHelper.fetchToken(this)

        if (session.getToken() != null && session.getUserId() != null) {
            goToMain()
            return
        }

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        btnGoRegister = findViewById(R.id.btnGoRegister)
        tvError = findViewById(R.id.tvError)

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val pass = etPassword.text.toString()
            if (email.isEmpty() || pass.isEmpty()) {
                showError("Please enter email and password")
                return@setOnClickListener
            }
            login(email, pass)
        }

        btnGoRegister.setOnClickListener {
            startActivity(Intent(this, UserRegisterActivity::class.java))
        }
    }

    private fun login(email: String, password: String) {
        btnLogin.isEnabled = false
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.loginUser(
                    UserLoginRequest(email, password, session.getFcmToken())
                )
                if (resp.isSuccessful) {
                    val body = resp.body()!!
                    session.saveToken(body.token)
                    session.saveRefreshToken(body.refreshToken)
                    session.saveUser(body.userId, body.username)
                    goToMain()
                } else {
                    showError(when (resp.code()) {
                        401 -> "Incorrect password"
                        404 -> "Account not found"
                        else -> "Error ${resp.code()}"
                    })
                }
            } catch (e: Exception) {
                showError("Cannot connect to server: ${e.message}")
            }
            btnLogin.isEnabled = true
        }
    }

    private fun showError(msg: String) {
        tvError.text = msg
        tvError.visibility = View.VISIBLE
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
