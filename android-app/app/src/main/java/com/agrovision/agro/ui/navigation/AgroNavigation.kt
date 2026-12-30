package com.agrovision.agro.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil3.compose.AsyncImage
import com.agrovision.agro.R
import com.agrovision.agro.core.audio.AgroVoicePlayer
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.SseStreamState
import com.agrovision.agro.core.notifications.AgroLocalNotifier
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.core.session.SessionState
import com.agrovision.agro.core.session.ThemeMode
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.data.repository.AssistantNotificationRepository
import com.agrovision.agro.data.repository.AuthFarmRepository
import com.agrovision.agro.ui.advisory.AdvisoryScreen
import com.agrovision.agro.ui.analytics.AnalyticsScreen
import com.agrovision.agro.ui.assistant.AssistantScreen
import com.agrovision.agro.ui.auth.AuthScreen
import com.agrovision.agro.ui.components.AgroGlobalSearchDialog
import com.agrovision.agro.ui.components.AgroLoadingState
import com.agrovision.agro.ui.components.AgroOnboardingTourDialog
import com.agrovision.agro.ui.dashboard.DashboardScreen
import com.agrovision.agro.ui.diagnosis.DiagnosisScreen
import com.agrovision.agro.ui.geospatial.GeospatialScreen
import com.agrovision.agro.ui.notifications.NotificationBellBottomSheet
import com.agrovision.agro.ui.onboarding.OnboardingScreen
import com.agrovision.agro.ui.profile.ProfileScreen
import com.agrovision.agro.ui.report.ReportDetailScreen
import kotlinx.coroutines.launch

object AgroRoutes {
    const val AUTH = "auth"
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val DIAGNOSIS = "diagnosis"
    const val REPORT = "report/{reportId}"
    const val GEOSPATIAL = "geospatial"
    const val ANALYTICS = "analytics"
    const val ADVISORY = "advisory"
    const val ASSISTANT = "assistant"
    const val PROFILE = "profile"

    fun report(reportId: String): String = "report/$reportId"
}

