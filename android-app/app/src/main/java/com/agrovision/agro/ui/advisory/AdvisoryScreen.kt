package com.agrovision.agro.ui.advisory

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agrovision.agro.R
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroTheme
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.data.model.CropSummaryOut
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroLoadingState
import com.agrovision.agro.ui.components.AgroProvenanceTag
import com.agrovision.agro.ui.components.SectionHeader

@Composable
fun AdvisoryScreen(
    viewModel: AdvisoryViewModel = hiltViewModel(),
) {
    CropsGuideScreen(viewModel = viewModel)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropsGuideScreen(
    viewModel: AdvisoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isAudioPlaying.collectAsStateWithLifecycle()

    CropsGuideContent(
        state = state,
        isPlaying = isPlaying,
        onSearchChange = viewModel::onSearchQueryChange,
        onSelectCategory = viewModel::selectCategory,
        onRetry = viewModel::loadCrops,
        onOpenCrop = viewModel::openCropSheet,
        onCloseCrop = viewModel::closeCropSheet,
        onSpeakCrop = viewModel::speakCropGuide,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropsGuideContent(
    state: AdvisoryUiState,
    isPlaying: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (CropCategory) -> Unit,
    onRetry: () -> Unit,
    onOpenCrop: (CropSummaryOut) -> Unit,
    onCloseCrop: () -> Unit,
    onSpeakCrop: (CropSummaryOut) -> Unit,
) {
    val colors = AgroThemeTokens.colors
    val counts = state.categoryCounts

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.advisory_title),
                subtitle = "${state.filteredCrops.size} of ${state.crops.size} crops • NPK, pH, Climate & Fertilization",
            )
        }

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.advisory_search_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CropCategory.entries.forEach { category ->
                    val count = counts[category] ?: 0
                    FilterChip(
                        selected = state.selectedCategory == category,
                        onClick = { onSelectCategory(category) },
                        label = { Text("${category.label} ($count)") },
                    )
                }
            }
        }

        state.errorMessage?.let { err ->
            item { AgroErrorBanner(message = err, onRetry = onRetry) }
        }

        if (state.isLoading && state.crops.isEmpty()) {
            item { AgroLoadingState() }
        } else {
            // Compact crop index rows: NPK, pH, temp, humidity, and fertilization protocols (no disease tags)
            items(state.filteredCrops, key = { it.cropName }) { crop ->
                CompactCropProtocolRow(
                    crop = crop,
                    onClick = { onOpenCrop(crop) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    state.detailSheetCrop?.let { crop ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onCloseCrop,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = crop.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary,
                        )
                        AgroProvenanceTag(text = "ICAR AGRONOMY • ${classifyCropCategory(crop).label}")
                    }
                    OutlinedButton(onClick = { onSpeakCrop(crop) }) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (isPlaying) R.string.report_stop_btn else R.string.report_listen_btn
                            )
                        )
                    }
                }

                AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                    Text(
                        text = "Ideal NPK: ${crop.idealN.toInt()}-${crop.idealP.toInt()}-${crop.idealK.toInt()} kg/ha • Soil pH ${crop.optimalPh}",
                        style = AgroMonoMetricStyle,
                        color = colors.oliveDeep,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Temp: ${crop.optimalTempC}°C • RH: ${crop.optimalHumidityPct}% • Rainfall: ${crop.optimalRainfallMm} mm",
                        style = AgroMonoMetricStyle,
                        color = colors.textSecondary,
                    )
                }

                crop.fertilisers?.takeIf { it.isNotBlank() }?.let { fert ->
                    Text(text = "Fertilization Protocol", style = MaterialTheme.typography.titleSmall)
                    Text(text = fert, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }

                crop.preventiveMeasure?.takeIf { it.isNotBlank() }?.let { prev ->
                    Text(text = "Preventive Agronomy", style = MaterialTheme.typography.titleSmall)
                    Text(text = prev, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }

                crop.micronutrientAdvisory?.takeIf { it.isNotBlank() }?.let { micro ->
                    Text(
                        text = "Micronutrients (${crop.criticalMicronutrients.orEmpty()})",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(text = micro, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun CompactCropProtocolRow(
    crop: CropSummaryOut,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AgroThemeTokens.colors
    AgroCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = crop.displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "pH ${crop.optimalPh}",
                style = AgroMonoMetricStyle,
                color = colors.oliveDeep,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "NPK ${crop.idealN.toInt()}-${crop.idealP.toInt()}-${crop.idealK.toInt()} kg/ha • ${crop.optimalTempC}°C • ${crop.optimalHumidityPct}% RH • ${crop.optimalRainfallMm.toInt()} mm",
            style = AgroMonoMetricStyle,
            color = colors.textSecondary,
        )
        crop.fertilisers?.takeIf { it.isNotBlank() }?.let { fert ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Fertilization: $fert",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(name = "Crops Guide 104 Light")
@Composable
private fun CropsGuidePreview() {
    AgroTheme(darkTheme = false) {
        CropsGuideContent(
            state = AdvisoryUiState(
                isLoading = false,
                crops = listOf(
                    CropSummaryOut(
                        cropName = "wheat",
                        displayName = "Wheat",
                        idealN = 120.0,
                        idealP = 60.0,
                        idealK = 40.0,
                        optimalPh = 6.8,
                        optimalTempC = 22.0,
                        optimalHumidityPct = 55.0,
                        optimalRainfallMm = 450.0,
                        fertilisers = "120:60:40 NPK; Urea split at CRI & tillering stages",
                    ),
                    CropSummaryOut(
                        cropName = "mustard",
                        displayName = "Mustard",
                        idealN = 80.0,
                        idealP = 40.0,
                        idealK = 40.0,
                        optimalPh = 6.5,
                        optimalTempC = 20.0,
                        optimalHumidityPct = 60.0,
                        optimalRainfallMm = 350.0,
                        fertilisers = "80:40:40 NPK + 20 kg Sulphur/ha basal",
                    ),
                ),
            ),
            isPlaying = false,
            onSearchChange = {},
            onSelectCategory = {},
            onRetry = {},
            onOpenCrop = {},
            onCloseCrop = {},
            onSpeakCrop = {},
        )
    }
}
