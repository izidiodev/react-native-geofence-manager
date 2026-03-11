package com.geofencemanager

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.util.Log
import com.facebook.react.HeadlessJsTaskService
import com.facebook.react.bridge.Arguments
import com.facebook.react.jstasks.HeadlessJsTaskConfig

class GeofenceHeadlessTaskService : HeadlessJsTaskService() {

    /**
     * Quando o app está em background/frozen, reactContext existe mas hasActiveReactInstance()
     * retorna false e a task não roda. Nesse caso chamamos createReactContextAndScheduleTask
     * (via reflexão) em onStartCommand para que dwell/exit sejam executados.
     * startForeground() é chamado para que o sistema inicie o serviço mesmo em background (dwell/exit).
     */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "[Headless] onStartCommand: start")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ensureNotificationChannel()
            val notification = buildNotification(intent)
            startForeground(NOTIFICATION_ID, notification)
            Log.d(TAG, "[Headless] onStartCommand: foreground started")
        }
        val taskConfig = getTaskConfig(intent)
        if (taskConfig == null) {
            Log.w(TAG, "[Headless] onStartCommand: taskConfig null, return START_NOT_STICKY")
            return START_NOT_STICKY
        }
        val ctx = reactContext
        val hasInstance = ctx?.hasActiveReactInstance() == true
        Log.d(TAG, "[Headless] onStartCommand: reactContext=${ctx != null} hasActiveReactInstance=$hasInstance")
        if (ctx != null && !ctx.hasActiveReactInstance()) {
            Log.d(TAG, "[Headless] onStartCommand: no active instance, invoking createReactContextAndScheduleTask")
            HeadlessJsTaskService.acquireWakeLockNow(this)
            try {
                val method = HeadlessJsTaskService::class.java.getDeclaredMethod(
                    "createReactContextAndScheduleTask",
                    HeadlessJsTaskConfig::class.java
                )
                method.isAccessible = true
                method.invoke(this, taskConfig)
                Log.d(TAG, "[Headless] onStartCommand: createReactContextAndScheduleTask invoked")
            } catch (e: Exception) {
                Log.e(TAG, "[Headless] onStartCommand: Failed to schedule task when instance inactive", e)
                return super.onStartCommand(intent, flags, startId)
            }
            return START_REDELIVER_INTENT
        }
        Log.d(TAG, "[Headless] onStartCommand: delegating to super")
        return super.onStartCommand(intent, flags, startId)
    }

    override fun getTaskConfig(intent: Intent?): HeadlessJsTaskConfig? {
        if (intent == null) {
            Log.w(TAG, "getTaskConfig: intent is null")
            return null
        }
        val geofenceId = intent.getStringExtra(EXTRA_GEOFENCE_ID) ?: run {
            Log.w(TAG, "getTaskConfig: geofenceId missing")
            return null
        }
        val event = intent.getStringExtra(EXTRA_EVENT) ?: run {
            Log.w(TAG, "getTaskConfig: event missing")
            return null
        }
        Log.d(TAG, "[Headless] getTaskConfig: event=$event geofenceId=$geofenceId")
        val timestamp = intent.getDoubleExtra(EXTRA_TIMESTAMP, 0.0)

        val details = GeofenceManagerModule.getGeofenceDetails(this, geofenceId)
        val data = Arguments.createMap().apply {
            putString("geofenceId", geofenceId)
            putString("event", event)
            putDouble("timestamp", timestamp)
            putString("name", details?.name ?: "")
            putDouble("latitude", details?.latitude ?: 0.0)
            putDouble("longitude", details?.longitude ?: 0.0)
            putDouble("radius", details?.radius?.toDouble() ?: 0.0)
        }

        return HeadlessJsTaskConfig(
            GeofenceManagerModule.GEOFENCE_HEADLESS_TASK_NAME,
            data,
            5000L,
            false
        )
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Geofence",
            NotificationManager.IMPORTANCE_LOW
        ).apply { setShowBadge(false) }
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(channel)
    }

    private fun buildNotification(intent: Intent?): Notification {
        val event = intent?.getStringExtra(EXTRA_EVENT) ?: "geofence"
        val smallIcon = applicationInfo.icon.takeIf { it != 0 } ?: android.R.drawable.ic_dialog_info
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Geofence")
            .setContentText("Evento: $event")
            .setSmallIcon(smallIcon)
            .setPriority(Notification.PRIORITY_LOW)
            .build()
    }

    companion object {
        private val TAG = GeofenceManagerModule.LOG_TAG
        private const val CHANNEL_ID = "geofence_manager_channel"
        private const val NOTIFICATION_ID = 9001
        const val EXTRA_GEOFENCE_ID = "geofenceId"
        const val EXTRA_EVENT = "event"
        const val EXTRA_TIMESTAMP = "timestamp"
    }
}
