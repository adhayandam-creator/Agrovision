package com.agrovision.agro.ui.geospatial

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.GeoFarmPoint
import com.agrovision.agro.data.model.GeospatialLayersOut
import com.agrovision.agro.data.model.GeospatialSummaryOut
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

data class GeospatialUiState(
    val farms: List<GeoFarmPoint> = emptyList(),
    val ownParcelCount: Int = 0,
    val summary: GeospatialSummaryOut? = null,
    val layers: GeospatialLayersOut? = null,
    val selectedFarm: GeoFarmPoint? = null,
    val showInspectorSheet: Boolean = false,
    val stateFilter: String? = null,
    val cropFilter: String? = null,
    val riskFilter: String? = null,
    val boundaryOnly: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

@HiltViewModel
class GeospatialViewModel @Inject constructor(
    private val geospatialAnalyticsRepository: GeospatialAnalyticsRepository,
    private val authFarmRepository: AuthFarmRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GeospatialUiState())
    val uiState: StateFlow<GeospatialUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val session = sessionManager.getCurrentSession()
            val ownFarmsDef = async { authFarmRepository.listFarms(session.farmerId) }
            val summaryDef = async { geospatialAnalyticsRepository.getGeospatialSummary() }
            val layersDef = async { geospatialAnalyticsRepository.getGeospatialLayers() }
            val farmsDef = async {
                geospatialAnalyticsRepository.getGeospatialFarms(
                    state = s.stateFilter,
                    riskFilter = s.riskFilter,
                    crop = s.cropFilter,
                    hasBoundary = if (s.boundaryOnly) true else null,
                    limit = 300,
                )
            }

            val ownFarmsRaw = (ownFarmsDef.await() as? ApiResult.Success)?.data ?: emptyList()
            val summaryRes = summaryDef.await()
            val layersRes = layersDef.await()
            val farmsRes = farmsDef.await()

            val ownGeoPoints = ownFarmsRaw
                .sortedByDescending { it.id == session.farmId }
                .filter { f ->
                    (s.stateFilter == null || f.state.equals(s.stateFilter, ignoreCase = true)) &&
                        (s.cropFilter == null || f.currentCrop.equals(s.cropFilter, ignoreCase = true))
                }
                .map { f ->
                    GeoFarmPoint(
                        farmId = f.id,
                        state = f.state ?: "India",
                        district = f.district ?: "Registered District",
                        block = "My Parcel: ${f.farmName}",
                        latitude = f.latitude ?: 23.2324,
                        longitude = f.longitude ?: 87.8615,
                        crop = f.currentCrop,
                        liveMoisturePct = 48.0,
                        liveTempC = 26.0,
                        liveHumidityPct = 68.0,
                        visualDiagnosis = "${f.currentCrop} (${f.cropStage})",
                        riskScore = 28,
                        riskLevel = "Optimal",
                        acreageHectares = (f.acreage ?: 1.0) * 0.4047,
                        surveyStatus = "My Registered Farm Parcel",
                    )
                }

            val regionalFarms = (farmsRes as? ApiResult.Success)?.data ?: emptyList()
            val farmsList = ownGeoPoints + regionalFarms
            _uiState.update {
                it.copy(
                    summary = (summaryRes as? ApiResult.Success)?.data ?: it.summary,
                    layers = (layersRes as? ApiResult.Success)?.data ?: it.layers,
                    farms = farmsList,
                    ownParcelCount = ownFarmsRaw.size,
                    selectedFarm = it.selectedFarm?.let { prev ->
                        farmsList.firstOrNull { f -> f.farmId == prev.farmId }
                    } ?: farmsList.firstOrNull(),
                    isLoading = false,
                    errorMessage = (farmsRes as? ApiResult.Error)?.message,
                )
            }
        }
    }

    fun selectStateFilter(state: String?) {
        _uiState.update { it.copy(stateFilter = state) }
        loadAll()
    }

    fun selectCropFilter(crop: String?) {
        _uiState.update { it.copy(cropFilter = crop) }
        loadAll()
    }

    fun selectRiskFilter(risk: String?) {
        _uiState.update { it.copy(riskFilter = risk) }
        loadAll()
    }

    fun toggleBoundaryOnly(enabled: Boolean) {
        _uiState.update { it.copy(boundaryOnly = enabled) }
        loadAll()
    }

    fun selectFarm(farm: GeoFarmPoint, openSheet: Boolean = true) {
        _uiState.update { it.copy(selectedFarm = farm, showInspectorSheet = openSheet) }
    }

    fun dismissInspectorSheet() {
        _uiState.update { it.copy(showInspectorSheet = false) }
    }

    fun findNearest(lat: Double, lon: Double) {
        viewModelScope.launch {
            when (val res = geospatialAnalyticsRepository.getNearestFarm(lat, lon)) {
                is ApiResult.Success -> {
                    res.data?.let { nearest ->
                        _uiState.update {
                            it.copy(
                                selectedFarm = nearest,
                                showInspectorSheet = true,
                                errorMessage = null,
                            )
                        }
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun setError(msg: String) = _uiState.update { it.copy(errorMessage = msg) }
}
