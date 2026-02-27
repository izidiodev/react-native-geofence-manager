package com.geofencemanager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.WritableMap
import com.facebook.react.modules.core.DeviceEventManagerModule
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        if (intent.action != GeofenceManagerModule.GEOFENCE_ACTION) return

        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: return
        if (geofencingEvent.hasError()) return

        val reactContext = GeofenceManagerModule.reactContextRef ?: return
        if (!reactContext.hasActiveReactInstance()) return

        val transition = geofencingEvent.geofenceTransition
        val eventName = when (transition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> "enter"
            Geofence.GEOFENCE_TRANSITION_EXIT -> "exit"
            Geofence.GEOFENCE_TRANSITION_DWELL -> "dwell"
            else -> return
        }

        val triggeringGeofences = geofencingEvent.triggeringGeofences ?: return
        for (geofence in triggeringGeofences) {
            val params: WritableMap = Arguments.createMap().apply {
                putString("geofenceId", geofence.requestId)
                putString("event", eventName)
                putDouble("timestamp", System.currentTimeMillis().toDouble())
                putString("name", GeofenceManagerModule.getGeofenceName(geofence.requestId) ?: "")
            }
            reactContext
                .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
                .emit("onGeofenceTransition", params)
        }
    }
}
