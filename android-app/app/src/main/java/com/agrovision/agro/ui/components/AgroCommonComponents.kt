package com.agrovision.agro.ui.components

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.agrovision.agro.BuildConfig
import com.agrovision.agro.R
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroOliveDark
import com.agrovision.agro.core.theme.AgroOliveDeep
import com.agrovision.agro.core.theme.AgroThemeTokens

@Composable
fun AgroCard(
    modifier: Modifier = Modifier,
    warmBackground: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AgroThemeTokens.colors
    val bg = if (warmBackground) colors.cardWarm else MaterialTheme.colorScheme.surface
    val interactionSource = remember { MutableInteractionSource() }
    val cardModifier = if (onClick != null) {
        modifier
            .agroSpringPress(interactionSource = interactionSource)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
            )
    } else {
        modifier
    }

    Surface(
        modifier = if (warmBackground) cardModifier.agroSpotlightGlow() else cardModifier,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, colors.borderDefault),
        tonalElevation = 0.dp,
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun AgroHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AgroThemeTokens.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AgroOliveDeep, AgroOliveDark, Color(0xFF8C6B4B)),
                )
            )
            .agroHeroSheen()
            .border(1.dp, colors.borderStrong.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            .padding(18.dp),
    ) {
        Column(content = content)
    }
}

@Composable
fun AgroStatusBadge(
    text: String,
    level: String,
    modifier: Modifier = Modifier,
) {
    val colors = AgroThemeTokens.colors
    val normalized = level.lowercase()
    val (bg, fg, border) = when {
        normalized.contains("high") || normalized.contains("critical") || normalized.contains("danger") ->
            Triple(colors.statusDangerBg, colors.statusDangerText, colors.statusDangerBorder)
        normalized.contains("mod") || normalized.contains("warn") || normalized.contains("medium") ->
            Triple(colors.statusWarnBg, colors.statusWarnText, colors.statusWarnBorder)
        else ->
            Triple(colors.statusGoodBg, colors.statusGoodText, colors.statusGoodBorder)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun AgroProvenanceTag(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = AgroThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = colors.statusInfoBg,
        border = BorderStroke(1.dp, colors.statusInfoBorder),
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.statusInfoText,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun AgroCircularGauge(
    progress: Float,
    centerText: String,
    subLabel: String,
    ringColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 78.dp,
) {
    val colors = AgroThemeTokens.colors
    val trackColor = colors.borderSubtle
    val clamped = progress.coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "gauge_sweep",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke,
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedSweep,
                    useCenter = false,
                    style = stroke,
                )
            }
            Text(
                text = centerText,
                style = AgroMonoMetricStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subLabel,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun LanguageSwitcherChips(
    selectedCode: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AgroThemeTokens.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppLanguage.entries.forEach { lang ->
            val selected = lang.code == selectedCode
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelectLanguage(lang) },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else colors.borderDefault,
                ),
            ) {
                Text(
                    text = lang.nativeName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
fun ServerConnectionCard(
    currentBaseUrl: String,
    onUpdateBaseUrl: (String) -> Unit,
    onTestHealth: () -> Unit,
    healthStatusText: String?,
    modifier: Modifier = Modifier,
) {
    val colors = AgroThemeTokens.colors
    var customInput by remember(currentBaseUrl) { mutableStateOf(currentBaseUrl) }

    AgroCard(modifier = modifier.fillMaxWidth(), warmBackground = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.auth_server_title),
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            if (!healthStatusText.isNullOrBlank()) {
                AgroProvenanceTag(text = healthStatusText)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = currentBaseUrl,
            style = AgroMonoMetricStyle,
            color = colors.oliveDeep,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    customInput = BuildConfig.BASE_URL
                    onUpdateBaseUrl(BuildConfig.BASE_URL)
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Emulator 10.0.2.2", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = {
                    val usbUrl = "http://127.0.0.1:8000/"
                    customInput = usbUrl
                    onUpdateBaseUrl(usbUrl)
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("USB 127.0.0.1", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val lanPresets = BuildConfig.LAN_BASE_URLS
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (lanPresets.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                lanPresets.forEach { preset ->
                    val tag = if (preset.contains("192.168.137.1")) "Hotspot" else "Wi-Fi LAN"
                    OutlinedButton(
                        onClick = {
                            customInput = preset
                            onUpdateBaseUrl(preset)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("$tag ($preset)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = customInput,
                onValueChange = { customInput = it },
                singleLine = true,
                label = { Text("HTTPS Tunnel / Wi-Fi URL") },
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { onUpdateBaseUrl(customInput) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(stringResource(R.string.common_save))
            }
        }
        if (healthStatusText == "OFFLINE") {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Hotspot / Wi-Fi: allow TCP 8000 on Windows Firewall, grant Local Network access on phone, and tap Auto-Detect below.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        TextButton(onClick = onTestHealth) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Auto-Detect Wi-Fi / Hotspot")
        }
    }
}

@Composable
fun AgroErrorBanner(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = AgroThemeTokens.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.statusDangerBg,
        border = BorderStroke(1.dp, colors.statusDangerBorder),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = colors.statusDangerText,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.statusDangerText,
                modifier = Modifier.weight(1f),
            )
            if (onRetry != null) {
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.common_retry), color = colors.statusDangerText)
                }
            }
        }
    }
}

@Composable
fun AgroLoadingState(
    message: String = stringResource(R.string.common_loading),
    modifier: Modifier = Modifier,
) {
    val colors = AgroThemeTokens.colors
    Box(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = AgroThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun PulseDot(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "pulse_dot")
    val pulse by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_dot_alpha",
    )
    Box(
        modifier = modifier.size(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.25f * pulse)),
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
    }
}
