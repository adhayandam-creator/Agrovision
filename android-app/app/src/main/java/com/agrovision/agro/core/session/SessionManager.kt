package com.agrovision.agro.core.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.agrovision.agro.BuildConfig
import com.agrovision.agro.core.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.IOException

private val Context.agroSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "agrovision_session"
)

object DraftSanitizer {
    private val secretMarkers = listOf(
        "pin",
        "password",
        "otp",
        "token",
        "secret",
        "passphrase",
        "credential",
    )

    fun sanitizeMap(raw: Map<String, String>): String {
        val obj = buildJsonObject {
            raw.forEach { (key, value) ->
                val low = key.lowercase()
                if (secretMarkers.none { low.contains(it) }) {
                    put(key, value)
                }
            }
        }
        return obj.toString()
    }
}

class SessionManager(private val context: Context) {

    private object Keys {
        val FARMER_ID = stringPreferencesKey("farmer_id")
        val FARM_ID = stringPreferencesKey("farm_id")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val HAS_PIN = booleanPreferencesKey("has_pin")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val FARMER_NAME = stringPreferencesKey("farmer_name")
        val PHONE = stringPreferencesKey("phone")
        val EMAIL = stringPreferencesKey("email")
        val PHOTO_URL = stringPreferencesKey("photo_url")
        val FARM_NAME = stringPreferencesKey("farm_name")
        val STATE = stringPreferencesKey("state")
        val DISTRICT = stringPreferencesKey("district")
        val ROLE = stringPreferencesKey("role")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAYOUT_DENSITY = stringPreferencesKey("layout_density")
        val TUTORIAL_COMPLETED = booleanPreferencesKey("tutorial_completed")
        val PREFERENCES_VERSION = intPreferencesKey("preferences_version")
        val ONBOARDING_DRAFT_JSON = stringPreferencesKey("onboarding_draft_json")
        val SERVER_BASE_URL = stringPreferencesKey("server_base_url")
    }

    @Volatile
    private var cachedAuthToken: String? = null

