package com.resq.model

data class BuoyData(
    val id: Int = 0,
    val buoyId: String,         // e.g. "BUOY-001"
    val deviceEui: String = "", // LoRaWAN Device EUI from ChirpStack
    val longitude: Double,
    val latitude: Double,
    val rssi: Int = -999,
    val snr: Double = 0.0,
    val isOnline: Boolean = false,
    val isSos: Boolean = false,  // Fall-into-sea detection
    val lastUpdate: String = "--"
)
