package com.example.smartphoneiot.ui

import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.utils.SessionManager
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChartActivity : AppCompatActivity() {

    private lateinit var session: SessionManager
    private lateinit var chart: LineChart
    private lateinit var etDeviceId: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chart)

        session = SessionManager(this)
        chart = findViewById(R.id.lineChart)
        etDeviceId = findViewById(R.id.etDeviceId)

        session.getDeviceId()?.let { etDeviceId.setText(it) }

        findViewById<Button>(R.id.btn24h).setOnClickListener { load("24h") }
        findViewById<Button>(R.id.btn7d).setOnClickListener { load("7d") }
        findViewById<Button>(R.id.btn30d).setOnClickListener { load("30d") }

        chart.description.isEnabled = false
        chart.setNoDataText("No data available")
        load("24h")
    }

    private fun load(range: String) {
        val token = session.getToken() ?: return
        val deviceId = etDeviceId.text.toString().trim()
        if (deviceId.isEmpty()) {
            Toast.makeText(this, "Enter a deviceId", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.getChart(token, deviceId, range)
                if (resp.isSuccessful) {
                    val body = resp.body() ?: return@launch
                    renderChart(body.dataPoints, range)
                } else {
                    Toast.makeText(this@ChartActivity, "Error ${resp.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ChartActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun renderChart(points: List<com.example.smartphoneiot.model.ChartPoint>, range: String) {
        if (points.isEmpty()) {
            chart.clear()
            chart.invalidate()
            return
        }
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSX", Locale.US)
        val labelFmt = SimpleDateFormat(if (range == "30d") "MM-dd" else "HH:mm", Locale.US)

        val tempEntries = mutableListOf<Entry>()
        val humEntries = mutableListOf<Entry>()
        val labels = mutableListOf<String>()

        points.forEachIndexed { i, p ->
            val ts = try { parser.parse(p.timestamp) } catch (_: Exception) { Date() }
            labels.add(labelFmt.format(ts ?: Date()))
            p.temperature?.let { tempEntries.add(Entry(i.toFloat(), it.toFloat())) }
            p.humidity?.let { humEntries.add(Entry(i.toFloat(), it.toFloat())) }
        }

        val tempSet = LineDataSet(tempEntries, "Temperature °C").apply {
            color = Color.RED
            setCircleColor(Color.RED)
            lineWidth = 2f
        }
        val humSet = LineDataSet(humEntries, "Humidity %").apply {
            color = Color.BLUE
            setCircleColor(Color.BLUE)
            lineWidth = 2f
        }

        chart.data = LineData(tempSet, humSet)
        chart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        chart.xAxis.granularity = 1f
        chart.xAxis.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                val idx = value.toInt()
                return if (idx in labels.indices) labels[idx] else ""
            }
        }
        chart.invalidate()
    }
}
