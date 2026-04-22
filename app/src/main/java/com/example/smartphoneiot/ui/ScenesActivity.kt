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
import com.example.smartphoneiot.model.Scene
import com.example.smartphoneiot.utils.SessionManager
import kotlinx.coroutines.launch

class ScenesActivity : AppCompatActivity() {

    private lateinit var session: SessionManager
    private lateinit var rv: RecyclerView
    private val scenes = mutableListOf<Scene>()
    private lateinit var adapter: SceneAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scenes)

        session = SessionManager(this)
        rv = findViewById(R.id.rvScenes)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = SceneAdapter(scenes) { execute(it) }
        rv.adapter = adapter

        loadScenes()
    }

    private fun loadScenes() {
        val token = session.getToken() ?: return
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.getScenes(token)
                if (resp.isSuccessful) {
                    scenes.clear()
                    scenes.addAll(resp.body() ?: emptyList())
                    adapter.notifyDataSetChanged()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ScenesActivity, "Loi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun execute(scene: Scene) {
        val token = session.getToken() ?: return
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.instance.executeScene(token, scene._id)
                val msg = if (resp.isSuccessful) "Executed '${scene.name}'" else "Error ${resp.code()}"
                Toast.makeText(this@ScenesActivity, msg, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@ScenesActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private class SceneAdapter(
        private val items: List<Scene>,
        private val onRun: (Scene) -> Unit
    ) : RecyclerView.Adapter<SceneAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.tvSceneName)
            val actions: TextView = v.findViewById(R.id.tvSceneActions)
            val run: Button = v.findViewById(R.id.btnRun)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_scene, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val s = items[position]
            holder.name.text = s.name
            holder.actions.text = "${s.actions.size} action(s)"
            holder.run.setOnClickListener { onRun(s) }
        }

        override fun getItemCount(): Int = items.size
    }
}
