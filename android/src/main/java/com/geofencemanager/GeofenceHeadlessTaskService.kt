package com.geofencemanager

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import com.facebook.react.HeadlessJsTaskService
import com.facebook.react.jstasks.HeadlessJsTaskConfig

class GeofenceHeadlessTaskService : HeadlessJsTaskService() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ensureNotificationChannel()
            startForeground(NOTIFICATION_ID, buildNotification())
        }
        val taskConfig = getTaskConfig(intent) ?: return START_NOT_STICKY
        val ctx = reactContext
        if (ctx != null && !ctx.hasActiveReactInstance()) {
            HeadlessJsTaskService.acquireWakeLockNow(this)
            try {
                val method = HeadlessJsTaskService::class.java.getDeclaredMethod(
                    "createReactContextAndScheduleTask",
                    HeadlessJsTaskConfig::class.java
                )
                method.isAccessible = true
                method.invoke(this, taskConfig)
            } catch (_: Exception) {
                return super.onStartCommand(intent, flags, startId)
            }
            return START_REDELIVER_INTENT
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun getTaskConfig(intent: Intent?): HeadlessJsTaskConfig? {
        if (intent == null) return null
        val geofenceId = intent.getStringExtra(EXTRA_GEOFENCE_ID) ?: return null
        val event = intent.getStringExtra(EXTRA_EVENT) ?: return null
        val timestamp = intent.getDoubleExtra(EXTRA_TIMESTAMP, 0.0)

        val details = GeofenceManagerModule.getGeofenceDetails(this, geofenceId)
        val params = GeofenceManagerModule.buildEventParams(geofenceId, event, timestamp, details)
            ?: return null

        return HeadlessJsTaskConfig(
            GeofenceManagerModule.GEOFENCE_HEADLESS_TASK_NAME,
            params,
            5000L,
            false
        )
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Drogasil",
            NotificationManager.IMPORTANCE_LOW
        ).apply { setShowBadge(false) }
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val smallIcon = applicationInfo.icon.takeIf { it != 0 } ?: android.R.drawable.ic_dialog_info
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Drogasil")
            .setContentText("")
            .setSmallIcon(smallIcon)
            .setPriority(Notification.PRIORITY_LOW)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "geofence_manager_channel"
        private const val NOTIFICATION_ID = 9001
        const val EXTRA_GEOFENCE_ID = "geofenceId"
        const val EXTRA_EVENT = "event"
        const val EXTRA_TIMESTAMP = "timestamp"
    }
}
