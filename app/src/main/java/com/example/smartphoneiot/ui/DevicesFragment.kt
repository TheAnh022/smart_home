package com.example.smartphoneiot.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.model.Device
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.example.smartphoneiot.model.RegisterDeviceRequest
import com.example.smartphoneiot.model.Room
import com.example.smartphoneiot.model.UpdateDeviceRequest
import com.example.smartphoneiot.utils.SessionManager
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class DevicesFragment : Fragment() {

    private lateinit var session: SessionManager
    private val items = mutableListOf<Device>()
    private val rooms = mutableListOf<Room>()
    private val adapter = DeviceAdapter(items) { d -> showEditDialog(d) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_devices, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())

        val rv = view.findViewById<RecyclerView>(R.id.rvDevices)
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        view.findViewById<MaterialButton>(R.id.btnAdd).setOnClickListener { showAddDialog() }

        loadRooms()
        load()
    }

    private fun load() {
        val token = session.getToken() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.getDevices(token)
                if (resp.isSuccessful) {
                    items.clear()
                    items.addAll(resp.body() ?: emptyList())
                    adapter.notifyDataSetChanged()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadRooms() {
        val token = session.getToken() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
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
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_device, null)
        val etName     = view.findViewById<EditText>(R.id.etName)
        val etLocation = view.findViewById<EditText>(R.id.etLocation)

        AlertDialog.Builder(requireContext())
            .setTitle("Add Device")
            .setView(view)
            .setPositiveButton("Register") { _, _ ->
                val name     = etName.text.toString().trim()
                val location = etLocation.text.toString().trim()
                if (name.isEmpty()) {
                    Toast.makeText(requireContext(), "Device name required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                addAndClaim(name, location.ifEmpty { null })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addAndClaim(name: String, location: String?) {
        val token  = session.getToken()  ?: return
        val userId = session.getUserId() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val reg = RetrofitClient.instance.registerDevice(RegisterDeviceRequest(name, location))
                if (!reg.isSuccessful) {
                    Toast.makeText(requireContext(), "Registration error ${reg.code()}", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val body = reg.body()!!
                val upd = RetrofitClient.instance.updateDevice(token, body.deviceId, UpdateDeviceRequest(userId = userId))
                if (upd.isSuccessful) {
                    load()
                    showCredentials(body.deviceId, body.rawKey)
                } else {
                    Toast.makeText(requireContext(), "Claim error ${upd.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showCredentials(deviceId: String, rawKey: String) {
        val msg = "Device ID:\n$deviceId\n\nAPI Key:\n$rawKey\n\n⚠ Copy ngay — API Key chỉ hiển thị một lần!"
        AlertDialog.Builder(requireContext())
            .setTitle("Device đã tạo")
            .setMessage(msg)
            .setPositiveButton("Copy tất cả") { _, _ ->
                val clip = ClipData.newPlainText("esp32_credentials",
                    "DEVICE_ID=$deviceId\nDEVICE_KEY=$rawKey")
                val cm = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(clip)
                Toast.makeText(requireContext(), "Đã copy vào clipboard", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Đóng", null)
            .setCancelable(false)
            .show()
    }

    private fun showEditDialog(device: Device) {
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_device, null)
        val etName = view.findViewById<EditText>(R.id.etName)
        val etLocation = view.findViewById<EditText>(R.id.etLocation)
        val etPower = view.findViewById<EditText>(R.id.etPower)
        val spRoom = view.findViewById<Spinner>(R.id.spRoom)

        etName.setText(device.name)
        etLocation.setText(device.location)

        val roomLabels = mutableListOf("(No room assigned)").apply { addAll(rooms.map { it.name }) }
        spRoom.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, roomLabels)

        AlertDialog.Builder(requireContext())
            .setTitle(device.name)
            .setView(view)
            .setPositiveButton("Save") { _, _ ->
                val roomIdx = spRoom.selectedItemPosition
                val roomId = if (roomIdx == 0) "" else rooms[roomIdx - 1].roomId
                val power = etPower.text.toString().toDoubleOrNull()
                updateDevice(device, etName.text.toString(), etLocation.text.toString(), roomId, power)
            }
            .setNeutralButton("Delete") { _, _ -> confirmDelete(device) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateDevice(device: Device, name: String, location: String, roomId: String, power: Double?) {
        val token = session.getToken() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.updateDevice(
                    token, device.deviceId,
                    UpdateDeviceRequest(name = name.ifEmpty { null }, location = location, roomId = roomId, powerConsumptionRate = power)
                )
                if (resp.isSuccessful) {
                    Toast.makeText(requireContext(), "Saved", Toast.LENGTH_SHORT).show()
                    load()
                } else {
                    Toast.makeText(requireContext(), "Error ${resp.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun confirmDelete(device: Device) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete ${device.name}?")
            .setMessage("This will remove all telemetry and energy logs for this device.")
            .setPositiveButton("Delete") { _, _ -> deleteDevice(device) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteDevice(device: Device) {
        val token = session.getToken() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.deleteDevice(token, device.deviceId)
                if (resp.isSuccessful) {
                    Toast.makeText(requireContext(), "Device deleted", Toast.LENGTH_SHORT).show()
                    load()
                } else {
                    Toast.makeText(requireContext(), "Error ${resp.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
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
            val ivStatus: ImageView = v.findViewById(R.id.ivStatus)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_device, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val d = items[position]
            holder.name.text = d.name
            holder.meta.text = "${d.deviceId} · ${d.location.ifEmpty { "—" }}"
            holder.ivStatus.setImageResource(
                if (d.isOnline) R.drawable.dot_online else R.drawable.dot_offline
            )
            holder.itemView.setOnClickListener { onClick(d) }
        }

        override fun getItemCount() = items.size
    }
}
