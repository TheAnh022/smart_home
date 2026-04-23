package com.example.smartphoneiot.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.smartphoneiot.R
import com.example.smartphoneiot.api.RetrofitClient
import com.example.smartphoneiot.model.LogoutRequest
import com.example.smartphoneiot.utils.SessionManager
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class MoreFragment : Fragment() {

    private lateinit var session: SessionManager

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_more, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())

        view.findViewById<View>(R.id.rowScenes).setOnClickListener {
            startActivity(Intent(requireContext(), ScenesActivity::class.java))
        }
        view.findViewById<View>(R.id.rowEnergy).setOnClickListener {
            startActivity(Intent(requireContext(), EnergyActivity::class.java))
        }
        view.findViewById<View>(R.id.rowChart).setOnClickListener {
            startActivity(Intent(requireContext(), ChartActivity::class.java))
        }
        view.findViewById<View>(R.id.rowNotifications).setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        view.findViewById<MaterialButton>(R.id.btnLogout).setOnClickListener {
            logout()
        }
    }

    private fun logout() {
        val token = session.getToken()
        val refresh = session.getRefreshToken()
        session.logout()
        if (token != null) {
            lifecycleScope.launch {
                try { RetrofitClient.instance.logout(token, LogoutRequest(refresh)) } catch (_: Exception) {}
            }
        }
        val intent = Intent(requireContext(), UserLoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
    }
}
