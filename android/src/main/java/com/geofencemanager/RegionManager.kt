package com.geofencemanager

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import org.json.JSONArray
import org.json.JSONObject

data class Region(
    val id: String,
    val name: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val radius: Float = 100f
)

object RegionManager {
    private const val TAG = "RegionManager"
    private const val PREFS_NAME = "GeofenceManagerPrefs"
    private const val REGIONS_KEY = "registered_regions"
    private const val HEADLESS_TIMEOUT_KEY = "headless_task_timeout"
    
    private var geofencingClient: GeofencingClient? = null
    private var pendingIntent: PendingIntent? = null

    fun registerGeofences(context: Context, regions: List<Region>, dwellDelay: Int = 5000, headlessTaskTimeout: Int = 30000) {
        if (regions.isEmpty()) {
            Log.w(TAG, "Nenhuma região para registrar")
            return
        }

        if (!hasLocationPermission(context)) {
            Log.w(TAG, "Permissão de localização não concedida")
            return
        }

        saveRegions(context, regions)
        saveHeadlessTimeout(context, headlessTaskTimeout)
        geofencingClient = LocationServices.getGeofencingClient(context)

        val geofenceList = regions.map { region ->
            Geofence.Builder()
                .setRequestId(region.id)
                .setCircularRegion(region.latitude, region.longitude, region.radius)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(
                    Geofence.GEOFENCE_TRANSITION_ENTER or
                    Geofence.GEOFENCE_TRANSITION_EXIT or
                    Geofence.GEOFENCE_TRANSITION_DWELL
                )
                .setLoiteringDelay(dwellDelay)
                .build()
        }

        val geofencingRequest = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofenceList)
            .build()

        try {
            geofencingClient?.addGeofences(geofencingRequest, getGeofencePendingIntent(context))
                ?.addOnSuccessListener {
                    Log.d(TAG, "Total: ${regions.size} geofence(s) registrada(s)")
                }
                ?.addOnFailureListener { e ->
                    Log.e(TAG, "Erro ao registrar: ${e.message}")
                }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException: ${e.message}")
        }
    }

    fun removeAllGeofences(context: Context) {
        geofencingClient = LocationServices.getGeofencingClient(context)
        pendingIntent?.let { intent ->
            geofencingClient?.removeGeofences(intent)
                ?.addOnSuccessListener {
                    Log.d(TAG, "Todas as geofences removidas")
                    clearRegions(context)
                }
                ?.addOnFailureListener { e ->
                    Log.e(TAG, "Erro ao remover: ${e.message}")
                }
        }
    }

    fun getRegionById(context: Context, id: String): Region? {
        return getRegions(context).find { it.id == id }
    }

    fun getHeadlessTimeout(context: Context): Int {
        return getPrefs(context).getInt(HEADLESS_TIMEOUT_KEY, 30000)
    }

    private fun saveHeadlessTimeout(context: Context, timeout: Int) {
        getPrefs(context).edit()
            .putInt(HEADLESS_TIMEOUT_KEY, timeout)
            .apply()
    }

    fun getRegions(context: Context): List<Region> {
        val json = getPrefs(context).getString(REGIONS_KEY, null) ?: return emptyList()
        
        return try {
            val jsonArray = JSONArray(json)
            val list = mutableListOf<Region>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Region(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        city = obj.getString("city"),
                        latitude = obj.getDouble("latitude"),
                        longitude = obj.getDouble("longitude"),
                        radius = obj.getDouble("radius").toFloat()
                    )
                )
            }
            list
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao ler regiões: ${e.message}")
            emptyList()
        }
    }

    private fun saveRegions(context: Context, regions: List<Region>) {
        val jsonArray = JSONArray()
        for (region in regions) {
            val obj = JSONObject().apply {
                put("id", region.id)
                put("name", region.name)
                put("city", region.city)
                put("latitude", region.latitude)
                put("longitude", region.longitude)
                put("radius", region.radius)
            }
            jsonArray.put(obj)
        }
        
        getPrefs(context).edit()
            .putString(REGIONS_KEY, jsonArray.toString())
            .apply()
        
        Log.d(TAG, "Salvas ${regions.size} região(ões)")
    }

    private fun clearRegions(context: Context) {
        getPrefs(context).edit()
            .remove(REGIONS_KEY)
            .apply()
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun getGeofencePendingIntent(context: Context): PendingIntent {
        pendingIntent?.let { return it }
        val intent = Intent(context, GeofenceReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        pendingIntent = PendingIntent.getBroadcast(context, 0, intent, flags)
        return pendingIntent!!
    }

    private fun hasLocationPermission(context: Context): Boolean {
        return ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }
}
