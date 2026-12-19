package com.agrovision.agro

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.BaseUrlProvider
import com.agrovision.agro.core.notifications.AgroLocalNotifier
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.core.theme.AgroTheme
import com.agrovision.agro.data.repository.AssistantNotificationRepository
import com.agrovision.agro.ui.navigation.AgroAppRoot
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var baseUrlProvider: BaseUrlProvider

    @Inject
    lateinit var localNotifier: AgroLocalNotifier

    @Inject
    lateinit var assistantNotificationRepository: AssistantNotificationRepository

    private var openNotificationsOnLaunch by mutableStateOf(false)

    private val localNetworkPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            lifecycleScope.launch {
                val preferred = sessionManager.getCurrentSession().serverBaseUrl
                val resolved = baseUrlProvider.autoResolveHealthyUrl(preferred)
                if (resolved != null && resolved != preferred) {
                    sessionManager.updateServerBaseUrl(resolved)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
        )
        openNotificationsOnLaunch = intent?.getBooleanExtra(
            AgroLocalNotifier.EXTRA_OPEN_NOTIFICATIONS,
            false,
        ) == true

        lifecycleScope.launch {
            val session = sessionManager.getCurrentSession()
            LocaleManager.applyLanguage(AppLanguage.fromCode(session.preferredLanguage))
        }

        requestLocalNetworkPermissionIfNeeded()

        setContent {
            AgroTheme {
                AgroAppRoot(
                    sessionManager = sessionManager,
                    localNotifier = localNotifier,
                    assistantNotificationRepository = assistantNotificationRepository,
                    openNotificationsOnLaunch = openNotificationsOnLaunch,
                )
            }
        }
    }

    private fun requestLocalNetworkPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 37) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_LOCAL_NETWORK,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                localNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(AgroLocalNotifier.EXTRA_OPEN_NOTIFICATIONS, false)) {
            openNotificationsOnLaunch = true
        }
    }
}
