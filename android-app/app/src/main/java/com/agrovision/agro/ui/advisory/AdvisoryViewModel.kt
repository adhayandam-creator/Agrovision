package com.agrovision.agro.ui.advisory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.core.audio.AgroVoicePlayer
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.data.model.CropSummaryOut
import com.agrovision.agro.data.repository.GeospatialAnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CropCategory(val label: String) {
    ALL("All"),
    CEREALS("Cereals"),
    PULSES("Pulses"),
    OILSEEDS("Oilseeds"),
    VEGETABLES("Vegetables"),
    FRUITS("Fruits"),
    CASH_SPICES("Spices & Cash"),
}

fun classifyCropCategory(crop: CropSummaryOut): CropCategory {
    val name = "${crop.cropName} ${crop.displayName}".lowercase()
    return when {
        listOf(
            "wheat", "rice", "paddy", "maize", "corn", "barley", "jowar", "sorghum",
            "bajra", "millet", "ragi", "oats", "quinoa", "rye", "buckwheat",
        ).any { name.contains(it) } -> CropCategory.CEREALS

        listOf(
            "gram", "chana", "tur", "arhar", "pigeon", "moong", "urad", "lentil",
            "masoor", "pea", "cowpea", "soybean", "rajma", "bean", "moth", "pulse",
        ).any { name.contains(it) } -> CropCategory.PULSES

        listOf(
            "mustard", "groundnut", "peanut", "sunflower", "sesame", "til",
            "safflower", "castor", "linseed", "niger", "rapeseed",
        ).any { name.contains(it) } -> CropCategory.OILSEEDS

        listOf(
            "potato", "tomato", "onion", "brinjal", "eggplant", "cabbage",
            "cauliflower", "okra", "bhindi", "chilli", "pepper", "carrot", "radish",
            "spinach", "gourd", "pumpkin", "cucumber", "garlic", "broccoli",
            "beetroot", "turnip", "lettuce", "squash", "zucchini", "sweet potato",
        ).any { name.contains(it) } -> CropCategory.VEGETABLES

        listOf(
            "mango", "banana", "apple", "grape", "citrus", "orange", "lemon", "lime",
            "pomegranate", "papaya", "guava", "watermelon", "muskmelon", "litchi",
            "pineapple", "strawberry", "pear", "peach", "plum", "kiwi", "fig",
            "custard", "jackfruit", "coconut", "ber", "amla", "sapota", "avocado",
            "dragon", "cherry", "date", "olive",
        ).any { name.contains(it) } -> CropCategory.FRUITS

        else -> CropCategory.CASH_SPICES
    }
}

data class AdvisoryUiState(
    val crops: List<CropSummaryOut> = emptyList(),
    val selectedCategory: CropCategory = CropCategory.ALL,
    val detailSheetCrop: CropSummaryOut? = null,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
) {
    val categoryCounts: Map<CropCategory, Int>
        get() {
            val counts = mutableMapOf<CropCategory, Int>()
            counts[CropCategory.ALL] = crops.size
            CropCategory.entries.filter { it != CropCategory.ALL }.forEach { cat ->
                counts[cat] = 0
            }
            crops.forEach { c ->
                val cat = classifyCropCategory(c)
                counts[cat] = (counts[cat] ?: 0) + 1
            }
            return counts
        }

    val filteredCrops: List<CropSummaryOut>
        get() {
            val byCategory = if (selectedCategory == CropCategory.ALL) {
                crops
            } else {
                crops.filter { classifyCropCategory(it) == selectedCategory }
            }
            val q = searchQuery.trim().lowercase()
            return if (q.isEmpty()) {
                byCategory
            } else {
                byCategory.filter {
                    it.cropName.lowercase().contains(q) ||
                        it.displayName.lowercase().contains(q) ||
                        (it.fertilisers?.lowercase()?.contains(q) == true)
                }
            }
        }
}

@HiltViewModel
class AdvisoryViewModel @Inject constructor(
    private val geospatialAnalyticsRepository: GeospatialAnalyticsRepository,
    private val voicePlayer: AgroVoicePlayer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdvisoryUiState())
    val uiState: StateFlow<AdvisoryUiState> = _uiState.asStateFlow()

    val isAudioPlaying: StateFlow<Boolean> = voicePlayer.isPlaying

    init {
        loadCrops()
    }

    fun loadCrops() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = geospatialAnalyticsRepository.listCrops()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        crops = res.data,
                        isLoading = false,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    fun onSearchQueryChange(v: String) = _uiState.update { it.copy(searchQuery = v) }

    fun selectCategory(category: CropCategory) = _uiState.update { it.copy(selectedCategory = category) }

    fun openCropSheet(crop: CropSummaryOut) = _uiState.update { it.copy(detailSheetCrop = crop) }

    fun closeCropSheet() = _uiState.update { it.copy(detailSheetCrop = null) }

    fun speakCropGuide(crop: CropSummaryOut) {
        if (isAudioPlaying.value) {
            voicePlayer.stop()
            return
        }
        val lang = LocaleManager.syncedApiLanguageCode()
        val text = buildString {
            append("${crop.displayName}. ")
            append("Ideal NPK is ${crop.idealN}, ${crop.idealP}, ${crop.idealK} kg per hectare. ")
            append("Optimal soil pH is ${crop.optimalPh}. ")
            crop.fertilisers?.let { append("Recommended fertilizers: $it. ") }
            crop.preventiveMeasure?.let { append("Prevention: $it.") }
        }
        voicePlayer.playText(text, lang, "crop_${crop.cropName}")
    }
}
