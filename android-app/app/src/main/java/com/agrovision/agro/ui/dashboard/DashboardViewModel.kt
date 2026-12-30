package com.agrovision.agro.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.core.audio.AgroVoicePlayer
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.core.session.SessionState
import com.agrovision.agro.data.model.DailyPredictionOut
import com.agrovision.agro.data.model.DiagnosisReportOut
import com.agrovision.agro.data.model.FarmCreateRequest
import com.agrovision.agro.data.model.FarmOut
import com.agrovision.agro.data.model.LiveForecastOut
import com.agrovision.agro.data.repository.AuthFarmRepository
import com.agrovision.agro.data.repository.DiagnosisRepository
import com.agrovision.agro.data.repository.GeospatialAnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val session: SessionState = SessionState(),
    val farms: List<FarmOut> = emptyList(),
    val activeFarm: FarmOut? = null,
    val dailyPrediction: DailyPredictionOut? = null,
    val liveForecast: LiveForecastOut? = null,
    val recentReports: List<DiagnosisReportOut> = emptyList(),
    val isLoading: Boolean = true,
    val isSavingParcel: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val authFarmRepository: AuthFarmRepository,
    private val geospatialAnalyticsRepository: GeospatialAnalyticsRepository,
    private val diagnosisRepository: DiagnosisRepository,
    private val sessionManager: SessionManager,
    private val voicePlayer: AgroVoicePlayer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    val isAudioPlaying: StateFlow<Boolean> = voicePlayer.isPlaying

    init {
        refresh()
        viewModelScope.launch {
            var lastSeenFarmId: String? = null
            var initialized = false
            sessionManager.sessionFlow
                .map { it.farmId }
                .distinctUntilChanged()
                .collect { fid ->
                    if (!initialized) {
                        initialized = true
                        lastSeenFarmId = fid
                    } else if (fid != null && fid != lastSeenFarmId) {
                        lastSeenFarmId = fid
                        refresh(forceWeather = false)
                    }
                }
        }
    }

    fun refresh(forceWeather: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val session = sessionManager.getCurrentSession()
            _uiState.update { it.copy(session = session) }

            val farmsRes = authFarmRepository.listFarms(session.farmerId)
            val farmsList = (farmsRes as? ApiResult.Success)?.data ?: emptyList()
            val activeFarm = farmsList.firstOrNull { it.id == session.farmId } ?: farmsList.firstOrNull()

            _uiState.update { it.copy(farms = farmsList, activeFarm = activeFarm) }
            loadParcelTelemetry(session, activeFarm, forceWeather)
        }
    }

    fun selectParcel(farm: FarmOut) {
        viewModelScope.launch {
            authFarmRepository.setActiveFarm(farm)
            val session = sessionManager.getCurrentSession()
            _uiState.update { it.copy(session = session, activeFarm = farm, isLoading = true) }
            loadParcelTelemetry(session, farm, forceWeather = false)
        }
    }

    fun addParcel(
        farmName: String,
        crop: String,
        stage: String,
        stateName: String,
        district: String,
        acreage: Double,
        sowingDate: String?,
        lat: Double?,
        lon: Double?,
    ) {
        val fid = _uiState.value.session.farmerId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingParcel = true, errorMessage = null) }
            val res = authFarmRepository.createFarm(
                FarmCreateRequest(
                    farmerId = fid,
                    farmName = farmName.trim().ifBlank { "New Parcel" },
                    latitude = lat,
                    longitude = lon,
                    state = stateName.trim().ifBlank { "West Bengal" },
                    district = district.trim().ifBlank { "Bardhaman" },
                    acreage = acreage,
                    currentCrop = crop.trim().ifBlank { "Wheat" },
                    cropStage = stage.trim().ifBlank { "Vegetative" },
                    sowingDate = sowingDate?.takeIf { it.isNotBlank() },
                )
            )
            _uiState.update { it.copy(isSavingParcel = false) }
            when (res) {
                is ApiResult.Success -> refresh(forceWeather = true)
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun deleteParcel(farmId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = authFarmRepository.deleteFarm(farmId)) {
                is ApiResult.Success -> {
                    val remaining = _uiState.value.farms.filterNot { it.id == farmId }
                    remaining.firstOrNull()?.let { authFarmRepository.setActiveFarm(it) }
                    refresh()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    private suspend fun loadParcelTelemetry(
        session: SessionState,
        activeFarm: FarmOut?,
        forceWeather: Boolean,
    ) {
        val stateName = activeFarm?.state ?: session.state ?: "West Bengal"
        val district = activeFarm?.district ?: session.district ?: "Bardhaman"
        val lat = activeFarm?.latitude
        val lon = activeFarm?.longitude

        val predDeferred = if (activeFarm != null) {
            viewModelScope.async {
                geospatialAnalyticsRepository.getDailyPredictions(
                    farmId = activeFarm.id,
                    lat = lat,
                    lon = lon,
                    crop = activeFarm.currentCrop,
                    sowingDate = activeFarm.sowingDate,
                    state = stateName,
                    district = district,
                    force = forceWeather,
                )
            }
        } else {
            null
        }
        val forecastDeferred = viewModelScope.async {
            geospatialAnalyticsRepository.getLiveForecast(
                lat = lat,
                lon = lon,
                region = "$district, $stateName",
                force = forceWeather,
            )
        }
        val reportsDeferred = viewModelScope.async {
            diagnosisRepository.listReports(
                limit = 15,
                farmerId = session.farmerId,
                farmId = activeFarm?.id,
            )
        }

        val predRes = predDeferred?.await()
        val forecastRes = forecastDeferred.await()
        val reportsRes = reportsDeferred.await()

        val firstError = listOfNotNull(predRes, forecastRes, reportsRes)
            .filterIsInstance<ApiResult.Error>()
            .firstOrNull()?.message

        _uiState.update {
            it.copy(
                dailyPrediction = (predRes as? ApiResult.Success)?.data,
                liveForecast = (forecastRes as? ApiResult.Success)?.data,
                recentReports = (reportsRes as? ApiResult.Success)?.data ?: emptyList(),
                isLoading = false,
                errorMessage = if ((predRes == null || predRes is ApiResult.Error) && forecastRes is ApiResult.Error) firstError else null,
            )
        }
    }

    fun speakDailyAdvisory() {
        val state = _uiState.value
        val cur = state.dailyPrediction?.currentPrediction ?: return
        if (isAudioPlaying.value) {
            voicePlayer.stop()
            return
        }
        val text = buildString {
            append(state.activeFarm?.farmName ?: "Your farm")
            append(". ")
            append("Crop ${state.dailyPrediction.crop}. ")
            append("Risk level ${cur.riskLevel}. ")
            append(cur.recommendedAction)
        }
        voicePlayer.playText(text, state.session.preferredLanguage, "dashboard_advisory")
    }
}
