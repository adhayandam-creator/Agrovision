package com.agrovision.agro.ui.diagnosis

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.agrovision.agro.R
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.SectionHeader
import com.agrovision.agro.ui.components.agroTourTarget
import com.agrovision.agro.ui.components.agroTr
import com.agrovision.agro.ui.components.rememberGpsFetcher
import com.agrovision.agro.ui.components.rememberVoiceInputLauncher

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosisScreen(
    onReportGenerated: (String) -> Unit,
    viewModel: DiagnosisViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code

    var showCameraXDialog by remember { mutableStateOf(false) }
    var showSoilProbe by remember { mutableStateOf(false) }
    var cropMenuExpanded by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            showCameraXDialog = true
        } else {
            viewModel.setError("Camera permission (CAMERA) is required for leaf photography.")
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addImages(uris)
    }

    val launchCamera = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            showCameraXDialog = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val fetchGps = rememberGpsFetcher(
        onLocation = viewModel::setGps,
        onError = viewModel::setError,
    )

    val launchVoiceInput = rememberVoiceInputLauncher(
        languageCode = state.languageCode,
        onTranscript = viewModel::appendVoiceTranscript,
        onError = viewModel::setError,
    )

    LaunchedEffect(state.completedReport) {
        state.completedReport?.let { report ->
            viewModel.clearCompletedReport()
            onReportGenerated(report.reportId)
        }
    }

    val stages = listOf("Seedling", "Vegetative", "Flowering", "Grain Filling", "Maturity")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.diag_title),
                subtitle = stringResource(R.string.diag_sub),
            )
        }

        item {
            AgroCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().agroTourTarget("tour_diag_capture"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = launchCamera,
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.diag_camera_btn))
                    }
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.diag_gallery_btn))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.diag_samples_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    viewModel.sampleAssets.forEach { sample ->
                        SuggestionChip(
                            onClick = { viewModel.addSampleImage(sample.fileName) },
                            label = { Text(sample.label) },
                        )
                    }
                }

                if (state.selectedImageUris.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "${state.selectedImageUris.size}/5 selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.oliveDeep,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.selectedImageUris) { uri ->
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            ) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Leaf photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable { viewModel.removeImage(uri) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            AgroCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${stringResource(R.string.onboarding_crop_label)} (${state.crops.size.takeIf { it > 0 } ?: state.cropOptions.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                val filteredCrops = remember(state.crops, state.cropOptions, state.cropSearchQuery) {
                    val q = state.cropSearchQuery.trim().lowercase()
                    if (state.crops.isNotEmpty()) {
                        if (q.isEmpty()) state.crops
                        else state.crops.filter {
                            it.displayName.lowercase().contains(q) || it.cropName.lowercase().contains(q)
                        }
                    } else {
                        val fallback = if (q.isEmpty()) state.cropOptions
                        else state.cropOptions.filter { it.lowercase().contains(q) }
                        fallback.map { name ->
                            com.agrovision.agro.data.model.CropSummaryOut(
                                cropName = name,
                                displayName = name,
                            )
                        }
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = cropMenuExpanded,
                    onExpandedChange = { cropMenuExpanded = it },
                ) {
                    OutlinedTextField(
                        value = state.cropSearchQuery,
                        onValueChange = {
                            viewModel.updateCropQuery(it)
                            cropMenuExpanded = true
                        },
                        label = { Text(stringResource(R.string.advisory_search_hint)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cropMenuExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = cropMenuExpanded && filteredCrops.isNotEmpty(),
                        onDismissRequest = { cropMenuExpanded = false },
                        modifier = Modifier.heightIn(max = 260.dp),
                    ) {
                        filteredCrops.forEach { crop ->
                            DropdownMenuItem(
                                text = {
                                    val phSuffix = if (crop.optimalPh > 0.0) " (pH ${crop.optimalPh})" else ""
                                    Text("${crop.displayName}$phSuffix")
                                },
                                onClick = {
                                    viewModel.selectCrop(crop)
                                    cropMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.onboarding_stage_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    stages.forEach { stage ->
                        FilterChip(
                            selected = state.cropStage == stage,
                            onClick = { viewModel.updateCropStage(stage) },
                            label = { Text(stage) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.symptoms,
                    onValueChange = viewModel::updateSymptoms,
                    label = { Text(stringResource(R.string.diag_symptoms_label)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = launchVoiceInput,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.diag_voice_btn))
                    }
                    OutlinedButton(
                        onClick = fetchGps,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.diag_gps_btn))
                    }
                }
                if (state.latitude != null && state.longitude != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "GPS: ${"%.4f".format(state.latitude)}, ${"%.4f".format(state.longitude)}",
                        style = AgroMonoMetricStyle,
                        color = colors.oliveDeep,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = { showSoilProbe = !showSoilProbe }) {
                    Text(stringResource(R.string.diag_soil_optional))
                }
                if (showSoilProbe) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.soilN,
                                onValueChange = viewModel::updateSoilN,
                                label = { Text("N (${agroTr(lang, "kg/ha", "किग्रा/हे.", "ਕਿਲੋ/ਹੈਕ.")})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = state.soilP,
                                onValueChange = viewModel::updateSoilP,
                                label = { Text("P (${agroTr(lang, "kg/ha", "किग्रा/हे.", "ਕਿਲੋ/ਹੈਕ.")})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = state.soilK,
                                onValueChange = viewModel::updateSoilK,
                                label = { Text("K (${agroTr(lang, "kg/ha", "किग्रा/हे.", "ਕਿਲੋ/ਹੈਕ.")})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.soilPh,
                                onValueChange = viewModel::updateSoilPh,
                                label = { Text(agroTr(lang, "Soil pH", "मिट्टी pH", "ਮਿੱਟੀ pH")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = state.soilMoisture,
                                onValueChange = viewModel::updateSoilMoisture,
                                label = { Text(agroTr(lang, "Moisture %", "नमी %", "ਨਮੀ %")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        state.errorMessage?.let { err ->
            item { AgroErrorBanner(message = err) }
        }

        item {
            Button(
                onClick = viewModel::analyze,
                enabled = !state.isAnalyzing,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                if (state.isAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(stringResource(R.string.diag_analyzing))
                } else {
                    Text(stringResource(R.string.diag_analyze_btn))
                }
            }
        }
    }

    if (showCameraXDialog) {
        CameraXCaptureDialog(
            onCaptured = { uri ->
                showCameraXDialog = false
                viewModel.addImages(listOf(uri))
            },
            onError = { msg ->
                showCameraXDialog = false
                viewModel.setError(msg)
            },
            onDismiss = { showCameraXDialog = false },
        )
    }
}
