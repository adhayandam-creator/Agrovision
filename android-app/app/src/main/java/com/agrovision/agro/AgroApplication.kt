package com.agrovision.agro

import android.app.Application
import com.agrovision.agro.core.network.BaseUrlProvider
import com.agrovision.agro.core.notifications.AgroLocalNotifier
import com.agrovision.agro.core.notifications.HourlyFarmAlertWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class AgroApplication : Application() {

    @Inject
    lateinit var baseUrlProvider: BaseUrlProvider

    @Inject
    lateinit var localNotifier: AgroLocalNotifier

    override fun onCreate() {
        super.onCreate()
        localNotifier.ensureChannel()
        baseUrlProvider.setBaseUrl(BuildConfig.BASE_URL)
        HourlyFarmAlertWorker.scheduleHourly(this)
    }
}
