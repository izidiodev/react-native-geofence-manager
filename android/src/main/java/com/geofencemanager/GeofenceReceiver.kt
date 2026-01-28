package com.geofencemanager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.ReactContext
import com.facebook.react.modules.core.DeviceEventManagerModule
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

class GeofenceReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "GeofenceReceiver"
        const val HEADLESS_TASK_NAME = "GeofenceHeadlessTask"

        @Volatile
        var reactContext: ReactContext? = null
    }

    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: run {
            Log.e(TAG, "⛔ GeofencingEvent é null")
            return
        }

        if (geofencingEvent.hasError()) {
            Log.e(TAG, "⛔ Erro no geofencing: ${geofencingEvent.errorCode}")
            return
        }

        val triggeringGeofences = geofencingEvent.triggeringGeofences
        if (triggeringGeofences.isNullOrEmpty()) {
            Log.w(TAG, "⚠️ Nenhuma geofence disparada")
            return
        }

        val transitionType = geofencingEvent.geofenceTransition
        val eventName = when (transitionType) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> "onEnter"
            Geofence.GEOFENCE_TRANSITION_EXIT -> "onExit"
            Geofence.GEOFENCE_TRANSITION_DWELL -> "onDwell"
            else -> {
                Log.w(TAG, "⚠️ Transição desconhecida: ${geofencingEvent.geofenceTransition}")
                return
            }
        }

        for (geofence in triggeringGeofences) {
            sendEvent(context, eventName, geofence.requestId)
        }
    }

    private fun sendEvent(context: Context, eventName: String, regionId: String) {
        val ctx = reactContext
        val region = RegionManager.getRegionById(context, regionId)

        if (ctx != null && ctx.hasActiveReactInstance()) {
            try {
                val params = buildRegionMap(region, regionId)
                ctx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
                    .emit(eventName, params)
                return
            } catch (e: Exception) {
                Log.e(TAG, "❌ Erro ao enviar evento: ${e.message}")
            }
        }

        startHeadlessTask(context, eventName, region, regionId)
    }

    private fun buildRegionMap(region: Region?, regionId: String) = Arguments.createMap().apply {
        putString("id", region?.id ?: regionId)
        putString("name", region?.name ?: "")
        putString("data", region?.data ?: "")
        putDouble("latitude", region?.latitude ?: 0.0)
        putDouble("longitude", region?.longitude ?: 0.0)
        putDouble("radius", region?.radius?.toDouble() ?: 100.0)
    }

    private fun startHeadlessTask(context: Context, eventName: String, region: Region?, regionId: String) {
        try {
            val serviceIntent = Intent(context, GeofenceHeadlessTaskService::class.java).apply {
                putExtra("eventName", eventName)
                putExtra("regionId", region?.id ?: regionId)
                putExtra("regionName", region?.name ?: "")
                putExtra("regionData", region?.data ?: "")
                putExtra("regionLatitude", region?.latitude ?: 0.0)
                putExtra("regionLongitude", region?.longitude ?: 0.0)
                putExtra("regionRadius", region?.radius?.toDouble() ?: 100.0)
            }
            context.startService(serviceIntent)
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erro ao iniciar HeadlessTask: ${e.message}")
        }
    }
}
