package com.geofencemanager

import android.util.Log
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.LifecycleEventListener
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.WritableArray

class GeofenceManagerModule(reactContext: ReactApplicationContext) :
    NativeGeofenceManagerSpec(reactContext), LifecycleEventListener {

    companion object {
        const val NAME = "GeofenceManager"
        private const val TAG = "GeofenceManagerModule"
        private const val MAX_REGIONS = 100
    }

    init {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "🚀 GeofenceManagerModule INICIALIZADO")
        Log.d(TAG, "📱 ReactContext: $reactContext")
        Log.d(TAG, "════════════════════════════════════════")
        GeofenceReceiver.reactContext = reactContext
        reactContext.addLifecycleEventListener(this)
    }

    override fun getName(): String = NAME

    override fun onHostResume() {
        Log.d(TAG, "🔄 onHostResume() - App voltou ao foreground")
        Log.d(TAG, "   └─ Atualizando reactContext no GeofenceReceiver")
        GeofenceReceiver.reactContext = reactApplicationContext
    }

    override fun onHostPause() {
        Log.d(TAG, "⏸️ onHostPause() - App foi para background")
    }

    override fun onHostDestroy() {
        Log.d(TAG, "💀 onHostDestroy() - App está sendo destruído")
    }

    override fun start(regions: ReadableArray, options: ReadableMap?, promise: Promise) {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "▶️ START() CHAMADO")
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "📊 Parâmetros recebidos:")
        Log.d(TAG, "   └─ Quantidade de regiões: ${regions.size()}")
        Log.d(TAG, "   └─ Options: $options")

        try {
            if (regions.size() > MAX_REGIONS) {
                Log.e(TAG, "❌ ERRO: Limite de regiões excedido!")
                Log.e(TAG, "   └─ Máximo permitido: $MAX_REGIONS")
                Log.e(TAG, "   └─ Recebido: ${regions.size()}")
                promise.reject(
                    "GEOFENCE_LIMIT_EXCEEDED",
                    "Limite máximo de $MAX_REGIONS regiões excedido. Recebido: ${regions.size()}"
                )
                return
            }

            val regionList = parseRegions(regions)
            val dwellDelay = options?.takeIf { it.hasKey("dwellDelay") }?.getInt("dwellDelay") ?: 5000
            val headlessTaskTimeout = options?.takeIf { it.hasKey("headlessTaskTimeout") }?.getInt("headlessTaskTimeout") ?: 10000
            val notificationResponsiveness = options?.takeIf { it.hasKey("notificationResponsiveness") }?.getInt("notificationResponsiveness") ?: 300000

            Log.d(TAG, "⚙️ Configurações:")
            Log.d(TAG, "   └─ dwellDelay: ${dwellDelay}ms")
            Log.d(TAG, "   └─ headlessTaskTimeout: ${headlessTaskTimeout}ms")
            Log.d(TAG, "   └─ notificationResponsiveness: ${notificationResponsiveness}ms")
            Log.d(TAG, "📍 Regiões parseadas: ${regionList.size}")
            regionList.forEachIndexed { index, region ->
                Log.d(TAG, "   └─ [$index] id=${region.id}, name=${region.name}")
                Log.d(TAG, "      └─ lat=${region.latitude}, lng=${region.longitude}, radius=${region.radius}m")
            }

            Log.d(TAG, "🔄 Chamando RegionManager.registerGeofences()...")

            RegionManager.registerGeofences(
                context = reactApplicationContext,
                regions = regionList,
                dwellDelay = dwellDelay,
                headlessTaskTimeout = headlessTaskTimeout,
                notificationResponsiveness = notificationResponsiveness,
                onSuccess = {
                    Log.d(TAG, "✅ START() SUCESSO - Promise resolvida")
                    promise.resolve(null)
                },
                onError = { errorMessage ->
                    Log.e(TAG, "❌ START() FALHOU - Promise rejeitada")
                    Log.e(TAG, "   └─ Erro: $errorMessage")
                    promise.reject("GEOFENCE_ERROR", errorMessage)
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "💥 EXCEÇÃO em start():")
            Log.e(TAG, "   └─ Message: ${e.message}")
            Log.e(TAG, "   └─ StackTrace: ${e.stackTraceToString()}")
            promise.reject("GEOFENCE_ERROR", e.message)
        }
    }

    override fun stop(promise: Promise) {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "⏹️ STOP() CHAMADO")
        Log.d(TAG, "════════════════════════════════════════")
        try {
            Log.d(TAG, "🔄 Chamando RegionManager.removeAllGeofences()...")
            RegionManager.removeAllGeofences(reactApplicationContext)
            Log.d(TAG, "✅ STOP() SUCESSO - Promise resolvida")
            promise.resolve(null)
        } catch (e: Exception) {
            Log.e(TAG, "💥 EXCEÇÃO em stop():")
            Log.e(TAG, "   └─ Message: ${e.message}")
            Log.e(TAG, "   └─ StackTrace: ${e.stackTraceToString()}")
            promise.reject("GEOFENCE_ERROR", e.message)
        }
    }

    override fun isActive(promise: Promise) {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "❓ IS_ACTIVE() CHAMADO")
        Log.d(TAG, "════════════════════════════════════════")
        try {
            val active = RegionManager.isActive(reactApplicationContext)
            Log.d(TAG, "📊 Resultado: active=$active")
            Log.d(TAG, "✅ IS_ACTIVE() SUCESSO - Promise resolvida")
            promise.resolve(active)
        } catch (e: Exception) {
            Log.e(TAG, "💥 EXCEÇÃO em isActive():")
            Log.e(TAG, "   └─ Message: ${e.message}")
            promise.reject("GEOFENCE_ERROR", e.message)
        }
    }

    override fun getActiveRegions(promise: Promise) {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "📋 GET_ACTIVE_REGIONS() CHAMADO")
        Log.d(TAG, "════════════════════════════════════════")
        try {
            val regions = RegionManager.getRegions(reactApplicationContext)
            Log.d(TAG, "📊 Encontradas ${regions.size} região(ões) ativas")

            val result: WritableArray = Arguments.createArray()

            for (region in regions) {
                Log.d(TAG, "   └─ id=${region.id}, name=${region.name}")
                Log.d(TAG, "      └─ lat=${region.latitude}, lng=${region.longitude}, radius=${region.radius}m")
                val map = Arguments.createMap().apply {
                    putString("id", region.id)
                    putString("name", region.name)
                    putString("data", region.data)
                    putDouble("latitude", region.latitude)
                    putDouble("longitude", region.longitude)
                    putDouble("radius", region.radius.toDouble())
                }
                result.pushMap(map)
            }

            Log.d(TAG, "✅ GET_ACTIVE_REGIONS() SUCESSO - Promise resolvida")
            promise.resolve(result)
        } catch (e: Exception) {
            Log.e(TAG, "💥 EXCEÇÃO em getActiveRegions():")
            Log.e(TAG, "   └─ Message: ${e.message}")
            promise.reject("GEOFENCE_ERROR", e.message)
        }
    }

    private fun parseRegions(regions: ReadableArray): List<Region> {
        Log.d(TAG, "🔧 parseRegions() - Parseando ${regions.size()} regiões...")
        val list = mutableListOf<Region>()
        for (i in 0 until regions.size()) {
            val map = regions.getMap(i)
            if (map == null) {
                Log.w(TAG, "   └─ [$i] IGNORADA - map é null")
                continue
            }
            val region = Region(
                id = map.getString("id") ?: "region_$i",
                name = map.getString("name") ?: "",
                data = map.getString("data") ?: "",
                latitude = map.getDouble("latitude"),
                longitude = map.getDouble("longitude"),
                radius = map.takeIf { it.hasKey("radius") }?.getDouble("radius")?.toFloat() ?: 150f
            )
            Log.d(TAG, "   └─ [$i] OK - id=${region.id}")
            list.add(region)
        }
        Log.d(TAG, "🔧 parseRegions() - Concluído: ${list.size} regiões válidas")
        return list
    }
}
