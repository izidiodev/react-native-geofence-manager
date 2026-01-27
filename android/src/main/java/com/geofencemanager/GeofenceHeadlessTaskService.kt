package com.geofencemanager

import android.content.Intent
import com.facebook.react.HeadlessJsTaskService
import com.facebook.react.bridge.Arguments
import com.facebook.react.jstasks.HeadlessJsTaskConfig

class GeofenceHeadlessTaskService : HeadlessJsTaskService() {

    override fun getTaskConfig(intent: Intent?): HeadlessJsTaskConfig? {
        val extras = intent?.extras ?: return null

        val eventName = extras.getString("eventName") ?: return null
        val regionId = extras.getString("regionId") ?: return null

        val regionMap = Arguments.createMap().apply {
            putString("id", regionId)
            putString("name", extras.getString("regionName") ?: "")
            putString("city", extras.getString("regionCity") ?: "")
            putDouble("latitude", extras.getDouble("regionLatitude", 0.0))
            putDouble("longitude", extras.getDouble("regionLongitude", 0.0))
            putDouble("radius", extras.getDouble("regionRadius", 100.0))
        }

        val data = Arguments.createMap().apply {
            putString("event", eventName)
            putMap("region", regionMap)
            putDouble("timestamp", System.currentTimeMillis().toDouble())
        }

        val timeout = RegionManager.getHeadlessTimeout(applicationContext)

        return HeadlessJsTaskConfig(
            GeofenceReceiver.HEADLESS_TASK_NAME,
            data,
            timeout.toLong(),
            true
        )
    }
}
