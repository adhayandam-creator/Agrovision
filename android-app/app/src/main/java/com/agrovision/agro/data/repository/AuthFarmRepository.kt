package com.agrovision.agro.data.repository

import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.AgroApiService
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.network.UnlockRequestResponse
import com.agrovision.agro.core.network.safeApiCall
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.AuthResponse
import com.agrovision.agro.data.model.DeleteAccountResponse
import com.agrovision.agro.data.model.FarmCreateRequest
import com.agrovision.agro.data.model.FarmDeleteResponse
import com.agrovision.agro.data.model.FarmOut
import com.agrovision.agro.data.model.FarmUpdateRequest
import com.agrovision.agro.data.model.FarmerPreferencesDto
import com.agrovision.agro.data.model.FarmerPreferencesUpdateRequest
import com.agrovision.agro.data.model.GlobalSearchResponse
import com.agrovision.agro.data.model.GoogleAuthRequest
import com.agrovision.agro.data.model.LoginRequest
import com.agrovision.agro.data.model.OnboardingRequest
import com.agrovision.agro.data.model.PhoneOtpSendRequest
import com.agrovision.agro.data.model.PhoneOtpSendResponse
import com.agrovision.agro.data.model.SignUpRequest

class AuthFarmRepository(
    private val api: AgroApiService,
    private val sessionManager: SessionManager,
) {
    suspend fun sendPhoneOtp(
        phone: String,
        purpose: String = "login",
    ): ApiResult<PhoneOtpSendResponse> = safeApiCall {
        api.sendPhoneOtp(
            PhoneOtpSendRequest(
                phone = phone.trim(),
                purpose = purpose,
            )
        )
    }

    suspend fun login(
        phone: String,
        pin: String? = null,
        otp: String? = null,
        challengeId: String? = null,
        newPin: String? = null,
        demoLogin: Boolean = false,
    ): ApiResult<AuthResponse> {
        val result = safeApiCall {
            api.login(
                LoginRequest(
                    phone = phone.trim(),
                    pin = pin?.trim()?.takeIf { it.isNotEmpty() },
                    otp = otp?.trim()?.takeIf { it.isNotEmpty() },
                    challengeId = challengeId?.trim()?.takeIf { it.isNotEmpty() },
                    newPin = newPin?.trim()?.takeIf { it.isNotEmpty() },
                    demoLogin = demoLogin,
                )
            )
        }
        if (result is ApiResult.Success) {
            persistSession(result.data)
        }
        return result
    }

    suspend fun signInWithGoogle(firebaseIdToken: String): ApiResult<AuthResponse> {
        val session = sessionManager.getCurrentSession()
        val syncedLang = LocaleManager.syncedApiLanguageCode(session.preferredLanguage)
        val result = safeApiCall {
            api.googleSignIn(
                GoogleAuthRequest(
                    idToken = firebaseIdToken,
                    preferredLanguage = syncedLang,
                )
            )
        }
        if (result is ApiResult.Success) {
            persistSession(result.data)
        }
        return result
    }

    suspend fun signUp(
        phone: String,
        name: String,
        pin: String,
        otp: String,
        challengeId: String,
        state: String?,
        district: String?,
        farmName: String?,
        preferredLanguage: String,
    ): ApiResult<AuthResponse> {
        val syncedLang = AppLanguage.fromCode(preferredLanguage).code
        val result = safeApiCall {
            api.signUp(
                SignUpRequest(
                    phone = phone.trim(),
                    name = name.trim().ifBlank { "Farmer" },
                    pin = pin.trim(),
                    otp = otp.trim(),
                    challengeId = challengeId.trim(),
                    state = state,
                    district = district,
                    farmName = farmName,
                    preferredLanguage = syncedLang,
                )
            )
        }
        if (result is ApiResult.Success) {
            persistSession(result.data)
        }
        return result
    }

    suspend fun refreshCurrentUser(
        farmerId: String? = null,
        phone: String? = null,
    ): ApiResult<AuthResponse> {
        val bearer = bearerHeader()
        val result = safeApiCall { api.getCurrentUser(farmerId = farmerId, phone = phone, authorization = bearer) }
        if (result is ApiResult.Success) {
            persistSession(result.data)
        }
        return result
    }

    suspend fun completeOnboarding(request: OnboardingRequest): ApiResult<AuthResponse> {
        val bearer = bearerHeader()
        val syncedLang = LocaleManager.syncedApiLanguageCode(request.preferredLanguage)
        val result = safeApiCall {
            api.completeOnboarding(request.copy(preferredLanguage = syncedLang), authorization = bearer)
        }
        if (result is ApiResult.Success) {
            persistSession(result.data)
        }
        return result
    }

    /**
     * Step 1 of account deletion: permanently deletes the SQLite farmer profile, farms, and scan data
     * on FastAPI (`DELETE /api/auth/account?farmer_id={id}`) using the verified Bearer auth token.
     */
    suspend fun deleteBackendAccount(farmerId: String): ApiResult<DeleteAccountResponse> {
        val bearer = bearerHeader()
        return safeApiCall { api.deleteAccount(farmerId, authorization = bearer) }
    }

    suspend fun submitUnlockRequest(
        farmerId: String?,
        phone: String?,
        language: String,
        note: String?,
        durationSec: Int?,
        audioFile: File,
    ): ApiResult<UnlockRequestResponse> {
        val mediaType = "audio/mp4".toMediaType()
        val filePart = MultipartBody.Part.createFormData(
            "voice_note",
            audioFile.name,
            audioFile.asRequestBody(mediaType),
        )
        val textType = "text/plain".toMediaType()
        val fields = buildMap<String, RequestBody> {
            farmerId?.takeIf { it.isNotBlank() }?.let { put("farmer_id", it.toRequestBody(textType)) }
            phone?.takeIf { it.isNotBlank() }?.let { put("phone", it.toRequestBody(textType)) }
            put("language", language.ifBlank { "en" }.toRequestBody(textType))
            note?.trim()?.takeIf { it.isNotEmpty() }?.let { put("note", it.toRequestBody(textType)) }
            durationSec?.let { put("duration_sec", it.toString().toRequestBody(textType)) }
        }
        return safeApiCall { api.submitUnlockRequest(filePart, fields) }
    }

    suspend fun clearLocalSession() {
        sessionManager.clearSession()
    }

    suspend fun listFarms(farmerId: String?): ApiResult<List<FarmOut>> =
        safeApiCall { api.listFarms(farmerId) }

    suspend fun createFarm(request: FarmCreateRequest): ApiResult<FarmOut> {
        val result = safeApiCall { api.createFarm(request) }
        if (result is ApiResult.Success) {
            val farm = result.data
            sessionManager.updateActiveFarm(
                farmId = farm.id,
                farmName = farm.farmName,
                state = farm.state,
                district = farm.district,
            )
        }
        return result
    }

    suspend fun updateFarm(farmId: String, request: FarmUpdateRequest): ApiResult<FarmOut> {
        val result = safeApiCall { api.updateFarm(farmId, request) }
        if (result is ApiResult.Success) {
            val farm = result.data
            val session = sessionManager.getCurrentSession()
            if (session.farmId == farm.id || session.farmId.isNullOrBlank()) {
                sessionManager.updateActiveFarm(
                    farmId = farm.id,
                    farmName = farm.farmName,
                    state = farm.state,
                    district = farm.district,
                )
            }
        }
        return result
    }

    suspend fun deleteFarm(farmId: String): ApiResult<FarmDeleteResponse> =
        safeApiCall { api.deleteFarm(farmId) }

    suspend fun listDeletedFarms(): ApiResult<List<FarmOut>> =
        safeApiCall { api.listDeletedFarms() }

    suspend fun restoreFarm(farmId: String): ApiResult<FarmOut> =
        safeApiCall { api.restoreFarm(farmId) }

    suspend fun fetchPreferences(): ApiResult<FarmerPreferencesDto> {
        val result = safeApiCall { api.getPreferences() }
        if (result is ApiResult.Success) {
            val p = result.data
            sessionManager.syncPreferences(
                theme = p.theme,
                language = p.language,
                layout = p.layout,
                tutorialCompleted = p.tutorialCompleted,
                version = p.version,
            )
        }
        return result
    }

    suspend fun updatePreferences(
        theme: String? = null,
        language: String? = null,
        layout: String? = null,
        tutorialCompleted: Boolean? = null,
        version: Int? = null,
    ): ApiResult<FarmerPreferencesDto> {
        val current = sessionManager.getCurrentSession()
        val effectiveTutorial = tutorialCompleted ?: current.tutorialCompleted
        val result = safeApiCall {
            api.updatePreferences(
                FarmerPreferencesUpdateRequest(
                    theme = theme,
                    language = language,
                    layout = layout,
                    tutorialCompleted = effectiveTutorial,
                    version = version,
                )
            )
        }
        if (result is ApiResult.Success) {
            val p = result.data
            sessionManager.syncPreferences(
                theme = p.theme,
                language = p.language,
                layout = p.layout,
                tutorialCompleted = p.tutorialCompleted,
                version = p.version,
            )
        }
        return result
    }

    suspend fun globalSearch(query: String, limit: Int = 6): ApiResult<GlobalSearchResponse> =
        safeApiCall { api.globalSearch(query.trim(), limit) }

    suspend fun setActiveFarm(farm: FarmOut) {
        sessionManager.updateActiveFarm(
            farmId = farm.id,
            farmName = farm.farmName,
            state = farm.state,
            district = farm.district,
        )
    }

    private suspend fun bearerHeader(): String? {
        val token = sessionManager.getCurrentSession().authToken?.trim()
        return if (!token.isNullOrEmpty()) "Bearer $token" else null
    }

    private suspend fun persistSession(auth: AuthResponse) {
        val existingToken = sessionManager.getCurrentSession().authToken
        sessionManager.saveAuthSession(
            farmerId = auth.farmerId,
            farmId = auth.farmId,
            authToken = auth.authToken ?: existingToken,
            hasPin = auth.hasPin,
            onboarded = auth.onboarded,
            preferredLanguage = auth.preferredLanguage,
            farmerName = auth.name,
            phone = auth.phone,
            email = auth.email,
            photoUrl = auth.photoUrl,
            farmName = auth.farmName,
            state = auth.state,
            district = auth.district,
            role = auth.role,
            themeMode = auth.preferences.theme,
            layoutDensity = auth.preferences.layout,
            tutorialCompleted = auth.preferences.tutorialCompleted,
            preferencesVersion = auth.preferences.version,
        )
    }
}
