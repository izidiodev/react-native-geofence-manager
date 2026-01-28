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
        GeofenceReceiver.reactContext = reactContext
        reactContext.addLifecycleEventListener(this)
    }

    override fun getName(): String = NAME

    override fun onHostResume() {
        GeofenceReceiver.reactContext = reactApplicationContext
    }

    override fun onHostPause() {}

    override fun onHostDestroy() {}

    override fun start(regions: ReadableArray, options: ReadableMap?, promise: Promise) {
        try {
            if (regions.size() > MAX_REGIONS) {
                promise.reject(
                    "GEOFENCE_LIMIT_EXCEEDED",
                    "Limite máximo de $MAX_REGIONS regiões excedido. Recebido: ${regions.size()}"
                )
                return
            }

            val regionList = parseRegions(regions)
            val dwellDelay = options?.takeIf { it.hasKey("dwellDelay") }?.getInt("dwellDelay") ?: 5000
            val headlessTaskTimeout = options?.takeIf { it.hasKey("headlessTaskTimeout") }?.getInt("headlessTaskTimeout") ?: 30000
            Log.d(TAG, "🔍 Iniciando geofencing com ${regionList.size} região(ões)")
            RegionManager.registerGeofences(reactApplicationContext, regionList, dwellDelay, headlessTaskTimeout)
            promise.resolve(null)
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erro ao iniciar: ${e.message}")
            promise.reject("GEOFENCE_ERROR", e.message)
        }
    }

    override fun stop(promise: Promise) {
        try {
            Log.d(TAG, "🚫 Parando geofencing")
            RegionManager.removeAllGeofences(reactApplicationContext)
            promise.resolve(null)
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erro ao parar: ${e.message}")
            promise.reject("GEOFENCE_ERROR", e.message)
        }
    }

    override fun isActive(promise: Promise) {
        try {
            val active = RegionManager.isActive(reactApplicationContext)
            promise.resolve(active)
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erro ao verificar status: ${e.message}")
            promise.reject("GEOFENCE_ERROR", e.message)
        }
    }

    override fun getActiveRegions(promise: Promise) {
        try {
            val regions = RegionManager.getRegions(reactApplicationContext)
            val result: WritableArray = Arguments.createArray()

            for (region in regions) {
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

            promise.resolve(result)
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erro ao obter regiões: ${e.message}")
            promise.reject("GEOFENCE_ERROR", e.message)
        }
    }

    private fun parseRegions(regions: ReadableArray): List<Region> {
        val list = mutableListOf<Region>()
        for (i in 0 until regions.size()) {
            val map = regions.getMap(i) ?: continue
            list.add(
                Region(
                    id = map.getString("id") ?: "region_$i",
                    name = map.getString("name") ?: "",
                    data = map.getString("data") ?: "",
                    latitude = map.getDouble("latitude"),
                    longitude = map.getDouble("longitude"),
                    radius = map.takeIf { it.hasKey("radius") }?.getDouble("radius")?.toFloat() ?: 100f
                )
            )
        }
        return list
    }
}
