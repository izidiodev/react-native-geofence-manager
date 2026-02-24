package com.geofencemanager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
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
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "📡 ON_RECEIVE() - BROADCAST RECEBIDO!")
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "⏰ Timestamp: ${System.currentTimeMillis()}")
        Log.d(TAG, "📦 Intent: $intent")
        Log.d(TAG, "   └─ Action: ${intent.action}")
        Log.d(TAG, "   └─ Extras: ${intent.extras}")

        val geofencingEvent = GeofencingEvent.fromIntent(intent)
        if (geofencingEvent == null) {
            Log.e(TAG, "❌ GeofencingEvent é NULL - Intent inválido")
            return
        }

        Log.d(TAG, "📍 GeofencingEvent recebido:")
        Log.d(TAG, "   └─ hasError: ${geofencingEvent.hasError()}")

        if (geofencingEvent.hasError()) {
            val errorCode = geofencingEvent.errorCode
            val errorMessage = when (errorCode) {
                1 -> "GEOFENCE_NOT_AVAILABLE"
                2 -> "GEOFENCE_TOO_MANY_GEOFENCES"
                3 -> "GEOFENCE_TOO_MANY_PENDING_INTENTS"
                else -> "UNKNOWN_ERROR"
            }
            Log.e(TAG, "❌ ERRO NO GEOFENCING!")
            Log.e(TAG, "   └─ ErrorCode: $errorCode ($errorMessage)")
            return
        }

        val triggeringGeofences = geofencingEvent.triggeringGeofences
        Log.d(TAG, "   └─ triggeringGeofences: ${triggeringGeofences?.size ?: 0}")

        if (triggeringGeofences.isNullOrEmpty()) {
            Log.w(TAG, "⚠️ Nenhuma geofence na lista de triggering")
            return
        }

        val transitionType = geofencingEvent.geofenceTransition
        val transitionName = when (transitionType) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> "ENTER"
            Geofence.GEOFENCE_TRANSITION_EXIT -> "EXIT"
            Geofence.GEOFENCE_TRANSITION_DWELL -> "DWELL"
            else -> "UNKNOWN($transitionType)"
        }

        Log.d(TAG, "   └─ transitionType: $transitionType ($transitionName)")
        Log.d(TAG, "   └─ triggeringLocation: ${geofencingEvent.triggeringLocation}")

        val eventName = when (transitionType) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> "onEnter"
            Geofence.GEOFENCE_TRANSITION_EXIT -> "onExit"
            Geofence.GEOFENCE_TRANSITION_DWELL -> "onDwell"
            else -> {
                Log.w(TAG, "⚠️ Transição desconhecida: $transitionType - ignorando")
                return
            }
        }

        Log.d(TAG, "🎯 Processando ${triggeringGeofences.size} geofence(s) disparada(s):")
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "⚠️ LISTA DE GEOFENCES DISPARADAS:")
        Log.d(TAG, "════════════════════════════════════════")
        for ((index, geofence) in triggeringGeofences.withIndex()) {
            Log.d(TAG, "   └─ [$index] requestId: ${geofence.requestId}")
        }
        Log.d(TAG, "════════════════════════════════════════")

        // Processa cada geofence disparada
        for ((index, geofence) in triggeringGeofences.withIndex()) {
            Log.d(TAG, "📤 Enviando evento [$index]: ${geofence.requestId}")
            sendEvent(context, eventName, geofence.requestId)
        }
    }

    private fun sendEvent(context: Context, eventName: String, regionId: String) {
        Log.d(TAG, "────────────────────────────────────────")
        Log.d(TAG, "📤 SEND_EVENT()")
        Log.d(TAG, "────────────────────────────────────────")
        Log.d(TAG, "   └─ eventName: $eventName")
        Log.d(TAG, "   └─ regionId: $regionId")

        val ctx = reactContext
        Log.d(TAG, "   └─ reactContext: ${ctx ?: "NULL"}")

        val region = RegionManager.getRegionById(context, regionId)
        Log.d(TAG, "   └─ region: ${if (region != null) "ENCONTRADA" else "NULL"}")
        if (region != null) {
            Log.d(TAG, "      └─ name: ${region.name}")
            Log.d(TAG, "      └─ lat: ${region.latitude}, lng: ${region.longitude}")
        }

        if (ctx != null) {
            Log.d(TAG, "🔍 Verificando hasActiveReactInstance()...")
            val hasActive = ctx.hasActiveReactInstance()
            Log.d(TAG, "   └─ hasActiveReactInstance: $hasActive")

            if (hasActive) {
                try {
                    Log.d(TAG, "📱 APP EM FOREGROUND - Enviando evento JS...")
                    val params = buildRegionMap(region, regionId)
                    Log.d(TAG, "   └─ Params: id=${params.getString("id")}, name=${params.getString("name")}")

                    ctx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
                        .emit(eventName, params)

                    Log.d(TAG, "✅ Evento JS emitido com sucesso!")
                    return
                } catch (e: Exception) {
                    Log.e(TAG, "💥 Erro ao enviar evento JS:")
                    Log.e(TAG, "   └─ Message: ${e.message}")
                    Log.e(TAG, "   └─ StackTrace: ${e.stackTraceToString()}")
                }
            }
        }

        Log.d(TAG, "📴 APP EM BACKGROUND - Iniciando HeadlessTask...")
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
        Log.d(TAG, "────────────────────────────────────────")
        Log.d(TAG, "🔧 START_HEADLESS_TASK()")
        Log.d(TAG, "────────────────────────────────────────")
        Log.d(TAG, "   └─ eventName: $eventName")
        Log.d(TAG, "   └─ regionId: $regionId")
        Log.d(TAG, "   └─ region: ${region?.name ?: "NULL"}")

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

            Log.d(TAG, "📦 ServiceIntent criado:")
            Log.d(TAG, "   └─ Intent: $serviceIntent")
            Log.d(TAG, "   └─ Extras:")
            Log.d(TAG, "      └─ eventName: $eventName")
            Log.d(TAG, "      └─ regionId: ${region?.id ?: regionId}")
            Log.d(TAG, "      └─ regionName: ${region?.name ?: ""}")
            Log.d(TAG, "      └─ regionLat: ${region?.latitude ?: 0.0}")
            Log.d(TAG, "      └─ regionLng: ${region?.longitude ?: 0.0}")

            Log.d(TAG, "🚀 Iniciando HeadlessTask service...")
            Log.d(TAG, "   └─ Android SDK: ${Build.VERSION.SDK_INT}")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Log.d(TAG, "   └─ Usando ContextCompat.startForegroundService (Android 8+)")
                ContextCompat.startForegroundService(context, serviceIntent)
            } else {
                Log.d(TAG, "   └─ Usando context.startService (Android < 8)")
                context.startService(serviceIntent)
            }
            Log.d(TAG, "✅ HeadlessTask service iniciado!")

        } catch (e: Exception) {
            Log.e(TAG, "💥 ERRO ao iniciar HeadlessTask:")
            Log.e(TAG, "   └─ Exception: ${e.javaClass.simpleName}")
            Log.e(TAG, "   └─ Message: ${e.message}")
            Log.e(TAG, "   └─ StackTrace: ${e.stackTraceToString()}")
        }
    }
}
