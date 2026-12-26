package com.agrovision.agro.core.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.agrovision.agro.BuildConfig
import com.agrovision.agro.core.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.io.IOException

private val Context.agroSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "agrovision_session"
)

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
        }
    }

    suspend fun updatePreferredLanguage(languageCode: String) {
        val normalized = AppLanguage.fromCode(languageCode).code
        context.agroSessionDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = normalized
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
            prefs.clear()
            prefs[Keys.PREFERRED_LANGUAGE] = preservedLang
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
