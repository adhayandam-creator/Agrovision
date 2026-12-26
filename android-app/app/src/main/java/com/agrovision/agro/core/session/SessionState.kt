package com.agrovision.agro.core.session

import com.agrovision.agro.BuildConfig

enum class ThemeMode(val wire: String, val label: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    SYSTEM("system", "System");

    companion object {
        fun fromWire(raw: String?): ThemeMode = when (raw?.trim()?.lowercase()) {
            "light" -> LIGHT
            "dark" -> DARK
            else -> SYSTEM
        }
    }
}

enum class LayoutDensity(val wire: String, val label: String) {
    COMFORTABLE("comfortable", "Comfortable"),
    COMPACT("compact", "Compact");

    companion object {
        fun fromWire(raw: String?): LayoutDensity = when (raw?.trim()?.lowercase()) {
            "compact" -> COMPACT
            else -> COMFORTABLE
        }
    }
}

data class SessionState(
    val farmerId: String? = null,
    val farmId: String? = null,
    val authToken: String? = null,
    val hasPin: Boolean = false,
    val onboarded: Boolean = false,
    val preferredLanguage: String = "en",
    val farmerName: String = "",
    val phone: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val farmName: String? = null,
    val state: String? = null,
    val district: String? = null,
    val role: String = "farmer",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val layoutDensity: LayoutDensity = LayoutDensity.COMFORTABLE,
    val tutorialCompleted: Boolean = false,
    val preferencesVersion: Int = 1,
    val onboardingDraftJson: String? = null,
    val serverBaseUrl: String = BuildConfig.BASE_URL,
) {
    val isLoggedIn: Boolean
        get() = !farmerId.isNullOrBlank()
}
