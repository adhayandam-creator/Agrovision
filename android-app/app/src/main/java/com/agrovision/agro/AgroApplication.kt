package com.agrovision.agro

import android.app.Application
import com.agrovision.agro.core.network.BaseUrlProvider
import com.agrovision.agro.core.notifications.AgroLocalNotifier
import com.agrovision.agro.core.session.SessionManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class AgroApplication : Application() {

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var baseUrlProvider: BaseUrlProvider

    @Inject
    lateinit var localNotifier: AgroLocalNotifier

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        localNotifier.ensureChannel()

        baseUrlProvider.setOnAutoSwitchListener { resolvedUrl ->
            applicationScope.launch {
                sessionManager.updateServerBaseUrl(resolvedUrl)
            }
        }

        applicationScope.launch {
            val initialSession = sessionManager.getCurrentSession()
            baseUrlProvider.setBaseUrl(initialSession.serverBaseUrl)
            val resolved = baseUrlProvider.autoResolveHealthyUrl(initialSession.serverBaseUrl)
            if (resolved != null && resolved != initialSession.serverBaseUrl) {
                sessionManager.updateServerBaseUrl(resolved)
            }

            sessionManager.sessionFlow
                .map { it.serverBaseUrl }
                .distinctUntilChanged()
                .collect { url ->
                    baseUrlProvider.setBaseUrl(url)
                }
        }
    }
}
