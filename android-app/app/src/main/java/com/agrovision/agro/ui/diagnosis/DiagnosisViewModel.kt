package com.agrovision.agro.ui.diagnosis

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.CropSummaryOut
import com.agrovision.agro.data.model.DiagnosisReportOut
import com.agrovision.agro.data.repository.AuthFarmRepository
import com.agrovision.agro.data.repository.DiagnosisRepository
import com.agrovision.agro.data.repository.GeospatialAnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SampleLeafAsset(
    val fileName: String,
    val label: String,
)

data class DiagnosisUiState(
    val selectedImageUris: List<Uri> = emptyList(),
    val cropType: String = "Wheat",
    val cropSearchQuery: String = "Wheat",
    val cropStage: String = "Vegetative",
    val crops: List<CropSummaryOut> = emptyList(),
    val cropOptions: List<String> = listOf("Wheat", "Rice (Paddy)", "Potato", "Mustard", "Maize", "Tomato", "Cotton"),
    val latitude: Double? = null,
    val longitude: Double? = null,
    val symptoms: String = "",
    val audioTranscript: String = "",
    val soilN: String = "",
    val soilP: String = "",
    val soilK: String = "",
    val soilPh: String = "",
    val soilMoisture: String = "",
    val languageCode: String = "en",
    val isAnalyzing: Boolean = false,
    val errorMessage: String? = null,
    val completedReport: DiagnosisReportOut? = null,
)

@HiltViewModel
class DiagnosisViewModel @Inject constructor(
    private val diagnosisRepository: DiagnosisRepository,
    private val authFarmRepository: AuthFarmRepository,
    private val geospatialAnalyticsRepository: GeospatialAnalyticsRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiagnosisUiState())
    val uiState: StateFlow<DiagnosisUiState> = _uiState.asStateFlow()

    val sampleAssets = listOf(
        SampleLeafAsset("leaf_rust.jpg", "Leaf Rust"),
        SampleLeafAsset("sheath_blight.jpg", "Sheath Blight"),
        SampleLeafAsset("powdery_mildew.jpg", "Powdery Mildew"),
        SampleLeafAsset("aphids.jpg", "Aphids"),
        SampleLeafAsset("stem_borer.jpg", "Stem Borer"),
    )

    init {
        viewModelScope.launch {
            val session = sessionManager.getCurrentSession()
            val farmsRes = authFarmRepository.listFarms(session.farmerId)
            val activeFarm = (farmsRes as? ApiResult.Success)?.data?.let { list ->
                list.firstOrNull { it.id == session.farmId } ?: list.firstOrNull()
            }
            val cropsRes = geospatialAnalyticsRepository.listCrops()
            val loadedCrops = (cropsRes as? ApiResult.Success)?.data.orEmpty()
            val cropNames = loadedCrops.map { it.cropName }.distinct().takeIf { it.isNotEmpty() }

            _uiState.update {
                val resolvedCrop = activeFarm?.currentCrop ?: it.cropType
                val displayCrop = loadedCrops.firstOrNull { c ->
                    c.cropName.equals(resolvedCrop, ignoreCase = true)
                }?.displayName ?: resolvedCrop
                it.copy(
                    cropType = resolvedCrop,
                    cropSearchQuery = displayCrop,
                    cropStage = activeFarm?.cropStage ?: it.cropStage,
                    latitude = activeFarm?.latitude,
                    longitude = activeFarm?.longitude,
                    languageCode = session.preferredLanguage,
                    crops = loadedCrops,
                    cropOptions = cropNames ?: it.cropOptions,
                )
            }
        }
    }

    fun addImages(uris: List<Uri>) {
        _uiState.update { state ->
            val merged = (state.selectedImageUris + uris).distinct().take(5)
            state.copy(selectedImageUris = merged, errorMessage = null)
        }
    }

    fun removeImage(uri: Uri) {
        _uiState.update { state ->
            state.copy(selectedImageUris = state.selectedImageUris.filterNot { it == uri })
        }
    }

    fun addSampleImage(fileName: String) {
        viewModelScope.launch {
            val uri = diagnosisRepository.copySampleAssetToCache(fileName)
            if (uri != null) {
                addImages(listOf(uri))
            } else {
                _uiState.update { it.copy(errorMessage = "Could not load sample asset $fileName.") }
            }
        }
    }

    fun updateCropType(v: String) = _uiState.update { it.copy(cropType = v, cropSearchQuery = v) }
    fun updateCropQuery(q: String) = _uiState.update { state ->
        val exactMatch = state.crops.firstOrNull {
            it.displayName.equals(q.trim(), ignoreCase = true) || it.cropName.equals(q.trim(), ignoreCase = true)
        }
        state.copy(
            cropSearchQuery = q,
            cropType = exactMatch?.cropName ?: state.cropType,
        )
    }
    fun selectCrop(crop: CropSummaryOut) = _uiState.update {
        it.copy(cropType = crop.cropName, cropSearchQuery = crop.displayName)
    }
    fun updateCropStage(v: String) = _uiState.update { it.copy(cropStage = v) }
    fun updateSymptoms(v: String) = _uiState.update { it.copy(symptoms = v) }
    fun appendVoiceTranscript(v: String) {
        _uiState.update {
            val combined = if (it.symptoms.isBlank()) v else "${it.symptoms}. $v"
            it.copy(symptoms = combined, audioTranscript = v, errorMessage = null)
        }
    }
    fun updateSoilN(v: String) = _uiState.update { it.copy(soilN = v) }
    fun updateSoilP(v: String) = _uiState.update { it.copy(soilP = v) }
    fun updateSoilK(v: String) = _uiState.update { it.copy(soilK = v) }
    fun updateSoilPh(v: String) = _uiState.update { it.copy(soilPh = v) }
    fun updateSoilMoisture(v: String) = _uiState.update { it.copy(soilMoisture = v) }

    fun setGps(lat: Double, lon: Double) {
        _uiState.update { it.copy(latitude = lat, longitude = lon, errorMessage = null) }
    }

    fun setError(msg: String) = _uiState.update { it.copy(errorMessage = msg) }

    fun clearCompletedReport() {
        _uiState.update { it.copy(completedReport = null) }
    }

    fun analyze() {
        val s = _uiState.value
        if (s.selectedImageUris.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Select or capture 1 to 5 leaf photos before analyzing.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, errorMessage = null) }
            val result = diagnosisRepository.analyzeCropImages(
                imageUris = s.selectedImageUris,
                cropType = s.cropType,
                cropStage = s.cropStage,
                latitude = s.latitude,
                longitude = s.longitude,
                farmerSymptoms = s.symptoms.takeIf { it.isNotBlank() },
                audioTranscript = s.audioTranscript.takeIf { it.isNotBlank() },
                currentN = s.soilN.toDoubleOrNull(),
                currentP = s.soilP.toDoubleOrNull(),
                currentK = s.soilK.toDoubleOrNull(),
                currentPh = s.soilPh.toDoubleOrNull(),
                currentMoisture = s.soilMoisture.toDoubleOrNull(),
            )
            when (result) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isAnalyzing = false, completedReport = result.data)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isAnalyzing = false, errorMessage = result.message)
                }
            }
        }
    }
}
