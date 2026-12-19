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
import kotlinx.coroutines.async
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
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val forecastDef = async {
                geospatialAnalyticsRepository.getLiveForecast(
                    lat = s.latitude,
                    lon = s.longitude,
                    region = s.selectedState,
                    force = force,
                )
            }
            val dailyDef = async {
                geospatialAnalyticsRepository.getDailyPredictions(
                    farmId = s.activeFarmId,
                    lat = s.latitude,
                    lon = s.longitude,
                    crop = s.selectedCrop,
                    sowingDate = s.activeSowingDate,
                    state = s.selectedState,
                    district = s.selectedDistrict,
                    force = force,
                )
            }
            val riskDef = async {
                geospatialAnalyticsRepository.getRiskSynthesis(
                    crop = s.selectedCrop,
                    growthStage = s.selectedStage,
                    state = s.selectedState,
                )
            }
            val trendsDef = async {
                geospatialAnalyticsRepository.getWeatherTrends(
                    state = s.selectedState,
                    crop = s.selectedCrop,
                )
            }
            val soilDef = async {
                geospatialAnalyticsRepository.getSoilIndicators(state = s.selectedState, limit = 25)
            }
            val marketDef = async {
                geospatialAnalyticsRepository.getMarketPricesLive(
                    limit = 12,
                    activeCrop = s.selectedCrop,
                    force = force,
                )
            }
            val waterDef = async {
                geospatialAnalyticsRepository.getWaterTable(state = s.selectedState, limit = 25)
            }

            val fRes = forecastDef.await()
            val dRes = dailyDef.await()
            val rRes = riskDef.await()
            val tRes = trendsDef.await()
            val sRes = soilDef.await()
            val mRes = marketDef.await()
            val wRes = waterDef.await()

            val env = (mRes as? ApiResult.Success)?.data
            _uiState.update {
                it.copy(
                    liveForecast = (fRes as? ApiResult.Success)?.data ?: it.liveForecast,
                    dailyPrediction = (dRes as? ApiResult.Success)?.data ?: it.dailyPrediction,
                    riskSynthesis = (rRes as? ApiResult.Success)?.data ?: it.riskSynthesis,
                    weatherTrends = (tRes as? ApiResult.Success)?.data ?: it.weatherTrends,
                    soilIndicators = (sRes as? ApiResult.Success)?.data ?: it.soilIndicators,
                    marketEnvelope = env ?: it.marketEnvelope,
                    marketPrices = env?.items ?: it.marketPrices,
                    waterTable = (wRes as? ApiResult.Success)?.data ?: it.waterTable,
                    isLoading = false,
                    errorMessage = (fRes as? ApiResult.Error)?.message
                        ?: (dRes as? ApiResult.Error)?.message
                        ?: (tRes as? ApiResult.Error)?.message,
                )
            }
        }
    }
}
