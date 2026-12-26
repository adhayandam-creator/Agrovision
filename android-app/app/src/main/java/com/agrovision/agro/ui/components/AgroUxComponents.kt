package com.agrovision.agro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.data.model.GlobalSearchResponse
import com.agrovision.agro.data.model.NotificationMatrixHelper
import com.agrovision.agro.data.model.SearchHit
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

object AgroTimeFormatter {
    fun formatUtcToLocal(rawIso: String?): String {
        val raw = rawIso?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        return runCatching {
            val normalized = if (raw.endsWith("Z") || raw.contains("+") || raw.drop(10).contains("-")) {
                raw
            } else {
                raw.replace(" ", "T") + "Z"
            }
            val instant = Instant.parse(normalized)
            val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                .withLocale(Locale.getDefault())
                .withZone(ZoneId.systemDefault())
            formatter.format(instant)
        }.getOrDefault(raw)
    }

    fun formatDateOnly(yyyyMmDd: String?): String {
        val raw = yyyyMmDd?.trim()?.take(10).orEmpty()
        if (raw.isEmpty()) return ""
        return runCatching {
            val localDate = LocalDate.parse(raw)
            localDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))
        }.getOrDefault(raw)
    }
}

@Composable
fun AgroPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    isError: Boolean = false,
    errorText: String? = null,
    isNewPassword: Boolean = false,
    enabled: Boolean = true,
) {
    var visible by remember { mutableStateOf(false) }
    val colors = AgroThemeTokens.colors
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            isError = isError || !errorText.isNullOrBlank(),
            label = { Text(label) },
            placeholder = if (placeholder.isNotBlank()) { { Text(placeholder) } } else null,
            leadingIcon = {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                IconButton(
                    onClick = { visible = !visible },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics {
                            stateDescription = if (visible) "Password visible" else "Password hidden"
                        },
                ) {
                    Icon(
                        imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (visible) "Hide $label" else "Show $label",
                    )
                }
            },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentType = if (isNewPassword) ContentType.NewPassword else ContentType.Password
                },
        )
        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.statusDangerText,
            )
        }
    }
}

@Composable
fun AgroInfoTooltip(
    term: String,
    explanation: String,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    IconButton(
        onClick = { open = true },
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
            contentDescription = "Explain $term",
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(term, style = MaterialTheme.typography.titleMedium) },
            text = { Text(explanation, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text("Got it") }
            },
        )
    }
}

