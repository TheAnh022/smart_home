package com.example.smartphoneiot.ui

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.utils.SessionManager
import kotlinx.coroutines.launch

class DashboardActivity : AppCompatActivity() {

    private lateinit var session: SessionManager
    private lateinit var tvOnline: TextView
    private lateinit var tvTemp: TextView
    private lateinit var tvHum: TextView
    private lateinit var tvPm25: TextView
    private lateinit var tvActiveRelays: TextView
    private lateinit var btnRefresh: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        session = SessionManager(this)
        tvOnline = findViewById(R.id.tvOnline)
        tvTemp = findViewById(R.id.tvTemp)
        tvHum = findViewById(R.id.tvHum)
        tvPm25 = findViewById(R.id.tvPm25)
        tvActiveRelays = findViewById(R.id.tvActiveRelays)
        btnRefresh = findViewById(R.id.btnRefresh)

        btnRefresh.setOnClickListener { load() }
        load()
    }

    private fun load() {
        val token = session.getToken() ?: return
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.getDashboard(token)
                if (resp.isSuccessful) {
                    val d = resp.body() ?: return@launch
                    tvOnline.text = "Devices online: ${d.totalDevicesOnline}"
                    tvTemp.text = "Temperature: %.1f°C".format(d.sensors.temperature)
                    tvHum.text = "Humidity: %.1f%%".format(d.sensors.humidity)
                    tvPm25.text = "PM2.5: %.1f".format(d.sensors.pm25)
                    tvActiveRelays.text = if (d.activeRelays.isEmpty()) "(None)"
                        else d.activeRelays.joinToString("\n") { "${it.name} - ${it.relay}" }
                } else {
                    Toast.makeText(this@DashboardActivity, "Error ${resp.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@DashboardActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
