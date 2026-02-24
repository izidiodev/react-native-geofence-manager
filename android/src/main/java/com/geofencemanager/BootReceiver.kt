package com.geofencemanager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * BroadcastReceiver que re-registra as geofences após reinicialização do dispositivo.
 *
 * Segundo a documentação do Android:
 * "O app precisa registrar novamente as fronteiras geográficas se o dispositivo for reinicializado."
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON") {

            Log.d(TAG, "════════════════════════════════════════")
            Log.d(TAG, "🔄 BOOT COMPLETED - Re-registrando geofences")
            Log.d(TAG, "════════════════════════════════════════")

            // Verifica se havia geofences ativas antes do boot
            val wasActive = RegionManager.isActive(context)
            Log.d(TAG, "   └─ Geofencing estava ativo antes do boot: $wasActive")

            if (!wasActive) {
                Log.d(TAG, "   └─ Nenhuma geofence para re-registrar")
                return
            }

            // Recupera as regiões salvas
            val regions = RegionManager.getRegions(context)
            Log.d(TAG, "   └─ Regiões salvas encontradas: ${regions.size}")

            if (regions.isEmpty()) {
                Log.d(TAG, "   └─ Nenhuma região para re-registrar")
                return
            }

            // Recupera as configurações salvas
            val headlessTimeout = RegionManager.getHeadlessTimeout(context)
            val dwellDelay = RegionManager.getDwellDelay(context)
            val notificationResponsiveness = RegionManager.getNotificationResponsiveness(context)
            Log.d(TAG, "   └─ HeadlessTimeout: ${headlessTimeout}ms")
            Log.d(TAG, "   └─ DwellDelay: ${dwellDelay}ms")
            Log.d(TAG, "   └─ NotificationResponsiveness: ${notificationResponsiveness}ms")

            // Re-registra as geofences
            Log.d(TAG, "🔄 Re-registrando ${regions.size} geofence(s)...")

            RegionManager.registerGeofences(
                context = context,
                regions = regions,
                dwellDelay = dwellDelay,
                headlessTaskTimeout = headlessTimeout,
                notificationResponsiveness = notificationResponsiveness,
                onSuccess = {
                    Log.d(TAG, "════════════════════════════════════════")
                    Log.d(TAG, "✅ GEOFENCES RE-REGISTRADAS COM SUCESSO!")
                    Log.d(TAG, "════════════════════════════════════════")
                },
                onError = { errorMessage ->
                    Log.e(TAG, "════════════════════════════════════════")
                    Log.e(TAG, "❌ FALHA AO RE-REGISTRAR GEOFENCES")
                    Log.e(TAG, "════════════════════════════════════════")
                    Log.e(TAG, "   └─ Erro: $errorMessage")
                }
            )
        }
    }
}
