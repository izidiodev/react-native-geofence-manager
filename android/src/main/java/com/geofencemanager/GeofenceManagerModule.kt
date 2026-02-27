package com.geofencemanager

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

class GeofenceManagerModule(reactContext: ReactApplicationContext) :
    NativeGeofenceManagerSpec(reactContext) {

    companion object {
        const val NAME = "GeofenceManager"
        const val GEOFENCE_ACTION = "com.geofencemanager.GEOFENCE_TRANSITION"
        private const val GEOFENCE_REQUEST_CODE = 12345

        @Volatile
        var reactContextRef: ReactApplicationContext? = null

        private val geofenceNames = mutableMapOf<String, String>()

        fun getGeofenceName(id: String): String? = geofenceNames[id]
    }

    init {
        GeofenceManagerModule.reactContextRef = reactContext
    }

    private val applicationContext: Context = reactContext.applicationContext
    private val geofencingClient: GeofencingClient =
        LocationServices.getGeofencingClient(applicationContext)
    private var geofencePendingIntent: PendingIntent? = null

    private fun getPendingIntent(): PendingIntent {
        geofencePendingIntent?.let { return it }
        val intent = Intent(applicationContext, GeofenceBroadcastReceiver::class.java).apply {
            action = GEOFENCE_ACTION
        }
        geofencePendingIntent = PendingIntent.getBroadcast(
            applicationContext,
            GEOFENCE_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        return geofencePendingIntent!!
    }

    override fun getName(): String = NAME

    override fun addGeofences(geofences: ReadableArray, promise: Promise) {
        try {
            val list = mutableListOf<Geofence>()
            for (i in 0 until geofences.size()) {
                val item: ReadableMap = geofences.getMap(i) ?: continue
                val id = item.getString("id") ?: continue
                val name = if (item.hasKey("name")) item.getString("name") else null
                synchronized(GeofenceManagerModule.geofenceNames) {
                    if (name != null) GeofenceManagerModule.geofenceNames[id] = name
                }
                val lat = item.getDouble("latitude")
                val lng = item.getDouble("longitude")
                val radius = if (item.hasKey("radius")) item.getDouble("radius").toFloat() else 100f
                list.add(
                    Geofence.Builder()
                        .setRequestId(id)
                        .setCircularRegion(lat, lng, radius)
                        .setExpirationDuration(Geofence.NEVER_EXPIRE)
                        .setTransitionTypes(
                            Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT or Geofence.GEOFENCE_TRANSITION_DWELL
                        )
                        .build()
                )
            }
            if (list.isEmpty()) {
                promise.resolve(false)
                return
            }
            val request = GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofences(list)
                .build()
            geofencingClient.addGeofences(request, getPendingIntent())
                .addOnSuccessListener { promise.resolve(true) }
                .addOnFailureListener { promise.resolve(false) }
        } catch (e: Exception) {
            promise.reject(e)
        }
    }

    override fun removeAllGeofences(promise: Promise) {
        synchronized(GeofenceManagerModule.geofenceNames) {
            GeofenceManagerModule.geofenceNames.clear()
        }
        geofencingClient.removeGeofences(getPendingIntent())
            .addOnSuccessListener { promise.resolve(true) }
            .addOnFailureListener { promise.resolve(false) }
    }
}
