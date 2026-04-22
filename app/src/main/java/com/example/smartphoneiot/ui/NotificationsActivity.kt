package com.example.smartphoneiot.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.model.NotificationDto
import com.example.smartphoneiot.socket.SocketManager
import com.example.smartphoneiot.utils.SessionManager
import kotlinx.coroutines.launch

class NotificationsActivity : AppCompatActivity() {

    private lateinit var session: SessionManager
    private lateinit var rv: RecyclerView
    private lateinit var btnReadAll: Button
    private val items = mutableListOf<NotificationDto>()
    private val adapter = NotifAdapter(items) { notif -> markRead(notif) }
    private var socketEvent: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        session = SessionManager(this)
        rv = findViewById(R.id.rvNotifs)
        btnReadAll = findViewById(R.id.btnReadAll)

        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        btnReadAll.setOnClickListener { readAll() }

        load()
        connectSocket()
    }

    private fun load() {
        val token = session.getToken() ?: return
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.getNotifications(token)
                if (resp.isSuccessful) {
                    items.clear()
                    items.addAll(resp.body() ?: emptyList())
                    adapter.notifyDataSetChanged()
                }
            } catch (e: Exception) {
                Toast.makeText(this@NotificationsActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun markRead(notif: NotificationDto) {
        if (notif.isRead) return
        val token = session.getToken() ?: return
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.markRead(token, notif._id)
                if (resp.isSuccessful) {
                    val idx = items.indexOfFirst { it._id == notif._id }
                    if (idx >= 0) {
                        items[idx] = notif.copy(isRead = true)
                        adapter.notifyItemChanged(idx)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private fun readAll() {
        val token = session.getToken() ?: return
        lifecycleScope.launch {
            try {
                RetrofitClient.instance.markAllRead(token)
                load()
            } catch (e: Exception) {
                Toast.makeText(this@NotificationsActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun connectSocket() {
        val userId = session.getUserId() ?: return
        SocketManager.connect()
        socketEvent = "notification-$userId"
        SocketManager.onNotification(userId) { json ->
            runOnUiThread {
                val notif = NotificationDto(
                    _id = json.optString("_id"),
                    userId = json.optString("userId"),
                    title = json.optString("title"),
                    message = json.optString("message"),
                    type = json.optString("type", "INFO"),
                    isRead = json.optBoolean("isRead", false),
                    createdAt = json.optString("createdAt"),
                )
                items.add(0, notif)
                adapter.notifyItemInserted(0)
                rv.scrollToPosition(0)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        socketEvent?.let { SocketManager.off(it) }
    }

    private class NotifAdapter(
        private val items: List<NotificationDto>,
        private val onClick: (NotificationDto) -> Unit
    ) : RecyclerView.Adapter<NotifAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val title: TextView = v.findViewById(R.id.tvTitle)
            val message: TextView = v.findViewById(R.id.tvMessage)
            val time: TextView = v.findViewById(R.id.tvTime)
            val unread: TextView = v.findViewById(R.id.tvUnread)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_notification, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val n = items[position]
            holder.title.text = n.title
            holder.message.text = n.message
            holder.time.text = n.createdAt
            holder.unread.visibility = if (n.isRead) View.GONE else View.VISIBLE
            holder.itemView.setOnClickListener { onClick(n) }
        }

        override fun getItemCount(): Int = items.size
    }
}
