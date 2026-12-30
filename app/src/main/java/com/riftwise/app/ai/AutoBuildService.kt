package com.riftwise.app.ai

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.riftwise.app.R
import com.riftwise.app.core.AppContainer
import com.riftwise.app.data.model.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Servicio que monitorea cuando Wild Rift está cargado y genera builds automáticamente.
 * Se activa cuando el usuario abre Wild Rift y captura la pantalla para generar builds por fase.
 */
class AutoBuildService : Service() {

    companion object {
        private const val TAG = "AutoBuildService"
        private const val CHANNEL_ID = "auto_build_channel"
        private const val NOTIFICATION_ID = 5001

        const val ACTION_START_MONITORING = "com.riftwise.app.autobuild.START_MONITORING"
        const val ACTION_STOP_MONITORING = "com.riftwise.app.autobuild.STOP_MONITORING"
        const val ACTION_TRIGGER_BUILD = "com.riftwise.app.autobuild.TRIGGER_BUILD"

        fun startMonitoring(context: Context) {
            val intent = Intent(context, AutoBuildService::class.java).apply {
                action = ACTION_START_MONITORING
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopMonitoring(context: Context) {
            val intent = Intent(context, AutoBuildService::class.java).apply {
                action = ACTION_STOP_MONITORING
            }
            context.startService(intent)
        }

        fun triggerBuild(context: Context) {
            val intent = Intent(context, AutoBuildService::class.java).apply {
                action = ACTION_TRIGGER_BUILD
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var monitoringJob: Job? = null
    private var isMonitoring = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_MONITORING -> {
                startMonitoring()
            }
            ACTION_STOP_MONITORING -> {
                stopMonitoring()
                stopSelf()
            }
            ACTION_TRIGGER_BUILD -> {
                triggerBuildGeneration()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        stopMonitoring()
        serviceScope.coroutineContext.cancelChildren()
    }

    private fun startMonitoring() {
        if (isMonitoring) return
        isMonitoring = true

        promoteToForeground(
            title = "Auto-Build Activo",
            body = "Monitoreando Wild Rift para generar builds automáticamente"
        )

        monitoringJob = serviceScope.launch {
            while (isMonitoring) {
                // Verificar si Wild Rift está en primer plano cada 5 segundos
                delay(5000)
                if (isWildRiftInForeground()) {
                    Log.d(TAG, "Wild Rift detectado en primer plano")
                    // Esperar a que la pantalla de carga termine (3 segundos)
                    delay(3000)
                    triggerBuildGeneration()
                    // Esperar antes de volver a checkear para no spamear
                    delay(30000)
                }
            }
        }
    }

    private fun stopMonitoring() {
        isMonitoring = false
        monitoringJob?.cancel()
        monitoringJob = null
    }

    private fun isWildRiftInForeground(): Boolean {
        return try {
            val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as? android.app.usage.UsageStatsManager
            if (usageStatsManager == null) {
                Log.w(TAG, "UsageStatsManager no disponible")
                return false
            }

            val endTime = System.currentTimeMillis()
            val startTime = endTime - 5000 // Últimos 5 segundos
            val stats = usageStatsManager.queryUsageStats(
                android.app.usage.UsageStatsManager.INTERVAL_DAILY,
                startTime,
                endTime
            )

            stats?.filter { it.packageName == "com.riotgames.league.wildrift" }
                ?.any { it.lastTimeUsed > startTime && it.lastTimeUsed <= endTime }
                ?: false
        } catch (e: Exception) {
            Log.e(TAG, "Error verificando si Wild Rift está en primer plano", e)
            false
        }
    }

    private fun triggerBuildGeneration() {
        serviceScope.launch {
            try {
                val container = AppContainer.getInstance(applicationContext)
                val prefs = container.preferencesRepository.preferencesFlow.first()

                if (!prefs.autoBuildEnabled) {
                    Log.d(TAG, "Auto-build desactivado en preferencias")
                    return@launch
                }

                // Usar el QuickCaptureService para capturar la pantalla
                val captureIntent = Intent(applicationContext, com.riftwise.app.capture.QuickCaptureService::class.java).apply {
                    action = com.riftwise.app.capture.QuickCaptureService.ACTION_CAPTURE_ONCE
                    putExtra(com.riftwise.app.capture.QuickCaptureService.EXTRA_DELAY_MS, 500L)
                }
                startService(captureIntent)

                updateNotification(
                    title = "Generando build...",
                    body = "Analizando campeones y generando build optimizada"
                )

                // Esperar a que la captura se complete
                delay(3000)

                // El resultado se maneja en QuickScanCoordinator
                updateNotification(
                    title = "Auto-Build Activo",
                    body = "Build generada. Revisa la pantalla de análisis."
                )

            } catch (e: Exception) {
                Log.e(TAG, "Error generando build automática", e)
                updateNotification(
                    title = "Error en Auto-Build",
                    body = "No se pudo generar la build. Intenta manualmente."
                )
            }
        }
    }

    private fun promoteToForeground(title: String, body: String) {
        val notification = buildNotification(title, body)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(title: String, body: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(title, body))
    }

    private fun buildNotification(title: String, body: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.auto_build_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.auto_build_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }
}
