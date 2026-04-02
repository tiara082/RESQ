package com.resq.mqtt

import android.content.Context
import android.util.Log
import com.resq.model.BuoyData
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

/**
 * Manages MQTT connection to ChirpStack server.
 *
 * ChirpStack MQTT topic format:
 *   application/{APPLICATION_ID}/device/{DEV_EUI}/event/up
 *
 * Data flow: Node → LoRaWAN Gateway → ChirpStack → MQTT Broker → RESQ App
 */
class MqttManager(private val context: Context) {

    companion object {
        private const val TAG = "MqttManager"

        // === GANTI SESUAI KONFIGURASI CHIRPSTACK ANDA ===
        const val BROKER_URL = "tcp://your-chirpstack-server.com:1883"
        const val USERNAME = "chirpstack_user"   // ChirpStack MQTT username
        const val PASSWORD = "chirpstack_pass"   // ChirpStack MQTT password
        const val APPLICATION_ID = "1"           // ChirpStack Application ID
        const val CLIENT_ID = "resq_android_client"

        // Topic: wildcard untuk semua device dalam aplikasi
        const val SUBSCRIBE_TOPIC = "application/$APPLICATION_ID/device/+/event/up"
    }

    private var mqttClient: MqttClient? = null
    private var listener: MqttListener? = null

    interface MqttListener {
        fun onConnected()
        fun onDisconnected()
        fun onConnectionFailed(error: String)
        fun onDataReceived(buoy: BuoyData)
    }

    fun setListener(listener: MqttListener) {
        this.listener = listener
    }

    fun connect() {
        try {
            mqttClient = MqttClient(BROKER_URL, CLIENT_ID, MemoryPersistence())

            val options = MqttConnectOptions().apply {
                userName = USERNAME
                password = PASSWORD.toCharArray()
                isAutomaticReconnect = true
                isCleanSession = false
                connectionTimeout = 30
                keepAliveInterval = 60
            }

            mqttClient?.setCallback(object : MqttCallback {
                override fun connectionLost(cause: Throwable?) {
                    Log.w(TAG, "Connection lost: ${cause?.message}")
                    listener?.onDisconnected()
                }

                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    message?.let {
                        val payload = String(it.payload)
                        Log.d(TAG, "MSG on $topic: $payload")
                        parseChirpStackPayload(topic, payload)
                    }
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) {}
            })

            mqttClient?.connect(options)

            if (mqttClient?.isConnected == true) {
                mqttClient?.subscribe(SUBSCRIBE_TOPIC, 1)
                Log.i(TAG, "Connected to ChirpStack MQTT")
                listener?.onConnected()
            }

        } catch (e: MqttException) {
            Log.e(TAG, "MQTT connect failed: ${e.message}")
            listener?.onConnectionFailed(e.message ?: "Unknown error")
        }
    }

    /**
     * Parse ChirpStack uplink JSON payload.
     *
     * ChirpStack v4 uplink format includes:
     * - deviceInfo.devEui
     * - object (decoded payload from Node)
     * - rxInfo[0].rssi, rssi
     * - rxInfo[0].snr
     *
     * Node payload (expected fields):
     * - longitude / lng
     * - latitude / lat
     * - sos (bool) — fall detection trigger
     */
    private fun parseChirpStackPayload(topic: String?, raw: String) {
        try {
            val json = JSONObject(raw)

            // Extract DevEUI from topic: application/.../device/{DEV_EUI}/event/up
            val devEui = topic?.split("/")?.getOrNull(3) ?: "unknown"

            // Device info
            val deviceInfo = json.optJSONObject("deviceInfo")
            val deviceName = deviceInfo?.optString("deviceName", devEui) ?: devEui

            // Decoded object payload from the node sensor
            val obj = json.optJSONObject("object")

            val longitude = obj?.optDouble("longitude") ?: obj?.optDouble("lng") ?: 0.0
            val latitude = obj?.optDouble("latitude") ?: obj?.optDouble("lat") ?: 0.0
            val isSos = obj?.optBoolean("sos", false) ?: false

            // RF info
            val rxInfo = json.optJSONArray("rxInfo")
            val rssi = rxInfo?.optJSONObject(0)?.optInt("rssi", -999) ?: -999
            val snr = rxInfo?.optJSONObject(0)?.optDouble("snr", 0.0) ?: 0.0

            val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val lastUpdate = timeFormat.format(Date())

            val buoy = BuoyData(
                buoyId = deviceName,
                deviceEui = devEui,
                longitude = longitude,
                latitude = latitude,
                rssi = rssi,
                snr = snr,
                isOnline = true,
                isSos = isSos,
                lastUpdate = lastUpdate
            )

            listener?.onDataReceived(buoy)

        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse payload: ${e.message}")
        }
    }

    fun disconnect() {
        try {
            if (mqttClient?.isConnected == true) {
                mqttClient?.disconnect()
            }
            mqttClient?.close()
        } catch (e: MqttException) {
            Log.e(TAG, "Disconnect error: ${e.message}")
        }
    }

    fun isConnected(): Boolean = mqttClient?.isConnected ?: false
}
