package com.agrovision.agro.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.CropSummaryOut
import com.agrovision.agro.data.model.GeocodeItem
import com.agrovision.agro.data.model.OnboardingRequest
import com.agrovision.agro.data.repository.AuthFarmRepository
import com.agrovision.agro.data.repository.GeospatialAnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import javax.inject.Inject

data class OnboardingUiState(
    val currentStep: Int = 1,
    val farmerId: String = "",
    val name: String = "",
    val phone: String = "",
    val preferredLanguage: String = "en",
    val farmName: String = "My Main Farm",
    val state: String = "West Bengal",
    val district: String = "Bardhaman",
    val latitude: Double? = 23.2324,
    val longitude: Double? = 87.8615,
    val acreage: String = "2.5",
    val currentCrop: String = "Wheat",
    val cropSearchQuery: String = "Wheat",
    val cropStage: String = "Vegetative",
    val soilType: String = "Alluvial Loam",
    val sowingDate: String = LocalDate.now().minusDays(30).toString(),
    val geocodeQuery: String = "",
    val geocodeResults: List<GeocodeItem> = emptyList(),
    val crops: List<CropSummaryOut> = emptyList(),
    val isSearchingGeocode: Boolean = false,
    val isLoading: Boolean = false,
    val draftStatus: String = "",
    val draftError: Boolean = false,
    val errorMessage: String? = null,
    val completed: Boolean = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val authFarmRepository: AuthFarmRepository,
    private val geospatialAnalyticsRepository: GeospatialAnalyticsRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()
    private var autosaveJob: Job? = null

    init {
        viewModelScope.launch {
            val session = sessionManager.getCurrentSession()
            val draft: JsonObject? = runCatching {
                session.onboardingDraftJson?.let { Json.parseToJsonElement(it).jsonObject }
            }.getOrNull()
            fun draftField(key: String): String? =
                draft?.get(key)?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }

            _uiState.update {
                it.copy(
                    farmerId = session.farmerId.orEmpty(),
                    name = draftField("name") ?: session.farmerName.ifBlank { "" },
                    phone = session.phone.filter { ch -> ch.isDigit() }.takeLast(10),
                    preferredLanguage = session.preferredLanguage,
                    farmName = draftField("farmName") ?: (session.farmName ?: it.farmName),
                    state = draftField("state") ?: (session.state ?: it.state),
                    district = draftField("district") ?: (session.district ?: it.district),
                    acreage = draftField("acreage") ?: it.acreage,
                    currentCrop = draftField("currentCrop") ?: it.currentCrop,
                    cropStage = draftField("cropStage") ?: it.cropStage,
                    soilType = draftField("soilType") ?: it.soilType,
                    sowingDate = draftField("sowingDate") ?: it.sowingDate,
                )
            }
            val cropsRes = geospatialAnalyticsRepository.listCrops()
            if (cropsRes is ApiResult.Success && cropsRes.data.isNotEmpty()) {
                _uiState.update { state ->
                    val defaultCrop = cropsRes.data.firstOrNull {
                        it.cropName.equals(state.currentCrop, ignoreCase = true)
                    } ?: cropsRes.data.first()
                    state.copy(
                        crops = cropsRes.data,
                        currentCrop = defaultCrop.cropName,
                        cropSearchQuery = defaultCrop.displayName,
                    )
                }
            }
        }
    }

    fun scheduleDraftSave() {
        autosaveJob?.cancel()
        _uiState.update { it.copy(draftStatus = "Saving draft…", draftError = false) }
        autosaveJob = viewModelScope.launch {
            delay(650)
            persistDraftNow()
        }
    }

    fun persistDraftNow() {
        viewModelScope.launch {
            val s = _uiState.value
            val ok = runCatching {
                sessionManager.saveOnboardingDraft(
                    mapOf(
                        "name" to s.name,
                        "farmName" to s.farmName,
                        "state" to s.state,
                        "district" to s.district,
                        "acreage" to s.acreage,
                        "currentCrop" to s.currentCrop,
                        "cropStage" to s.cropStage,
                        "soilType" to s.soilType,
                        "sowingDate" to s.sowingDate,
                    )
                )
            }.isSuccess
            _uiState.update {
                if (ok) it.copy(draftStatus = "Draft saved locally", draftError = false)
                else it.copy(draftStatus = "Autosave failed", draftError = true)
            }
        }
    }

    fun updateName(v: String) { _uiState.update { it.copy(name = v, errorMessage = null) }; scheduleDraftSave() }
    fun updatePhone(v: String) {
        val digits = v.filter { it.isDigit() }.take(10)
        _uiState.update { it.copy(phone = digits, errorMessage = null) }
    }

    fun selectLanguage(language: AppLanguage) {
        viewModelScope.launch {
            sessionManager.updatePreferredLanguage(language.code)
            LocaleManager.applyLanguage(language)
            _uiState.update { it.copy(preferredLanguage = language.code) }
        }
    }

    fun updateFarmName(v: String) = _uiState.update { it.copy(farmName = v, errorMessage = null) }
    fun updateState(v: String) = _uiState.update { it.copy(state = v) }
    fun updateDistrict(v: String) = _uiState.update { it.copy(district = v) }
    fun updateAcreage(v: String) = _uiState.update { it.copy(acreage = v) }
    fun updateCropQuery(v: String) = _uiState.update { it.copy(cropSearchQuery = v, currentCrop = v) }
    fun selectCrop(crop: CropSummaryOut) = _uiState.update {
        it.copy(currentCrop = crop.cropName, cropSearchQuery = crop.displayName, errorMessage = null)
    }

    fun updateStage(v: String) = _uiState.update { it.copy(cropStage = v) }
    fun updateSoilType(v: String) = _uiState.update { it.copy(soilType = v) }
    fun updateSowingDate(v: String) = _uiState.update { it.copy(sowingDate = v) }
    fun updateGeocodeQuery(v: String) = _uiState.update { it.copy(geocodeQuery = v) }

    fun setGpsCoordinates(lat: Double, lon: Double) {
        _uiState.update { it.copy(latitude = lat, longitude = lon, errorMessage = null) }
    }

    fun setError(msg: String) = _uiState.update { it.copy(errorMessage = msg) }

    fun nextStep() {
        val s = _uiState.value
        when (s.currentStep) {
            1 -> {
                if (s.name.isBlank()) {
                    _uiState.update { it.copy(errorMessage = "Please enter your name.") }
                    return
                }
                if (s.phone.isNotBlank() && s.phone.filter { it.isDigit() }.length < 10) {
                    _uiState.update { it.copy(errorMessage = "Enter a valid 10-digit +91 mobile number.") }
                    return
                }
                _uiState.update { it.copy(currentStep = 2, errorMessage = null) }
            }
            2 -> {
                if (s.farmName.isBlank()) {
                    _uiState.update { it.copy(errorMessage = "Please enter a farm parcel name.") }
                    return
                }
                _uiState.update { it.copy(currentStep = 3, errorMessage = null) }
            }
        }
    }

    fun previousStep() {
        _uiState.update { it.copy(currentStep = (it.currentStep - 1).coerceAtLeast(1), errorMessage = null) }
    }

    fun searchLocation() {
        val q = _uiState.value.geocodeQuery.trim()
        if (q.length < 2) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSearchingGeocode = true, errorMessage = null) }
            when (val res = geospatialAnalyticsRepository.geocodeLocation(q)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(geocodeResults = res.data, isSearchingGeocode = false)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSearchingGeocode = false, errorMessage = res.message)
                }
            }
        }
    }

    fun selectGeocodeResult(item: GeocodeItem) {
        _uiState.update {
            it.copy(
                state = item.state?.ifBlank { it.state } ?: it.state,
                district = item.district?.ifBlank { item.name ?: it.district } ?: it.district,
                latitude = item.latitude,
                longitude = item.longitude,
                geocodeResults = emptyList(),
            )
        }
    }

    fun saveOnboarding() {
        val s = _uiState.value
        if (s.farmerId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Session missing farmer ID. Please sign in again.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authFarmRepository.completeOnboarding(
                OnboardingRequest(
                    farmerId = s.farmerId,
                    name = s.name.trim().ifBlank { "Kisan Mitra" },
                    phone = s.phone.takeIf { it.isNotBlank() },
                    preferredLanguage = s.preferredLanguage,
                    farmName = s.farmName.trim().ifBlank { "My Farm" },
                    state = s.state.trim().ifBlank { "West Bengal" },
                    district = s.district.trim().ifBlank { "Bardhaman" },
                    latitude = s.latitude,
                    longitude = s.longitude,
                    acreage = s.acreage.toDoubleOrNull() ?: 2.5,
                    currentCrop = s.currentCrop.ifBlank { "Wheat" },
                    cropStage = s.cropStage,
                    soilType = s.soilType,
                    sowingDate = s.sowingDate.takeIf { it.isNotBlank() },
                )
            )
            when (result) {
                is ApiResult.Success -> {
                    autosaveJob?.cancel()
                    sessionManager.clearOnboardingDraft()
                    _uiState.update { it.copy(isLoading = false, completed = true, draftStatus = "") }
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
            }
        }
    }
}
