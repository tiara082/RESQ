package com.resq.adapter

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.resq.R
import com.resq.model.BuoyData
import java.text.SimpleDateFormat
import java.util.*

class BuoyAdapter(
    private val buoys: MutableList<BuoyData> = mutableListOf()
) : RecyclerView.Adapter<BuoyAdapter.BuoyViewHolder>() {

    companion object {
        const val SAR_PHONE = "115"
        const val SAR_SMS_NUMBER = "115"
    }

    class BuoyViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvBuoyId: TextView = view.findViewById(R.id.tvBuoyId)
        val tvDeviceEui: TextView = view.findViewById(R.id.tvDeviceEui)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val tvLongitude: TextView = view.findViewById(R.id.tvLongitude)
        val tvLatitude: TextView = view.findViewById(R.id.tvLatitude)
        val tvRssi: TextView = view.findViewById(R.id.tvRssi)
        val tvLastUpdate: TextView = view.findViewById(R.id.tvLastUpdate)
        // Tombol Cek Lokasi (selalu tampil)
        val btnCekLokasi: MaterialButton = view.findViewById(R.id.btnCekLokasi)
        // SOS section
        val layoutSos: LinearLayout = view.findViewById(R.id.layoutSos)
        val btnCallSar: MaterialButton = view.findViewById(R.id.btnCallSar)
        val btnSmsSar: MaterialButton = view.findViewById(R.id.btnSmsSar)
        val btnMapsFromSos: MaterialButton = view.findViewById(R.id.btnMapsFromSos)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BuoyViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_buoy, parent, false)
        return BuoyViewHolder(view)
    }

    override fun onBindViewHolder(holder: BuoyViewHolder, position: Int) {
        val buoy = buoys[position]
        val ctx = holder.itemView.context

        // Isi data
        holder.tvBuoyId.text = buoy.buoyId
        holder.tvDeviceEui.text = if (buoy.deviceEui.isNotEmpty()) "EUI: ${buoy.deviceEui}" else "EUI: -"
        holder.tvLongitude.text = String.format("%.6f", buoy.longitude)
        holder.tvLatitude.text = String.format("%.6f", buoy.latitude)
        holder.tvRssi.text = if (buoy.rssi != -999) "${buoy.rssi} dBm" else "-"
        holder.tvLastUpdate.text = buoy.lastUpdate

        // --- Status badge ---
        when {
            buoy.isSos -> {
                holder.tvStatus.text = "SOS"
                holder.tvStatus.setTextColor(ctx.getColor(R.color.color_sos))
                holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_sos)
                holder.layoutSos.visibility = View.VISIBLE
            }
            buoy.isOnline -> {
                holder.tvStatus.text = "Online"
                holder.tvStatus.setTextColor(ctx.getColor(R.color.color_online))
                holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_online)
                holder.layoutSos.visibility = View.GONE
            }
            else -> {
                holder.tvStatus.text = "Offline"
                holder.tvStatus.setTextColor(ctx.getColor(R.color.gray_600))
                holder.tvStatus.background = null
                holder.layoutSos.visibility = View.GONE
            }
        }

        // --- Cek Lokasi button (selalu ada di setiap card) ---
        holder.btnCekLokasi.setOnClickListener {
            openMaps(ctx, buoy.latitude, buoy.longitude, buoy.buoyId)
        }

        // --- Tombol SOS: Call ---
        holder.btnCallSar.setOnClickListener {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:$SAR_PHONE")
            }
            ctx.startActivity(intent)
        }

        // --- Tombol SOS: SMS dengan koordinat lengkap ---
        holder.btnSmsSar.setOnClickListener {
            val timeNow = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            val body =
                "DARURAT! Korban jatuh ke laut terdeteksi sistem RESQ.\n" +
                "ID Pelampung : ${buoy.buoyId}\n" +
                "Longitude    : ${String.format("%.6f", buoy.longitude)}\n" +
                "Latitude     : ${String.format("%.6f", buoy.latitude)}\n" +
                "Waktu        : $timeNow\n" +
                "Maps         : https://maps.google.com/?q=${buoy.latitude},${buoy.longitude}\n" +
                "Mohon segera kirimkan tim SAR."

            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$SAR_SMS_NUMBER")
                putExtra("sms_body", body)
            }
            ctx.startActivity(intent)
        }

        // --- Tombol SOS: Lihat lokasi korban di Maps ---
        holder.btnMapsFromSos.setOnClickListener {
            openMaps(ctx, buoy.latitude, buoy.longitude, buoy.buoyId)
        }
    }

    /**
     * Buka Google Maps pada koordinat pelampung.
     * Jika Google Maps tidak terinstall, fallback ke browser.
     *
     * @param label  Label pin yang muncul di Maps
     */
    private fun openMaps(
        ctx: android.content.Context,
        lat: Double,
        lng: Double,
        label: String
    ) {
        // Intent ke Google Maps dengan pin berlabel nama pelampung
        val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
        val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
        }

        if (mapsIntent.resolveActivity(ctx.packageManager) != null) {
            // Google Maps tersedia
            ctx.startActivity(mapsIntent)
        } else {
            // Fallback: buka di browser
            val browserUri = Uri.parse("https://maps.google.com/?q=$lat,$lng&label=${Uri.encode(label)}")
            ctx.startActivity(Intent(Intent.ACTION_VIEW, browserUri))
        }
    }

    override fun getItemCount(): Int = buoys.size

    fun updateOrInsert(newBuoy: BuoyData) {
        val idx = buoys.indexOfFirst { it.deviceEui == newBuoy.deviceEui }
        if (idx >= 0) {
            buoys[idx] = newBuoy
            notifyItemChanged(idx)
        } else {
            buoys.add(0, newBuoy)
            notifyItemInserted(0)
        }
    }

    fun setData(data: List<BuoyData>) {
        buoys.clear()
        buoys.addAll(data)
        notifyDataSetChanged()
    }

    fun getBuoys(): List<BuoyData> = buoys.toList()
}
