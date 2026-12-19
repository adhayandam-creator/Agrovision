package com.agrovision.agro.core.session

import com.agrovision.agro.BuildConfig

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
    val serverBaseUrl: String = BuildConfig.BASE_URL,
) {
    val isLoggedIn: Boolean
        get() = !farmerId.isNullOrBlank()
}
