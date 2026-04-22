package com.example.smartphoneiot.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.model.CreateRoomRequest
import com.example.smartphoneiot.model.Room
import com.example.smartphoneiot.utils.SessionManager
import kotlinx.coroutines.launch

class RoomsActivity : AppCompatActivity() {

    private lateinit var session: SessionManager
    private lateinit var rv: RecyclerView
    private lateinit var etNew: EditText
    private lateinit var btnAdd: Button
    private val rooms = mutableListOf<Room>()
    private val adapter = RoomAdapter(rooms)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rooms)

        session = SessionManager(this)
        rv = findViewById(R.id.rvRooms)
        etNew = findViewById(R.id.etNewRoom)
        btnAdd = findViewById(R.id.btnAddRoom)

        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        btnAdd.setOnClickListener {
            val name = etNew.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "Enter room name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            createRoom(name)
        }

        loadRooms()
    }

    private fun loadRooms() {
        val token = session.getToken() ?: return
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.getRooms(token)
                if (resp.isSuccessful) {
                    rooms.clear()
                    rooms.addAll(resp.body() ?: emptyList())
                    adapter.notifyDataSetChanged()
                }
            } catch (e: Exception) {
                Toast.makeText(this@RoomsActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun createRoom(name: String) {
        val token = session.getToken() ?: return
        btnAdd.isEnabled = false
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.createRoom(token, CreateRoomRequest(name))
                if (resp.isSuccessful) {
                    etNew.setText("")
                    loadRooms()
                } else {
                    Toast.makeText(this@RoomsActivity, "Error ${resp.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@RoomsActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
            btnAdd.isEnabled = true
        }
    }

    private class RoomAdapter(private val items: List<Room>) :
        RecyclerView.Adapter<RoomAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.tvName)
            val count: TextView = v.findViewById(R.id.tvDeviceCount)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_room, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val r = items[position]
            holder.name.text = r.name
            holder.count.text = "${r.deviceCount} device(s)"
        }

        override fun getItemCount(): Int = items.size
    }
}
