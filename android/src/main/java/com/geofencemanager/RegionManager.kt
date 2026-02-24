package com.geofencemanager

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import org.json.JSONArray
import org.json.JSONObject

data class Region(
    val id: String,
    val name: String,
    val data: String,
    val latitude: Double,
    val longitude: Double,
    val radius: Float = 150f
)

object RegionManager {
    private const val TAG = "RegionManager"
    private const val PREFS_NAME = "GeofenceManagerPrefs"
    private const val REGIONS_KEY = "registered_regions"
    private const val HEADLESS_TIMEOUT_KEY = "headless_task_timeout"
    private const val DWELL_DELAY_KEY = "dwell_delay"
    private const val NOTIFICATION_RESPONSIVENESS_KEY = "notification_responsiveness"
    private const val ACTIVE_KEY = "geofence_active"

    private var geofencingClient: GeofencingClient? = null
    private var pendingIntent: PendingIntent? = null

    fun registerGeofences(
        context: Context,
        regions: List<Region>,
        dwellDelay: Int = 5000,
        headlessTaskTimeout: Int = 10000,
        notificationResponsiveness: Int = 300000,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "📍 REGISTER_GEOFENCES() INICIADO")
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "📊 Parâmetros:")
        Log.d(TAG, "   └─ Regiões: ${regions.size}")
        Log.d(TAG, "   └─ dwellDelay: ${dwellDelay}ms")
        Log.d(TAG, "   └─ notificationResponsiveness: ${notificationResponsiveness}ms")
        Log.d(TAG, "   └─ headlessTaskTimeout: ${headlessTaskTimeout}ms")

        if (regions.isEmpty()) {
            Log.w(TAG, "⚠️ Lista de regiões vazia - abortando")
            onError?.invoke("Nenhuma região para registrar")
            return
        }

        Log.d(TAG, "🔐 Verificando permissões...")

        val hasFineLocation = hasLocationPermission(context)
        Log.d(TAG, "   └─ ACCESS_FINE_LOCATION: ${if (hasFineLocation) "✅ CONCEDIDA" else "❌ NEGADA"}")

        if (!hasFineLocation) {
            Log.e(TAG, "❌ ABORTANDO - Falta permissão ACCESS_FINE_LOCATION")
            onError?.invoke("Permissão ACCESS_FINE_LOCATION não concedida")
            return
        }

        val hasBackgroundLocation = hasBackgroundLocationPermission(context)
        Log.d(TAG, "   └─ ACCESS_BACKGROUND_LOCATION: ${if (hasBackgroundLocation) "✅ CONCEDIDA" else "❌ NEGADA"}")
        Log.d(TAG, "      └─ Android Version: ${Build.VERSION.SDK_INT} (Q=${Build.VERSION_CODES.Q})")

        if (!hasBackgroundLocation) {
            Log.e(TAG, "❌ ABORTANDO - Falta permissão ACCESS_BACKGROUND_LOCATION (Android 10+)")
            onError?.invoke("Permissão ACCESS_BACKGROUND_LOCATION não concedida (necessária para Android 10+)")
            return
        }

        Log.d(TAG, "✅ Todas as permissões OK!")

        Log.d(TAG, "💾 Salvando regiões no SharedPreferences...")
        saveRegions(context, regions)

        Log.d(TAG, "💾 Salvando headlessTimeout: ${headlessTaskTimeout}ms")
        saveHeadlessTimeout(context, headlessTaskTimeout)

        Log.d(TAG, "💾 Salvando dwellDelay: ${dwellDelay}ms")
        saveDwellDelay(context, dwellDelay)

        Log.d(TAG, "💾 Salvando notificationResponsiveness: ${notificationResponsiveness}ms")
        saveNotificationResponsiveness(context, notificationResponsiveness)

        Log.d(TAG, "🔄 Obtendo GeofencingClient...")
        geofencingClient = LocationServices.getGeofencingClient(context)
        Log.d(TAG, "   └─ GeofencingClient: $geofencingClient")

        Log.d(TAG, "🗑️ Removendo geofences antigas antes de adicionar novas...")
        val pendingIntentToRemove = getGeofencePendingIntent(context)
        Log.d(TAG, "   └─ PendingIntent: $pendingIntentToRemove")

        geofencingClient?.removeGeofences(pendingIntentToRemove)
            ?.addOnCompleteListener { task ->
                Log.d(TAG, "🗑️ Remoção de geofences antigas concluída")
                Log.d(TAG, "   └─ Sucesso: ${task.isSuccessful}")
                if (!task.isSuccessful) {
                    Log.w(TAG, "   └─ Exception: ${task.exception?.message}")
                }
                Log.d(TAG, "🔄 Chamando addNewGeofences()...")
                addNewGeofences(context, regions, dwellDelay, notificationResponsiveness, onSuccess, onError)
            }
    }

    private fun addNewGeofences(
        context: Context,
        regions: List<Region>,
        dwellDelay: Int,
        notificationResponsiveness: Int,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "➕ ADD_NEW_GEOFENCES() INICIADO")
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "🔧 Construindo lista de Geofence objects...")

        val geofenceList = regions.mapIndexed { index, region ->
            Log.d(TAG, "   └─ [$index] Criando Geofence:")
            Log.d(TAG, "      └─ requestId: ${region.id}")
            Log.d(TAG, "      └─ lat: ${region.latitude}")
            Log.d(TAG, "      └─ lng: ${region.longitude}")
            Log.d(TAG, "      └─ radius: ${region.radius}m")
            Log.d(TAG, "      └─ dwellDelay: ${dwellDelay}ms")
            Log.d(TAG, "      └─ transitions: ENTER | EXIT | DWELL")
            Log.d(TAG, "      └─ expiration: NEVER_EXPIRE")
            Log.d(TAG, "      └─ notificationResponsiveness: ${notificationResponsiveness}ms")

            Geofence.Builder()
                .setRequestId(region.id)
                .setCircularRegion(region.latitude, region.longitude, region.radius)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(
                    Geofence.GEOFENCE_TRANSITION_ENTER or
                    Geofence.GEOFENCE_TRANSITION_EXIT or
                    Geofence.GEOFENCE_TRANSITION_DWELL
                )
                .setLoiteringDelay(dwellDelay)
                .setNotificationResponsiveness(notificationResponsiveness)
                .build()
        }

        Log.d(TAG, "✅ ${geofenceList.size} Geofence objects criados")

        Log.d(TAG, "🔧 Construindo GeofencingRequest...")
        Log.d(TAG, "   └─ initialTrigger: INITIAL_TRIGGER_DWELL (só dispara se já estiver dentro e permanecer)")

        val geofencingRequest = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_DWELL)
            .addGeofences(geofenceList)
            .build()

        Log.d(TAG, "✅ GeofencingRequest construído")
        Log.d(TAG, "   └─ Geofences no request: ${geofencingRequest.geofences.size}")

        try {
            Log.d(TAG, "📡 Chamando geofencingClient.addGeofences()...")
            val pendingIntent = getGeofencePendingIntent(context)
            Log.d(TAG, "   └─ PendingIntent: $pendingIntent")

            geofencingClient?.addGeofences(geofencingRequest, pendingIntent)
                ?.addOnSuccessListener {
                    Log.d(TAG, "════════════════════════════════════════")
                    Log.d(TAG, "🎉 GEOFENCES REGISTRADAS COM SUCESSO!")
                    Log.d(TAG, "════════════════════════════════════════")
                    Log.d(TAG, "   └─ Total: ${geofenceList.size} geofences")
                    setActive(context, true)
                    Log.d(TAG, "   └─ Status ACTIVE salvo: true")
                    Log.d(TAG, "   └─ Chamando onSuccess callback...")
                    onSuccess?.invoke()
                }
                ?.addOnFailureListener { e ->
                    Log.e(TAG, "════════════════════════════════════════")
                    Log.e(TAG, "💥 FALHA AO REGISTRAR GEOFENCES!")
                    Log.e(TAG, "════════════════════════════════════════")
                    Log.e(TAG, "   └─ Exception: ${e.javaClass.simpleName}")
                    Log.e(TAG, "   └─ Message: ${e.message}")
                    Log.e(TAG, "   └─ StackTrace: ${e.stackTraceToString()}")
                    onError?.invoke(e.message ?: "Erro desconhecido ao registrar geofences")
                }
        } catch (e: SecurityException) {
            Log.e(TAG, "════════════════════════════════════════")
            Log.e(TAG, "🔒 SECURITY EXCEPTION!")
            Log.e(TAG, "════════════════════════════════════════")
            Log.e(TAG, "   └─ Message: ${e.message}")
            Log.e(TAG, "   └─ Provavelmente faltam permissões")
            Log.e(TAG, "   └─ StackTrace: ${e.stackTraceToString()}")
            onError?.invoke(e.message ?: "SecurityException ao registrar geofences")
        }
    }

    fun removeAllGeofences(context: Context) {
        Log.d(TAG, "════════════════════════════════════════")
        Log.d(TAG, "🗑️ REMOVE_ALL_GEOFENCES() INICIADO")
        Log.d(TAG, "════════════════════════════════════════")

        geofencingClient = LocationServices.getGeofencingClient(context)
        Log.d(TAG, "   └─ GeofencingClient: $geofencingClient")
        Log.d(TAG, "   └─ PendingIntent atual: $pendingIntent")

        if (pendingIntent == null) {
            Log.w(TAG, "⚠️ PendingIntent é NULL - tentando recriar...")
            getGeofencePendingIntent(context)
        }

        pendingIntent?.let { intent ->
            Log.d(TAG, "📡 Chamando geofencingClient.removeGeofences()...")
            geofencingClient?.removeGeofences(intent)
                ?.addOnSuccessListener {
                    Log.d(TAG, "════════════════════════════════════════")
                    Log.d(TAG, "✅ GEOFENCES REMOVIDAS COM SUCESSO!")
                    Log.d(TAG, "════════════════════════════════════════")
                    clearRegions(context)
                    Log.d(TAG, "   └─ Regiões limpas do SharedPreferences")
                    setActive(context, false)
                    Log.d(TAG, "   └─ Status ACTIVE salvo: false")
                }
                ?.addOnFailureListener { e ->
                    Log.e(TAG, "════════════════════════════════════════")
                    Log.e(TAG, "💥 FALHA AO REMOVER GEOFENCES!")
                    Log.e(TAG, "════════════════════════════════════════")
                    Log.e(TAG, "   └─ Message: ${e.message}")
                    Log.e(TAG, "   └─ StackTrace: ${e.stackTraceToString()}")
                }
        } ?: run {
            Log.e(TAG, "❌ Não foi possível remover - PendingIntent é NULL")
        }
    }

    fun isActive(context: Context): Boolean {
        val active = getPrefs(context).getBoolean(ACTIVE_KEY, false)
        Log.d(TAG, "❓ isActive() = $active")
        return active
    }

    private fun setActive(context: Context, active: Boolean) {
        Log.d(TAG, "💾 setActive($active)")
        getPrefs(context).edit()
            .putBoolean(ACTIVE_KEY, active)
            .apply()
    }

    fun getRegionById(context: Context, id: String): Region? {
        Log.d(TAG, "🔍 getRegionById(id=$id)")
        val region = getRegions(context).find { it.id == id }
        Log.d(TAG, "   └─ Resultado: ${if (region != null) "ENCONTRADA (${region.name})" else "NÃO ENCONTRADA"}")
        return region
    }

    fun getHeadlessTimeout(context: Context): Int {
        val timeout = getPrefs(context).getInt(HEADLESS_TIMEOUT_KEY, 10000)
        Log.d(TAG, "⏱️ getHeadlessTimeout() = ${timeout}ms")
        return timeout
    }

    private fun saveHeadlessTimeout(context: Context, timeout: Int) {
        Log.d(TAG, "💾 saveHeadlessTimeout(${timeout}ms)")
        getPrefs(context).edit()
            .putInt(HEADLESS_TIMEOUT_KEY, timeout)
            .apply()
    }

    fun getDwellDelay(context: Context): Int {
        val delay = getPrefs(context).getInt(DWELL_DELAY_KEY, 5000)
        Log.d(TAG, "⏱️ getDwellDelay() = ${delay}ms")
        return delay
    }

    private fun saveDwellDelay(context: Context, delay: Int) {
        Log.d(TAG, "💾 saveDwellDelay(${delay}ms)")
        getPrefs(context).edit()
            .putInt(DWELL_DELAY_KEY, delay)
            .apply()
    }

    fun getNotificationResponsiveness(context: Context): Int {
        val responsiveness = getPrefs(context).getInt(NOTIFICATION_RESPONSIVENESS_KEY, 300000)
        Log.d(TAG, "⏱️ getNotificationResponsiveness() = ${responsiveness}ms")
        return responsiveness
    }

    private fun saveNotificationResponsiveness(context: Context, responsiveness: Int) {
        Log.d(TAG, "💾 saveNotificationResponsiveness(${responsiveness}ms)")
        getPrefs(context).edit()
            .putInt(NOTIFICATION_RESPONSIVENESS_KEY, responsiveness)
            .apply()
    }

    fun getRegions(context: Context): List<Region> {
        Log.d(TAG, "📋 getRegions() - Lendo do SharedPreferences...")
        val json = getPrefs(context).getString(REGIONS_KEY, null)

        if (json == null) {
            Log.d(TAG, "   └─ Nenhuma região salva (JSON null)")
            return emptyList()
        }

        Log.d(TAG, "   └─ JSON encontrado: ${json.take(100)}${if (json.length > 100) "..." else ""}")

        return try {
            val jsonArray = JSONArray(json)
            val list = mutableListOf<Region>()
            Log.d(TAG, "   └─ Parseando ${jsonArray.length()} regiões...")

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val region = Region(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    data = obj.getString("data"),
                    latitude = obj.getDouble("latitude"),
                    longitude = obj.getDouble("longitude"),
                    radius = obj.getDouble("radius").toFloat()
                )
                Log.d(TAG, "      └─ [$i] id=${region.id}, name=${region.name}")
                list.add(region)
            }
            Log.d(TAG, "   └─ Total parseado: ${list.size} regiões")
            list
        } catch (e: Exception) {
            Log.e(TAG, "💥 Erro ao ler regiões:")
            Log.e(TAG, "   └─ Message: ${e.message}")
            Log.e(TAG, "   └─ StackTrace: ${e.stackTraceToString()}")
            emptyList()
        }
    }

    private fun saveRegions(context: Context, regions: List<Region>) {
        Log.d(TAG, "💾 saveRegions() - Salvando ${regions.size} regiões...")
        val jsonArray = JSONArray()
        for (region in regions) {
            val obj = JSONObject().apply {
                put("id", region.id)
                put("name", region.name)
                put("data", region.data)
                put("latitude", region.latitude)
                put("longitude", region.longitude)
                put("radius", region.radius)
            }
            jsonArray.put(obj)
        }

        val jsonString = jsonArray.toString()
        Log.d(TAG, "   └─ JSON gerado: ${jsonString.take(100)}${if (jsonString.length > 100) "..." else ""}")

        getPrefs(context).edit()
            .putString(REGIONS_KEY, jsonString)
            .apply()

        Log.d(TAG, "✅ ${regions.size} região(ões) salvas com sucesso")
    }

    private fun clearRegions(context: Context) {
        Log.d(TAG, "🗑️ clearRegions() - Removendo regiões do SharedPreferences...")
        getPrefs(context).edit()
            .remove(REGIONS_KEY)
            .apply()
        Log.d(TAG, "   └─ Regiões removidas")
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun getGeofencePendingIntent(context: Context): PendingIntent {
        Log.d(TAG, "🔧 getGeofencePendingIntent()")
        pendingIntent?.let {
            Log.d(TAG, "   └─ Retornando PendingIntent existente: $it")
            return it
        }

        Log.d(TAG, "   └─ Criando novo PendingIntent...")
        val intent = Intent(context, GeofenceReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        Log.d(TAG, "   └─ Intent: $intent")
        Log.d(TAG, "   └─ Flags: FLAG_UPDATE_CURRENT | FLAG_MUTABLE")

        pendingIntent = PendingIntent.getBroadcast(context, 0, intent, flags)
        Log.d(TAG, "   └─ PendingIntent criado: $pendingIntent")
        return pendingIntent!!
    }

    private fun hasLocationPermission(context: Context): Boolean {
        val result = ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        Log.d(TAG, "🔐 hasLocationPermission() = $result")
        return result
    }

    private fun hasBackgroundLocationPermission(context: Context): Boolean {
        Log.d(TAG, "🔐 hasBackgroundLocationPermission()")
        Log.d(TAG, "   └─ SDK_INT: ${Build.VERSION.SDK_INT}")
        Log.d(TAG, "   └─ VERSION_CODES.Q: ${Build.VERSION_CODES.Q}")

        // ACCESS_BACKGROUND_LOCATION é necessário apenas no Android 10 (API 29) ou superior
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val result = ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            Log.d(TAG, "   └─ Android 10+ - Verificando ACCESS_BACKGROUND_LOCATION: $result")
            result
        } else {
            Log.d(TAG, "   └─ Android < 10 - Background location não necessária")
            // Em versões anteriores ao Android 10, a permissão de foreground é suficiente
            true
        }
    }
}
