package com.agrovision.agro.ui.analytics

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agrovision.agro.R
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroTheme
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.data.model.DailyForecastDay
import com.agrovision.agro.data.model.LiveForecastOut
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroHeroCard
import com.agrovision.agro.ui.components.AgroLoadingState
import com.agrovision.agro.ui.components.AgroProvenanceTag
import com.agrovision.agro.ui.components.AgroStatusBadge
import com.agrovision.agro.ui.components.SectionHeader
import com.agrovision.agro.ui.components.agroTourTarget
import com.agrovision.agro.ui.components.agroTr
import com.agrovision.agro.ui.components.LocalAgroTourActiveTargetKey

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tourTarget = LocalAgroTourActiveTargetKey.current
    LaunchedEffect(tourTarget) {
        when (tourTarget) {
            "tour_analytics_sync" -> viewModel.selectTab(1)
            "tour_mandi_refresh" -> viewModel.selectTab(3)
        }
    }

    AnalyticsContent(
        state = state,
        onSelectTab = viewModel::selectTab,
        onSelectState = viewModel::selectState,
        onRefresh = viewModel::refreshForce,
        onSyncDaily = viewModel::syncDailyPredictions,
    )
}

@Composable
fun AnalyticsContent(
    state: AnalyticsUiState,
    onSelectTab: (Int) -> Unit,
    onSelectState: (String) -> Unit,
    onRefresh: () -> Unit,
    onSyncDaily: () -> Unit,
) {
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code
    val tabs = listOf(
        agroTr(lang, "7-Day Forecast", "7-दिन पूर्वानुमान", "7-ਦਿਨ ਭਵਿੱਖਬਾਣੀ"),
        agroTr(lang, "Sporulation", "बीजाणु जोखिम", "ਉੱਲੀ ਜੋਖ਼ਮ"),
        agroTr(lang, "Weather & Soil", "मौसम और मिट्टी", "ਮੌਸਮ ਅਤੇ ਮਿੱਟੀ"),
        agroTr(lang, "Mandi MSP", "मंडी और MSP", "ਮੰਡੀ ਅਤੇ MSP"),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.analytics_title),
                subtitle = "${state.selectedCrop} • ${state.selectedStage} (${state.selectedState})",
                trailing = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.agroTourTarget("tour_mandi_refresh"),
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.common_refresh))
                    }
                },
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("West Bengal", "Punjab", "Maharashtra", "Uttar Pradesh", "Karnataka").forEach { st ->
                    FilterChip(
                        selected = state.selectedState == st,
                        onClick = { onSelectState(st) },
                        label = { Text(st) },
                    )
                }
            }
        }

        item {
            PrimaryScrollableTabRow(
                selectedTabIndex = state.selectedTab,
                edgePadding = 0.dp,
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = state.selectedTab == idx,
                        onClick = { onSelectTab(idx) },
                        text = { Text(label) },
                    )
                }
            }
        }

        state.errorMessage?.let { err ->
            item { AgroErrorBanner(message = err, onRetry = onRefresh) }
        }

        if (state.isLoading && state.liveForecast == null) {
            item { AgroLoadingState() }
        } else {
            when (state.selectedTab) {
                0 -> {
                    // 7-Day Live Forecast & Spray Windows (/api/analytics/live-forecast)
                    state.liveForecast?.let { live ->
                        item {
                            AgroHeroCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (live.canSpray) {
                                                agroTr(lang, "Spray Window Open", "छिड़काव विंडो खुली है", "ਸਪਰੇਅ ਸਮਾਂ ਖੁੱਲ੍ਹਾ ਹੈ")
                                            } else {
                                                agroTr(lang, "Hold Spray Operation", "छिड़काव अभी रोकें", "ਸਪਰੇਅ ਹਾਲੇ ਰੋਕੋ")
                                            },
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                        Text(
                                            text = live.sprayWindow.ifBlank {
                                                "${"%.1f".format(live.temperature)}°C • ${"%.0f".format(live.humidity)}% RH • ${agroTr(lang, "Wind", "हवा", "ਹਵਾ")} ${"%.1f".format(live.windSpeedKmh)} km/h"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                        )
                                    }
                                    AgroStatusBadge(
                                        text = "SGI ${"%.1f".format(live.sgi)}",
                                        level = if (live.sgi >= 10) "High" else if (live.sgi >= 6) "Moderate" else "Optimal",
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "${agroTr(lang, "Temp", "तापमान", "ਤਾਪਮਾਨ")} ${"%.1f".format(live.temperature)}°C | ${agroTr(lang, "Dew", "ओस", "ਤ੍ਰੇਲ")} ${"%.1f".format(live.dewPointC)}°C | ${agroTr(lang, "Rain 6h", "6घं बारिश", "6ਘੰ ਮੀਂਹ")} ${live.rainProbability6h}% | ${agroTr(lang, "Soil Moist", "मिट्टी नमी", "ਮਿੱਟੀ ਨਮੀ")} ${"%.0f".format(live.soilMoistureEst)}%",
                                    style = AgroMonoMetricStyle,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                )
                            }
                        }

                        if (live.dailyForecast.isNotEmpty()) {
                            item {
                                Text(
                                    text = "${agroTr(lang, "7-Day Spray Windows", "7-दिन छिड़काव विंडो", "7-ਦਿਨ ਸਪਰੇਅ ਵਿੰਡੋ")} (${live.source.ifBlank { "Open-Meteo" }})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                )
                            }
                            items(live.dailyForecast) { day ->
                                AgroCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = day.dayLabel.ifBlank { day.date },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.textPrimary,
                                            )
                                            Text(
                                                text = "${"%.0f".format(day.tempMinC)}–${"%.0f".format(day.tempMaxC)}°C • ${"%.0f".format(day.humidityMeanPct)}% RH • ${"%.1f".format(day.rainMm)} mm • ${"%.0f".format(day.windMaxKmh)} km/h",
                                                style = AgroMonoMetricStyle,
                                                color = colors.textSecondary,
                                            )
                                            if (day.sprayVerdict.isNotBlank()) {
                                                Text(
                                                    text = day.sprayVerdict,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textMuted,
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        AgroStatusBadge(
                                            text = if (day.canSpray) agroTr(lang, "Clear", "स्पष्ट", "ਸਾਫ਼") else agroTr(lang, "Hold", "रोकें", "ਰੋਕੋ"),
                                            level = if (day.canSpray) "Optimal" else "Moderate",
                                        )
                                    }
                                }
                            }
                        }
                    }

                    state.riskSynthesis?.let { risk ->
                        item {
                            AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                                Text(
                                    text = "${agroTr(lang, "Field Risk Synthesis", "खेत जोखिम सारांश", "ਖੇਤ ਜੋਖ਼ਮ ਸਾਰ")} • ${risk.compositeRiskScore}/100 (${risk.riskLevel})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = risk.plainLanguageSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // Autonomous Daily Disease & Sporulation Model + Multi-Day Trajectory Bar Chart
                    state.dailyPrediction?.let { daily ->
                        item {
                            AutonomousSporulationModelCard(
                                daily = daily,
                                isSyncing = state.isSyncingDaily,
                                onSyncLive = onSyncDaily,
                            )
                        }
                    }
                }

                2 -> {
                    // Historical Weather & Soil (/weather-trends, /soil-indicators, /water-table)
                    state.weatherTrends?.let { tr ->
                        item {
                            AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                                AgroProvenanceTag(text = tr.sourceAttribution.ifBlank { "Open-Meteo + Regional Archives" })
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = tr.plainSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${agroTr(lang, "Monsoon Peak", "मानसून चरम", "ਮਾਨਸੂਨ ਸਿਖਰ")}: ${tr.seasonalMonsoonPeak} | ${agroTr(lang, "Sporulation Window", "रोग अवधि", "ਬਿਮਾਰੀ ਸਮਾਂ")}: ${tr.primarySporulationWindow}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                        items(tr.months.indices.toList()) { i ->
                            val month = tr.months[i]
                            val temp = tr.temperatureC.getOrNull(i) ?: 0.0
                            val rh = tr.relativeHumidityPct.getOrNull(i) ?: 0.0
                            val rain = tr.rainfallMm.getOrNull(i) ?: 0.0
                            AgroCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(text = month, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${"%.1f".format(temp)}°C | ${"%.0f".format(rh)}% RH | ${"%.0f".format(rain)} mm",
                                        style = AgroMonoMetricStyle,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }

                    if (state.soilIndicators.isNotEmpty()) {
                        item {
                            Text(
                                text = agroTr(lang, "Soil & Salinity Indicators", "मिट्टी और लवणता संकेतक", "ਮਿੱਟੀ ਅਤੇ ਖਾਰਾਪਣ ਸੰਕੇਤਕ"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                        }
                        items(state.soilIndicators) { s ->
                            AgroCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${s.block} (${s.state})",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = "${s.predominantTexture} • WHC ${s.waterHoldingCapacityPct}% • EC ${s.electricalConductivityDsM} dS/m",
                                            style = AgroMonoMetricStyle,
                                            color = colors.textSecondary,
                                        )
                                    }
                                    AgroStatusBadge(text = s.salinityStatus, level = s.salinityStatus)
                                }
                            }
                        }
                    }

                    if (state.waterTable.isNotEmpty()) {
                        item {
                            Text(
                                text = agroTr(lang, "Block Aquifer & Water Table Depths", "ब्लॉक भूजल स्तर गहराई", "ਬਲਾਕ ਧਰਤੀ ਹੇਠਲਾ ਪਾਣੀ ਪੱਧਰ"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                        }
                        items(state.waterTable) { wt ->
                            AgroCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(text = "${wt.block} (${wt.state})", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${agroTr(lang, "Depth", "गहराई", "ਡੂੰਘਾਈ")}: ${wt.depthMeters} m bgl",
                                            style = AgroMonoMetricStyle,
                                            color = colors.textSecondary,
                                        )
                                    }
                                    AgroStatusBadge(text = wt.status, level = wt.status)
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Live Mandi MSP Market Prices (/api/analytics/market-prices/live)
                    state.marketEnvelope?.let { env ->
                        item {
                            AgroProvenanceTag(
                                text = "${env.source.ifBlank { agroTr(lang, "Live Mandi Feed", "लाइव मंडी फ़ीड", "ਲਾਈਵ ਮੰਡੀ ਫੀਡ") }} • USD/INR ${"%.2f".format(env.usdInr)}",
                            )
                        }
                    }
                    items(state.marketPrices) { m ->
                        val msp = if (m.mspPerQuintal > 0) m.mspPerQuintal else m.mspInr
                        val mandi = if (m.currentMandiPrice > 0) m.currentMandiPrice else m.mandiPriceInr
                        AgroCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = m.crop,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    Text(
                                        text = "${agroTr(lang, "Mandi", "मंडी", "ਮੰਡੀ")} ₹${"%.0f".format(mandi)}/qtl | MSP ₹${"%.0f".format(msp)}/qtl",
                                        style = AgroMonoMetricStyle,
                                        color = colors.textSecondary,
                                    )
                                    Text(
                                        text = "${agroTr(lang, "Demand", "मांग", "ਮੰਗ")}: ${m.demandForecast} • ${m.priceTrend} (${if (m.changePct >= 0) "+" else ""}${"%.1f".format(m.changePct)}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                    )
                                }
                                AgroStatusBadge(
                                    text = m.priceTrend.ifBlank { agroTr(lang, "Stable", "स्थिर", "ਸਥਿਰ") },
                                    level = if (m.changePct >= 0) "Optimal" else "Moderate",
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Analytics Forecast Light")
@Composable
private fun AnalyticsPreview() {
    AgroTheme(darkTheme = false) {
        AnalyticsContent(
            state = AnalyticsUiState(
                isLoading = false,
                selectedTab = 0,
                liveForecast = LiveForecastOut(
                    source = "Open-Meteo Live",
                    temperature = 27.4,
                    humidity = 68.0,
                    dewPointC = 20.9,
                    windSpeedKmh = 6.2,
                    rainProbability6h = 10,
                    sgi = 5.4,
                    canSpray = true,
                    sprayWindow = "06:00 – 09:30 hrs (Calm wind)",
                    soilMoistureEst = 48.0,
                    dailyForecast = listOf(
                        DailyForecastDay("2026-03-14", "Today", 29.0, 17.0, 68.0, 0.0, 7.0, true, "Good early morning spray window"),
                        DailyForecastDay("2026-03-15", "Sun", 30.0, 18.0, 74.0, 2.5, 11.0, false, "Evening drizzle expected"),
                    ),
                ),
            ),
            onSelectTab = {},
            onSelectState = {},
            onRefresh = {},
            onSyncDaily = {},
        )
    }
}
