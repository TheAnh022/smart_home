package com.example.smartphoneiot.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.model.CreateRoomRequest
import com.example.smartphoneiot.model.Room
import com.example.smartphoneiot.utils.SessionManager
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class RoomsFragment : Fragment() {

    private lateinit var session: SessionManager
    private val rooms = mutableListOf<Room>()
    private val adapter = RoomAdapter(rooms)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_rooms, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())

        val rv = view.findViewById<RecyclerView>(R.id.rvRooms)
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        val etNewRoom = view.findViewById<EditText>(R.id.etNewRoom)
        view.findViewById<MaterialButton>(R.id.btnAddRoom).setOnClickListener {
            val name = etNewRoom.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(requireContext(), "Enter room name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            createRoom(name, etNewRoom)
        }

        loadRooms()
    }

    private fun loadRooms() {
        val token = session.getToken() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.getRooms(token)
                if (resp.isSuccessful) {
                    rooms.clear()
                    rooms.addAll(resp.body() ?: emptyList())
                    adapter.notifyDataSetChanged()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun createRoom(name: String, etNewRoom: EditText) {
        val token = session.getToken() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.createRoom(token, CreateRoomRequest(name))
                if (resp.isSuccessful) {
                    etNewRoom.setText("")
                    loadRooms()
                } else {
                    Toast.makeText(requireContext(), "Error ${resp.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private class RoomAdapter(private val items: List<Room>) : RecyclerView.Adapter<RoomAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.tvName)
            val count: TextView = v.findViewById(R.id.tvDeviceCount)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_room, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val r = items[position]
            holder.name.text = r.name
            holder.count.text = "${r.deviceCount} device(s)"
        }

        override fun getItemCount() = items.size
    }
}
