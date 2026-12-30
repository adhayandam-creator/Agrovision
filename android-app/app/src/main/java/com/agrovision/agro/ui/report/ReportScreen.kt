package com.agrovision.agro.ui.report

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.agrovision.agro.R
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.theme.AgroEarth
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroOlive
import com.agrovision.agro.core.theme.AgroTheme
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.data.model.AdvisoryOut
import com.agrovision.agro.data.model.DiagnosisReportOut
import com.agrovision.agro.data.model.PredictionOut
import com.agrovision.agro.data.model.RiskAssessmentOut
import com.agrovision.agro.data.model.TelemetryItem
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroCircularGauge
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroHeroCard
import com.agrovision.agro.ui.components.AgroLoadingState
import com.agrovision.agro.ui.components.AgroReveal
import com.agrovision.agro.ui.components.AgroSplitWordText
import com.agrovision.agro.ui.components.AgroStatusBadge
import com.agrovision.agro.ui.components.SectionHeader
import com.agrovision.agro.ui.components.agroTr

@Composable
fun ReportDetailScreen(
    onBack: () -> Unit,
    viewModel: ReportViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlayingAudio.collectAsStateWithLifecycle()

    ReportDetailContent(
        state = state,
        isPlaying = isPlaying,
        resolveImageUrl = viewModel::resolveImageUrl,
        onBack = onBack,
        onRetry = viewModel::load,
        onToggleAudio = viewModel::togglePlayAdvisory,
        onSubmitFeedback = viewModel::submitFeedback,
        onSmsPhoneChange = viewModel::onSmsPhoneChange,
        onResendSms = viewModel::resendSms,
    )
}

