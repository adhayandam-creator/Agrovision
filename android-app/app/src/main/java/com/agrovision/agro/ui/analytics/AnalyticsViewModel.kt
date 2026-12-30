package com.agrovision.agro.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.DailyPredictionOut
import com.agrovision.agro.data.model.LiveForecastOut
import com.agrovision.agro.data.model.MarketPricesLiveEnvelopeOut
import com.agrovision.agro.data.model.MarketTrendItem
import com.agrovision.agro.data.model.RiskSynthesisResponse
import com.agrovision.agro.data.model.SoilIndicatorItem
import com.agrovision.agro.data.model.WaterTableItem
import com.agrovision.agro.data.model.WeatherTrendsOut
import com.agrovision.agro.data.repository.AuthFarmRepository
import com.agrovision.agro.data.repository.GeospatialAnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AnalyticsUiState(
    val selectedTab: Int = 0,
    val selectedState: String = "West Bengal",
    val selectedDistrict: String? = null,
    val selectedCrop: String = "Wheat",
    val selectedStage: String = "Vegetative",
    val activeFarmId: String? = null,
    val activeSowingDate: String? = null,
    val latitude: Double = 23.2324,
    val longitude: Double = 87.8615,
    val liveForecast: LiveForecastOut? = null,
    val dailyPrediction: DailyPredictionOut? = null,
    val isSyncingDaily: Boolean = false,
    val riskSynthesis: RiskSynthesisResponse? = null,
    val weatherTrends: WeatherTrendsOut? = null,
    val soilIndicators: List<SoilIndicatorItem> = emptyList(),
    val marketPrices: List<MarketTrendItem> = emptyList(),
    val marketEnvelope: MarketPricesLiveEnvelopeOut? = null,
    val waterTable: List<WaterTableItem> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val geospatialAnalyticsRepository: GeospatialAnalyticsRepository,
    private val authFarmRepository: AuthFarmRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val session = sessionManager.getCurrentSession()
            val farms = authFarmRepository.listFarms(session.farmerId)
            val active = (farms as? ApiResult.Success)?.data?.firstOrNull { it.id == session.farmId }
                ?: (farms as? ApiResult.Success)?.data?.firstOrNull()
            _uiState.update {
                it.copy(
                    selectedState = active?.state ?: session.state ?: "West Bengal",
                    selectedDistrict = active?.district ?: session.district,
                    selectedCrop = active?.currentCrop ?: "Wheat",
                    selectedStage = active?.cropStage ?: "Vegetative",
                    activeFarmId = active?.id ?: session.farmId,
                    activeSowingDate = active?.sowingDate,
                    latitude = active?.latitude ?: it.latitude,
                    longitude = active?.longitude ?: it.longitude,
                )
            }
            loadAll()
        }
    }

    fun selectTab(idx: Int) = _uiState.update { it.copy(selectedTab = idx) }

    fun selectState(state: String) {
        _uiState.update { it.copy(selectedState = state) }
        loadAll()
    }

    fun refreshForce() = loadAll(force = true)

    fun syncDailyPredictions() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingDaily = true) }
            val res = geospatialAnalyticsRepository.getDailyPredictions(
                farmId = s.activeFarmId,
                lat = s.latitude,
                lon = s.longitude,
                crop = s.selectedCrop,
                sowingDate = s.activeSowingDate,
                state = s.selectedState,
                district = s.selectedDistrict,
                force = true,
            )
            _uiState.update {
                it.copy(
                    dailyPrediction = (res as? ApiResult.Success)?.data ?: it.dailyPrediction,
                    isSyncingDaily = false,
                    errorMessage = (res as? ApiResult.Error)?.message ?: it.errorMessage,
                )
            }
        }
    }

    fun loadAll(force: Boolean = false) {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = it.liveForecast == null && it.dailyPrediction == null && it.marketPrices.isEmpty(),
                    errorMessage = null,
                )
            }

            // Stream each analytics feed independently so fast cards appear in <200ms
            // instead of blocking the entire screen behind the slowest external API call.
            launch {
                val res = geospatialAnalyticsRepository.getLiveForecast(
                    lat = s.latitude,
                    lon = s.longitude,
                    region = s.selectedState,
                    force = force,
                )
                _uiState.update {
                    it.copy(
                        liveForecast = (res as? ApiResult.Success)?.data ?: it.liveForecast,
                        isLoading = false,
                        errorMessage = (res as? ApiResult.Error)?.message ?: it.errorMessage,
                    )
                }
            }
            launch {
                val res = geospatialAnalyticsRepository.getDailyPredictions(
                    farmId = s.activeFarmId,
                    lat = s.latitude,
                    lon = s.longitude,
                    crop = s.selectedCrop,
                    sowingDate = s.activeSowingDate,
                    state = s.selectedState,
                    district = s.selectedDistrict,
                    force = force,
                )
                _uiState.update {
                    it.copy(
                        dailyPrediction = (res as? ApiResult.Success)?.data ?: it.dailyPrediction,
                        isLoading = false,
                    )
                }
            }
            launch {
                val res = geospatialAnalyticsRepository.getRiskSynthesis(
                    crop = s.selectedCrop,
                    growthStage = s.selectedStage,
                    state = s.selectedState,
                )
                _uiState.update {
                    it.copy(
                        riskSynthesis = (res as? ApiResult.Success)?.data ?: it.riskSynthesis,
                        isLoading = false,
                    )
                }
            }
            launch {
                val res = geospatialAnalyticsRepository.getWeatherTrends(
                    state = s.selectedState,
                    crop = s.selectedCrop,
                )
                _uiState.update {
                    it.copy(
                        weatherTrends = (res as? ApiResult.Success)?.data ?: it.weatherTrends,
                        isLoading = false,
                    )
                }
            }
            launch {
                val res = geospatialAnalyticsRepository.getSoilIndicators(state = s.selectedState, limit = 25)
                _uiState.update {
                    it.copy(
                        soilIndicators = (res as? ApiResult.Success)?.data ?: it.soilIndicators,
                    )
                }
            }
            launch {
                val res = geospatialAnalyticsRepository.getMarketPricesLive(
                    limit = 12,
                    activeCrop = s.selectedCrop,
                    force = force,
                )
                val env = (res as? ApiResult.Success)?.data
                _uiState.update {
                    it.copy(
                        marketEnvelope = env ?: it.marketEnvelope,
                        marketPrices = env?.items ?: it.marketPrices,
                        isLoading = false,
                    )
                }
            }
            launch {
                val res = geospatialAnalyticsRepository.getWaterTable(state = s.selectedState, limit = 25)
                _uiState.update {
                    it.copy(
                        waterTable = (res as? ApiResult.Success)?.data ?: it.waterTable,
                    )
                }
            }
        }
    }
}
