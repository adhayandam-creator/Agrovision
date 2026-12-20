package com.agrovision.agro.core.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.agrovision.agro.core.network.AgroApiService
import com.agrovision.agro.core.session.SessionManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit

/**
 * Periodically (every 1 hour) fetches live microclimate forecast and recent unread farm alerts
 * for the active farmer/parcel and posts a local notification via [AgroLocalNotifier].
 */
class HourlyFarmAlertWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface HourlyAlertEntryPoint {
        fun agroApiService(): AgroApiService
        fun sessionManager(): SessionManager
        fun localNotifier(): AgroLocalNotifier
    }

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            HourlyAlertEntryPoint::class.java,
        )
        val api = entryPoint.agroApiService()
        val sessionManager = entryPoint.sessionManager()
        val notifier = entryPoint.localNotifier()

        val session = sessionManager.getCurrentSession()
        val farmLabel = session.farmName?.takeIf { it.isNotBlank() } ?: "My Main Farm"
        val district = session.district?.takeIf { it.isNotBlank() } ?: "Bardhaman"
        val state = session.state?.takeIf { it.isNotBlank() } ?: "West Bengal"
        val region = "$district, $state"

        val alertPayload = runCatching {
            val forecast = api.getLiveForecast(region = region, force = false)
            val temp = "%.1f°C".format(forecast.temperature)
            val humidity = "%.0f%%".format(forecast.humidity)
            val sgi = "%.1f".format(forecast.sgi)
            val spray = forecast.sprayWindow.ifBlank {
                if (forecast.canSpray) "Suitable" else "Hold spray"
            }
            val unreadCount = session.farmerId?.let { fid ->
                runCatching {
                    api.listNotificationLogs(farmerId = fid, limit = 15).count { !it.read }
                }.getOrDefault(0)
            } ?: 0

            val title = when (session.preferredLanguage) {
                "hi" -> "एग्रोविज़न प्रति घंटा अपडेट • $farmLabel"
                "pa" -> "ਐਗਰੋਵਿਜ਼ਨ ਘੰਟਾਵਾਰ ਅਪਡੇਟ • $farmLabel"
                else -> "AGROVISION Hourly Alert • $farmLabel"
            }

            val unreadSuffix = when {
                unreadCount <= 0 -> ""
                session.preferredLanguage == "hi" -> " • $unreadCount नई सूचनाएं"
                session.preferredLanguage == "pa" -> " • $unreadCount ਨਵੇਂ ਅਲਰਟ"
                else -> " • $unreadCount unread alert(s)"
            }

            val body = when (session.preferredLanguage) {
                "hi" -> "$region: तापमान $temp, नमी $humidity, SGI $sgi | स्प्रे: $spray$unreadSuffix"
                "pa" -> "$region: ਤਾਪਮਾਨ $temp, ਨਮੀ $humidity, SGI $sgi | ਸਪਰੇਅ: $spray$unreadSuffix"
                else -> "$region: $temp, RH $humidity, SGI $sgi | Spray: $spray$unreadSuffix"
            }

            title to body
        }.getOrElse {
            return Result.retry()
        }

        notifier.showAlert(
            title = alertPayload.first,
            body = alertPayload.second,
            notificationId = HOURLY_NOTIFICATION_ID,
        )
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "agrovision_hourly_alerts"
        private const val HOURLY_NOTIFICATION_ID = 7001

        fun scheduleHourly(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<HourlyFarmAlertWorker>(1, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun sendNow(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<HourlyFarmAlertWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
