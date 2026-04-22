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
import com.example.smartphoneiot.model.EnergyDevice
import com.example.smartphoneiot.utils.SessionManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class EnergyActivity : AppCompatActivity() {

    private lateinit var session: SessionManager
    private lateinit var etMonth: EditText
    private lateinit var btnLoad: Button
    private lateinit var tvTotal: TextView
    private lateinit var tvRecommendation: TextView
    private lateinit var rv: RecyclerView
    private val items = mutableListOf<EnergyDevice>()
    private val adapter = EnergyAdapter(items)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_energy)

        session = SessionManager(this)
        etMonth = findViewById(R.id.etMonth)
        btnLoad = findViewById(R.id.btnLoad)
        tvTotal = findViewById(R.id.tvTotal)
        tvRecommendation = findViewById(R.id.tvRecommendation)
        rv = findViewById(R.id.rvDevices)

        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        etMonth.setText(currentMonth())
        btnLoad.setOnClickListener { load() }
        load()
    }

    private fun currentMonth(): String {
        val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
        return fmt.format(Calendar.getInstance().time)
    }

    private fun load() {
        val token = session.getToken() ?: return
        val month = etMonth.text.toString().trim()
        if (!month.matches(Regex("^\\d{4}-\\d{2}$"))) {
            Toast.makeText(this, "Format: YYYY-MM", Toast.LENGTH_SHORT).show()
            return
        }
        btnLoad.isEnabled = false
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.getEnergyStats(token, month)
                if (resp.isSuccessful) {
                    val body = resp.body()
                    if (body != null) {
                        tvTotal.text = "Total: %.3f kWh".format(body.totalConsumedKwh)
                        tvRecommendation.text = body.recommendation
                        items.clear()
                        items.addAll(body.topConsumingDevices)
                        adapter.notifyDataSetChanged()
                    }
                } else {
                    Toast.makeText(this@EnergyActivity, "Error ${resp.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@EnergyActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
            btnLoad.isEnabled = true
        }
    }

    private class EnergyAdapter(private val items: List<EnergyDevice>) :
        RecyclerView.Adapter<EnergyAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.tvName)
            val kwh: TextView = v.findViewById(R.id.tvKwh)
            val percent: TextView = v.findViewById(R.id.tvPercent)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_energy_device, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val d = items[position]
            holder.name.text = d.name
            holder.kwh.text = "%.3f kWh".format(d.consumedKwh)
            holder.percent.text = "${d.percentage}%"
        }

        override fun getItemCount(): Int = items.size
    }
}
