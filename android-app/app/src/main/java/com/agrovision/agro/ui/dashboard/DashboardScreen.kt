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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.LightMode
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
import com.agrovision.agro.core.i18n.LocalAppLanguage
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
import com.agrovision.agro.ui.components.AgroInfoTooltip
import com.agrovision.agro.ui.components.AgroLoadingState
import com.agrovision.agro.ui.components.AgroProvenanceTag
import com.agrovision.agro.ui.components.AgroReveal
import com.agrovision.agro.ui.components.AgroStatusBadge
import com.agrovision.agro.ui.components.LocalAgroTourActiveTargetKey
import com.agrovision.agro.ui.components.SectionHeader
import com.agrovision.agro.ui.components.agroTourTarget
import com.agrovision.agro.ui.components.agroTr
import com.agrovision.agro.ui.components.rememberGpsFetcher
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    onOpenDiagnosis: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenGeospatial: () -> Unit,
    onOpenAdvisory: () -> Unit,
    onOpenReport: (String) -> Unit,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    onStartTour: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isAudioPlaying.collectAsStateWithLifecycle()
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code
    val baseUrl = state.session.serverBaseUrl
    var showAddParcelDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val activeTourTarget = LocalAgroTourActiveTargetKey.current
    val diurnalSlotsPreview = state.liveForecast?.diurnalCurve?.takeIf { it.isNotEmpty() }
        ?: state.dailyPrediction?.diurnalCurve.orEmpty()

    LaunchedEffect(
        activeTourTarget,
        state.activeFarm?.id,
        state.isLoading,
        state.errorMessage,
        state.dailyPrediction != null,
        diurnalSlotsPreview.isNotEmpty(),
        state.recentReports.size,
    ) {
        if (activeTourTarget == null) return@LaunchedEffect
        val preOffset =
            (if (state.isLoading && state.dailyPrediction == null && state.liveForecast == null) 1 else 0) +
                (if (state.errorMessage != null) 1 else 0)
        val targetIndex = when (activeTourTarget) {
            "tour_sgi_btn" -> if (state.activeFarm != null) 3 + preOffset else 3
            "tour_voice_briefing" -> if (state.activeFarm != null) {
                3 + preOffset + 1
            } else {
                3
            }
            "tour_recent_reports" -> {
                val parcelSectionCount = when {
                    state.activeFarm == null && !state.isLoading -> 1
                    state.activeFarm != null -> {
                        1 + (if (state.dailyPrediction != null) 1 else 0) + (if (diurnalSlotsPreview.isNotEmpty()) 1 else 0)
                    }
                    else -> 0
                }
                3 + preOffset + parcelSectionCount + 1
            }
            else -> null
        }
        if (targetIndex != null) {
            val total = listState.layoutInfo.totalItemsCount
            val safeIndex = if (total > 0) targetIndex.coerceIn(0, total - 1) else targetIndex.coerceAtLeast(0)
            listState.animateScrollToItem(safeIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Active Parcel Summary Pill (or explicit 0-Parcel Empty Header with + Add Parcel CTA)
        item {
            val activeFarm = state.activeFarm
            AgroCard(
                modifier = Modifier.fillMaxWidth(),
                warmBackground = activeFarm == null,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeFarm != null) "ACTIVE PARCEL" else "FARM PARCELS (${state.farms.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                        Text(
                            text = activeFarm?.farmName ?: "No farm parcels added yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (activeFarm != null) {
                        AgroProvenanceTag(text = activeFarm.currentCrop)
                    } else {
                        OutlinedButton(onClick = { showAddParcelDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Parcel")
                        }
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
            val regionLabel = listOfNotNull(
                farm?.district ?: state.session.district,
                farm?.state ?: state.session.state,
            ).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Bardhaman, West Bengal" }

            AgroReveal(index = 0) {
                AgroHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = farm?.farmName ?: "Regional Weather",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            text = if (farm != null) {
                                "${farm.currentCrop} • $regionLabel"
                            } else {
                                "$regionLabel • Live Open-Meteo"
                            },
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
                val temp = forecast?.temperature ?: current?.ambientTempC
                val rh = forecast?.humidity ?: current?.relativeHumidityPct
                val wind = forecast?.windSpeedKmh ?: current?.windSpeedKmh
                val dewPoint = forecast?.dewPointC ?: current?.dewPointC
                val rain = forecast?.rainfall ?: current?.rainfallMm

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    HeroMetric(label = "TEMP", value = temp?.let { "${it}°C" } ?: "--")
                    HeroMetric(label = "HUMIDITY", value = rh?.let { "${it}%" } ?: "--")
                    HeroMetric(label = "DEW PT", value = dewPoint?.let { "${it}°C" } ?: "--")
                    HeroMetric(label = "WIND", value = wind?.let { "$it km/h" } ?: "--")
                    HeroMetric(label = "RAIN", value = rain?.let { "$it mm" } ?: "--")
                }

                if (farm != null && daily?.phenology != null) {
                    val phenology = daily.phenology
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
                } else if (farm == null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Regional weather only — add a parcel to track crop stage, soil moisture & disease risk.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AgroSage,
                    )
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
                    Text(
                        text = agroTr(lang, "My Crop", "मेरी फसल", "ਮੇਰੀ ਫ਼ਸਲ"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.cardWarm,
                    border = BorderStroke(1.dp, colors.borderDefault),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleTheme),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.textPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDarkTheme) {
                                agroTr(lang, "Theme: Dark", "थीम: डार्क", "ਥੀਮ: ਡਾਰਕ")
                            } else {
                                agroTr(lang, "Theme: Light", "थीम: लाइट", "ਥੀਮ: ਲਾਈਟ")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.cardWarm,
                    border = BorderStroke(1.dp, colors.borderDefault),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onStartTour),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.textPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = agroTr(lang, "Guided Tour", "गाइडेड टूर", "ਗਾਈਡਡ ਟੂਰ"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (state.isLoading && state.dailyPrediction == null && state.liveForecast == null) {
            item { AgroLoadingState() }
        }

        state.errorMessage?.let { err ->
            item { AgroErrorBanner(message = err, onRetry = { viewModel.refresh(true) }) }
        }

        // Only render parcel-specific KPI telemetry & diurnal curves when a real parcel exists
        if (state.activeFarm == null && !state.isLoading) {
            item {
                AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                    Text(
                        text = "Add Your First Farm Parcel",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "You currently have 0 registered parcels, so soil moisture, canopy health, crop growth stage, and SGI alerts are hidden instead of showing placeholder values.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showAddParcelDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Farm Parcel")
                    }
                }
            }
        } else if (state.activeFarm != null) {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Sporulation SGI Explain",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                                AgroInfoTooltip(
                                    term = "Sporulation Growth Index (SGI)",
                                    explanation = "0–10 fungal spore germination risk model driven by ambient temperature, relative humidity, and leaf wetness duration.",
                                    modifier = Modifier.agroTourTarget("tour_sgi_btn"),
                                )
                            }
                            KpiCard(
                                title = "Sporulation SGI",
                                value = "$sgiVal / 10",
                                numericTarget = sgiVal.toFloat(),
                                formatter = { "${"%.1f".format(it)} / 10" },
                                badgeText = cur?.riskLevel ?: if (sgiVal >= 8.0) "High" else "Low",
                                badgeLevel = cur?.riskLevel ?: if (sgiVal >= 8.0) "High" else "Optimal",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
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
                    OutlinedButton(
                        onClick = viewModel::speakDailyAdvisory,
                        modifier = Modifier.agroTourTarget("tour_voice_briefing"),
                    ) {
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
        }

        // Recent Specimen Diagnostic Scans
        item {
            SectionHeader(title = stringResource(R.string.dash_recent_reports))
        }

        if (state.recentReports.isEmpty() && !state.isLoading) {
            item {
                AgroCard(
                    modifier = Modifier.fillMaxWidth().agroTourTarget("tour_recent_reports"),
                    onClick = onOpenDiagnosis,
                ) {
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
                            TextButton(
                                onClick = { onOpenReport(report.reportId) },
                                modifier = if (idx == 0) Modifier.agroTourTarget("tour_recent_reports") else Modifier,
                            ) {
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
        DashboardQuickAddParcelDialog(
            defaultState = state.session.state ?: "West Bengal",
            defaultDistrict = state.session.district ?: "Bardhaman",
            isSaving = state.isSavingParcel,
            onDismiss = { showAddParcelDialog = false },
            onSave = { name, crop, stage, st, dist, acreage, sowing ->
                viewModel.addParcel(
                    farmName = name,
                    crop = crop,
                    stage = stage,
                    stateName = st,
                    district = dist,
                    acreage = acreage,
                    sowingDate = sowing,
                    lat = null,
                    lon = null,
                )
                showAddParcelDialog = false
            },
        )
    }
}

@Composable
private fun DashboardQuickAddParcelDialog(
    defaultState: String,
    defaultDistrict: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Double, String?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var crop by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf("Vegetative") }
    var stateName by remember { mutableStateOf(defaultState) }
    var district by remember { mutableStateOf(defaultDistrict) }
    var acreageText by remember { mutableStateOf("2.5") }
    var sowingDate by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Farm Parcel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Parcel Name (e.g. North Field)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = crop,
                    onValueChange = { crop = it },
                    label = { Text("Crop Grown (e.g. Wheat, Rice, Potato)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text("District") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = stateName,
                    onValueChange = { stateName = it },
                    label = { Text("State") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = acreageText,
                        onValueChange = { acreageText = it },
                        label = { Text("Acres") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = stage,
                        onValueChange = { stage = it },
                        label = { Text("Stage") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = sowingDate,
                    onValueChange = { sowingDate = it },
                    label = { Text("Sowing Date (YYYY-MM-DD, optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving && crop.isNotBlank(),
                onClick = {
                    val acres = acreageText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 2.5
                    onSave(
                        name.ifBlank { "${crop.trim()} Parcel" },
                        crop.trim(),
                        stage.ifBlank { "Vegetative" },
                        stateName,
                        district,
                        acres,
                        sowingDate.ifBlank { null },
                    )
                },
            ) {
                Text(if (isSaving) "Saving..." else "Save Parcel")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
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
    val normalizedSlots = remember(slots) {
        if (slots.any { it.hour == 0 || it.label.startsWith("00:") }) {
            slots
        } else if (slots.isEmpty()) {
            slots
        } else {
            val first04 = slots.first()
            val last20 = slots.last()
            listOf(
                DiurnalSlot(
                    hour = 0,
                    label = "00:00 (Midnight)",
                    tempC = ((first04.tempC + last20.tempC) / 2.0),
                    humidityPct = ((first04.humidityPct + last20.humidityPct) / 2.0),
                    rainProbPct = ((first04.rainProbPct + last20.rainProbPct) / 2),
                    transpirationPct = ((first04.transpirationPct + last20.transpirationPct) / 2.0),
                )
            ) + slots
        }
    }
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowTime = LocalTime.now()
        }
    }
    val pinnedIndex = remember(normalizedSlots, nowTime.hour, nowTime.minute) {
        if (normalizedSlots.isEmpty()) 0
        else {
            val nowDec = nowTime.hour + nowTime.minute / 60.0
            normalizedSlots.indices.minByOrNull { idx ->
                val normH = ((normalizedSlots[idx].hour % 24) + 24) % 24
                val d = abs(nowDec - normH)
                min(d, 24.0 - d)
            } ?: 0
        }
    }
    var inspectedIndex by remember(normalizedSlots) { mutableStateOf<Int?>(null) }
    val pinnedSlot = normalizedSlots.getOrElse(pinnedIndex) { normalizedSlots.first() }
    val inspectedSlot = inspectedIndex?.takeIf { it != pinnedIndex }?.let { normalizedSlots.getOrNull(it) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val hoverHue = if (isDark) Color(0xFF5CC6D9) else Color(0xFF2A7B88)
    val hoverBg = if (isDark) Color(0xFF142B32) else Color(0xFFE2F1F4)

    val rawMin = normalizedSlots.minOfOrNull { it.transpirationPct.toFloat() } ?: 40f
    val rawMax = normalizedSlots.maxOfOrNull { it.transpirationPct.toFloat() } ?: 90f
    val rawSpan = (rawMax - rawMin).coerceAtLeast(10f)
    val plotMin = floor((rawMin - rawSpan * 0.28f).coerceAtLeast(0f))
    val plotMax = ceil((rawMax + rawSpan * 0.24f).coerceAtMost(100f))
        .coerceAtLeast(plotMin + 16f)
    val plotRange = (plotMax - plotMin).coerceAtLeast(1f)
    val midTick = ((plotMin + plotMax) / 2f).roundToInt()

    var chartRevealed by remember(normalizedSlots) { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(normalizedSlots) {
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
    val lang = LocalAppLanguage.current.code

    AgroReveal(index = 2) {
        AgroCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = agroTr(lang, "Diurnal Transpiration Efficiency", "दैनिक वाष्पोत्सर्जन दक्षता", "ਰੋਜ਼ਾਨਾ ਟ੍ਰਾਂਸਪੀਰੇਸ਼ਨ ਦਰ"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                AgroProvenanceTag(text = agroTr(lang, "24H CURVE", "24 घंटे वक्र", "24 ਘੰਟੇ ਗ੍ਰਾਫ"))
            }

            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = colors.statusInfoBg,
                border = BorderStroke(1.dp, colors.borderDefault),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val nowStr = "${"%02d".format(nowTime.hour)}:${"%02d".format(nowTime.minute)}"
                        Text(
                            text = "${agroTr(lang, "Now", "अभी", "ਹੁਣ")} $nowStr • ${pinnedSlot.label.ifBlank { "${"%02d".format(pinnedSlot.hour)}:00" }}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.oliveDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${"%.1f".format(pinnedSlot.transpirationPct)}% • ${"%.1f".format(pinnedSlot.tempC)}°C • ${"%.0f".format(pinnedSlot.humidityPct)}% RH",
                            style = AgroMonoMetricStyle,
                            color = colors.textPrimary,
                        )
                    }
                    if (inspectedSlot != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = hoverBg,
                            border = BorderStroke(1.dp, hoverHue.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = "${agroTr(lang, "Preview", "पूर्वावलोकन", "ਝਲਕ")} ${"%02d".format(inspectedSlot.hour)}h: ${"%.1f".format(inspectedSlot.transpirationPct)}% • ${"%.1f".format(inspectedSlot.tempC)}°C",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = hoverHue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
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
                        .pointerInput(normalizedSlots) {
                            detectTapGestures { tapOffset ->
                                val hPad = 14.dp.toPx()
                                val usableW = (size.width - 2f * hPad).coerceAtLeast(1f)
                                val count = normalizedSlots.size.coerceAtLeast(1)
                                val step = if (count > 1) usableW / (count - 1) else usableW
                                val nearest = (((tapOffset.x - hPad) / step).roundToInt())
                                    .coerceIn(0, normalizedSlots.lastIndex)
                                inspectedIndex = if (nearest == pinnedIndex || inspectedIndex == nearest) null else nearest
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

                    val count = normalizedSlots.size
                    val points = normalizedSlots.mapIndexed { idx, slot ->
                        val x = if (count == 1) hPad + plotW / 2f else hPad + idx * (plotW / (count - 1))
                        val norm = ((slot.transpirationPct.toFloat() - plotMin) / plotRange).coerceIn(0f, 1f)
                        val y = bottomY - (norm * plotH)
                        Offset(x, y)
                    }

                    if (points.isNotEmpty()) {
                        // Separate-hue highlight region when inspecting another slot (pinned blob never moves)
                        val inspIdx = inspectedIndex?.takeIf { it != pinnedIndex }
                        if (inspIdx != null && inspIdx in points.indices) {
                            val inspPt = points[inspIdx]
                            val colStep = if (count > 1) plotW / (count - 1) else plotW
                            val bandW = (colStep * 0.78f).coerceIn(28.dp.toPx(), 48.dp.toPx())
                            val bandX = (inspPt.x - bandW / 2f).coerceIn(0f, (size.width - bandW).coerceAtLeast(0f))
                            drawRoundRect(
                                color = hoverHue.copy(alpha = 0.14f),
                                topLeft = Offset(bandX, vPadTop - 4.dp.toPx()),
                                size = Size(bandW, plotH + 8.dp.toPx()),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                            )
                            drawLine(
                                color = hoverHue.copy(alpha = 0.6f),
                                start = Offset(inspPt.x, vPadTop),
                                end = Offset(inspPt.x, bottomY),
                                strokeWidth = 1.3.dp.toPx(),
                                pathEffect = gridDash,
                            )
                        }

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

                        val activePt = points.getOrElse(pinnedIndex) { points.first() }
                        drawLine(
                            color = AgroEarth.copy(alpha = 0.65f),
                            start = Offset(activePt.x, vPadTop),
                            end = Offset(activePt.x, bottomY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = gridDash,
                        )

                        points.forEachIndexed { idx, pt ->
                            val isPinned = idx == pinnedIndex
                            val isInspected = idx == inspectedIndex && idx != pinnedIndex
                            if (isPinned) {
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
                            } else if (isInspected) {
                                drawCircle(
                                    color = hoverHue.copy(alpha = 0.24f),
                                    radius = 8.5.dp.toPx(),
                                    center = pt,
                                )
                                drawCircle(
                                    color = AgroCream,
                                    radius = 5.5.dp.toPx(),
                                    center = pt,
                                )
                                drawCircle(
                                    color = hoverHue,
                                    radius = 3.8.dp.toPx(),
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
                normalizedSlots.forEachIndexed { idx, slot ->
                    val isPinned = idx == pinnedIndex
                    val isInspected = idx == inspectedIndex && idx != pinnedIndex
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    isPinned -> AgroSage.copy(alpha = 0.42f)
                                    isInspected -> hoverBg
                                    else -> Color.Transparent
                                }
                            )
                            .clickable {
                                inspectedIndex = if (idx == pinnedIndex || inspectedIndex == idx) null else idx
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${"%02d".format(slot.hour)}h",
                            style = AgroMonoMetricStyle.copy(
                                fontWeight = if (isPinned || isInspected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = when {
                                isPinned -> colors.oliveDeep
                                isInspected -> hoverHue
                                else -> colors.textPrimary
                            },
                        )
                        Text(
                            text = "${slot.transpirationPct.roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isPinned -> colors.earthDark
                                isInspected -> hoverHue
                                else -> colors.textMuted
                            },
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