@Composable
fun AgroBreadcrumbs(
    items: List<Pair<String, (() -> Unit)?>>,
    modifier: Modifier = Modifier,
) {
    if (items.size <= 1) return
    val colors = AgroThemeTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val root = items.first()
        Text(
            text = root.first,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .defaultMinSize(minHeight = 32.dp)
                .clickable(enabled = root.second != null) { root.second?.invoke() }
                .padding(horizontal = 4.dp, vertical = 4.dp),
        )
        if (items.size > 2) {
            Text("/", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            Text("…", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        }
        val current = items.last()
        Text("/", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        Text(
            text = current.first,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AgroDraftStatusRow(
    statusLabel: String,
    isError: Boolean = false,
    onRetry: (() -> Unit)? = null,
) {
    if (statusLabel.isBlank()) return
    val colors = AgroThemeTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (isError) colors.statusDangerText else MaterialTheme.colorScheme.primary,
        )
        if (isError && onRetry != null) {
            Text(
                text = "Retry",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onRetry),
            )
        }
    }
}

@Composable
fun AgroGlobalSearchDialog(
    onDismiss: () -> Unit,
    onSearch: suspend (String) -> ApiResult<GlobalSearchResponse>,
    onSelectHit: (SearchHit) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var response by remember { mutableStateOf<GlobalSearchResponse?>(null) }
    var retryTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, retryTick) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            response = null
            errorMsg = null
            isLoading = false
            return@LaunchedEffect
        }
        delay(250)
        isLoading = true
        errorMsg = null
        when (val res = onSearch(trimmed)) {
            is ApiResult.Success -> {
                response = res.data
                isLoading = false
            }
            is ApiResult.Error -> {
                errorMsg = res.message
                isLoading = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Global Search", style = MaterialTheme.typography.titleMedium)
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close search")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search parcels, scans, or 104 crops…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 340.dp)) {
                    when {
                        query.isBlank() -> {
                            Text(
                                text = "Search across your farm parcels, diagnostic history, and 104 crops.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        isLoading -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Searching…", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        !errorMsg.isNullOrBlank() -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AgroErrorBanner(message = errorMsg ?: "Search failed")
                                OutlinedButton(onClick = { retryTick++ }) { Text("Retry") }
                            }
                        }
                        response != null && response!!.total == 0 -> {
                            Text(
                                text = "No matching parcels, scans, or crop protocols found.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        response != null -> {
                            val g = response!!.groups
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (g.parcels.isNotEmpty()) {
                                    item { Text("My Farm Parcels", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                                    items(g.parcels) { hit -> SearchHitRow(hit) { onSelectHit(hit); onDismiss() } }
                                }
                                if (g.reports.isNotEmpty()) {
                                    item { Text("Diagnostic Scans", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                                    items(g.reports) { hit -> SearchHitRow(hit) { onSelectHit(hit); onDismiss() } }
                                }
                                if (g.crops.isNotEmpty()) {
                                    item { Text("104 Crops Guide", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                                    items(g.crops) { hit -> SearchHitRow(hit) { onSelectHit(hit); onDismiss() } }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun SearchHitRow(hit: SearchHit, onClick: () -> Unit) {
    val colors = AgroThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.cardWarm,
        border = BorderStroke(1.dp, colors.borderDefault),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(hit.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            if (hit.subtitle.isNotBlank()) {
                Text(hit.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
        }
    }
}

@Composable
fun AgroOnboardingTourDialog(
    onSkip: () -> Unit,
    onComplete: () -> Unit,
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val steps = remember {
        listOf(
            "1. Live Parcel Telemetry" to "Track root-zone soil moisture, phenology day progress, NDVI health, and Open-Meteo spray windows for every parcel.",
            "2. Vision AI Diagnosis Lab" to "Capture or upload specimen photos for 54-class disease and pest detection combined with soil-climate risk modeling.",
            "3. Real-Time Alerts & Channels" to "Customize Diagnosis, Weather/Spray, and System alerts across In-App, Push, and Email while keeping Security Alerts locked ON.",
            "4. Global Search & Dark Theme" to "Search parcels, reports, and 104 crops from the top bar and switch Light, Dark, or System themes anytime in Profile.",
        )
    }
    val cur = steps[stepIndex]
    AlertDialog(
        onDismissRequest = onSkip,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Step ${stepIndex + 1} of ${steps.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = onSkip) { Text("Skip") }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(cur.first, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(cur.second, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (stepIndex < steps.lastIndex) stepIndex++ else onComplete()
                },
            ) {
                Text(if (stepIndex < steps.lastIndex) "Next" else "Finish Tour")
            }
        },
        dismissButton = {
            if (stepIndex > 0) {
                TextButton(onClick = { stepIndex-- }) { Text("Back") }
            }
        },
    )
}

@Composable
fun AgroNotificationMatrixSection(
    matrix: Map<String, Map<String, Boolean>>,
    isSaving: Boolean,
    onToggle: (typeKey: String, channelKey: String, nextValue: Boolean) -> Unit,
) {
    val colors = AgroThemeTokens.colors
    val labels = mapOf(
        "diagnosis" to "Crop Diagnosis Reports",
        "weather_spray" to "Weather & Spray Windows",
        "system_updates" to "Agronomic & App Updates",
        "security_alerts" to "Account & Security Alerts (Always On)",
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Notification Channels by Alert Type",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
            text = "Security alerts remain locked on across all channels.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
        )
        NotificationMatrixHelper.TYPES.forEach { ntype ->
            val locked = ntype == "security_alerts"
            val rowMap = if (locked) NotificationMatrixHelper.CHANNELS.associateWith { true } else matrix[ntype].orEmpty()
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(labels[ntype] ?: ntype, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NotificationMatrixHelper.CHANNELS.forEach { ch ->
                        val checked = rowMap[ch] ?: false
                        val chLabel = when (ch) {
                            "in_app" -> "In-App"
                            "push" -> "Push/WA"
                            else -> "Email"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.semantics {
                                contentDescription = "${labels[ntype]} via $chLabel"
                            },
                        ) {
                            Text(chLabel, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Switch(
                                checked = checked,
                                enabled = !locked && !isSaving,
                                onCheckedChange = { next -> onToggle(ntype, ch, next) },
                            )
                        }
                    }
                }
                HorizontalDivider(color = colors.borderDefault)
            }
        }
    }
}
