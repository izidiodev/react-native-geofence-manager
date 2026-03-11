package com.geofencemanager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.facebook.react.HeadlessJsTaskService
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.WritableMap
import com.facebook.react.modules.core.DeviceEventManagerModule
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        Log.d(TAG, "[Receiver] onReceive: start")
        if (context == null || intent == null) {
            Log.w(TAG, "[Receiver] onReceive: context or intent null, return")
            return
        }
        if (intent.action != GeofenceManagerModule.GEOFENCE_ACTION) {
            Log.d(TAG, "[Receiver] onReceive: wrong action=${intent.action}, return")
            return
        }

        val geofencingEvent = GeofencingEvent.fromIntent(intent)
        if (geofencingEvent == null) {
            Log.w(TAG, "[Receiver] onReceive: GeofencingEvent.fromIntent null, return")
            return
        }
        if (geofencingEvent.hasError()) {
            Log.w(TAG, "[Receiver] onReceive: GeofencingEvent error=${geofencingEvent.errorCode}, return")
            return
        }

        if (GeofenceManagerModule.isWithinGracePeriod(context)) {
            Log.d(TAG, "[Receiver] onReceive: within grace period, ignoring event")
            return
        }

        val transition = geofencingEvent.geofenceTransition
        val eventName = when (transition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> "enter"
            Geofence.GEOFENCE_TRANSITION_EXIT -> "exit"
            Geofence.GEOFENCE_TRANSITION_DWELL -> "dwell"
            else -> {
                Log.d(TAG, "[Receiver] onReceive: ignored transition type=$transition")
                return
            }
        }

        val triggeringGeofences = geofencingEvent.triggeringGeofences
        if (triggeringGeofences == null || triggeringGeofences.isEmpty()) {
            Log.w(TAG, "[Receiver] onReceive: no triggering geofences, return")
            return
        }
        Log.d(TAG, "[Receiver] onReceive: transition=$eventName geofences=${triggeringGeofences.map { it.requestId }}")

        val reactContext = GeofenceManagerModule.reactContextRef
        val timestamp = System.currentTimeMillis().toDouble()
        val isForeground = reactContext != null && reactContext.hasActiveReactInstance()
        Log.d(TAG, "[Receiver] onReceive: reactContext=${reactContext != null} hasActiveReactInstance=${reactContext?.hasActiveReactInstance() == true} isForeground=$isForeground")

        if (isForeground) {
            Log.d(TAG, "[Receiver] onReceive: foreground path, posting emit to main looper (50ms)")
            val ctx = reactContext!!
            val geofenceIds = triggeringGeofences.map { it.requestId }
            val eventNameForRunnable = eventName
            Handler(Looper.getMainLooper()).postDelayed({
                if (!ctx.hasActiveReactInstance()) {
                    Log.w(TAG, "[Receiver] onReceive: (delayed) hasActiveReactInstance false, skip emit")
                    return@postDelayed
                }
                try {
                    val emitter = ctx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
                    Log.d(TAG, "[Receiver] onReceive: (delayed) emitting to JS event=onGeofenceTransition count=${geofenceIds.size}")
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
                        Log.d(TAG, "[Receiver] onReceive: (delayed) emitted geofenceId=$geofenceId event=$eventNameForRunnable")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "[Receiver] onReceive: (delayed) emit failed", e)
                }
            }, 50)
            return
        }

        Log.d(TAG, "[Receiver] onReceive: background path, starting HeadlessJsTaskService for ${triggeringGeofences.size} geofence(s)")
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

    companion object {
        private val TAG = GeofenceManagerModule.LOG_TAG
    }
}
