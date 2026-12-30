package com.agrovision.agro.ui.analytics

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroOliveDark
import com.agrovision.agro.core.theme.AgroTheme
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.data.model.CurrentDailyPrediction
import com.agrovision.agro.data.model.DailyPredictionOut
import com.agrovision.agro.ui.components.agroTourTarget
import com.agrovision.agro.ui.components.agroTr
import com.agrovision.agro.data.model.Forecast7dItem
import com.agrovision.agro.data.model.HistorySeriesItem
import com.agrovision.agro.data.model.PhenologyOut
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroCountUpMetricText
import com.agrovision.agro.ui.components.AgroReveal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class SgiPointKind { HISTORY, TODAY, FORECAST }

private data class SgiBarPoint(
    val date: String,
    val label: String,
    val fullLabel: String,
    val sgi: Float,
    val infectionPct: Double,
    val tempC: Double,
    val humidityPct: Double,
    val wetHours: Double,
    val riskLevel: String,
    val kind: SgiPointKind,
)

private val HistorySageBar = Color(0xFFAEC396)
private val TodayOliveBar = Color(0xFF526D3D)
private val ForecastAmberBar = Color(0xFFC47F3E)
private val HighRiskRustBar = Color(0xFF934036)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutonomousSporulationModelCard(
    daily: DailyPredictionOut,
    isSyncing: Boolean,
    onSyncLive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code
    val cur = daily.currentPrediction
    val ph = daily.phenology
    val syncTimeLabel = remember(daily.lastUpdatedIso) { formatSyncTime(daily.lastUpdatedIso) }

    val urgencyText = when (cur.riskLevel.lowercase()) {
        "high", "critical" -> agroTr(lang, "High Pathogen Urgency", "उच्च रोग जोखिम", "ਉੱਚ ਬਿਮਾਰੀ ਖ਼ਤਰਾ")
        "moderate", "medium" -> agroTr(lang, "Moderate Pathogen Urgency", "मध्यम रोग जोखिम", "ਦਰਮਿਆਨਾ ਬਿਮਾਰੀ ਖ਼ਤਰਾ")
        else -> agroTr(lang, "Low Pathogen Urgency", "कम रोग जोखिम", "ਘੱਟ ਬਿਮਾਰੀ ਖ਼ਤਰਾ")
    }
    val (urgencyBg, urgencyFg, urgencyBorder) = when (cur.riskLevel.lowercase()) {
        "high", "critical" -> Triple(colors.statusDangerBg, colors.statusDangerText, colors.statusDangerBorder)
        "moderate", "medium" -> Triple(colors.statusWarnBg, colors.statusWarnText, colors.statusWarnBorder)
        else -> Triple(colors.statusGoodBg, colors.statusGoodText, colors.statusGoodBorder)
    }

    val barPoints = remember(daily.historySeries, daily.forecast7d, daily.asOfDate) {
        buildSgiTrajectory(daily)
    }
    val todayIdx = remember(barPoints) {
        barPoints.indexOfFirst { it.kind == SgiPointKind.TODAY }.takeIf { it >= 0 } ?: 0
    }
    var selectedBarIdx by remember(barPoints) { mutableIntStateOf(todayIdx) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header + Status pill + Sync Live button
        AgroReveal(index = 0) {
            AgroCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = agroTr(lang, "Autonomous Daily Disease & Sporulation Model", "स्वायत्त दैनिक रोग और बीजाणु मॉडल", "ਆਟੋਮੈਟਿਕ ਰੋਜ਼ਾਨਾ ਬਿਮਾਰੀ ਅਤੇ ਉੱਲੀ ਮਾਡਲ"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = agroTr(lang, "Self-updating epidemiological & thermal prediction engine synced daily from live meteorological feeds.", "लाइव मौसम फ़ीड से रोज़ाना अपडेट होने वाला रोग और तापमान पूर्वानुमान इंजन।", "ਲਾਈਵ ਮੌਸਮ ਡਾਟਾ ਤੋਂ ਰੋਜ਼ਾਨਾ ਅੱਪਡੇਟ ਹੋਣ ਵਾਲਾ ਬਿਮਾਰੀ ਅਤੇ ਤਾਪਮਾਨ ਅਨੁਮਾਨ ਇੰਜਣ।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.statusGoodBg,
                        border = BorderStroke(1.dp, colors.statusGoodBorder),
                    ) {
                        Text(
                            text = "${agroTr(lang, "Auto-Updating EpiGDD Engine", "ऑटो-अपडेटिंग EpiGDD इंजन", "ਆਟੋ-ਅੱਪਡੇਟ EpiGDD ਇੰਜਣ")} • ${daily.asOfDate.ifBlank { agroTr(lang, "Live", "लाइव", "ਲਾਈਵ") }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.oliveDeep,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = onSyncLive,
                        enabled = !isSyncing,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, colors.borderDefault),
                        modifier = Modifier.agroTourTarget("tour_analytics_sync"),
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = colors.oliveDeep,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (syncTimeLabel.isNotBlank()) "${agroTr(lang, "Sync Now", "अभी सिंक करें", "ਹੁਣੇ ਸਿੰਕ ਕਰੋ")} ($syncTimeLabel)" else agroTr(lang, "Sync Now", "अभी सिंक करें", "ਹੁਣੇ ਸਿੰਕ ਕਰੋ"),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }

        // 2x2 KPI Grid
        AgroReveal(index = 1) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SporulationMiniKpiCard(
                        title = agroTr(lang, "Ambient Temperature", "वायु तापमान", "ਤਾਪਮਾਨ"),
                        target = cur.ambientTempC.toFloat(),
                        formatter = { "${"%.1f".format(it)}°C" },
                        subtitle = "${agroTr(lang, "Crop Optimum", "फसल अनुकूल", "ਫ਼ਸਲ ਅਨੁਕੂਲ")}: ${"%.0f".format(cur.cropDiseaseTempOptC ?: 20.0)}°C",
                        modifier = Modifier.weight(1f),
                    )
                    SporulationMiniKpiCard(
                        title = agroTr(lang, "Relative Humidity", "सापेक्ष आर्द्रता", "ਨਮੀ"),
                        target = cur.relativeHumidityPct.toFloat(),
                        formatter = { "${it.roundToInt()}%" },
                        subtitle = "${agroTr(lang, "Dew Point", "ओस बिंदु", "ਤ੍ਰੇਲ")}: ${"%.1f".format(cur.dewPointC)}°C (ΔT ${"%.1f".format(cur.dewPointDepressionC)}°C)",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SporulationMiniKpiCard(
                        title = agroTr(lang, "Leaf Wetness Duration", "पत्ती गीलापन अवधि", "ਪੱਤਾ ਗਿੱਲਾਪਣ ਸਮਾਂ"),
                        target = cur.estimatedWetHours.toFloat(),
                        formatter = { "${"%.0f".format(it)} hrs/24h" },
                        subtitle = "${agroTr(lang, "Soil Moisture", "मिट्टी की नमी", "ਮਿੱਟੀ ਦੀ ਨਮੀ")}: ${"%.1f".format(cur.soilMoisturePct)}%",
                        modifier = Modifier.weight(1f),
                    )
                    SporulationMiniKpiCard(
                        title = agroTr(lang, "Thermal Accumulation (GDD)", "तापीय संचय (GDD)", "ਤਾਪਮਾਨ ਇਕੱਠਾ (GDD)"),
                        target = ph.gddToday.toFloat(),
                        formatter = { "+${"%.1f".format(it)} °C·d" },
                        subtitle = "${agroTr(lang, "Day", "दिन", "ਦਿਨ")} ${ph.daysElapsed}/${ph.totalDays} (${"%.1f".format(ph.gddCumulative)} °C·d)",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Predicted Sporulation Growth Index (SGI) Summary Card
        AgroReveal(index = 2) {
            AgroCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = agroTr(lang, "Predicted Sporulation Growth Index (SGI)", "अनुमानित बीजाणु वृद्धि सूचकांक (SGI)", "ਅਨੁਮਾਨਿਤ ਉੱਲੀ ਵਾਧਾ ਸੂਚਕ ਅੰਕ (SGI)"),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textMuted,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        AgroCountUpMetricText(
                            targetValue = cur.sporulationIndex.toFloat(),
                            formatter = { "%.1f".format(it) },
                            style = AgroMonoMetricStyle.copy(
                                fontSize = 34.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = colors.textPrimary,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "/ 10.0",
                            style = AgroMonoMetricStyle.copy(fontSize = 15.sp),
                            color = colors.textMuted,
                            modifier = Modifier.padding(bottom = 5.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = urgencyBg,
                        border = BorderStroke(1.dp, urgencyBorder),
                    ) {
                        Text(
                            text = "${agroTr(lang, "Infection Probability", "संक्रमण संभावना", "ਲਾਗ ਦੀ ਸੰਭਾਵਨਾ")}: ${"%.1f".format(cur.infectionProbabilityPct)}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = urgencyFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${agroTr(lang, "Target Crop Pathogen", "लक्षित फसल रोगज़नक़", "ਮੁੱਖ ਫ਼ਸਲ ਬਿਮਾਰੀ")}: ${cur.dominantPathogen.ifBlank { agroTr(lang, "Foliar fungal watch", "पत्ती फफूंद निगरानी", "ਪੱਤਾ ਉੱਲੀ ਨਿਗਰਾਨੀ") }}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                )
                if (cur.daysToSymptoms.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${agroTr(lang, "Status", "स्थिति", "ਸਥਿਤੀ")}: ${cur.daysToSymptoms}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = colors.borderSubtle,
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = urgencyBg,
                    border = BorderStroke(1.dp, urgencyBorder),
                ) {
                    Text(
                        text = urgencyText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = urgencyFg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = cur.recommendedAction,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Model: ${daily.modelVersion.ifBlank { "AGROVISION-EpiGDD-v2.4" }} • Store: daily_predictions.json",
                    style = AgroMonoMetricStyle.copy(fontSize = 11.sp),
                    color = colors.textMuted,
                )
            }
        }

        // Tracked Multi-Day History & 7-Day SGI Trajectory Bar Chart
        if (barPoints.isNotEmpty()) {
            AgroReveal(index = 3) {
                AgroCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = agroTr(lang, "Tracked Multi-Day History & 7-Day SGI Trajectory", "पिछले दिन और 7-दिन SGI ग्राफ़", "ਪਿਛਲੇ ਦਿਨ ਅਤੇ 7-ਦਿਨ SGI ਗ੍ਰਾਫ਼"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        LegendDotItem(color = HistorySageBar, label = agroTr(lang, "Tracked History", "पिछला डेटा", "ਪਿਛਲਾ ਡਾਟਾ"))
                        LegendDotItem(color = TodayOliveBar, label = agroTr(lang, "Today Live", "आज लाइव", "ਅੱਜ ਲਾਈਵ"))
                        LegendDotItem(color = ForecastAmberBar, label = agroTr(lang, "Forward Forecast", "आगामी पूर्वानुमान", "ਅਗਲੀ ਭਵਿੱਖਬਾਣੀ"))
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val maxSgi = (barPoints.maxOfOrNull { it.sgi } ?: 8f).coerceAtLeast(8f)
                    var revealed by remember(barPoints) { mutableStateOf(false) }
                    LaunchedEffect(barPoints) { revealed = true }
                    val animFraction by animateFloatAsState(
                        targetValue = if (revealed) 1f else 0f,
                        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                        label = "sgi_bar_reveal",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        barPoints.forEachIndexed { idx, pt ->
                            val isSelected = idx == selectedBarIdx
                            val barColor = when {
                                pt.sgi >= 7.5f || pt.riskLevel.equals("High", ignoreCase = true) -> HighRiskRustBar
                                pt.kind == SgiPointKind.TODAY -> TodayOliveBar
                                pt.kind == SgiPointKind.HISTORY -> HistorySageBar
                                else -> ForecastAmberBar
                            }
                            val heightDp = (18f + (pt.sgi / maxSgi).coerceIn(0f, 1f) * 98f) * animFraction

                            Column(
                                modifier = Modifier
                                    .width(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) colors.sage.copy(alpha = 0.25f) else Color.Transparent,
                                    )
                                    .clickable { selectedBarIdx = idx }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                Text(
                                    text = "%.1f".format(pt.sgi),
                                    style = AgroMonoMetricStyle.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected || pt.kind == SgiPointKind.TODAY) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Medium
                                        },
                                    ),
                                    color = if (barColor == HighRiskRustBar) HighRiskRustBar else colors.textPrimary,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .height(118.dp)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(heightDp.dp)
                                            .clip(
                                                RoundedCornerShape(
                                                    topStart = 6.dp,
                                                    topEnd = 6.dp,
                                                    bottomStart = 2.dp,
                                                    bottomEnd = 2.dp,
                                                ),
                                            )
                                            .background(barColor),
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = pt.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (pt.kind == SgiPointKind.TODAY || isSelected) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        },
                                    ),
                                    color = if (pt.kind == SgiPointKind.TODAY) AgroOliveDark else colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip,
                                )
                            }
                        }
                    }

                    val active = barPoints.getOrElse(selectedBarIdx) { barPoints.first() }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = colors.statusInfoBg,
                        border = BorderStroke(1.dp, colors.borderDefault),
                    ) {
                        Text(
                            text = "${active.fullLabel} • SGI ${"%.1f".format(active.sgi)} • Inf ${"%.1f".format(active.infectionPct)}% • ${"%.1f".format(active.tempC)}°C • ${"%.0f".format(active.humidityPct)}% RH • ${active.riskLevel}",
                            style = AgroMonoMetricStyle.copy(fontSize = 11.sp),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SporulationMiniKpiCard(
    title: String,
    target: Float,
    formatter: (Float) -> String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val colors = AgroThemeTokens.colors
    AgroCard(modifier = modifier, warmBackground = true) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        AgroCountUpMetricText(
            targetValue = target,
            formatter = formatter,
            style = AgroMonoMetricStyle.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
            ),
            color = colors.textPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LegendDotItem(color: Color, label: String) {
    val colors = AgroThemeTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
    }
}

private fun shortenBarLabel(dayLabel: String, fallbackDate: String, isToday: Boolean): String {
    if (isToday) return "Today"
    val parts = dayLabel.trim().split(" ").filter { it.isNotBlank() }
    if (parts.size >= 2) return "${parts[0]} ${parts[1]}"
    return if (fallbackDate.length >= 10) fallbackDate.takeLast(5) else dayLabel
}

private fun buildSgiTrajectory(daily: DailyPredictionOut): List<SgiBarPoint> {
    val todayDate = daily.asOfDate.ifBlank { daily.forecast7d.firstOrNull { it.isToday }?.date.orEmpty() }
    val forecastDates = daily.forecast7d.map { it.date }.toSet()

    val history = daily.historySeries
        .filter { it.date != todayDate && !forecastDates.contains(it.date) }
        .takeLast(4)
        .map { h ->
            SgiBarPoint(
                date = h.date,
                label = shortenBarLabel(h.dayLabel, h.date, isToday = false),
                fullLabel = h.dayLabel.ifBlank { h.date },
                sgi = h.sgi.toFloat().coerceAtLeast(0f),
                infectionPct = h.infectionProbabilityPct,
                tempC = h.tempC,
                humidityPct = h.humidityPct,
                wetHours = h.wetHours,
                riskLevel = h.riskLevel,
                kind = SgiPointKind.HISTORY,
            )
        }

    val forecast = daily.forecast7d.mapIndexed { idx, f ->
        val isToday = f.isToday || f.date == todayDate || (idx == 0 && todayDate.isBlank())
        SgiBarPoint(
            date = f.date,
            label = shortenBarLabel(f.dayLabel, f.date, isToday = isToday),
            fullLabel = if (isToday) "Today (${f.date})" else f.dayLabel.ifBlank { f.date },
            sgi = f.predictedSgi.toFloat().coerceAtLeast(0f),
            infectionPct = f.infectionProbabilityPct,
            tempC = if (isToday && daily.currentPrediction.ambientTempC > 0) daily.currentPrediction.ambientTempC else f.tempMeanC,
            humidityPct = if (isToday && daily.currentPrediction.relativeHumidityPct > 0) daily.currentPrediction.relativeHumidityPct else f.humidityMeanPct,
            wetHours = if (isToday) daily.currentPrediction.estimatedWetHours else f.predictedWetHours,
            riskLevel = f.riskLevel,
            kind = if (isToday) SgiPointKind.TODAY else SgiPointKind.FORECAST,
        )
    }

    return history + forecast
}

private fun formatSyncTime(iso: String): String {
    if (iso.isBlank()) return ""
    return runCatching {
        val instant = Instant.parse(iso)
        val localTime = instant.atZone(ZoneId.systemDefault()).toLocalTime()
        localTime.format(DateTimeFormatter.ofPattern("hh:mm a"))
    }.getOrDefault("")
}

@Preview(name = "Autonomous Sporulation Model")
@Composable
private fun AutonomousSporulationModelPreview() {
    AgroTheme(darkTheme = false) {
        AutonomousSporulationModelCard(
            daily = DailyPredictionOut(
                crop = "Wheat",
                asOfDate = "2026-12-19",
                lastUpdatedIso = "2026-12-19T04:20:00Z",
                modelVersion = "AGROVISION-EpiGDD-v2.4",
                live = true,
                currentPrediction = CurrentDailyPrediction(
                    ambientTempC = 18.6,
                    relativeHumidityPct = 59.0,
                    soilMoisturePct = 41.8,
                    estimatedWetHours = 2.0,
                    dewPointC = 10.4,
                    dewPointDepressionC = 8.2,
                    sporulationIndex = 1.6,
                    infectionProbabilityPct = 7.3,
                    riskLevel = "Low",
                    dominantPathogen = "Leaf Rust (Puccinia triticina)",
                    daysToSymptoms = "Low germination kinetic rate under current microclimate",
                    recommendedAction = "Maintain normal irrigation schedule & routine scouting every 3 days.",
                    cropDiseaseTempOptC = 20.0,
                ),
                phenology = PhenologyOut(
                    daysElapsed = 70,
                    totalDays = 120,
                    gddToday = 14.1,
                    gddCumulative = 961.6,
                ),
                historySeries = listOf(
                    HistorySeriesItem(date = "2026-12-15", dayLabel = "Tue 15 Dec", shortDay = "Tue", tempC = 16.7, humidityPct = 59.3, sgi = 1.8, infectionProbabilityPct = 8.6, riskLevel = "Low"),
                    HistorySeriesItem(date = "2026-12-16", dayLabel = "Wed 16 Dec", shortDay = "Wed", tempC = 16.4, humidityPct = 70.6, sgi = 2.8, infectionProbabilityPct = 16.4, riskLevel = "Low"),
                    HistorySeriesItem(date = "2026-12-17", dayLabel = "Thu 17 Dec", shortDay = "Thu", tempC = 16.5, humidityPct = 76.1, sgi = 1.9, infectionProbabilityPct = 8.8, riskLevel = "Low"),
                    HistorySeriesItem(date = "2026-12-18", dayLabel = "Fri 18 Dec", shortDay = "Fri", tempC = 17.0, humidityPct = 62.0, sgi = 1.1, infectionProbabilityPct = 5.2, riskLevel = "Low"),
                ),
                forecast7d = listOf(
                    Forecast7dItem(date = "2026-12-19", dayLabel = "Today", isToday = true, tempMaxC = 22.0, tempMinC = 12.0, tempMeanC = 18.6, humidityMeanPct = 59.0, windMaxKmh = 4.3, predictedWetHours = 2.0, predictedSgi = 1.6, infectionProbabilityPct = 7.3, riskLevel = "Low"),
                    Forecast7dItem(date = "2026-12-20", dayLabel = "Sun 20 Dec", isToday = false, tempMaxC = 22.0, tempMinC = 12.0, tempMeanC = 17.2, humidityMeanPct = 62.0, windMaxKmh = 5.0, predictedWetHours = 1.5, predictedSgi = 1.2, infectionProbabilityPct = 5.8, riskLevel = "Low"),
                    Forecast7dItem(date = "2026-12-21", dayLabel = "Mon 21 Dec", isToday = false, tempMaxC = 23.0, tempMinC = 12.5, tempMeanC = 17.8, humidityMeanPct = 68.0, windMaxKmh = 5.5, predictedWetHours = 3.0, predictedSgi = 3.5, infectionProbabilityPct = 29.0, riskLevel = "Moderate"),
                    Forecast7dItem(date = "2026-12-22", dayLabel = "Tue 22 Dec", isToday = false, tempMaxC = 24.0, tempMinC = 12.5, tempMeanC = 18.2, humidityMeanPct = 72.0, windMaxKmh = 6.9, predictedWetHours = 4.1, predictedSgi = 5.1, infectionProbabilityPct = 49.3, riskLevel = "Moderate"),
                    Forecast7dItem(date = "2026-12-23", dayLabel = "Wed 23 Dec", isToday = false, tempMaxC = 24.9, tempMinC = 13.2, tempMeanC = 19.0, humidityMeanPct = 73.0, windMaxKmh = 3.8, predictedWetHours = 4.3, predictedSgi = 6.0, infectionProbabilityPct = 64.8, riskLevel = "Moderate"),
                    Forecast7dItem(date = "2026-12-24", dayLabel = "Thu 24 Dec", isToday = false, tempMaxC = 25.8, tempMinC = 12.9, tempMeanC = 19.4, humidityMeanPct = 74.0, windMaxKmh = 7.4, predictedWetHours = 4.6, predictedSgi = 6.7, infectionProbabilityPct = 75.5, riskLevel = "Moderate"),
                    Forecast7dItem(date = "2026-12-25", dayLabel = "Fri 25 Dec", isToday = false, tempMaxC = 25.4, tempMinC = 14.2, tempMeanC = 19.8, humidityMeanPct = 77.0, windMaxKmh = 6.7, predictedWetHours = 5.3, predictedSgi = 8.0, infectionProbabilityPct = 88.8, riskLevel = "High"),
                ),
            ),
            isSyncing = false,
            onSyncLive = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
