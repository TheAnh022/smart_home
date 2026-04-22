package com.example.smartphoneiot.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.model.UserRegisterRequest
import kotlinx.coroutines.launch

class UserRegisterActivity : AppCompatActivity() {

    private lateinit var etUsername: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnRegister: Button
    private lateinit var tvError: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_register)

        etUsername = findViewById(R.id.etUsername)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnRegister = findViewById(R.id.btnRegister)
        tvError = findViewById(R.id.tvError)

        btnRegister.setOnClickListener {
            val u = etUsername.text.toString().trim()
            val e = etEmail.text.toString().trim()
            val p = etPassword.text.toString()
            if (u.isEmpty() || e.isEmpty() || p.length < 6) {
                showError("Please fill in all fields. Password must be at least 6 characters")
                return@setOnClickListener
            }
            register(u, e, p)
        }
    }

    private fun register(username: String, email: String, password: String) {
        btnRegister.isEnabled = false
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.registerUser(
                    UserRegisterRequest(username, email, password)
                )
                if (resp.isSuccessful) {
                    Toast.makeText(this@UserRegisterActivity, "Account created successfully", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    showError(when (resp.code()) {
                        409 -> "Email already exists"
                        400 -> "Missing required fields"
                        else -> "Error ${resp.code()}"
                    })
                }
            } catch (e: Exception) {
                showError("Cannot connect to server: ${e.message}")
            }
            btnRegister.isEnabled = true
        }
    }

    private fun showError(msg: String) {
        tvError.text = msg
        tvError.visibility = View.VISIBLE
    }
}
