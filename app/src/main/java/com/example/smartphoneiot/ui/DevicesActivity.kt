package com.example.smartphoneiot.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.model.Device
import com.example.smartphoneiot.model.RegisterDeviceRequest
import com.example.smartphoneiot.model.Room
import com.example.smartphoneiot.model.UpdateDeviceRequest
import com.example.smartphoneiot.utils.SessionManager
import kotlinx.coroutines.launch

class DevicesActivity : AppCompatActivity() {

    private lateinit var session: SessionManager
    private lateinit var rv: RecyclerView
    private val items = mutableListOf<Device>()
    private val rooms = mutableListOf<Room>()
    private val adapter = DeviceAdapter(items) { d -> showEditDialog(d) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_devices)

        session = SessionManager(this)
        rv = findViewById(R.id.rvDevices)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        findViewById<Button>(R.id.btnAdd).setOnClickListener { showAddDialog() }

        loadRooms()
        load()
    }

    private fun load() {
        val token = session.getToken() ?: return
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.getDevices(token)
                if (resp.isSuccessful) {
                    items.clear()
                    items.addAll(resp.body() ?: emptyList())
                    adapter.notifyDataSetChanged()
                }
            } catch (e: Exception) {
                Toast.makeText(this@DevicesActivity, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadRooms() {
        val token = session.getToken() ?: return
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.getRooms(token)
                if (resp.isSuccessful) {
                    rooms.clear()
                    rooms.addAll(resp.body() ?: emptyList())
                }
            } catch (_: Exception) {}
        }
    }

    private fun showAddDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_add_device, null)
        val etName = view.findViewById<EditText>(R.id.etName)
        val etLocation = view.findViewById<EditText>(R.id.etLocation)

        AlertDialog.Builder(this)
            .setTitle("Add Device")
            .setView(view)
            .setPositiveButton("Register + Claim") { _, _ ->
                val name = etName.text.toString().trim()
                val location = etLocation.text.toString().trim()
                if (name.isEmpty()) {
                    Toast.makeText(this, "Name is required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                addAndClaim(name, location.ifEmpty { null })
            }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    private fun addAndClaim(name: String, location: String?) {
        val token = session.getToken() ?: return
        val userId = session.getUserId() ?: return
        lifecycleScope.launch {
            try {
                val reg = RetrofitClient.instance.registerDevice(
                    RegisterDeviceRequest(name, location)
                )
                if (!reg.isSuccessful) {
                    Toast.makeText(this@DevicesActivity, "Registration error ${reg.code()}", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val deviceId = reg.body()?.deviceId ?: run {
                    Toast.makeText(this@DevicesActivity, "No deviceId in response", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val upd = RetrofitClient.instance.updateDevice(
                    token, deviceId, UpdateDeviceRequest(userId = userId)
                )
                if (upd.isSuccessful) {
                    Toast.makeText(this@DevicesActivity, "Device added", Toast.LENGTH_SHORT).show()
                    load()
                } else {
                    Toast.makeText(this@DevicesActivity, "Claim error ${upd.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@DevicesActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showEditDialog(device: Device) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_device, null)
        val etName = view.findViewById<EditText>(R.id.etName)
        val etLocation = view.findViewById<EditText>(R.id.etLocation)
        val etPower = view.findViewById<EditText>(R.id.etPower)
        val spRoom = view.findViewById<Spinner>(R.id.spRoom)

        etName.setText(device.name)
        etLocation.setText(device.location)

        val roomLabels = mutableListOf("(No room assigned)").apply {
            addAll(rooms.map { it.name })
        }
        spRoom.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, roomLabels)

        AlertDialog.Builder(this)
            .setTitle(device.name)
            .setView(view)
            .setPositiveButton("Save") { _, _ ->
                val roomIdx = spRoom.selectedItemPosition
                val roomId = if (roomIdx == 0) "" else rooms[roomIdx - 1].roomId
                val power = etPower.text.toString().toDoubleOrNull()
                update(device, etName.text.toString(), etLocation.text.toString(), roomId, power)
            }
            .setNeutralButton("Delete") { _, _ -> confirmDelete(device) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun update(device: Device, name: String, location: String, roomId: String, power: Double?) {
        val token = session.getToken() ?: return
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.updateDevice(
                    token, device.deviceId,
                    UpdateDeviceRequest(
                        name = name.ifEmpty { null },
                        location = location,
                        roomId = roomId,
                        powerConsumptionRate = power
                    )
                )
                if (resp.isSuccessful) {
                    Toast.makeText(this@DevicesActivity, "Saved", Toast.LENGTH_SHORT).show()
                    load()
                } else {
                    Toast.makeText(this@DevicesActivity, "Error ${resp.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@DevicesActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun confirmDelete(device: Device) {
        AlertDialog.Builder(this)
            .setTitle("Delete ${device.name}?")
            .setMessage("This will remove all telemetry and energy logs for this device.")
            .setPositiveButton("Delete") { _, _ -> deleteDevice(device) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteDevice(device: Device) {
        val token = session.getToken() ?: return
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.deleteDevice(token, device.deviceId)
                if (resp.isSuccessful) {
                    Toast.makeText(this@DevicesActivity, "Device deleted", Toast.LENGTH_SHORT).show()
                    load()
                } else {
                    Toast.makeText(this@DevicesActivity, "Error ${resp.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@DevicesActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private class DeviceAdapter(
        private val items: List<Device>,
        private val onClick: (Device) -> Unit
    ) : RecyclerView.Adapter<DeviceAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.tvName)
            val meta: TextView = v.findViewById(R.id.tvMeta)
            val status: ImageView = v.findViewById(R.id.ivStatus)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_device, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val d = items[position]
            holder.name.text = d.name
            val statusText = if (d.isOnline) "Online" else "Offline"
            holder.meta.text = "${d.deviceId} · ${d.location.ifEmpty { "—" }} · $statusText"
            holder.status.setImageResource(
                if (d.isOnline) R.drawable.dot_online else R.drawable.dot_offline
            )
            holder.itemView.setOnClickListener { onClick(d) }
        }

        override fun getItemCount(): Int = items.size
    }
}
