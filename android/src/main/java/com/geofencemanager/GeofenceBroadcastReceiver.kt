package com.geofencemanager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.facebook.react.HeadlessJsTaskService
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

        if (GeofenceManagerModule.isWithinGracePeriod(context)) return

        val transition = geofencingEvent.geofenceTransition
        val eventName = when (transition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> "enter"
            Geofence.GEOFENCE_TRANSITION_EXIT -> "exit"
            Geofence.GEOFENCE_TRANSITION_DWELL -> "dwell"
            else -> return
        }

        val triggeringGeofences = geofencingEvent.triggeringGeofences ?: return
        if (triggeringGeofences.isEmpty()) return

        val reactContext = GeofenceManagerModule.reactContextRef
        val timestamp = System.currentTimeMillis().toDouble()
        val isForeground = reactContext != null && reactContext.hasActiveReactInstance()

        if (isForeground) {
            val ctx = reactContext!!
            val geofenceIds = triggeringGeofences.map { it.requestId }
            val eventNameForRunnable = eventName
            Handler(Looper.getMainLooper()).postDelayed({
                if (!ctx.hasActiveReactInstance()) return@postDelayed
                try {
                    val emitter = ctx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
                    for (geofenceId in geofenceIds) {
                        val details = GeofenceManagerModule.getGeofenceDetails(context, geofenceId)
                        val params = Arguments.createMap().apply {
                            putString("geofenceId", geofenceId)
                            putString("event", eventNameForRunnable)
                            putDouble("timestamp", timestamp)
                            putString("name", details?.name ?: "")
                            details?.let {
                                putDouble("latitude", it.latitude)
                                putDouble("longitude", it.longitude)
                                putDouble("radius", it.radius.toDouble())
                            }
                        }
                        emitter.emit("onGeofenceTransition", params)
                    }
                } catch (_: Exception) { }
            }, 50)
            return
        }

        val appContext = context.applicationContext
        HeadlessJsTaskService.acquireWakeLockNow(appContext)
        for (geofence in triggeringGeofences) {
            val serviceIntent = Intent(appContext, GeofenceHeadlessTaskService::class.java).apply {
                putExtra(GeofenceHeadlessTaskService.EXTRA_GEOFENCE_ID, geofence.requestId)
                putExtra(GeofenceHeadlessTaskService.EXTRA_EVENT, eventName)
                putExtra(GeofenceHeadlessTaskService.EXTRA_TIMESTAMP, timestamp)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appContext.startForegroundService(serviceIntent)
            } else {
                appContext.startService(serviceIntent)
            }
        }
    }

}