    val sessionFlow: Flow<SessionState> = context.agroSessionDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            prefs.toSessionState().also { cachedAuthToken = it.authToken }
        }

    suspend fun getCurrentSession(): SessionState = sessionFlow.first()

    fun currentAuthTokenSync(): String? =
        cachedAuthToken ?: runCatching { runBlocking { sessionFlow.first().authToken } }.getOrNull()

    suspend fun saveAuthSession(
        farmerId: String,
        farmId: String?,
        authToken: String? = null,
        hasPin: Boolean = false,
        onboarded: Boolean,
        preferredLanguage: String,
        farmerName: String,
        phone: String?,
        email: String?,
        photoUrl: String? = null,
        farmName: String?,
        state: String?,
        district: String?,
        role: String = "farmer",
        themeMode: String? = null,
        layoutDensity: String? = null,
        tutorialCompleted: Boolean? = null,
        preferencesVersion: Int? = null,
    ) {
        val normalizedLang = AppLanguage.fromCode(preferredLanguage).code
        context.agroSessionDataStore.edit { prefs ->
            prefs[Keys.FARMER_ID] = farmerId
            if (!farmId.isNullOrBlank()) prefs[Keys.FARM_ID] = farmId else prefs.remove(Keys.FARM_ID)
            if (!authToken.isNullOrBlank()) prefs[Keys.AUTH_TOKEN] = authToken else prefs.remove(Keys.AUTH_TOKEN)
            cachedAuthToken = authToken?.takeIf { it.isNotBlank() }
            prefs[Keys.HAS_PIN] = hasPin
            prefs[Keys.ONBOARDED] = onboarded
            prefs[Keys.PREFERRED_LANGUAGE] = normalizedLang
            prefs[Keys.FARMER_NAME] = farmerName
            if (!phone.isNullOrBlank()) prefs[Keys.PHONE] = phone else prefs.remove(Keys.PHONE)
            if (!email.isNullOrBlank()) prefs[Keys.EMAIL] = email else prefs.remove(Keys.EMAIL)
            if (!photoUrl.isNullOrBlank()) prefs[Keys.PHOTO_URL] = photoUrl else prefs.remove(Keys.PHOTO_URL)
            if (!farmName.isNullOrBlank()) prefs[Keys.FARM_NAME] = farmName else prefs.remove(Keys.FARM_NAME)
            if (!state.isNullOrBlank()) prefs[Keys.STATE] = state else prefs.remove(Keys.STATE)
            if (!district.isNullOrBlank()) prefs[Keys.DISTRICT] = district else prefs.remove(Keys.DISTRICT)
            prefs[Keys.ROLE] = role.ifBlank { "farmer" }
            if (!themeMode.isNullOrBlank()) {
                prefs[Keys.THEME_MODE] = ThemeMode.fromWire(themeMode).wire
            }
            if (!layoutDensity.isNullOrBlank()) {
                prefs[Keys.LAYOUT_DENSITY] = LayoutDensity.fromWire(layoutDensity).wire
            }
            if (tutorialCompleted != null) {
                prefs[Keys.TUTORIAL_COMPLETED] = tutorialCompleted
            }
            if (preferencesVersion != null) {
                prefs[Keys.PREFERENCES_VERSION] = preferencesVersion
            }
        }
    }

    suspend fun updatePreferredLanguage(languageCode: String) {
        val normalized = AppLanguage.fromCode(languageCode).code
        context.agroSessionDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = normalized
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.agroSessionDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.wire
        }
    }

    suspend fun updateLayoutDensity(density: LayoutDensity) {
        context.agroSessionDataStore.edit { prefs ->
            prefs[Keys.LAYOUT_DENSITY] = density.wire
        }
    }

    suspend fun setTutorialCompleted(completed: Boolean) {
        context.agroSessionDataStore.edit { prefs ->
            prefs[Keys.TUTORIAL_COMPLETED] = completed
        }
    }

    suspend fun syncPreferences(
        theme: String?,
        language: String?,
        layout: String?,
        tutorialCompleted: Boolean?,
        version: Int?,
    ) {
        context.agroSessionDataStore.edit { prefs ->
            if (!theme.isNullOrBlank()) {
                val parsed = ThemeMode.fromWire(theme)
                if (prefs[Keys.THEME_MODE] == null || parsed != ThemeMode.SYSTEM) {
                    prefs[Keys.THEME_MODE] = parsed.wire
                }
            }
            if (!language.isNullOrBlank()) prefs[Keys.PREFERRED_LANGUAGE] = AppLanguage.fromCode(language).code
            if (!layout.isNullOrBlank()) prefs[Keys.LAYOUT_DENSITY] = LayoutDensity.fromWire(layout).wire
            if (tutorialCompleted != null && (prefs[Keys.TUTORIAL_COMPLETED] != true || tutorialCompleted)) {
                prefs[Keys.TUTORIAL_COMPLETED] = tutorialCompleted
            }
            if (version != null) prefs[Keys.PREFERENCES_VERSION] = version
        }
    }

    suspend fun saveOnboardingDraft(fields: Map<String, String>) {
        val jsonStr = DraftSanitizer.sanitizeMap(fields)
        context.agroSessionDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DRAFT_JSON] = jsonStr
        }
    }

    suspend fun clearOnboardingDraft() {
        context.agroSessionDataStore.edit { prefs ->
            prefs.remove(Keys.ONBOARDING_DRAFT_JSON)
        }
    }

    suspend fun updateActiveFarm(
        farmId: String,
        farmName: String? = null,
        state: String? = null,
        district: String? = null,
    ) {
        context.agroSessionDataStore.edit { prefs ->
            prefs[Keys.FARM_ID] = farmId
            prefs[Keys.ONBOARDED] = true
            if (!farmName.isNullOrBlank()) prefs[Keys.FARM_NAME] = farmName
            if (!state.isNullOrBlank()) prefs[Keys.STATE] = state
            if (!district.isNullOrBlank()) prefs[Keys.DISTRICT] = district
        }
    }

    suspend fun updateServerBaseUrl(rawUrl: String?) {
        val cleaned = normalizeBaseUrl(rawUrl)
        context.agroSessionDataStore.edit { prefs ->
            if (cleaned == null) {
                prefs.remove(Keys.SERVER_BASE_URL)
            } else {
                prefs[Keys.SERVER_BASE_URL] = cleaned
            }
        }
    }

    suspend fun clearSession() {
        cachedAuthToken = null
        context.agroSessionDataStore.edit { prefs ->
            val preservedLang = prefs[Keys.PREFERRED_LANGUAGE] ?: "en"
            val preservedTheme = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.wire
            val preservedLayout = prefs[Keys.LAYOUT_DENSITY] ?: LayoutDensity.COMFORTABLE.wire
            prefs.clear()
            prefs[Keys.PREFERRED_LANGUAGE] = preservedLang
            prefs[Keys.THEME_MODE] = preservedTheme
            prefs[Keys.LAYOUT_DENSITY] = preservedLayout
        }
    }

    private fun Preferences.toSessionState(): SessionState = SessionState(
        farmerId = this[Keys.FARMER_ID],
        farmId = this[Keys.FARM_ID],
        authToken = this[Keys.AUTH_TOKEN],
        hasPin = this[Keys.HAS_PIN] ?: false,
        onboarded = this[Keys.ONBOARDED] ?: false,
        preferredLanguage = AppLanguage.fromCode(this[Keys.PREFERRED_LANGUAGE]).code,
        farmerName = this[Keys.FARMER_NAME] ?: "",
        phone = this[Keys.PHONE] ?: "",
        email = this[Keys.EMAIL],
        photoUrl = this[Keys.PHOTO_URL],
        farmName = this[Keys.FARM_NAME],
        state = this[Keys.STATE],
        district = this[Keys.DISTRICT],
        role = this[Keys.ROLE] ?: "farmer",
        themeMode = ThemeMode.fromWire(this[Keys.THEME_MODE] ?: ThemeMode.LIGHT.wire),
        layoutDensity = LayoutDensity.fromWire(this[Keys.LAYOUT_DENSITY]),
        tutorialCompleted = this[Keys.TUTORIAL_COMPLETED] ?: false,
        preferencesVersion = this[Keys.PREFERENCES_VERSION] ?: 1,
        onboardingDraftJson = this[Keys.ONBOARDING_DRAFT_JSON],
        serverBaseUrl = BuildConfig.BASE_URL,
    )

    companion object {
        fun normalizeBaseUrl(raw: String?): String? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isBlank()) return null
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }
    }
}
