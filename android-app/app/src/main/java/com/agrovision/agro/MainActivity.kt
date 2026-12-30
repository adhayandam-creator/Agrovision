package com.agrovision.agro

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agrovision.agro.core.audio.AgroVoicePlayer
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.notifications.AgroLocalNotifier
import com.agrovision.agro.core.notifications.HourlyFarmAlertWorker
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.core.session.ThemeMode
import com.agrovision.agro.core.theme.AgroTheme
import com.agrovision.agro.data.repository.AssistantNotificationRepository
import com.agrovision.agro.data.repository.AuthFarmRepository
import com.agrovision.agro.ui.navigation.AgroAppRoot
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var localNotifier: AgroLocalNotifier

    @Inject
    lateinit var assistantNotificationRepository: AssistantNotificationRepository

    @Inject
    lateinit var authFarmRepository: AuthFarmRepository

    @Inject
    lateinit var voicePlayer: AgroVoicePlayer

    private var openNotificationsOnLaunch by mutableStateOf(false)

    private val postNotificationsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            HourlyFarmAlertWorker.scheduleHourly(this)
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

        requestNotificationsPermissionIfNeeded()

        val initialSession = runBlocking { sessionManager.getCurrentSession() }
        LocaleManager.applyLanguage(AppLanguage.fromCode(initialSession.preferredLanguage))

        setContent {
            val sessionState by sessionManager.sessionFlow.collectAsStateWithLifecycle(
                initialValue = initialSession,
            )
            val activeLang = remember(sessionState.preferredLanguage) {
                AppLanguage.fromCode(sessionState.preferredLanguage).also {
                    LocaleManager.applyLanguage(it)
                }
            }
            val localizedContext = remember(this@MainActivity, activeLang) {
                val locale = Locale.forLanguageTag(activeLang.bcp47Tag)
                val cfg = Configuration(this@MainActivity.resources.configuration).apply {
                    setLocale(locale)
                    setLayoutDirection(locale)
                }
                val configResources = this@MainActivity.createConfigurationContext(cfg).resources
                object : ContextWrapper(this@MainActivity) {
                    override fun getResources(): Resources = configResources

                    override fun createConfigurationContext(
                        overrideConfiguration: Configuration,
                    ): Context = this@MainActivity.createConfigurationContext(overrideConfiguration)
                }
            }
            val darkTheme = when (sessionState.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalAppLanguage provides activeLang,
            ) {
                AgroTheme(darkTheme = darkTheme) {
                    AgroAppRoot(
                        sessionManager = sessionManager,
                        localNotifier = localNotifier,
                        assistantNotificationRepository = assistantNotificationRepository,
                        authFarmRepository = authFarmRepository,
                        voicePlayer = voicePlayer,
                        openNotificationsOnLaunch = openNotificationsOnLaunch,
                    )
                }
            }
        }
    }

    private fun requestNotificationsPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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