private data class BottomTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgroAppRoot(
    sessionManager: SessionManager,
    localNotifier: AgroLocalNotifier,
    assistantNotificationRepository: AssistantNotificationRepository,
    authFarmRepository: AuthFarmRepository? = null,
    voicePlayer: AgroVoicePlayer? = null,
    openNotificationsOnLaunch: Boolean = false,
) {
    val sessionState by sessionManager.sessionFlow.collectAsStateWithLifecycle(
        initialValue = null,
    )
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val colors = AgroThemeTokens.colors
    val scope = rememberCoroutineScope()

    var unreadAlertsCount by remember { mutableIntStateOf(0) }
    var showNotificationsSheet by remember(openNotificationsOnLaunch) {
        mutableStateOf(openNotificationsOnLaunch)
    }
    var showLangMenu by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showOnboardingTour by remember { mutableStateOf(false) }

    val activeFarmerId = sessionState?.farmerId
    LaunchedEffect(activeFarmerId) {
        if (!activeFarmerId.isNullOrBlank()) {
            authFarmRepository?.fetchPreferences()
            assistantNotificationRepository
                .observeNotificationStream(activeFarmerId)
                .collect { event ->
                    if (event is SseStreamState.EventReceived) {
                        if (event.event.type == "farmer_sync") {
                            authFarmRepository?.fetchPreferences()
                        } else {
                            unreadAlertsCount += 1
                            val title = "AGROVISION ${event.event.channel?.uppercase() ?: "Alert"}"
                            val body = event.event.messageText ?: "New agronomic alert received."
                            localNotifier.showAlert(title = title, body = body)
                        }
                    }
                }
        }
    }

    val loadedSession: SessionState = sessionState ?: run {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AgroLoadingState()
        }
        return
    }

    val startDestination = when {
        !loadedSession.isLoggedIn -> AgroRoutes.AUTH
        !loadedSession.onboarded -> AgroRoutes.ONBOARDING
        else -> AgroRoutes.DASHBOARD
    }

    val showChrome = currentRoute != null &&
        currentRoute != AgroRoutes.AUTH &&
        currentRoute != AgroRoutes.ONBOARDING

    val bottomTabs = listOf(
        BottomTab(AgroRoutes.DASHBOARD, R.string.nav_dashboard, Icons.Outlined.Home),
        BottomTab(AgroRoutes.DIAGNOSIS, R.string.nav_diagnosis, Icons.Outlined.CameraAlt),
        BottomTab(AgroRoutes.GEOSPATIAL, R.string.nav_geospatial, Icons.Outlined.Map),
        BottomTab(AgroRoutes.ANALYTICS, R.string.nav_analytics, Icons.Outlined.Analytics),
        BottomTab(AgroRoutes.ASSISTANT, R.string.nav_assistant, Icons.Outlined.AutoAwesome),
    )

    fun navigateSingleTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showChrome) {
                val activeLang = AppLanguage.fromCode(loadedSession.preferredLanguage)
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = colors.textPrimary,
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.agrovision_logo),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                )
                                Text(
                                    text = if (loadedSession.farmId.isNullOrBlank()) "No Parcel Added" else (loadedSession.farmName ?: "Active Farm"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    },
                    actions = {
                        Box {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.statusInfoBg,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { showLangMenu = true },
                            ) {
                                Text(
                                    text = activeLang.shortBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.statusInfoText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = showLangMenu,
                                onDismissRequest = { showLangMenu = false },
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    DropdownMenuItem(
                                        text = { Text("${lang.nativeName} (${lang.code})") },
                                        onClick = {
                                            showLangMenu = false
                                            scope.launch {
                                                sessionManager.updatePreferredLanguage(lang.code)
                                                LocaleManager.applyLanguage(lang)
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        val isCurrentlyDark = when (loadedSession.themeMode) {
                            ThemeMode.DARK -> true
                            ThemeMode.LIGHT -> false
                            ThemeMode.SYSTEM -> isSystemInDarkTheme()
                        }
                        IconButton(
                            onClick = {
                                val nextMode = if (isCurrentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
                                scope.launch {
                                    sessionManager.updateThemeMode(nextMode)
                                    authFarmRepository?.updatePreferences(
                                        theme = nextMode.wire,
                                        version = loadedSession.preferencesVersion,
                                    )
                                }
                            },
                        ) {
                            Icon(
                                imageVector = if (isCurrentlyDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = if (isCurrentlyDark) "Switch to light mode" else "Switch to dark mode",
                            )
                        }

                        IconButton(onClick = { showGlobalSearch = true }) {
                            Icon(Icons.Outlined.Search, contentDescription = "Global search")
                        }

                        IconButton(onClick = { showOnboardingTour = true }) {
                            Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = "Feature tour & help")
                        }

                        IconButton(onClick = { navigateSingleTop(AgroRoutes.ADVISORY) }) {
                            Icon(Icons.Outlined.Eco, contentDescription = stringResource(R.string.nav_advisory))
                        }

                        IconButton(onClick = {
                            unreadAlertsCount = 0
                            showNotificationsSheet = true
                        }) {
                            BadgedBox(
                                badge = {
                                    if (unreadAlertsCount > 0) {
                                        Badge { Text(unreadAlertsCount.toString()) }
                                    }
                                },
                            ) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = stringResource(R.string.nav_notifications),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable { navigateSingleTop(AgroRoutes.PROFILE) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!loadedSession.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = loadedSession.photoUrl,
                                    contentDescription = stringResource(R.string.nav_profile),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                val initial = loadedSession.farmerName
                                    .trim()
                                    .firstOrNull()
                                    ?.uppercaseChar()
                                    ?.toString()
                                    ?: "K"
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (showChrome) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateSingleTop(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.textPrimary,
                                selectedTextColor = colors.textPrimary,
                                indicatorColor = colors.sage.copy(alpha = 0.55f),
                                unselectedIconColor = colors.textMuted,
                                unselectedTextColor = colors.textMuted,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            enterTransition = {
                fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing)) +
                    slideInVertically(
                        animationSpec = tween(240, easing = FastOutSlowInEasing),
                        initialOffsetY = { it / 28 },
                    )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(180))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing))
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(180))
            },
        ) {
            composable(AgroRoutes.AUTH) {
                AuthScreen(
                    onAuthenticated = { onboarded ->
                        val next = if (onboarded) AgroRoutes.DASHBOARD else AgroRoutes.ONBOARDING
                        navController.navigate(next) {
                            popUpTo(AgroRoutes.AUTH) { inclusive = true }
                        }
                    },
                )
            }

            composable(AgroRoutes.ONBOARDING) {
                OnboardingScreen(
                    onOnboardingDone = {
                        navController.navigate(AgroRoutes.DASHBOARD) {
                            popUpTo(AgroRoutes.ONBOARDING) { inclusive = true }
                        }
                    },
                )
            }

            composable(AgroRoutes.DASHBOARD) {
                DashboardScreen(
                    onOpenDiagnosis = { navigateSingleTop(AgroRoutes.DIAGNOSIS) },
                    onOpenAssistant = { navigateSingleTop(AgroRoutes.ASSISTANT) },
                    onOpenGeospatial = { navigateSingleTop(AgroRoutes.GEOSPATIAL) },
                    onOpenAdvisory = { navigateSingleTop(AgroRoutes.ADVISORY) },
                    onOpenReport = { id -> navController.navigate(AgroRoutes.report(id)) },
                )
            }

            composable(AgroRoutes.DIAGNOSIS) {
                DiagnosisScreen(
                    onReportGenerated = { reportId ->
                        navController.navigate(AgroRoutes.report(reportId))
                    },
                )
            }

            composable(
                route = AgroRoutes.REPORT,
                arguments = listOf(navArgument("reportId") { type = NavType.StringType }),
            ) {
                ReportDetailScreen(
                    onBack = { navController.popBackStack() },
                )
            }

            composable(AgroRoutes.GEOSPATIAL) { GeospatialScreen() }
            composable(AgroRoutes.ANALYTICS) { AnalyticsScreen() }
            composable(AgroRoutes.ADVISORY) { AdvisoryScreen() }
            composable(AgroRoutes.ASSISTANT) { AssistantScreen() }

            composable(AgroRoutes.PROFILE) {
                ProfileScreen(
                    onSignedOut = {
                        navController.navigate(AgroRoutes.AUTH) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }
        }
        }
    }

    LaunchedEffect(loadedSession.farmerId, loadedSession.onboarded, loadedSession.tutorialCompleted) {
        if (loadedSession.isLoggedIn && loadedSession.onboarded && !loadedSession.tutorialCompleted && showChrome) {
            showOnboardingTour = true
        }
    }

    if (showChrome && showNotificationsSheet) {
        NotificationBellBottomSheet(
            onDismiss = { showNotificationsSheet = false },
        )
    }

    if (showChrome && showGlobalSearch && authFarmRepository != null) {
        AgroGlobalSearchDialog(
            langCode = loadedSession.preferredLanguage,
            onDismiss = { showGlobalSearch = false },
            onSearch = { q -> authFarmRepository.globalSearch(q) },
            onSelectHit = { hit ->
                when (hit.type) {
                    "parcel" -> navigateSingleTop(AgroRoutes.PROFILE)
                    "report" -> if (hit.id.isNotBlank()) navController.navigate(AgroRoutes.report(hit.id))
                    "crop" -> navigateSingleTop(AgroRoutes.ADVISORY)
                }
            },
        )
    }

    if (showChrome && showOnboardingTour) {
        AgroOnboardingTourDialog(
            langCode = loadedSession.preferredLanguage,
            onNavigateRoute = { route -> navigateSingleTop(route) },
            onSelectLanguage = { lang ->
                scope.launch {
                    sessionManager.updatePreferredLanguage(lang.code)
                    LocaleManager.applyLanguage(lang)
                    authFarmRepository?.updatePreferences(
                        language = lang.code,
                        version = loadedSession.preferencesVersion,
                    )
                }
            },
            onSpeakText = { script, langCode ->
                voicePlayer?.playText(text = script, languageCode = langCode, utteranceId = "tour")
            },
            onStopSpeech = { voicePlayer?.stop() },
            onSkip = {
                voicePlayer?.stop()
                showOnboardingTour = false
                scope.launch {
                    sessionManager.setTutorialCompleted(true)
                    authFarmRepository?.updatePreferences(
                        tutorialCompleted = true,
                        version = loadedSession.preferencesVersion,
                    )
                }
            },
            onComplete = {
                voicePlayer?.stop()
                showOnboardingTour = false
                scope.launch {
                    sessionManager.setTutorialCompleted(true)
                    authFarmRepository?.updatePreferences(
                        tutorialCompleted = true,
                        version = loadedSession.preferencesVersion,
                    )
                }
            },
        )
    }
}
