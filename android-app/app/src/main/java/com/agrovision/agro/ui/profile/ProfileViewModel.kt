package com.agrovision.agro.ui.profile

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.core.auth.FirebaseDeleteResult
import com.agrovision.agro.core.auth.GoogleFirebaseAuthHelper
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.network.BaseUrlProvider
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.core.session.SessionState
import com.agrovision.agro.data.model.FarmCreateRequest
import com.agrovision.agro.data.model.FarmOut
import com.agrovision.agro.data.repository.AuthFarmRepository
import com.agrovision.agro.data.repository.DiagnosisRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val session: SessionState = SessionState(),
    val farms: List<FarmOut> = emptyList(),
    val healthStatus: String? = null,
    val isLoading: Boolean = true,
    val isDeletingAccount: Boolean = false,
    val requiresGoogleReauthForDelete: Boolean = false,
    val errorMessage: String? = null,
    val signedOut: Boolean = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authFarmRepository: AuthFarmRepository,
    private val diagnosisRepository: DiagnosisRepository,
    private val sessionManager: SessionManager,
    private val baseUrlProvider: BaseUrlProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sessionManager.sessionFlow.collect { session ->
                _uiState.update { it.copy(session = session) }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val session = sessionManager.getCurrentSession()
            when (val farmsRes = authFarmRepository.listFarms(session.farmerId)) {
                is ApiResult.Success -> _uiState.update { it.copy(farms = farmsRes.data, isLoading = false) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = farmsRes.message) }
            }
            pingHealth()
        }
    }

    fun selectLanguage(language: AppLanguage) {
        viewModelScope.launch {
            sessionManager.updatePreferredLanguage(language.code)
            LocaleManager.applyLanguage(language)
        }
    }

    fun selectActiveFarm(farm: FarmOut) {
        viewModelScope.launch {
            authFarmRepository.setActiveFarm(farm)
        }
    }

    fun addFarm(
        farmName: String,
        crop: String,
        stage: String,
        state: String,
        district: String,
        acreage: Double,
        lat: Double?,
        lon: Double?,
    ) {
        val fid = _uiState.value.session.farmerId ?: return
        viewModelScope.launch {
            val res = authFarmRepository.createFarm(
                FarmCreateRequest(
                    farmerId = fid,
                    farmName = farmName.ifBlank { "New Parcel" },
                    latitude = lat,
                    longitude = lon,
                    state = state.ifBlank { "West Bengal" },
                    district = district.ifBlank { "Bardhaman" },
                    acreage = acreage,
                    currentCrop = crop.ifBlank { "Wheat" },
                    cropStage = stage.ifBlank { "Vegetative" },
                )
            )
            when (res) {
                is ApiResult.Success -> refresh()
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun deleteFarm(farmId: String) {
        viewModelScope.launch {
            when (val res = authFarmRepository.deleteFarm(farmId)) {
                is ApiResult.Success -> refresh()
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun updateServerBaseUrl(url: String) {
        viewModelScope.launch {
            sessionManager.updateServerBaseUrl(url)
            baseUrlProvider.setBaseUrl(url)
            pingHealth()
        }
    }

    fun pingHealth() {
        viewModelScope.launch {
            _uiState.update { it.copy(healthStatus = "CHECKING…") }
            when (val res = diagnosisRepository.healthCheck()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(healthStatus = if (res.data.visionAiReady) "ONLINE • VISION AI" else "ONLINE")
                }
                is ApiResult.Error -> _uiState.update { it.copy(healthStatus = "OFFLINE") }
            }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            GoogleFirebaseAuthHelper.signOut(context)
            authFarmRepository.clearLocalSession()
            _uiState.update { it.copy(signedOut = true) }
        }
    }

    fun deleteAccount(context: Context) {
        val fid = _uiState.value.session.farmerId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingAccount = true, errorMessage = null) }
            when (val backendRes = authFarmRepository.deleteBackendAccount(fid)) {
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isDeletingAccount = false, errorMessage = backendRes.message)
                    }
                    return@launch
                }
                is ApiResult.Success -> Unit
            }

            try {
                when (GoogleFirebaseAuthHelper.deleteCurrentFirebaseUser()) {
                    FirebaseDeleteResult.Deleted,
                    FirebaseDeleteResult.NotSignedIn -> {
                        GoogleFirebaseAuthHelper.signOut(context)
                        authFarmRepository.clearLocalSession()
                        _uiState.update { it.copy(isDeletingAccount = false, signedOut = true) }
                    }
                    FirebaseDeleteResult.RequiresRecentLogin -> {
                        _uiState.update {
                            it.copy(
                                isDeletingAccount = false,
                                requiresGoogleReauthForDelete = true,
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDeletingAccount = false,
                        errorMessage = e.localizedMessage ?: "Firebase user deletion failed.",
                    )
                }
            }
        }
    }

    fun reauthenticateGoogleAndFinishDeletion(activityContext: Context) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDeletingAccount = true,
                    requiresGoogleReauthForDelete = false,
                    errorMessage = null,
                )
            }
            try {
                GoogleFirebaseAuthHelper.reauthenticateWithGoogleAndDelete(activityContext)
                GoogleFirebaseAuthHelper.signOut(activityContext)
                authFarmRepository.clearLocalSession()
                _uiState.update { it.copy(isDeletingAccount = false, signedOut = true) }
            } catch (_: GetCredentialCancellationException) {
                GoogleFirebaseAuthHelper.signOut(activityContext)
                authFarmRepository.clearLocalSession()
                _uiState.update { it.copy(isDeletingAccount = false, signedOut = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDeletingAccount = false,
                        errorMessage = e.localizedMessage ?: "Google re-authentication failed.",
                    )
                }
            }
        }
    }

    fun skipReauthAndReturnToAuth(context: Context) {
        viewModelScope.launch {
            GoogleFirebaseAuthHelper.signOut(context)
            authFarmRepository.clearLocalSession()
            _uiState.update {
                it.copy(requiresGoogleReauthForDelete = false, signedOut = true)
            }
        }
    }
}
