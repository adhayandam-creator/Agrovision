package com.agrovision.agro.ui.dashboard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.agrovision.agro.R
import com.agrovision.agro.core.theme.AgroCream
import com.agrovision.agro.core.theme.AgroEarth
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroOlive
import com.agrovision.agro.core.theme.AgroOliveMid
import com.agrovision.agro.core.theme.AgroSage
import com.agrovision.agro.core.theme.AgroTheme
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.data.model.DiurnalSlot
import com.agrovision.agro.data.model.FarmOut
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroCountUpMetricText
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroHeroCard
import com.agrovision.agro.ui.components.AgroLoadingState
import com.agrovision.agro.ui.components.AgroProvenanceTag
import com.agrovision.agro.ui.components.AgroReveal
import com.agrovision.agro.ui.components.AgroStatusBadge
import com.agrovision.agro.ui.components.SectionHeader
import com.agrovision.agro.ui.components.rememberGpsFetcher
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    onOpenDiagnosis: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenGeospatial: () -> Unit,
    onOpenAdvisory: () -> Unit,
    onOpenReport: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isAudioPlaying.collectAsStateWithLifecycle()
    val colors = AgroThemeTokens.colors
    val baseUrl = state.session.serverBaseUrl

    var showAddParcelDialog by remember { mutableStateOf(false) }
    var parcelPendingDelete by remember { mutableStateOf<FarmOut?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Horizontal Parcel Switcher + Add / Delete Parcel
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Farm Parcels (${state.farms.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.activeFarm?.takeIf { state.farms.size > 1 }?.let { active ->
                        IconButton(onClick = { parcelPendingDelete = active }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete Parcel",
                                tint = colors.statusDangerText,
                            )
                        }
                    }
                    OutlinedButton(onClick = { showAddParcelDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Parcel")
                    }
                }
            }

            if (state.farms.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.farms, key = { it.id }) { farm ->
                        val selected = farm.id == state.activeFarm?.id
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectParcel(farm) },
                            label = { Text("${farm.farmName} (${farm.currentCrop})") },
                        )
                    }
                }
            }
        }

        // Hero Banner & Microclimate
        item {
            val farm = state.activeFarm
            val daily = state.dailyPrediction
            val current = daily?.currentPrediction
            val forecast = state.liveForecast

            AgroReveal(index = 0) {
                AgroHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = farm?.farmName ?: state.session.farmName ?: "AGROVISION Farm",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            text = "${farm?.currentCrop ?: daily?.crop ?: "Wheat"} • ${farm?.district ?: state.session.district ?: "India"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        )
                    }
                    IconButton(onClick = { viewModel.refresh(forceWeather = true) }) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.common_refresh),
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                val temp = forecast?.temperature ?: current?.ambientTempC ?: 27.5
                val rh = forecast?.humidity ?: current?.relativeHumidityPct ?: 68.0
                val wind = forecast?.windSpeedKmh ?: current?.windSpeedKmh ?: 6.2
                val dewPoint = forecast?.dewPointC ?: current?.dewPointC ?: 20.4
                val rain = forecast?.rainfall ?: current?.rainfallMm ?: 0.0

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    HeroMetric(label = "TEMP", value = "${temp}°C")
                    HeroMetric(label = "HUMIDITY", value = "${rh}%")
                    HeroMetric(label = "DEW PT", value = "${dewPoint}°C")
                    HeroMetric(label = "WIND", value = "$wind km/h")
                    HeroMetric(label = "RAIN", value = "$rain mm")
                }

                daily?.phenology?.let { phenology ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = phenology.stageDisplay.ifBlank { "${phenology.stageName} (${phenology.seasonPct}%)" },
                            style = MaterialTheme.typography.labelMedium,
                            color = AgroSage,
                        )
                        Text(
                            text = "GDD ${phenology.gddCumulative}/${phenology.gddTarget}",
                            style = AgroMonoMetricStyle,
                            color = AgroSage,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val animatedSeasonPct by animateFloatAsState(
                        targetValue = (phenology.seasonPct / 100f).coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                        label = "phenology_progress",
                    )
                    LinearProgressIndicator(
                        progress = { animatedSeasonPct },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = AgroSage,
                        trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Sowing: ${phenology.sowingLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                        )
                        Text(
                            text = "Harvest ETA: ${phenology.harvestEstimate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                        )
                    }
                }
            }
            }
        }

        // Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenDiagnosis,
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.dash_scan_cta), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenAssistant,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.dash_ask_ai_cta), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenGeospatial,
                    modifier = Modifier.weight(1f).height(44.dp),
                ) {
                    Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.nav_geospatial))
                }
                OutlinedButton(
                    onClick = onOpenAdvisory,
                    modifier = Modifier.weight(1f).height(44.dp),
                ) {
                    Icon(Icons.Outlined.Eco, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.nav_advisory))
                }
            }
        }

        if (state.isLoading && state.dailyPrediction == null && state.liveForecast == null) {
            item { AgroLoadingState() }
        }

        state.errorMessage?.let { err ->
            item { AgroErrorBanner(message = err, onRetry = { viewModel.refresh(true) }) }
        }

        // 4 KPI Cards (Soil Moisture, Canopy Health, Sporulation SGI, Spray Window)
        item {
            val cur = state.dailyPrediction?.currentPrediction
            val fc = state.liveForecast
            val moistureVal = cur?.soilMoisturePct ?: fc?.soilMoistureEst ?: 48.0
            val canopyVal = cur?.canopyHealth ?: 88
            val sgiVal = cur?.sporulationIndex ?: fc?.sgi ?: 3.2
            val sprayOk = cur?.canSpray ?: fc?.canSpray ?: true
            val sprayLabel = cur?.sprayWindow ?: fc?.sprayWindow ?: "Favorable"

            AgroReveal(index = 1) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiCard(
                            title = "Soil Moisture",
                            value = "${moistureVal}%",
                            numericTarget = moistureVal.toFloat(),
                            formatter = { "${"%.1f".format(it)}%" },
                            badgeText = if (moistureVal < 35.0) "Low" else if (moistureVal > 75.0) "High" else "Optimal",
                            badgeLevel = if (moistureVal < 35.0 || moistureVal > 75.0) "Moderate" else "Optimal",
                            modifier = Modifier.weight(1f),
                        )
                        KpiCard(
                            title = stringResource(R.string.dash_canopy_health),
                            value = "${canopyVal}%",
                            numericTarget = canopyVal.toFloat(),
                            formatter = { "${it.roundToInt()}%" },
                            badgeText = if (canopyVal >= 80) "Healthy" else "Watch",
                            badgeLevel = if (canopyVal >= 80) "Optimal" else "Moderate",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiCard(
                            title = "Sporulation SGI",
                            value = "$sgiVal / 10",
                            numericTarget = sgiVal.toFloat(),
                            formatter = { "${"%.1f".format(it)} / 10" },
                            badgeText = cur?.riskLevel ?: if (sgiVal >= 8.0) "High" else "Low",
                            badgeLevel = cur?.riskLevel ?: if (sgiVal >= 8.0) "High" else "Optimal",
                            modifier = Modifier.weight(1f),
                        )
                        KpiCard(
                            title = stringResource(R.string.dash_spray_window),
                            value = if (sprayOk) "Optimal" else "Hold",
                            badgeText = sprayLabel,
                            badgeLevel = if (sprayOk) "Optimal" else "Moderate",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Advisory Readout Card
        state.dailyPrediction?.let { daily ->
            val cur = daily.currentPrediction
            item {
                AgroReveal(index = 2) {
                    AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AgroProvenanceTag(text = if (daily.live) "LIVE OPEN-METEO" else "GIS BASELINE")
                        AgroStatusBadge(text = cur.riskLevel, level = cur.riskLevel)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = cur.recommendedAction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = viewModel::speakDailyAdvisory) {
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
            }
            }
        }

        // Diurnal Transpiration Curve Chart
        val diurnalSlots = state.liveForecast?.diurnalCurve?.takeIf { it.isNotEmpty() }
            ?: state.dailyPrediction?.diurnalCurve.orEmpty()
        if (diurnalSlots.isNotEmpty()) {
            item {
                DiurnalTranspirationCard(slots = diurnalSlots)
            }
        }

        // Recent Specimen Diagnostic Scans
        item {
            SectionHeader(title = stringResource(R.string.dash_recent_reports))
        }

        if (state.recentReports.isEmpty() && !state.isLoading) {
            item {
                AgroCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.dash_no_reports),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
            }
        } else {
            itemsIndexed(state.recentReports, key = { _, item -> item.reportId }) { idx, report ->
                val thumbUrl = report.images.firstOrNull()?.imageUrl?.let { path ->
                    if (path.startsWith("http")) path else "${baseUrl.trimEnd('/')}/${path.trimStart('/')}"
                }
                AgroReveal(index = idx + 3) {
                AgroCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenReport(report.reportId) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!thumbUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = thumbUrl,
                                contentDescription = report.prediction.conditionDisplayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = report.prediction.conditionDisplayName.ifBlank { report.prediction.primaryCondition },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "${report.cropType} (${report.cropStage}) • ${"%.1f".format(report.prediction.confidencePercent)}%",
                                style = AgroMonoMetricStyle,
                                color = colors.textMuted,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            AgroStatusBadge(
                                text = "${report.riskAssessment.riskScore}/100",
                                level = report.riskAssessment.riskLevel,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(onClick = { onOpenReport(report.reportId) }) {
                                Text("View Report")
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }

    if (showAddParcelDialog) {
        AddParcelDialog(
            isSaving = state.isSavingParcel,
            onDismiss = { showAddParcelDialog = false },
            onSave = { name, crop, stage, st, dist, ac, sow, lat, lon ->
                viewModel.addParcel(name, crop, stage, st, dist, ac, sow, lat, lon)
                showAddParcelDialog = false
            },
        )
    }

    parcelPendingDelete?.let { parcel ->
        AlertDialog(
            onDismissRequest = { parcelPendingDelete = null },
            title = { Text("Delete Parcel?") },
            text = { Text("Remove ${parcel.farmName} (${parcel.currentCrop}) from your farm parcels?") },
            confirmButton = {
                Button(
                    onClick = {
                        parcelPendingDelete = null
                        viewModel.deleteParcel(parcel.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.statusDangerText),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { parcelPendingDelete = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    badgeText: String,
    badgeLevel: String,
    modifier: Modifier = Modifier,
    numericTarget: Float? = null,
    formatter: ((Float) -> String)? = null,
) {
    val colors = AgroThemeTokens.colors
    AgroCard(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (numericTarget != null && formatter != null) {
            AgroCountUpMetricText(
                targetValue = numericTarget,
                formatter = formatter,
                style = AgroMonoMetricStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary,
            )
        } else {
            Text(
                text = value,
                style = AgroMonoMetricStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        AgroStatusBadge(text = badgeText, level = badgeLevel)
    }
}

@Composable
private fun DiurnalTranspirationCard(slots: List<DiurnalSlot>) {
    val colors = AgroThemeTokens.colors
    val defaultPeakIdx = remember(slots) {
        slots.indices.maxByOrNull { slots[it].transpirationPct } ?: 0
    }
    var selectedIndex by remember(slots) { mutableIntStateOf(defaultPeakIdx) }
    val activeSlot = slots.getOrElse(selectedIndex) { slots.first() }

    val rawMin = slots.minOfOrNull { it.transpirationPct.toFloat() } ?: 40f
    val rawMax = slots.maxOfOrNull { it.transpirationPct.toFloat() } ?: 90f
    val rawSpan = (rawMax - rawMin).coerceAtLeast(10f)
    val plotMin = floor((rawMin - rawSpan * 0.28f).coerceAtLeast(0f))
    val plotMax = ceil((rawMax + rawSpan * 0.24f).coerceAtMost(100f))
        .coerceAtLeast(plotMin + 16f)
    val plotRange = (plotMax - plotMin).coerceAtLeast(1f)
    val midTick = ((plotMin + plotMax) / 2f).roundToInt()

    var chartRevealed by remember(slots) { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(slots) {
        chartRevealed = true
    }
    val revealProgress by animateFloatAsState(
        targetValue = if (chartRevealed) 1f else 0f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "diurnal_curve_reveal",
    )

    val pulseTransition = rememberInfiniteTransition(label = "diurnal_dot_pulse")
    val dotPulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "diurnal_dot_pulse_val",
    )

    AgroReveal(index = 2) {
        AgroCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Diurnal Transpiration Efficiency",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                AgroProvenanceTag(text = "24H CURVE")
            }

            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = colors.statusInfoBg,
                border = BorderStroke(1.dp, colors.borderDefault),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = activeSlot.label.ifBlank { "${"%02d".format(activeSlot.hour)}:00" },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.oliveDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${"%.1f".format(activeSlot.transpirationPct)}% • ${"%.1f".format(activeSlot.tempC)}°C • ${"%.0f".format(activeSlot.humidityPct)}% RH",
                        style = AgroMonoMetricStyle,
                        color = colors.textPrimary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = "${plotMax.roundToInt()}%",
                        style = AgroMonoMetricStyle,
                        color = colors.textMuted,
                    )
                    Text(
                        text = "$midTick%",
                        style = AgroMonoMetricStyle,
                        color = colors.textMuted,
                    )
                    Text(
                        text = "${plotMin.roundToInt()}%",
                        style = AgroMonoMetricStyle,
                        color = colors.textMuted,
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(slots) {
                            detectTapGestures { tapOffset ->
                                val hPad = 14.dp.toPx()
                                val usableW = (size.width - 2f * hPad).coerceAtLeast(1f)
                                val count = slots.size.coerceAtLeast(1)
                                val step = if (count > 1) usableW / (count - 1) else usableW
                                val nearest = (((tapOffset.x - hPad) / step).roundToInt())
                                    .coerceIn(0, slots.lastIndex)
                                selectedIndex = nearest
                            }
                        },
                ) {
                    val hPad = 14.dp.toPx()
                    val vPadTop = 14.dp.toPx()
                    val vPadBottom = 12.dp.toPx()
                    val plotW = (size.width - 2f * hPad).coerceAtLeast(1f)
                    val plotH = (size.height - vPadTop - vPadBottom).coerceAtLeast(1f)
                    val bottomY = vPadTop + plotH

                    val gridDash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val gy = vPadTop + plotH * frac
                        drawLine(
                            color = colors.borderDefault,
                            start = Offset(hPad, gy),
                            end = Offset(size.width - hPad, gy),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = gridDash,
                        )
                    }

                    val count = slots.size
                    val points = slots.mapIndexed { idx, slot ->
                        val x = if (count == 1) hPad + plotW / 2f else hPad + idx * (plotW / (count - 1))
                        val norm = ((slot.transpirationPct.toFloat() - plotMin) / plotRange).coerceIn(0f, 1f)
                        val y = bottomY - (norm * plotH)
                        Offset(x, y)
                    }

                    if (points.isNotEmpty()) {
                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 0 until points.lastIndex) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val cx = (p0.x + p1.x) / 2f
                                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(points.last().x, bottomY)
                            lineTo(points.first().x, bottomY)
                            close()
                        }

                        clipRect(right = size.width * revealProgress) {
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        AgroSage.copy(alpha = 0.55f),
                                        AgroOliveMid.copy(alpha = 0.20f),
                                        AgroCream.copy(alpha = 0.02f),
                                    ),
                                    startY = vPadTop,
                                    endY = bottomY,
                                ),
                            )
                            drawPath(
                                path = linePath,
                                color = AgroOlive,
                                style = Stroke(
                                    width = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }

                        val activePt = points.getOrElse(selectedIndex) { points.first() }
                        drawLine(
                            color = AgroEarth.copy(alpha = 0.65f),
                            start = Offset(activePt.x, vPadTop),
                            end = Offset(activePt.x, bottomY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = gridDash,
                        )

                        points.forEachIndexed { idx, pt ->
                            val isSelected = idx == selectedIndex
                            if (isSelected) {
                                drawCircle(
                                    color = AgroEarth.copy(alpha = 0.24f + 0.16f * dotPulse),
                                    radius = (11.dp + 3.dp * dotPulse).toPx(),
                                    center = pt,
                                )
                                drawCircle(
                                    color = AgroCream,
                                    radius = 6.5.dp.toPx(),
                                    center = pt,
                                )
                                drawCircle(
                                    color = AgroEarth,
                                    radius = 4.5.dp.toPx(),
                                    center = pt,
                                )
                            } else {
                                drawCircle(
                                    color = AgroCream,
                                    radius = 4.dp.toPx(),
                                    center = pt,
                                )
                                drawCircle(
                                    color = AgroOlive,
                                    radius = 2.6.dp.toPx(),
                                    center = pt,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                slots.forEachIndexed { idx, slot ->
                    val isSelected = idx == selectedIndex
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) AgroSage.copy(alpha = 0.42f) else Color.Transparent)
                            .clickable { selectedIndex = idx }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${"%02d".format(slot.hour)}h",
                            style = AgroMonoMetricStyle.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isSelected) colors.oliveDeep else colors.textPrimary,
                        )
                        Text(
                            text = "${slot.transpirationPct.roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colors.earthDark else colors.textMuted,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Diurnal Transpiration Light")
@Composable
private fun DiurnalTranspirationPreview() {
    AgroTheme(darkTheme = false) {
        Column(modifier = Modifier.padding(16.dp)) {
            DiurnalTranspirationCard(
                slots = listOf(
                    DiurnalSlot(4, "04:00 (Dew)", 10.8, 84.0, 0, 66.1),
                    DiurnalSlot(8, "08:00 (Spray Window)", 15.6, 71.0, 0, 74.6),
                    DiurnalSlot(12, "12:00 (Solar Peak)", 21.6, 41.0, 0, 84.2),
                    DiurnalSlot(16, "16:00 (Assimilation)", 19.3, 57.0, 0, 80.5),
                    DiurnalSlot(20, "20:00 (Rest)", 14.5, 70.0, 0, 72.8),
                ),
            )
        }
    }
}

@Composable
private fun AddParcelDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Double, String?, Double?, Double?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var crop by remember { mutableStateOf("Wheat") }
    var stage by remember { mutableStateOf("Vegetative") }
    var stateName by remember { mutableStateOf("West Bengal") }
    var district by remember { mutableStateOf("Bardhaman") }
    var acreage by remember { mutableStateOf("2.5") }
    var sowingDate by remember { mutableStateOf(LocalDate.now().minusDays(20).toString()) }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lon by remember { mutableStateOf<Double?>(null) }

    val fetchGps = rememberGpsFetcher(
        onLocation = { la, lo ->
            lat = la
            lon = lo
        },
        onError = {},
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_add_farm)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Parcel Name") }, singleLine = true)
                OutlinedTextField(value = crop, onValueChange = { crop = it }, label = { Text("Crop") }, singleLine = true)
                OutlinedTextField(value = stage, onValueChange = { stage = it }, label = { Text("Growth Stage") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stateName, onValueChange = { stateName = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = acreage,
                        onValueChange = { acreage = it },
                        label = { Text("Acres") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = sowingDate,
                        onValueChange = { sowingDate = it },
                        label = { Text("Sowing Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f),
                    )
                }
                OutlinedButton(onClick = fetchGps, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (lat != null) "${"%.4f".format(lat)}, ${"%.4f".format(lon)}" else "Attach GPS")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    onSave(name, crop, stage, stateName, district, acreage.toDoubleOrNull() ?: 2.0, sowingDate, lat, lon)
                },
            ) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun HeroMetric(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f),
        )
        Text(
            text = value,
            style = AgroMonoMetricStyle.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
