package com.geofencemanager

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.WritableMap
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
        const val GEOFENCE_ACTION = "com.geofencemanager.GEOFENCE_TRANSITION"
        const val GEOFENCE_HEADLESS_TASK_NAME = "GeofenceManagerTransition"
        private const val GEOFENCE_REQUEST_CODE = 12345
        private const val PREFS_NAME = "GeofenceManagerPrefs"
        private const val PREFS_KEY_DETAILS = "geofence_details"
        private const val PREFS_KEY_LAST_ADD_AT = "geofence_last_add_at"
        private const val GRACE_PERIOD_MS = 90_000L

        fun prefs(context: Context): SharedPreferences =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        fun isWithinGracePeriod(context: Context): Boolean {
            val lastAdd = prefs(context).getLong(PREFS_KEY_LAST_ADD_AT, 0L)
            if (lastAdd == 0L) return false
            return System.currentTimeMillis() - lastAdd < GRACE_PERIOD_MS
        }

        @Volatile
        var reactContextRef: ReactApplicationContext? = null

        private val geofenceDetailsMap = mutableMapOf<String, GeofenceDetails>()

        data class TransitionConfig(
            val id: String,
            val title: String,
            val description: String
        )

        data class GeofenceDetails(
            val id: String,
            val latitude: Double,
            val longitude: Double,
            val radius: Float,
            val enter: TransitionConfig?,
            val dwell: TransitionConfig?,
            val exit: TransitionConfig?
        )

        private fun readTransition(item: ReadableMap, key: String): TransitionConfig? {
            if (!item.hasKey(key) || item.isNull(key)) return null
            val m = item.getMap(key) ?: return null
            val id = m.getString("id") ?: return null
            val title = if (m.hasKey("title") && !m.isNull("title")) m.getString("title") ?: "" else ""
            val description =
                if (m.hasKey("description") && !m.isNull("description")) m.getString("description") ?: "" else ""
            return TransitionConfig(id, title, description)
        }

        private fun parseTransitionJson(o: JSONObject?): TransitionConfig? {
            if (o == null) return null
            return try {
                TransitionConfig(
                    id = o.getString("id"),
                    title = o.optString("title", ""),
                    description = o.optString("description", "")
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun transitionTypes(enter: TransitionConfig?, dwell: TransitionConfig?, exit: TransitionConfig?): Int {
            var types = 0
            if (dwell != null) {
                types = types or Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_DWELL
            } else if (enter != null) {
                types = types or Geofence.GEOFENCE_TRANSITION_ENTER
            }
            if (exit != null) {
                types = types or Geofence.GEOFENCE_TRANSITION_EXIT
            }
            return types
        }

        private fun transitionToJson(c: TransitionConfig?): Any {
            if (c == null) return JSONObject.NULL
            return JSONObject().apply {
                put("id", c.id)
                put("title", c.title)
                put("description", c.description)
            }
        }

        private fun transitionToWritableMap(c: TransitionConfig): WritableMap =
            Arguments.createMap().apply {
                putString("id", c.id)
                putString("title", c.title)
                putString("description", c.description)
            }

        /**
         * Monta o payload para o JS. Retorna null se não houver config para essa transição — não se emite evento.
         */
        fun buildEventParams(
            geofenceId: String,
            eventName: String,
            timestamp: Double,
            details: GeofenceDetails?
        ): WritableMap? {
            if (details == null) return null
            val cfg = when (eventName) {
                "enter" -> details.enter
                "dwell" -> details.dwell
                "exit" -> details.exit
                else -> return null
            } ?: return null
            return Arguments.createMap().apply {
                putString("geofenceId", geofenceId)
                putString("event", eventName)
                putDouble("timestamp", timestamp)
                putDouble("latitude", details.latitude)
                putDouble("longitude", details.longitude)
                putDouble("radius", details.radius.toDouble())
                when (eventName) {
                    "enter" -> putMap("enter", transitionToWritableMap(cfg))
                    "dwell" -> putMap("dwell", transitionToWritableMap(cfg))
                    "exit" -> putMap("exit", transitionToWritableMap(cfg))
                }
            }
        }

        private fun loadDetailsFromPrefs(context: Context) {
            synchronized(geofenceDetailsMap) {
                if (geofenceDetailsMap.isNotEmpty()) return@synchronized
                val json = prefs(context).getString(PREFS_KEY_DETAILS, null) ?: return@synchronized
                try {
                    val arr = JSONArray(json)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val enter = parseTransitionJson(
                            if (o.has("enter") && !o.isNull("enter")) o.getJSONObject("enter") else null
                        )
                        val dwell = parseTransitionJson(
                            if (o.has("dwell") && !o.isNull("dwell")) o.getJSONObject("dwell") else null
                        )
                        val exit = parseTransitionJson(
                            if (o.has("exit") && !o.isNull("exit")) o.getJSONObject("exit") else null
                        )
                        if (enter == null && dwell == null && exit == null) continue
                        val d = GeofenceDetails(
                            id = o.getString("id"),
                            latitude = o.getDouble("latitude"),
                            longitude = o.getDouble("longitude"),
                            radius = o.getDouble("radius").toFloat().coerceAtLeast(1f),
                            enter = enter,
                            dwell = dwell,
                            exit = exit
                        )
                        geofenceDetailsMap[d.id] = d
                    }
                } catch (_: Exception) { }
            }
        }

        fun getGeofenceDetails(context: Context, id: String): GeofenceDetails? {
            geofenceDetailsMap[id]?.let { return it }
            loadDetailsFromPrefs(context)
            return geofenceDetailsMap[id]
        }
    }

    init {
        if (reactContext.currentActivity != null) {
            GeofenceManagerModule.reactContextRef = reactContext
        }
    }

    private val applicationContext: Context = reactContext.applicationContext
    private val geofencingClient: GeofencingClient =
        LocationServices.getGeofencingClient(applicationContext)
    private var geofencePendingIntent: PendingIntent? = null

    private fun getPendingIntent(): PendingIntent {
        geofencePendingIntent?.let { return it }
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
        try {
            val list = mutableListOf<Geofence>()
            for (i in 0 until geofences.size()) {
                val item = geofences.getMap(i) ?: continue
                val id = item.getString("id") ?: continue
                val lat = item.getDouble("latitude")
                val lng = item.getDouble("longitude")
                val radius = (
                    if (item.hasKey("radius") && !item.isNull("radius")) {
                        item.getDouble("radius").toFloat()
                    } else {
                        100f
                    }
                    ).coerceAtLeast(1f)
                val enter = readTransition(item, "enter")
                val dwell = readTransition(item, "dwell")
                val exit = readTransition(item, "exit")
                if (enter == null && dwell == null && exit == null) continue
                val types = transitionTypes(enter, dwell, exit)
                if (types == 0) continue
                synchronized(GeofenceManagerModule.geofenceDetailsMap) {
                    GeofenceManagerModule.geofenceDetailsMap[id] =
                        GeofenceDetails(id, lat, lng, radius, enter, dwell, exit)
                }
                val builder = Geofence.Builder()
                    .setRequestId(id)
                    .setCircularRegion(lat, lng, radius)
                    .setExpirationDuration(Geofence.NEVER_EXPIRE)
                    .setTransitionTypes(types)
                if (dwell != null) {
                    builder.setLoiteringDelay(30_000)
                }
                list.add(builder.build())
            }
            if (list.isEmpty()) {
                promise.resolve(false)
                return
            }
            saveDetailsToPrefs(applicationContext)
            val request = GeofencingRequest.Builder()
                .setInitialTrigger(0)
                .addGeofences(list)
                .build()
            geofencingClient.addGeofences(request, getPendingIntent())
                .addOnSuccessListener {
                    GeofenceManagerModule.prefs(applicationContext).edit()
                        .putLong(PREFS_KEY_LAST_ADD_AT, System.currentTimeMillis())
                        .apply()
                    promise.resolve(true)
                }
                .addOnFailureListener { promise.resolve(false) }
        } catch (e: Exception) {
            promise.reject(e)
        }
    }

    private fun saveDetailsToPrefs(context: Context) {
        synchronized(GeofenceManagerModule.geofenceDetailsMap) {
            val arr = JSONArray()
            GeofenceManagerModule.geofenceDetailsMap.values.forEach { d ->
                arr.put(
                    JSONObject().apply {
                        put("id", d.id)
                        put("latitude", d.latitude)
                        put("longitude", d.longitude)
                        put("radius", d.radius.toDouble())
                        put("enter", transitionToJson(d.enter))
                        put("dwell", transitionToJson(d.dwell))
                        put("exit", transitionToJson(d.exit))
                    }
                )
            }
            GeofenceManagerModule.prefs(context).edit().putString(PREFS_KEY_DETAILS, arr.toString()).apply()
        }
    }

    override fun removeAllGeofences(promise: Promise) {
        synchronized(GeofenceManagerModule.geofenceDetailsMap) {
            GeofenceManagerModule.geofenceDetailsMap.clear()
        }
        GeofenceManagerModule.prefs(applicationContext).edit().remove(PREFS_KEY_DETAILS).apply()
        geofencingClient.removeGeofences(getPendingIntent())
            .addOnSuccessListener { promise.resolve(true) }
            .addOnFailureListener { promise.resolve(false) }
    }
}
