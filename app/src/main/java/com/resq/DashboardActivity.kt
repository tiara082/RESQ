package com.resq

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.resq.adapter.BuoyAdapter
import com.resq.model.BuoyData
import com.resq.mqtt.MqttManager
import com.resq.utils.SessionManager

class DashboardActivity : AppCompatActivity(), MqttManager.MqttListener {

    private lateinit var tvGreeting: TextView
    private lateinit var tvMqttStatus: TextView
    private lateinit var viewMqttDot: View
    private lateinit var tvLogout: TextView
    private lateinit var tvRefresh: TextView
    private lateinit var tvTotalBuoys: TextView
    private lateinit var tvActiveBuoys: TextView
    private lateinit var tvSosBuoys: TextView
    private lateinit var rvBuoys: RecyclerView
    private lateinit var swipeRefresh: SwipeRefreshLayout

    private lateinit var sessionManager: SessionManager
    private lateinit var mqttManager: MqttManager
    private lateinit var adapter: BuoyAdapter
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        sessionManager = SessionManager(this)

        // Auth guard
        if (!sessionManager.isLoggedIn()) {
            redirectToLogin()
            return
        }

        initViews()
        setupRecyclerView()
        loadDemoData()      // Load demo data while MQTT is connecting
        setupMqtt()
        setupListeners()
    }

    private fun initViews() {
        tvGreeting = findViewById(R.id.tvGreeting)
        tvMqttStatus = findViewById(R.id.tvMqttStatus)
        viewMqttDot = findViewById(R.id.viewMqttDot)
        tvLogout = findViewById(R.id.tvLogout)
        tvRefresh = findViewById(R.id.tvRefresh)
        tvTotalBuoys = findViewById(R.id.tvTotalBuoys)
        tvActiveBuoys = findViewById(R.id.tvActiveBuoys)
        tvSosBuoys = findViewById(R.id.tvSosBuoys)
        rvBuoys = findViewById(R.id.rvBuoys)
        swipeRefresh = findViewById(R.id.swipeRefresh)

        tvGreeting.text = "Halo, ${sessionManager.getUserName()}"
    }

    private fun setupRecyclerView() {
        adapter = BuoyAdapter()

        // Gunakan 2-kolom grid di tablet besar (sw840dp ke atas)
        val smallestWidthDp = resources.configuration.smallestScreenWidthDp
        rvBuoys.layoutManager = if (smallestWidthDp >= 840) {
            GridLayoutManager(this, 2)
        } else {
            LinearLayoutManager(this)
        }

        rvBuoys.adapter = adapter
    }

    /**
     * Load demo data for display when MQTT isn't connected yet.
     * Remove this in production once MQTT is live.
     */
    private fun loadDemoData() {
        val demoList = mutableListOf(
            BuoyData(
                buoyId = "BUOY-001",
                deviceEui = "AA:BB:CC:DD:00:01",
                longitude = 106.8272,
                latitude = -6.2088,
                rssi = -78,
                snr = 7.5,
                isOnline = true,
                isSos = false,
                lastUpdate = "Demo"
            ),
            BuoyData(
                buoyId = "BUOY-002",
                deviceEui = "AA:BB:CC:DD:00:02",
                longitude = 106.8310,
                latitude = -6.2095,
                rssi = -85,
                snr = 5.2,
                isOnline = true,
                isSos = true, // SOS demo
                lastUpdate = "Demo"
            ),
            BuoyData(
                buoyId = "BUOY-003",
                deviceEui = "AA:BB:CC:DD:00:03",
                longitude = 106.8195,
                latitude = -6.2150,
                rssi = -92,
                snr = 3.1,
                isOnline = false,
                isSos = false,
                lastUpdate = "Demo"
            )
        )
        adapter.setData(demoList)
        updateStats()
    }

    private fun setupMqtt() {
        mqttManager = MqttManager(this)
        mqttManager.setListener(this)

        // Connect in background thread
        Thread {
            mqttManager.connect()
        }.start()
    }

    private fun setupListeners() {
        tvLogout.setOnClickListener {
            showLogoutDialog()
        }

        tvRefresh.setOnClickListener {
            swipeRefresh.isRefreshing = true
            handler.postDelayed({
                swipeRefresh.isRefreshing = false
                updateStats()
                Toast.makeText(this, "Data diperbarui", Toast.LENGTH_SHORT).show()
            }, 1500)
        }

        swipeRefresh.setOnRefreshListener {
            handler.postDelayed({
                swipeRefresh.isRefreshing = false
                updateStats()
            }, 1500)
        }
        swipeRefresh.setColorSchemeColors(
            getColor(R.color.blue_500),
            getColor(R.color.cyan_400)
        )
    }

    private fun updateStats() {
        val buoys = adapter.getBuoys()
        val total = buoys.size
        val online = buoys.count { it.isOnline && !it.isSos }
        val sos = buoys.count { it.isSos }

        tvTotalBuoys.text = total.toString()
        tvActiveBuoys.text = online.toString()
        tvSosBuoys.text = sos.toString()
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Keluar")
            .setMessage("Apakah Anda yakin ingin keluar dari RESQ?")
            .setPositiveButton("Ya, Keluar") { _, _ ->
                sessionManager.logout()
                mqttManager.disconnect()
                redirectToLogin()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun redirectToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    // ===================== MQTT Callbacks =====================

    override fun onConnected() {
        runOnUiThread {
            tvMqttStatus.text = "Terhubung ke ChirpStack"
            tvMqttStatus.setTextColor(getColor(R.color.color_online))
            viewMqttDot.backgroundTintList =
                android.content.res.ColorStateList.valueOf(getColor(R.color.color_online))
        }
    }

    override fun onDisconnected() {
        runOnUiThread {
            tvMqttStatus.text = "Koneksi terputus"
            tvMqttStatus.setTextColor(getColor(R.color.color_warning))
            viewMqttDot.backgroundTintList =
                android.content.res.ColorStateList.valueOf(getColor(R.color.color_warning))
        }
    }

    override fun onConnectionFailed(error: String) {
        runOnUiThread {
            tvMqttStatus.text = "Gagal terhubung"
            tvMqttStatus.setTextColor(getColor(R.color.color_danger))
            viewMqttDot.backgroundTintList =
                android.content.res.ColorStateList.valueOf(getColor(R.color.color_danger))
        }
    }

    override fun onDataReceived(buoy: BuoyData) {
        runOnUiThread {
            adapter.updateOrInsert(buoy)
            updateStats()

            // SOS notification
            if (buoy.isSos) {
                Toast.makeText(
                    this,
                    "SOS dari ${buoy.buoyId}! Korban jatuh ke laut!",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mqttManager.disconnect()
    }
}
