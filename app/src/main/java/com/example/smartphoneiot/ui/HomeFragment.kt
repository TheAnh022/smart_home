package com.example.smartphoneiot.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.model.ControlRequest
import com.example.smartphoneiot.model.Device
import com.example.smartphoneiot.socket.SocketManager
import com.example.smartphoneiot.utils.SessionManager
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.lifecycle.lifecycleScope

class HomeFragment : Fragment() {

    private lateinit var session: SessionManager
    private lateinit var ivStatusDot: ImageView
    private lateinit var tvStatusLabel: TextView
    private lateinit var tvTemperature: TextView
    private lateinit var tvHumidity: TextView
    private lateinit var switchRelay1: SwitchMaterial
    private lateinit var switchRelay2: SwitchMaterial
    private lateinit var switchRelay3: SwitchMaterial
    private lateinit var switchRelay4: SwitchMaterial
    private var isUpdatingSwitch = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_home, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())

        ivStatusDot = view.findViewById(R.id.ivStatusDot)
        tvStatusLabel = view.findViewById(R.id.tvStatusLabel)
        tvTemperature = view.findViewById(R.id.tvTemperature)
        tvHumidity = view.findViewById(R.id.tvHumidity)
        switchRelay1 = view.findViewById(R.id.switchRelay1)
        switchRelay2 = view.findViewById(R.id.switchRelay2)
        switchRelay3 = view.findViewById(R.id.switchRelay3)
        switchRelay4 = view.findViewById(R.id.switchRelay4)

        setupSwitchListeners()
    }

    override fun onStart() {
        super.onStart()
        loadDeviceState()
        connectSocket()
    }

    override fun onStop() {
        super.onStop()
        SocketManager.off("sensor-data")
        SocketManager.off("relay-update")
        SocketManager.off("device-status")
    }

    private fun loadDeviceState() {
        val token = session.getToken() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getDevices(token)
                if (response.isSuccessful) {
                    val devices = response.body() ?: return@launch
                    if (devices.isEmpty()) return@launch
                    val savedId = session.getDeviceId()
                    val device = devices.find { it.deviceId == savedId } ?: devices.first()
                    if (savedId == null) session.saveDeviceId(device.deviceId)
                    withContext(Dispatchers.Main) { updateDeviceUI(device) }
                }
            } catch (_: Exception) {}
        }
    }

    private fun updateDeviceUI(device: Device) {
        val online = device.isOnline
        ivStatusDot.setImageResource(if (online) R.drawable.dot_online else R.drawable.dot_offline)
        tvStatusLabel.text = getString(if (online) R.string.status_online else R.string.status_offline)
        isUpdatingSwitch = true
        switchRelay1.isChecked = device.relayState.relay1
        switchRelay2.isChecked = device.relayState.relay2
        switchRelay3.isChecked = device.relayState.relay3
        switchRelay4.isChecked = device.relayState.relay4
        isUpdatingSwitch = false
    }

    private fun setupSwitchListeners() {
        mapOf("relay1" to switchRelay1, "relay2" to switchRelay2, "relay3" to switchRelay3, "relay4" to switchRelay4)
            .forEach { (relay, sw) ->
                sw.setOnCheckedChangeListener { _, isChecked ->
                    if (!isUpdatingSwitch) sendControlCommand(relay, isChecked)
                }
            }
    }

    private fun sendControlCommand(relay: String, state: Boolean) {
        val token = session.getToken() ?: return
        val deviceId = session.getDeviceId() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                RetrofitClient.instance.sendControl(token, ControlRequest(deviceId, relay, state))
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    isUpdatingSwitch = true
                    when (relay) {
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

    private fun connectSocket() {
        SocketManager.connect()
        SocketManager.onSensorData { deviceId, temp, hum ->
            if (deviceId == session.getDeviceId()) {
                requireActivity().runOnUiThread {
                    tvTemperature.text = "Temperature: ${"%.1f".format(temp)}°C"
                    tvHumidity.text = "Humidity: ${"%.1f".format(hum)}%"
                }
            }
        }
        SocketManager.onRelayUpdate { deviceId, relay, state ->
            if (deviceId == session.getDeviceId()) {
                requireActivity().runOnUiThread {
                    isUpdatingSwitch = true
                    when (relay) {
                        "relay1" -> switchRelay1.isChecked = state
                        "relay2" -> switchRelay2.isChecked = state
                        "relay3" -> switchRelay3.isChecked = state
                        "relay4" -> switchRelay4.isChecked = state
                    }
                    isUpdatingSwitch = false
                }
            }
        }
        SocketManager.onDeviceStatus { deviceId, isOnline ->
            if (deviceId == session.getDeviceId()) {
                requireActivity().runOnUiThread {
                    ivStatusDot.setImageResource(if (isOnline) R.drawable.dot_online else R.drawable.dot_offline)
                    tvStatusLabel.text = getString(if (isOnline) R.string.status_online else R.string.status_offline)
                }
            }
        }
    }
}
