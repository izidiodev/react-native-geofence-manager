package com.geofencemanager

import android.content.Intent
import android.os.Bundle
import android.util.Log
import com.facebook.react.HeadlessJsTaskService
import com.facebook.react.bridge.Arguments
import com.facebook.react.jstasks.HeadlessJsTaskConfig

class GeofenceHeadlessTaskService : HeadlessJsTaskService() {

    companion object {
        private const val TAG = "GeofenceHeadlessTask"
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "🚀 SERVICE CREATED - onCreate()")
        Log.d(TAG, "════════════════════════════════════════")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "▶️ ON_START_COMMAND()")
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "   └─ Intent: $intent")
        Log.d(TAG, "   └─ Flags: $flags")
        Log.d(TAG, "   └─ StartId: $startId")

        return try {
            val result = super.onStartCommand(intent, flags, startId)
            Log.d(TAG, "   └─ Super.onStartCommand result: $result")
            result
        } catch (e: Exception) {
            Log.e(TAG, "💥 ERRO em onStartCommand:")
            Log.e(TAG, "   └─ ${e.javaClass.simpleName}: ${e.message}")
            Log.e(TAG, "   └─ StackTrace: ${e.stackTraceToString()}")
            START_NOT_STICKY
        }
    }

    override fun onHeadlessJsTaskStart(taskId: Int) {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "🎯 HEADLESS JS TASK STARTED!")
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "   └─ TaskId: $taskId")
        super.onHeadlessJsTaskStart(taskId)
    }

    override fun onHeadlessJsTaskFinish(taskId: Int) {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "✅ HEADLESS JS TASK FINISHED!")
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "   └─ TaskId: $taskId")
        super.onHeadlessJsTaskFinish(taskId)
    }

    override fun onDestroy() {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "💀 SERVICE DESTROYED - onDestroy()")
        Log.d(TAG, "════════════════════════════════════════")
        super.onDestroy()
    }

    override fun getTaskConfig(intent: Intent?): HeadlessJsTaskConfig? {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "🔧 GET_TASK_CONFIG() CHAMADO")
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "⏰ Timestamp: ${System.currentTimeMillis()}")
        Log.d(TAG, "📦 Intent recebido: $intent")

        try {
            val extras = intent?.extras
            if (extras == null) {
                Log.e(TAG, "❌ Intent extras é NULL - retornando null")
                return null
            }

            Log.d(TAG, "📋 Extras disponíveis:")
            for (key in extras.keySet()) {
                Log.d(TAG, "   └─ $key = ${extras.get(key)}")
            }

            val eventName = extras.getString("eventName")
            if (eventName == null) {
                Log.e(TAG, "❌ eventName é NULL - retornando null")
                return null
            }

            val regionId = extras.getString("regionId")
            if (regionId == null) {
                Log.e(TAG, "❌ regionId é NULL - retornando null")
                return null
            }

            Log.d(TAG, "✅ Dados extraídos:")
            Log.d(TAG, "   └─ eventName: $eventName")
            Log.d(TAG, "   └─ regionId: $regionId")

            val regionName = extras.getString("regionName") ?: ""
            val regionData = extras.getString("regionData") ?: ""
            val regionLatitude = extras.getDouble("regionLatitude", 0.0)
            val regionLongitude = extras.getDouble("regionLongitude", 0.0)
            val regionRadius = extras.getDouble("regionRadius", 100.0)

            Log.d(TAG, "📍 Region data:")
            Log.d(TAG, "   └─ name: $regionName")
            Log.d(TAG, "   └─ data: $regionData")
            Log.d(TAG, "   └─ latitude: $regionLatitude")
            Log.d(TAG, "   └─ longitude: $regionLongitude")
            Log.d(TAG, "   └─ radius: $regionRadius")

            val regionMap = Arguments.createMap().apply {
                putString("id", regionId)
                putString("name", regionName)
                putString("data", regionData)
                putDouble("latitude", regionLatitude)
                putDouble("longitude", regionLongitude)
                putDouble("radius", regionRadius)
            }

            val timestamp = System.currentTimeMillis().toDouble()
            val data = Arguments.createMap().apply {
                putString("event", eventName)
                putMap("region", regionMap)
                putDouble("timestamp", timestamp)
            }

            Log.d(TAG, "📦 HeadlessTask data construído:")
            Log.d(TAG, "   └─ event: $eventName")
            Log.d(TAG, "   └─ timestamp: $timestamp")

            val timeout = RegionManager.getHeadlessTimeout(applicationContext)
            Log.d(TAG, "⏱️ Timeout configurado: ${timeout}ms")

            Log.d(TAG, "🔧 Criando HeadlessJsTaskConfig:")
            Log.d(TAG, "   └─ taskKey: ${GeofenceReceiver.HEADLESS_TASK_NAME}")
            Log.d(TAG, "   └─ timeout: ${timeout}ms")
            Log.d(TAG, "   └─ allowedInForeground: true")

            val config = HeadlessJsTaskConfig(
                GeofenceReceiver.HEADLESS_TASK_NAME,
                data,
                timeout.toLong(),
                true
            )

            Log.d(TAG, "════════════════════════════════════════")
            Log.d(TAG, "✅ HeadlessJsTaskConfig CRIADO COM SUCESSO!")
            Log.d(TAG, "════════════════════════════════════════")

            return config
        } catch (e: Exception) {
            Log.e(TAG, "════════════════════════════════════════")
            Log.e(TAG, "💥 EXCEÇÃO em getTaskConfig():")
            Log.e(TAG, "════════════════════════════════════════")
            Log.e(TAG, "   └─ ${e.javaClass.simpleName}: ${e.message}")
            Log.e(TAG, "   └─ StackTrace: ${e.stackTraceToString()}")
            return null
        }
    }
}