@Composable
fun ReportDetailContent(
    state: ReportUiState,
    isPlaying: Boolean,
    resolveImageUrl: (String?) -> String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleAudio: () -> Unit,
    onSubmitFeedback: (String) -> Unit,
    onSmsPhoneChange: (String) -> Unit,
    onResendSms: () -> Unit,
) {
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = stringResource(R.string.report_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
            }
        }

        if (state.isLoading) {
            item { AgroLoadingState() }
        }

        state.errorMessage?.let { err ->
            item { AgroErrorBanner(message = err, onRetry = onRetry) }
        }

        state.report?.let { report ->
            item {
                AgroReveal(index = 0) {
                    AgroHeroCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AgroSplitWordText(
                                    text = report.prediction.conditionDisplayName.ifBlank { report.prediction.primaryCondition },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Text(
                                    text = "${report.cropType} • ${report.cropStage}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                AgroStatusBadge(
                                    text = report.prediction.severity,
                                    level = report.prediction.severity,
                                )
                                report.prediction.leafLesionPct?.let { pct ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${agroTr(lang, "Leaf Area", "प्रभावित पत्ती क्षेत्र", "ਪੱਤੇ ਦਾ ਪ੍ਰਭਾਵਿਤ ਹਿੱਸਾ")}: ${"%.1f".format(pct)}%",
                                        style = AgroMonoMetricStyle,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onToggleAudio,
                            colors = ButtonDefaults.buttonColors(containerColor = AgroOlive),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = null,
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

            if (report.prediction.isOodSuspect || report.prediction.qualityWarnings.isNotEmpty() || report.prediction.needsDifferential) {
                item {
                    AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                        if (report.prediction.isOodSuspect || report.prediction.qualityWarnings.isNotEmpty()) {
                            Text(
                                text = if (report.prediction.isOodSuspect) {
                                    agroTr(
                                        lang,
                                        "Safety Guard: Photo looks unclear or non-agricultural — please retake a closer leaf photo before spraying.",
                                        "सुरक्षा चेतावनी: फ़ोटो अस्पष्ट या गैर-कृषि लगती है — छिड़काव से पहले पत्ती की साफ़ और पास से फ़ोटो लें।",
                                        "ਸੁਰੱਖਿਆ ਚੇਤਾਵਨੀ: ਫੋਟੋ ਅਸਪਸ਼ਟ ਜਾਪਦੀ ਹੈ — ਸਪਰੇਅ ਤੋਂ ਪਹਿਲਾਂ ਪੱਤੇ ਦੀ ਨੇੜਿਓਂ ਸਾਫ਼ ਫੋਟੋ ਲਓ।",
                                    )
                                } else {
                                    "${agroTr(lang, "Photo Quality Notice", "फ़ोटो गुणवत्ता सूचना", "ਫੋਟੋ ਗੁਣਵੱਤਾ ਸੂਚਨਾ")}: ${
                                        report.prediction.qualityWarnings.joinToString(", ") { it.replace('_', ' ') }
                                    }"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.statusWarnText,
                            )
                        }
                        if (report.prediction.needsDifferential && report.prediction.topCandidates.size > 1) {
                            if (report.prediction.isOodSuspect || report.prediction.qualityWarnings.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            Text(
                                text = agroTr(lang, "Differential Diagnosis (Top Candidates)", "संभावित रोग तुलना (शीर्ष विकल्प)", "ਸੰਭਾਵਿਤ ਬਿਮਾਰੀਆਂ (ਮੁੱਖ ਵਿਕਲਪ)"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            report.prediction.topCandidates.take(3).forEach { cand ->
                                val label = cand.displayName.ifBlank { cand.condition.replace('_', ' ') }
                                Text(
                                    text = "• $label (${"%.1f".format(cand.confidencePercent)}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            if (report.images.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(report.images) { img ->
                            val fullUrl = resolveImageUrl(img.imageUrl)
                            AsyncImage(
                                model = fullUrl,
                                contentDescription = img.originalFilename ?: "Crop scan",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }
                    }
                }
            }

            item {
                AgroCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        AgroCircularGauge(
                            progress = (report.prediction.confidencePercent / 100.0).toFloat(),
                            centerText = "${"%.0f".format(report.prediction.confidencePercent)}%",
                            subLabel = stringResource(R.string.report_confidence),
                            ringColor = AgroOlive,
                        )
                        AgroCircularGauge(
                            progress = report.riskAssessment.riskScore / 100f,
                            centerText = "${report.riskAssessment.riskScore}",
                            subLabel = stringResource(R.string.report_risk_score),
                            ringColor = AgroEarth,
                        )
                    }
                    if (report.riskAssessment.contributingFactors.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        report.riskAssessment.contributingFactors.forEach { factor ->
                            Text(
                                text = "• $factor",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }

            item {
                AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                    SectionHeader(title = stringResource(R.string.report_immediate))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = report.advisory.immediateAction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${stringResource(R.string.report_phi)}: ${report.advisory.harvestSafetyIntervalDays} days",
                        style = AgroMonoMetricStyle,
                        color = colors.statusWarnText,
                    )
                    report.advisory.sprayTimingWindow?.let { win ->
                        Text(
                            text = "${stringResource(R.string.dash_spray_window)}: $win",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            // Side-by-side Organic vs Chemical protocol cards
            val hasOrganic = !report.advisory.organicTreatment.isNullOrBlank()
            val hasChemical = !report.advisory.chemicalTreatment.isNullOrBlank()
            if (hasOrganic || hasChemical) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AgroCard(
                            modifier = Modifier.weight(1f),
                            warmBackground = false,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Eco,
                                    contentDescription = null,
                                    tint = colors.oliveDeep,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.report_organic),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.oliveDeep,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = report.advisory.organicTreatment.orEmpty().ifBlank {
                                    "Follow cultural sanitation and balanced organic mulch."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        AgroCard(
                            modifier = Modifier.weight(1f),
                            warmBackground = true,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Science,
                                    contentDescription = null,
                                    tint = colors.earthDark,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.report_chemical),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.earthDark,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = report.advisory.chemicalTreatment.orEmpty().ifBlank {
                                    "No synthetic fungicide required at current threshold."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                            report.advisory.dosageAndApplication?.takeIf { it.isNotBlank() }?.let { dosage ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = dosage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }
                }
            }

            // NPK / pH / Moisture comparison bars
            val comparisonRows = buildTelemetryComparisonRows(report.riskAssessment)
            if (comparisonRows.isNotEmpty()) {
                item {
                    SectionHeader(title = stringResource(R.string.report_telemetry))
                }
                items(comparisonRows) { item ->
                    TelemetryComparisonBarCard(item = item)
                }
            }

            item {
                AgroCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.report_feedback_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val fbYesSelected = state.feedbackSubmitted.equals("Yes", ignoreCase = true)
                        val fbPartSelected = state.feedbackSubmitted.equals("Partially", ignoreCase = true)
                        val fbNoSelected = state.feedbackSubmitted.equals("No", ignoreCase = true)
                        OutlinedButton(
                            onClick = { onSubmitFeedback("Yes") },
                            modifier = Modifier.weight(1f),
                            colors = if (fbYesSelected) {
                                ButtonDefaults.outlinedButtonColors(containerColor = colors.statusGoodBg)
                            } else {
                                ButtonDefaults.outlinedButtonColors()
                            },
                        ) { Text(stringResource(R.string.report_fb_yes)) }
                        OutlinedButton(
                            onClick = { onSubmitFeedback("Partially") },
                            modifier = Modifier.weight(1f),
                            colors = if (fbPartSelected) {
                                ButtonDefaults.outlinedButtonColors(containerColor = colors.statusGoodBg)
                            } else {
                                ButtonDefaults.outlinedButtonColors()
                            },
                        ) { Text(stringResource(R.string.report_fb_partial)) }
                        OutlinedButton(
                            onClick = { onSubmitFeedback("No") },
                            modifier = Modifier.weight(1f),
                            colors = if (fbNoSelected) {
                                ButtonDefaults.outlinedButtonColors(containerColor = colors.statusGoodBg)
                            } else {
                                ButtonDefaults.outlinedButtonColors()
                            },
                        ) { Text(stringResource(R.string.report_fb_no)) }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = state.phoneForSms,
                            onValueChange = onSmsPhoneChange,
                            label = { Text(agroTr(lang, "SMS Mobile", "SMS मोबाइल", "SMS ਮੋਬਾਈਲ")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = onResendSms) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.report_resend_sms))
                        }
                    }

                    state.statusNotice?.let { notice ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = notice, style = MaterialTheme.typography.bodySmall, color = colors.oliveDeep)
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryComparisonBarCard(item: TelemetryItem) {
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code
    val target = item.recommendedValue.takeIf { it > 0.0 } ?: 1.0
    val currentRatio = (item.currentValue / (target * 1.4)).toFloat().coerceIn(0.04f, 1f)
    val idealMarkerRatio = (target / (target * 1.4)).toFloat().coerceIn(0.05f, 1f)
    val animatedCurrentRatio by animateFloatAsState(
        targetValue = currentRatio,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "report_bar_current",
    )
    val barColor = when (item.statusLevel.lowercase()) {
        "danger", "high", "critical" -> colors.statusDangerText
        "warn", "moderate" -> colors.earth
        else -> AgroOlive
    }

    AgroCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.parameter,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            AgroStatusBadge(text = item.status, level = item.statusLevel)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${agroTr(lang, "Current", "वर्तमान", "ਮੌਜੂਦਾ")}: ${"%.1f".format(item.currentValue)} ${item.unit}",
                style = AgroMonoMetricStyle,
                color = colors.textPrimary,
            )
            Text(
                text = "${agroTr(lang, "Ideal", "आदर्श", "ਆਦਰਸ਼")}: ${"%.1f".format(item.recommendedValue)} ${item.unit}",
                style = AgroMonoMetricStyle,
                color = colors.oliveDeep,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { animatedCurrentRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = colors.statusGoodBg,
            strokeCap = StrokeCap.Round,
        )
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { idealMarkerRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = colors.oliveDeep.copy(alpha = 0.55f),
            trackColor = colors.subtleSurface,
            strokeCap = StrokeCap.Round,
        )
        if (item.advice.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.advice,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )
        }
    }
}

private fun buildTelemetryComparisonRows(risk: RiskAssessmentOut): List<TelemetryItem> {
    if (risk.telemetryComparison.isNotEmpty()) return risk.telemetryComparison
    val built = mutableListOf<TelemetryItem>()
    if (risk.soilN != null || risk.recommendedN != null) {
        val cur = risk.soilN ?: 0.0
        val rec = risk.recommendedN ?: 120.0
        built += TelemetryItem(
            parameter = "Nitrogen (N)",
            parameterKey = "n",
            currentValue = cur,
            recommendedValue = rec,
            unit = "kg/ha",
            status = if (cur >= rec * 0.85) "Optimal" else "Low",
            statusLevel = if (cur >= rec * 0.85) "good" else "warn",
            advice = "Match split basal and top-dressing Nitrogen to avoid lush disease susceptibility.",
        )
    }
    if (risk.soilP != null || risk.recommendedP != null) {
        val cur = risk.soilP ?: 0.0
        val rec = risk.recommendedP ?: 60.0
        built += TelemetryItem(
            parameter = "Phosphorus (P)",
            parameterKey = "p",
            currentValue = cur,
            recommendedValue = rec,
            unit = "kg/ha",
            status = if (cur >= rec * 0.85) "Optimal" else "Low",
            statusLevel = if (cur >= rec * 0.85) "good" else "warn",
            advice = "Supports root vigor and early establishment.",
        )
    }
    if (risk.soilK != null || risk.recommendedK != null) {
        val cur = risk.soilK ?: 0.0
        val rec = risk.recommendedK ?: 40.0
        built += TelemetryItem(
            parameter = "Potassium (K)",
            parameterKey = "k",
            currentValue = cur,
            recommendedValue = rec,
            unit = "kg/ha",
            status = if (cur >= rec * 0.85) "Optimal" else "Low",
            statusLevel = if (cur >= rec * 0.85) "good" else "warn",
            advice = "Adequate Potassium strengthens cell walls against fungal penetration.",
        )
    }
    if (risk.soilPh != null || risk.recommendedPh != null) {
        val cur = risk.soilPh ?: 6.8
        val rec = risk.recommendedPh ?: 6.8
        built += TelemetryItem(
            parameter = "Soil pH",
            parameterKey = "ph",
            currentValue = cur,
            recommendedValue = rec,
            unit = "pH",
            status = if (kotlin.math.abs(cur - rec) <= 0.7) "Balanced" else "Adjust",
            statusLevel = if (kotlin.math.abs(cur - rec) <= 0.7) "good" else "warn",
            advice = "Keep root zone near neutral pH for optimal micronutrient uptake.",
        )
    }
    if (risk.soilMoisture != null || risk.recommendedMoisture != null) {
        val cur = risk.soilMoisture ?: 45.0
        val rec = risk.recommendedMoisture ?: 55.0
        built += TelemetryItem(
            parameter = "Soil Moisture",
            parameterKey = "moisture",
            currentValue = cur,
            recommendedValue = rec,
            unit = "%",
            status = if (cur <= rec * 1.2) "Optimal" else "Excess",
            statusLevel = if (cur <= rec * 1.2) "good" else "warn",
            advice = "Avoid standing water in active spore pressure windows.",
        )
    }
    return built
}

@Preview(name = "Report Detail Light")
@Composable
private fun ReportDetailPreview() {
    AgroTheme(darkTheme = false) {
        ReportDetailContent(
            state = ReportUiState(
                isLoading = false,
                report = DiagnosisReportOut(
                    reportId = "rep-demo",
                    cropType = "Wheat",
                    cropStage = "Tillering",
                    prediction = PredictionOut(
                        primaryCondition = "wheat_leaf_rust",
                        conditionDisplayName = "Wheat Leaf Rust",
                        confidencePercent = 94.0,
                        severity = "Moderate",
                    ),
                    riskAssessment = RiskAssessmentOut(
                        riskScore = 62,
                        riskLevel = "Moderate",
                        soilN = 95.0,
                        recommendedN = 120.0,
                        soilPh = 6.9,
                        recommendedPh = 6.8,
                        contributingFactors = listOf("High morning leaf wetness", "22C optimal spore germination"),
                    ),
                    advisory = AdvisoryOut(
                        immediateAction = "Isolate symptomatic edge rows and avoid flood irrigation for 48 hours.",
                        organicTreatment = "Neem oil (3 ml/L) + Trichoderma harzianum foliar mist at dawn.",
                        chemicalTreatment = "Propiconazole 25% EC @ 1 ml/L water.",
                        dosageAndApplication = "200 L spray volume per acre.",
                        sprayTimingWindow = "06:00 - 09:00 hrs",
                        harvestSafetyIntervalDays = 14,
                    ),
                ),
                phoneForSms = "9382657200",
            ),
            isPlaying = false,
            resolveImageUrl = { null },
            onBack = {},
            onRetry = {},
            onToggleAudio = {},
            onSubmitFeedback = {},
            onSmsPhoneChange = {},
            onResendSms = {},
        )
    }
}
