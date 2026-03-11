package com.geofencemanager

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.util.Log
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import org.json.JSONArray
import org.json.JSONObject

class GeofenceManagerModule(reactContext: ReactApplicationContext) :
    NativeGeofenceManagerSpec(reactContext) {

    companion object {
        const val NAME = "GeofenceManager"
        const val LOG_TAG = "GeofenceManager"
        const val GEOFENCE_ACTION = "com.geofencemanager.GEOFENCE_TRANSITION"
        const val GEOFENCE_HEADLESS_TASK_NAME = "GeofenceManagerTransition"
        private const val GEOFENCE_REQUEST_CODE = 12345
        private const val PREFS_NAME = "GeofenceManagerPrefs"
        private const val PREFS_KEY_DETAILS = "geofence_details"
        private const val PREFS_KEY_LAST_ADD_AT = "geofence_last_add_at"
        private const val GRACE_PERIOD_MS = 90_000L

        fun isWithinGracePeriod(context: Context): Boolean {
            val lastAdd = getPrefs(context).getLong(PREFS_KEY_LAST_ADD_AT, 0L)
            if (lastAdd == 0L) return false
            return System.currentTimeMillis() - lastAdd < GRACE_PERIOD_MS
        }

        @Volatile
        var reactContextRef: ReactApplicationContext? = null

        private val geofenceNames = mutableMapOf<String, String>()
        private val geofenceDetailsMap = mutableMapOf<String, GeofenceDetails>()

        data class GeofenceDetails(
            val id: String,
            val name: String?,
            val latitude: Double,
            val longitude: Double,
            val radius: Float
        )

        private fun getPrefs(context: Context): SharedPreferences =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        private fun loadDetailsFromPrefs(context: Context) {
            synchronized(geofenceDetailsMap) {
                if (geofenceDetailsMap.isNotEmpty()) return@synchronized
                val json = getPrefs(context).getString(PREFS_KEY_DETAILS, null) ?: return@synchronized
                try {
                    val arr = JSONArray(json)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val d = GeofenceDetails(
                            id = o.getString("id"),
                            name = if (o.has("name")) o.optString("name").takeIf { it.isNotEmpty() } else null,
                            latitude = o.getDouble("latitude"),
                            longitude = o.getDouble("longitude"),
                            radius = o.getDouble("radius").toFloat()
                        )
                        geofenceDetailsMap[d.id] = d
                        d.name?.let { geofenceNames[d.id] = it }
                    }
                } catch (_: Exception) { }
            }
        }

        fun getGeofenceName(id: String): String? = geofenceNames[id]

        fun getGeofenceDetails(context: Context, id: String): GeofenceDetails? {
            geofenceDetailsMap[id]?.let { return it }
            loadDetailsFromPrefs(context)
            return geofenceDetailsMap[id]
        }
    }

    init {
        // Só guardar o contexto que tem Activity (tela principal). O contexto da headless task
        // não tem currentActivity; se o armazenarmos, os eventos em foreground (dwell/exit)
        // seriam emitidos para ele e o listener registrado na tela nunca receberia.
        if (reactContext.currentActivity != null) {
            GeofenceManagerModule.reactContextRef = reactContext
            Log.d(LOG_TAG, "[Module] init: reactContextRef set (context has Activity)")
        } else {
            Log.d(LOG_TAG, "[Module] init: not storing reactContextRef (no Activity, headless context)")
        }
    }

    private val applicationContext: Context = reactContext.applicationContext
    private val geofencingClient: GeofencingClient =
        LocationServices.getGeofencingClient(applicationContext)
    private var geofencePendingIntent: PendingIntent? = null

    private fun getPendingIntent(): PendingIntent {
        if (geofencePendingIntent != null) {
            Log.d(LOG_TAG, "[Module] getPendingIntent: reusing existing")
            return geofencePendingIntent!!
        }
        Log.d(LOG_TAG, "[Module] getPendingIntent: creating new PendingIntent")
        val intent = Intent(applicationContext, GeofenceBroadcastReceiver::class.java).apply {
            action = GEOFENCE_ACTION
            setPackage(applicationContext.packageName)
            component = ComponentName(applicationContext, GeofenceBroadcastReceiver::class.java)
        }
        geofencePendingIntent = PendingIntent.getBroadcast(
            applicationContext,
            GEOFENCE_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        return geofencePendingIntent!!
    }

    override fun getName(): String = NAME

    override fun addGeofences(geofences: ReadableArray, promise: Promise) {
        Log.d(LOG_TAG, "[Module] addGeofences: start count=${geofences.size()}")
        try {
            val list = mutableListOf<Geofence>()
            for (i in 0 until geofences.size()) {
                val item: ReadableMap = geofences.getMap(i) ?: continue
                val id = item.getString("id") ?: continue
                val name = if (item.hasKey("name")) item.getString("name") else null
                val lat = item.getDouble("latitude")
                val lng = item.getDouble("longitude")
                val radius = if (item.hasKey("radius")) item.getDouble("radius").toFloat() else 100f
                synchronized(GeofenceManagerModule.geofenceNames) {
                    if (name != null) GeofenceManagerModule.geofenceNames[id] = name
                    GeofenceManagerModule.geofenceDetailsMap[id] = GeofenceDetails(id, name, lat, lng, radius)
                }
                list.add(
                    Geofence.Builder()
                        .setRequestId(id)
                        .setCircularRegion(lat, lng, radius)
                        .setExpirationDuration(Geofence.NEVER_EXPIRE)
                        .setLoiteringDelay(30_000)
                        .setTransitionTypes(
                            Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT or Geofence.GEOFENCE_TRANSITION_DWELL
                        )
                        .build()
                )
            }
            if (list.isEmpty()) {
                Log.w(LOG_TAG, "[Module] addGeofences: list empty, resolve false")
                promise.resolve(false)
                return
            }
            Log.d(LOG_TAG, "[Module] addGeofences: built ${list.size} geofences, saving prefs and requesting")
            saveDetailsToPrefs(applicationContext)
            val request = GeofencingRequest.Builder()
                .setInitialTrigger(0)
                .addGeofences(list)
                .build()
            geofencingClient.addGeofences(request, getPendingIntent())
                .addOnSuccessListener {
                    Log.d(LOG_TAG, "[Module] addGeofences: success, saving lastAddAt")
                    getPrefs(applicationContext).edit()
                        .putLong(PREFS_KEY_LAST_ADD_AT, System.currentTimeMillis())
                        .apply()
                    promise.resolve(true)
                }
                .addOnFailureListener { e ->
                    Log.e(LOG_TAG, "[Module] addGeofences: failure", e)
                    promise.resolve(false)
                }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "[Module] addGeofences: exception", e)
            promise.reject(e)
        }
    }

    private fun saveDetailsToPrefs(context: Context) {
        synchronized(GeofenceManagerModule.geofenceDetailsMap) {
            val arr = JSONArray()
            GeofenceManagerModule.geofenceDetailsMap.values.forEach { d ->
                arr.put(JSONObject().apply {
                    put("id", d.id)
                    put("name", d.name ?: "")
                    put("latitude", d.latitude)
                    put("longitude", d.longitude)
                    put("radius", d.radius.toDouble())
                })
            }
            getPrefs(context).edit().putString(PREFS_KEY_DETAILS, arr.toString()).apply()
        }
    }

    override fun removeAllGeofences(promise: Promise) {
        Log.d(LOG_TAG, "[Module] removeAllGeofences: start")
        synchronized(GeofenceManagerModule.geofenceNames) {
            GeofenceManagerModule.geofenceNames.clear()
            GeofenceManagerModule.geofenceDetailsMap.clear()
        }
        getPrefs(applicationContext).edit().remove(PREFS_KEY_DETAILS).apply()
        geofencingClient.removeGeofences(getPendingIntent())
            .addOnSuccessListener { promise.resolve(true) }
            .addOnFailureListener { promise.resolve(false) }
    }
}
