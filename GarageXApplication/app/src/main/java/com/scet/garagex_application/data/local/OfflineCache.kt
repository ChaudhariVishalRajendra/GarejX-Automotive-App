package com.scet.garagex_application.data.local

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.scet.garagex_application.data.remote.dto.AppointmentDto
import com.scet.garagex_application.data.remote.dto.BillDto
import com.scet.garagex_application.data.remote.dto.VehicleDto

object OfflineCache {
    private const val PREF_NAME = "garejx_offline_cache"
    private val gson = Gson()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun saveVehicles(context: Context, list: List<VehicleDto>) {
        runCatching {
            prefs(context).edit().putString("vehicles", gson.toJson(list)).apply()
        }
    }

    fun loadVehicles(context: Context): List<VehicleDto> {
        return runCatching {
            val raw = prefs(context).getString("vehicles", null) ?: return emptyList()
            val type = object : TypeToken<List<VehicleDto>>() {}.type
            gson.fromJson<List<VehicleDto>>(raw, type) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun saveAppointments(context: Context, list: List<AppointmentDto>) {
        runCatching {
            prefs(context).edit().putString("appointments", gson.toJson(list)).apply()
        }
    }

    fun loadAppointments(context: Context): List<AppointmentDto> {
        return runCatching {
            val raw = prefs(context).getString("appointments", null) ?: return emptyList()
            val type = object : TypeToken<List<AppointmentDto>>() {}.type
            gson.fromJson<List<AppointmentDto>>(raw, type) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun saveBills(context: Context, list: List<BillDto>) {
        runCatching {
            prefs(context).edit().putString("bills", gson.toJson(list)).apply()
        }
    }

    fun loadBills(context: Context): List<BillDto> {
        return runCatching {
            val raw = prefs(context).getString("bills", null) ?: return emptyList()
            val type = object : TypeToken<List<BillDto>>() {}.type
            gson.fromJson<List<BillDto>>(raw, type) ?: emptyList()
        }.getOrDefault(emptyList())
    }
}
