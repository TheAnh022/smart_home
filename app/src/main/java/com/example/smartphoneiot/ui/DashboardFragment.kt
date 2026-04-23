package com.example.smartphoneiot.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.utils.SessionManager
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private lateinit var session: SessionManager
    private lateinit var tvOnline: TextView
    private lateinit var tvTemp: TextView
    private lateinit var tvHum: TextView
    private lateinit var tvPm25: TextView
    private lateinit var tvActiveRelays: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_dashboard, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())

        tvOnline = view.findViewById(R.id.tvOnline)
        tvTemp = view.findViewById(R.id.tvTemp)
        tvHum = view.findViewById(R.id.tvHum)
        tvPm25 = view.findViewById(R.id.tvPm25)
        tvActiveRelays = view.findViewById(R.id.tvActiveRelays)

        view.findViewById<MaterialButton>(R.id.btnRefresh).setOnClickListener { load() }
        load()
    }

    private fun load() {
        val token = session.getToken() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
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
                    Toast.makeText(requireContext(), "Error ${resp.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
