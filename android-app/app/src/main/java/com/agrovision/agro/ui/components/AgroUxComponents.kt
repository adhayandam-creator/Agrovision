package com.agrovision.agro.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.i18n.LocalAppLanguage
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

fun agroTr(langCode: String?, en: String, hi: String, pa: String): String =
    when (AppLanguage.fromCode(langCode)) {
        AppLanguage.HI -> hi
        AppLanguage.PA -> pa
        AppLanguage.EN -> en
    }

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
        val lang = LocalAppLanguage.current.code
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(term, style = MaterialTheme.typography.titleMedium) },
            text = { Text(explanation, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { open = false }) {
                    Text(agroTr(lang, "Got it", "समझ गया", "ਸਮਝ ਗਿਆ"))
                }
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
            val lang = LocalAppLanguage.current.code
            Text(
                text = agroTr(lang, "Retry", "पुनः प्रयास", "ਦੁਬਾਰਾ ਕੋਸ਼ਿਸ਼"),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onRetry),
            )
        }
    }
}

@Composable
fun AgroGlobalSearchDialog(
    langCode: String = "en",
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
                Text(
                    agroTr(langCode, "Global Search", "वैश्विक खोज", "ਗਲੋਬਲ ਖੋਜ"),
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = agroTr(langCode, "Close search", "खोज बंद करें", "ਖੋਜ ਬੰਦ ਕਰੋ"))
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(agroTr(langCode, "Search parcels, scans, or planted crops…", "खेत, जांच या बोई फसलें खोजें…", "ਖੇਤ, ਜਾਂਚ ਜਾਂ ਬੀਜੀਆਂ ਫ਼ਸਲਾਂ ਖੋਜੋ…")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 340.dp)) {
                    when {
                        query.isBlank() -> {
                            Text(
                                text = agroTr(langCode, "Search across your farm parcels, diagnostic history, and planted crops.", "अपने खेतों, जांच इतिहास और बोई फसलों में खोजें।", "ਆਪਣੇ ਖੇਤਾਂ, ਜਾਂਚ ਇਤਿਹਾਸ ਅਤੇ ਬੀਜੀਆਂ ਫ਼ਸਲਾਂ ਵਿੱਚ ਖੋਜੋ।"),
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
                                Text(agroTr(langCode, "Searching…", "खोज हो रही है…", "ਖੋਜ ਹੋ ਰਹੀ ਹੈ…"), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        !errorMsg.isNullOrBlank() -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AgroErrorBanner(message = errorMsg ?: agroTr(langCode, "Search failed", "खोज विफल", "ਖੋਜ ਅਸਫਲ"))
                                OutlinedButton(onClick = { retryTick++ }) { Text(agroTr(langCode, "Retry", "पुनः प्रयास", "ਦੁਬਾਰਾ ਕੋਸ਼ਿਸ਼")) }
                            }
                        }
                        response != null && response!!.total == 0 -> {
                            Text(
                                text = agroTr(langCode, "No matching parcels, scans, or planted crop protocols found.", "कोई मिलता हुआ खेत, जांच या बोई फसल नहीं मिली।", "ਕੋਈ ਮੇਲ ਖਾਂਦਾ ਖੇਤ, ਜਾਂਚ ਜਾਂ ਫ਼ਸਲ ਨਹੀਂ ਮਿਲੀ।"),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        response != null -> {
                            val g = response!!.groups
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (g.parcels.isNotEmpty()) {
                                    item { Text(agroTr(langCode, "My Farm Parcels", "मेरे खेत", "ਮੇਰੇ ਖੇਤ"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                                    items(g.parcels) { hit -> SearchHitRow(hit) { onSelectHit(hit); onDismiss() } }
                                }
                                if (g.reports.isNotEmpty()) {
                                    item { Text(agroTr(langCode, "Diagnostic Scans", "रोग जांच रिपोर्ट", "ਜਾਂਚ ਰਿਪੋਰਟਾਂ"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                                    items(g.reports) { hit -> SearchHitRow(hit) { onSelectHit(hit); onDismiss() } }
                                }
                                if (g.crops.isNotEmpty()) {
                                    item { Text(agroTr(langCode, "My Planted Crops", "मेरी बोई गई फसलें", "ਮੇਰੀਆਂ ਬੀਜੀਆਂ ਫ਼ਸਲਾਂ"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                                    items(g.crops) { hit -> SearchHitRow(hit) { onSelectHit(hit); onDismiss() } }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(agroTr(langCode, "Close", "बंद करें", "ਬੰਦ ਕਰੋ")) }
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

data class AgroTourStepSpec(
    val route: String,
    val pageLabelEn: String,
    val pageLabelHi: String,
    val pageLabelPa: String,
    val titleEn: String,
    val titleHi: String,
    val titlePa: String,
    val bodyEn: String,
    val bodyHi: String,
    val bodyPa: String,
    val tapHintEn: String,
    val tapHintHi: String,
    val tapHintPa: String,
    val voiceEn: String,
    val voiceHi: String,
    val voicePa: String,
)

object AgroTourCatalog {
    val steps: List<AgroTourStepSpec> = listOf(
        AgroTourStepSpec(
            route = "dashboard",
            pageLabelEn = "Dashboard · Top Header",
            pageLabelHi = "डैशबोर्ड · शीर्ष पट्टी",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · ਉੱਪਰੀ ਪੱਟੀ",
            titleEn = "1. Language Switcher, Alerts & Profile",
            titleHi = "1. भाषा चुनें, अलर्ट घंटी और प्रोफ़ाइल",
            titlePa = "1. ਭਾਸ਼ਾ ਬਦਲੋ, ਅਲਰਟ ਘੰਟੀ ਅਤੇ ਪ੍ਰੋਫਾਈਲ",
            bodyEn = "Switch smoothly between English, Hindi, and Punjabi without reloading. Tap the Bell icon for WhatsApp/SMS outbreak alerts or your Avatar for Farm Profile.",
            bodyHi = "बिना रीलोड हुए कभी भी अंग्रेज़ी, हिन्दी या पंजाबी चुनें। WhatsApp/SMS अलर्ट के लिए घंटी या प्रोफ़ाइल के लिए अवतार पर टैप करें।",
            bodyPa = "ਬਿਨਾਂ ਰੀਲੋਡ ਕੀਤੇ ਕਦੇ ਵੀ ਅੰਗਰੇਜ਼ੀ, ਹਿੰਦੀ ਜਾਂ ਪੰਜਾਬੀ ਬਦਲੋ। WhatsApp/SMS ਅਲਰਟ ਲਈ ਘੰਟੀ ਜਾਂ ਪ੍ਰੋਫਾਈਲ ਲਈ ਅਵਤਾਰ 'ਤੇ ਟੈਪ ਕਰੋ।",
            tapHintEn = "Tap the EN / हिं / ਪੰ pill at the top-right",
            tapHintHi = "ऊपर दाईं ओर EN / हिं / ਪੰ बटन टैप करें",
            tapHintPa = "ਉੱਪਰ ਸੱਜੇ ਪਾਸੇ EN / हिं / ਪੰ ਬਟਨ ਟੈਪ ਕਰੋ",
            voiceEn = "Welcome to AGROVISION. Use the compact top bar to switch English, Hindi, or Punjabi instantaneously without losing your screen, view alerts, or open your profile.",
            voiceHi = "एग्रोविज़न में आपका स्वागत है। ऊपर की पट्टी से आप बिना स्क्रीन रीलोड किए भाषा बदल सकते हैं, अलर्ट देख सकते हैं या अपनी प्रोफ़ाइल खोल सकते हैं।",
            voicePa = "ਐਗਰੋਵਿਜ਼ਨ ਵਿੱਚ ਤੁਹਾਡਾ ਸਵਾਗਤ ਹੈ। ਉੱਪਰ ਵਾਲੀ ਪੱਟੀ ਤੋਂ ਤੁਸੀਂ ਬਿਨਾਂ ਸਕ੍ਰੀਨ ਰੀਲੋਡ ਕੀਤੇ ਭਾਸ਼ਾ ਬਦਲ ਸਕਦੇ ਹੋ ਅਤੇ ਅਲਰਟ ਵੇਖ ਸਕਦੇ ਹੋ।",
        ),
        AgroTourStepSpec(
            route = "dashboard",
            pageLabelEn = "Dashboard · Global Search",
            pageLabelHi = "डैशबोर्ड · वैश्विक खोज",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · ਗਲੋਬਲ ਖੋਜ",
            titleEn = "2. Instant Global Search",
            titleHi = "2. त्वरित वैश्विक खोज",
            titlePa = "2. ਤੁਰੰਤ ਗਲੋਬਲ ਖੋਜ",
            bodyEn = "Tap the magnifying glass icon to open the search bar and jump straight to your parcels, past leaf diagnosis reports, or your planted crop's protocol.",
            bodyHi = "अपने खेतों, पुरानी पत्तियों की जांच रिपोर्ट और आपकी बोई हुई फसल के प्रोटोकॉल तुरंत खोजने के लिए सर्च आइकन पर टैप करें।",
            bodyPa = "ਆਪਣੇ ਖੇਤਾਂ, ਪੁਰਾਣੀਆਂ ਜਾਂਚ ਰਿਪੋਰਟਾਂ ਅਤੇ ਆਪਣੀ ਬੀਜੀ ਫ਼ਸਲ ਦੇ ਪ੍ਰੋਟोकੋਲ ਲੱਭਣ ਲਈ ਖੋਜ ਆਈਕਨ 'ਤੇ ਟੈਪ ਕਰੋ।",
            tapHintEn = "Tap the Search Magnifier icon beside the language pill",
            tapHintHi = "भाषा बटन के पास खोज लेंस आइकन टैप करें",
            tapHintPa = "ਭਾਸ਼ਾ ਬਟਨ ਦੇ ਕੋਲ ਖੋਜ ਆਈਕਨ ਟੈਪ ਕਰੋ",
            voiceEn = "Tap the search magnifying glass in the top bar anytime to jump straight to any farm parcel, scan report, or your planted crop protocol.",
            voiceHi = "ऊपर दिए खोज आइकन से आप तुरंत अपने किसी भी खेत, रोग रिपोर्ट या बोई गई फसल की जानकारी पर जा सकते हैं।",
            voicePa = "ਉੱਪਰ ਖੋਜ ਆਈਕਨ 'ਤੇ ਟੈਪ ਕਰਕੇ ਤੁਸੀਂ ਤੁਰੰਤ ਆਪਣੇ ਖੇਤ, ਜਾਂਚ ਰਿਪੋਰਟ ਜਾਂ ਬੀਜੀ ਫ਼ਸਲ ਤੱਕ ਪਹੁੰਚ ਸਕਦੇ ਹੋ।",
        ),
        AgroTourStepSpec(
            route = "dashboard",
            pageLabelEn = "Dashboard · SGI Risk",
            pageLabelHi = "डैशबोर्ड · SGI जोखिम",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · SGI ਜੋਖ਼ਮ",
            titleEn = "3. Sporulation SGI Index & Phenology",
            titleHi = "3. SGI रोग सूचकांक और फसल अवस्था",
            titlePa = "3. SGI ਬਿਮਾਰੀ ਸੂਚਕ ਅੰਕ ਅਤੇ ਫ਼ਸਲ ਅਵਸਥਾ",
            bodyEn = "Check Soil Moisture, Canopy Health, Spray Window, and Sporulation SGI (0–10). Tap the SGI (?) icon to keep the disease-risk explanation card open and readable.",
            bodyHi = "मिट्टी की नमी, कैनोपी स्वास्थ्य, छिड़काव विंडो और SGI (0–10) देखें। SGI के (?) आइकन पर टैप करने पर विवरण कार्ड खुला रहता है।",
            bodyPa = "ਮਿੱਟੀ ਦੀ ਨਮੀ, ਕੈਨੋਪੀ ਸਿਹਤ, ਸਪਰੇਅ ਸਮਾਂ ਅਤੇ SGI (0–10) ਵੇਖੋ। SGI ਦੇ (?) ਆਈਕਨ 'ਤੇ ਟੈਪ ਕਰਕੇ ਸਪਸ਼ਟੀਕਰਨ ਕਾਰਡ ਵੇਖੋ।",
            tapHintEn = "Tap the (?) icon inside the Sporulation SGI card",
            tapHintHi = "Sporulation SGI कार्ड के अंदर (?) आइकन टैप करें",
            tapHintPa = "Sporulation SGI ਕਾਰਡ ਵਿੱਚ (?) ਆਈਕਨ ਟੈਪ ਕਰੋ",
            voiceEn = "On your Dashboard, Sporulation SGI scores fungal risk from 0 to 10. Tap its question mark icon anytime to read the risk breakdown.",
            voiceHi = "डैशबोर्ड पर SGI शून्य से दस तक फफूंद संक्रमण का जोखिम बताता है। पूरी जानकारी के लिए (?) आइकन पर टैप करें।",
            voicePa = "ਡੈਸ਼ਬੋਰਡ 'ਤੇ SGI ਜ਼ੀਰੋ ਤੋਂ ਦਸ ਤੱਕ ਉੱਲੀ ਦੇ ਖ਼ਤਰੇ ਨੂੰ ਦਰਸਾਉਂਦਾ ਹੈ। ਵੇਰਵੇ ਲਈ (?) ਆਈਕਨ ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "diagnosis",
            pageLabelEn = "Diagnosis Lab",
            pageLabelHi = "निदान लैब",
            pageLabelPa = "ਜਾਂਚ ਲੈਬ",
            titleEn = "4. Vision AI Crop Diagnosis Lab",
            titleHi = "4. विज़न AI फसल रोग जांच लैब",
            titlePa = "4. ਵਿਜ਼ਨ AI ਫ਼ਸਲ ਬਿਮਾਰੀ ਜਾਂਚ ਲੈਬ",
            bodyEn = "New farmers start here! Take a clear leaf photo with the camera or pick an image, optionally tick visible symptoms, and run Vision AI for confidence %, treatment dose, and PDF export.",
            bodyHi = "नए किसान यहाँ से शुरू करें! कैमरे से पत्ती की साफ़ फ़ोटो लें या इमेज चुनें, लक्षण चुनें और AI से सटीक रोग पहचान व उपचार मात्रा पाएं।",
            bodyPa = "ਨਵੇਂ ਕਿਸਾਨ ਇੱਥੋਂ ਸ਼ੁਰੂ ਕਰਨ! ਕੈਮਰੇ ਨਾਲ ਪੱਤੇ ਦੀ ਸਾਫ਼ ਫੋਟੋ ਲਓ ਜਾਂ ਗੈਲਰੀ ਤੋਂ ਚੁਣੋ ਅਤੇ AI ਤੋਂ ਸਹੀ ਬਿਮਾਰੀ ਤੇ ਇਲਾਜ ਦੀ ਮਾਤਰਾ ਪ੍ਰਾਪਤ ਕਰੋ।",
            tapHintEn = "Tap Capture / Pick Leaf Image to scan a specimen",
            tapHintHi = "जांच शुरू करने के लिए फ़ोटो लें या पत्ती चुनें टैप करें",
            tapHintPa = "ਜਾਂਚ ਸ਼ੁਰੂ ਕਰਨ ਲਈ ਫੋਟੋ ਲਓ ਜਾਂ ਪੱਤਾ ਚੁਣੋ ਟੈਪ ਕਰੋ",
            voiceEn = "First-time scans begin here in the Diagnosis Lab. Capture a leaf photo or choose one from gallery to get instant Vision AI disease identification and dosage.",
            voiceHi = "पहली जांच निदान लैब में होती है। पत्ती की साफ़ फ़ोटो लेकर या चुनकर तुरंत AI से रोग पहचान और उपचार जानें।",
            voicePa = "ਪਹਿਲੀ ਜਾਂਚ ਨਿਦਾਨ ਲੈਬ ਵਿੱਚ ਸ਼ੁਰੂ ਹੁੰਦੀ ਹੈ। ਪੱਤੇ ਦੀ ਫੋਟੋ ਲਓ ਜਾਂ ਚੁਣੋ ਅਤੇ ਤੁਰੰਤ ਬਿਮਾਰੀ ਦੀ ਪਛਾਣ ਪ੍ਰਾਪਤ ਕਰੋ।",
        ),
        AgroTourStepSpec(
            route = "dashboard",
            pageLabelEn = "Dashboard · Recent Scans",
            pageLabelHi = "डैशबोर्ड · हालिया जांच",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · ਤਾਜ਼ਾ ਜਾਂਚਾਂ",
            titleEn = "5. Recent Specimen Reports & View Report",
            titleHi = "5. हालिया जांच इतिहास और रिपोर्ट देखें",
            titlePa = "5. ਤਾਜ਼ਾ ਜਾਂਚ ਇਤਿਹਾਸ ਅਤੇ ਰਿਪੋਰਟ ਵੇਖੋ",
            bodyEn = "After running your first Vision AI scan, recent reports appear right at the bottom of your Dashboard. Tap View Report on any card for full treatment and PDF.",
            bodyHi = "पहली AI जांच करने के बाद, आपकी हालिया रिपोर्ट डैशबोर्ड के नीचे दिखाई देंगी। पूरा उपचार और PDF देखने के लिए रिपोर्ट कार्ड पर टैप करें।",
            bodyPa = "ਪਹਿਲੀ AI ਜਾਂਚ ਤੋਂ ਬਾਅਦ, ਤੁਹਾਡੀਆਂ ਤਾਜ਼ਾ ਰਿਪੋਰਟਾਂ ਡੈਸ਼ਬੋਰਡ ਦੇ ਹੇਠਾਂ ਦਿਸਣਗੀਆਂ। ਪੂਰਾ ਇਲਾਜ ਤੇ PDF ਵੇਖਣ ਲਈ ਕਾਰਡ 'ਤੇ ਟੈਪ ਕਰੋ।",
            tapHintEn = "Tap View Report on any saved scan card",
            tapHintHi = "किसी भी रिपोर्ट कार्ड पर 'View Report' टैप करें",
            tapHintPa = "ਕਿਸੇ ਵੀ ਰਿਪੋਰਟ ਕਾਰਡ 'ਤੇ 'View Report' ਟੈਪ ਕਰੋ",
            voiceEn = "Once you complete a scan, it stays saved under Recent Diagnosis Reports. Tap View Report on any card to reopen the diagnosis and audio advice.",
            voiceHi = "जांच पूरी होने के बाद सभी रिपोर्ट डैशबोर्ड के नीचे सेव रहती हैं। पूरी जानकारी के लिए रिपोर्ट पर टैप करें।",
            voicePa = "ਜਾਂਚ ਪੂਰੀ ਹੋਣ ਤੋਂ ਬਾਅਦ ਰਿਪੋਰਟਾਂ ਡੈਸ਼ਬੋਰਡ ਦੇ ਹੇਠਾਂ ਸੁਰੱਖਿਅਤ ਰਹਿੰਦੀਆਂ ਹਨ। ਵੇਰਵੇ ਲਈ ਕਾਰਡ 'ਤੇ ਟੈਪ ਕਰੋ।",
        ),
        AgroTourStepSpec(
            route = "dashboard",
            pageLabelEn = "Dashboard · Voice & Curve",
            pageLabelHi = "डैशबोर्ड · वॉयस और वक्र",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · ਵਾਇਸ ਅਤੇ ਗ੍ਰਾਫ",
            titleEn = "6. Diurnal Transpiration & Voice Advisory",
            titleHi = "6. 24-घंटे वाष्पोत्सर्जन वक्र और वॉयस सलाह",
            titlePa = "6. 24-ਘੰਟੇ ਟ੍ਰਾਂਸਪੀਰੇਸ਼ਨ ਗ੍ਰਾਫ ਅਤੇ ਵਾਇਸ ਸਲਾਹ",
            bodyEn = "The time marker stays aligned with your current local hour, letting you inspect hourly heat without shifting your farm slot, and Listen Advisory reads advice aloud.",
            bodyHi = "समय सूचक आपके वर्तमान समय पर स्थित रहता है और 'सलाह सुनें' बटन आज की खेती सलाह आपकी भाषा में पढ़कर सुनाता है।",
            bodyPa = "ਸਮਾਂ ਸੂਚਕ ਮੌਜੂਦਾ ਘੰਟੇ 'ਤੇ ਸੈੱਟ ਰਹਿੰਦਾ ਹੈ ਅਤੇ 'ਸਲਾਹ ਸੁਣੋ' ਬਟਨ ਅੱਜ ਦੀ ਸਲਾਹ ਤੁਹਾਡੀ ਭਾਸ਼ਾ ਵਿੱਚ ਸੁਣਾਉਂਦਾ ਹੈ।",
            tapHintEn = "Tap Listen Advisory or touch an hour slot on the 24h curve",
            tapHintHi = "'Listen Advisory' दबाएं या 24h वक्र पर कोई समय टैप करें",
            tapHintPa = "'Listen Advisory' ਦਬਾਓ ਜਾਂ 24h ਗ੍ਰਾਫ ਉੱਤੇ ਸਮਾਂ ਟੈਪ ਕਰੋ",
            voiceEn = "Tap Listen Advisory anytime for spoken irrigation and spray guidance, and inspect hourly canopy transpiration along the twenty-four hour curve.",
            voiceHi = "खेती सलाह बोलकर सुनने के लिए सलाह सुनें दबाएं और 24 घंटे के ग्राफ़ में हर समय की नमी देखें।",
            voicePa = "ਸਲਾਹ ਬੋਲ ਕੇ ਸੁਣਨ ਲਈ 'ਸਲਾਹ ਸੁਣੋ' ਦਬਾਓ ਅਤੇ 24 ਘੰਟੇ ਦੇ ਗ੍ਰਾਫ ਵਿੱਚ ਨਮੀ ਦੀ ਜਾਂਚ ਕਰੋ।",
        ),
        AgroTourStepSpec(
            route = "geospatial",
            pageLabelEn = "GIS Satellite Map",
            pageLabelHi = "GIS सैटेलाइट नक्शा",
            pageLabelPa = "GIS ਸੈਟੇਲਾਈਟ ਨਕਸ਼ਾ",
            titleEn = "7. Satellite GIS Centered on Your Parcel",
            titleHi = "7. आपके खेत पर केंद्रित सैटेलाइट GIS नक्शा",
            titlePa = "7. ਤੁਹਾਡੇ ਖੇਤ 'ਤੇ ਕੇਂਦਰਿਤ ਸੈਟੇਲਾਈਟ GIS ਨਕਸ਼ਾ",
            bodyEn = "Opens directly on high-resolution Satellite imagery centered on your registered parcel! Green farmland pins denote healthy plots; amber/red warn of nearby 5 km disease pressure.",
            bodyHi = "नक्शा सीधे आपके पंजीकृत खेत पर सैटेलाइट व्यू के साथ खुलता है! हरे पिन स्वस्थ खेत और लाल/पीले पिन 5 किमी के रोग जोखिम दिखाते हैं।",
            bodyPa = "ਨਕਸ਼ਾ ਸਿੱਧਾ ਤੁਹਾਡੇ ਖੇਤ 'ਤੇ ਸੈਟੇਲਾਈਟ ਦ੍ਰਿਸ਼ ਨਾਲ ਖੁੱਲ੍ਹਦਾ ਹੈ! ਹਰੇ ਪਿੰਨ ਸੁਰੱਖਿਅਤ ਅਤੇ ਲਾਲ/ਪੀਲੇ ਪਿੰਨ 5 ਕਿਮੀ ਦੇ ਖ਼ਤਰੇ ਦੱਸਦੇ ਹਨ।",
            tapHintEn = "Inspect the Satellite base layer & tap any farmland pin",
            tapHintHi = "सैटेलाइट नक्शे पर किसी भी खेत पिन पर टैप करें",
            tapHintPa = "ਸੈਟੇਲਾਈਟ ਨਕਸ਼ੇ 'ਤੇ ਕਿਸੇ ਵੀ ਖੇਤ ਪਿੰਨ ਉੱਤੇ ਟੈਪ ਕਰੋ",
            voiceEn = "Your GIS Farm Map defaults to Satellite imagery focused on your own parcel, showing surrounding agricultural telemetry pins and five-kilometer contagion zones.",
            voiceHi = "GIS मानचित्र आपके अपने खेत पर सैटेलाइट दृश्य के साथ खुलता है और आसपास के 5 किलोमीटर के कृषि जोखिम दिखाता है।",
            voicePa = "GIS ਨਕਸ਼ਾ ਤੁਹਾਡੇ ਆਪਣੇ ਖੇਤ 'ਤੇ ਸੈਟੇਲਾਈਟ ਦ੍ਰਿਸ਼ ਨਾਲ ਖੁੱਲ੍ਹਦਾ ਹੈ ਅਤੇ ਆਲੇ-ਦੁਆਲੇ ਦੇ ਖ਼ਤਰੇ ਦਿਖਾਉਂਦਾ ਹੈ।",
        ),
        AgroTourStepSpec(
            route = "analytics",
            pageLabelEn = "Analytics · Disease & Spray",
            pageLabelHi = "एनालिटिक्स · पूर्वानुमान",
            pageLabelPa = "ਵਿਸ਼ਲੇਸ਼ਣ · ਭਵਿੱਖਬਾਣੀ",
            titleEn = "8. Daily Prediction & 7-Day Spray Sync",
            titleHi = "8. दैनिक रोग पूर्वानुमान और 7-दिन स्प्रे सिंक",
            titlePa = "8. ਰੋਜ਼ਾਨਾ ਭਵਿੱਖਬਾਣੀ ਅਤੇ 7-ਦਿਨ ਸਪਰੇਅ ਸਿੰਕ",
            bodyEn = "View hourly Open-Meteo weather telemetry, fungal sporulation models, and Clear vs Hold spray windows. Tap Sync Now to refresh live meteorology for your parcel.",
            bodyHi = "ताज़ा मौसम, फफूंद संक्रमण संभावना और छिड़काव विंडो देखें। अपने खेत का ताज़ा डेटा लाने के लिए 'Sync Now' पर टैप करें।",
            bodyPa = "ਤਾਜ਼ਾ ਮੌਸਮ, ਉੱਲੀ ਖ਼ਤਰਾ ਅਤੇ ਸਪਰੇਅ ਵਿੰਡੋ ਵੇਖੋ। ਆਪਣੇ ਖੇਤ ਦਾ ਤਾਜ਼ਾ ਡਾਟਾ ਲਿਆਉਣ ਲਈ 'Sync Now' ਦਬਾਓ।",
            tapHintEn = "Tap Sync Now to recompute 7-day Spray & Disease scores",
            tapHintHi = "ताज़ा डेटा लाने के लिए 'Sync Now' बटन पर टैप करें",
            tapHintPa = "ਤਾਜ਼ਾ ਡਾਟਾ ਲਿਆਉਣ ਲਈ 'Sync Now' ਬਟਨ ਦਬਾਓ",
            voiceEn = "In Analytics, tap Sync Now to pull fresh local weather, seven-day Clear or Hold spray recommendations, and daily disease sporulation risk.",
            voiceHi = "एनालिटिक्स में ताज़ा मौसम, 7 दिन की स्प्रे विंडो और रोग पूर्वानुमान अपडेट करने के लिए Sync Now दबाएं।",
            voicePa = "ਵਿਸ਼ਲੇਸ਼ਣ ਵਿੱਚ ਤਾਜ਼ਾ ਮੌਸਮ ਅਤੇ 7-ਦਿਨ ਸਪਰੇਅ ਸਲਾਹ ਲਿਆਉਣ ਲਈ Sync Now ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "analytics",
            pageLabelEn = "Analytics · Live Mandi",
            pageLabelHi = "एनालिटिक्स · लाइव मंडी",
            pageLabelPa = "ਵਿਸ਼ਲੇਸ਼ਣ · ਲਾਈਵ ਮੰਡੀ",
            titleEn = "9. Live Mandi Spot Rates & MSP Refresh",
            titleHi = "9. लाइव मंडी भाव और MSP तुलना",
            titlePa = "9. ਲਾਈਵ ਮੰਡੀ ਭਾਅ ਅਤੇ MSP ਤੁਲਨਾ",
            bodyEn = "Switch to the Mandi MSP tab for real-time crop spot rates compared to Government MSP. Tap the Refresh icon anytime for an instant live feed check.",
            bodyHi = "सरकारी MSP के साथ ताज़ा मंडी बाज़ार भाव देखने के लिए Mandi MSP टैब खोलें और रीफ़्रेश बटन दबाकर नवीनतम दरें प्राप्त करें।",
            bodyPa = "ਸਰਕਾਰੀ MSP ਨਾਲ ਤਾਜ਼ਾ ਮੰਡੀ ਭਾਅ ਵੇਖਣ ਲਈ Mandi MSP ਟੈਬ ਖੋਲ੍ਹੋ ਅਤੇ ਰੀਫ੍ਰੈਸ਼ ਬਟਨ ਨਾਲ ਤਾਜ਼ਾ ਦਰਾਂ ਪ੍ਰਾਪਤ ਕਰੋ।",
            tapHintEn = "Open the Mandi MSP tab & tap Refresh for instant rates",
            tapHintHi = "Mandi MSP टैब में जाकर 'Refresh' पर टैप करें",
            tapHintPa = "Mandi MSP ਟੈਬ ਖੋਲ੍ਹ ਕੇ 'Refresh' ਉੱਤੇ ਟੈਪ ਕਰੋ",
            voiceEn = "Under the Mandi MSP tab, compare live spot prices across agricultural markets against minimum support price, and tap refresh anytime.",
            voiceHi = "मंडी MSP टैब में आप सरकारी न्यूनतम समर्थन मूल्य की तुलना में ताज़ा मंडी भाव देख सकते हैं।",
            voicePa = "ਮੰਡੀ MSP ਟੈਬ ਵਿੱਚ ਤੁਸੀਂ ਸਰਕਾਰੀ MSP ਦੇ ਮੁਕਾਬਲੇ ਤਾਜ਼ਾ ਮੰਡੀ ਭਾਅ ਵੇਖ ਸਕਦੇ ਹੋ।",
        ),
        AgroTourStepSpec(
            route = "advisory",
            pageLabelEn = "My Planted Crop",
            pageLabelHi = "मेरी फसल सलाह",
            pageLabelPa = "ਮੇਰੀ ਫ਼ਸਲ ਸਲਾਹ",
            titleEn = "10. Scoped My Planted Crop Advisory",
            titleHi = "10. आपकी बोई हुई फसल का सटीक प्रोटोकॉल",
            titlePa = "10. ਤੁਹਾਡੀ ਬੀਜੀ ਫ਼ਸਲ ਦਾ ਸਹੀ ਪ੍ਰੋਟोकੋਲ",
            bodyEn = "Focused strictly on the crops planted in your parcels—showing ideal N-P-K doses, soil pH, fertilizers, and preventive measures without clutter (the full 104-crop directory lives in Admin Ops Control).",
            bodyHi = "यहाँ केवल आपके खेत में बोई गई फसल के आदर्श N-P-K, मिट्टी pH, खाद और रोग रोकथाम नियम दिखते हैं (104 फसलों की पूरी सूची एडमिन पैनल में है)।",
            bodyPa = "ਇੱਥੇ ਸਿਰਫ਼ ਤੁਹਾਡੇ ਖੇਤਾਂ ਵਿੱਚ ਬੀਜੀ ਫ਼ਸਲ ਲਈ N-P-K, ਮਿੱਟੀ pH, ਖਾਦ ਅਤੇ ਰੋਕਥਾਮ ਦੇ ਵੇਰਵੇ ਦਿਸਦੇ ਹਨ।",
            tapHintEn = "Tap your crop card to view N-P-K & fertilizer schedule",
            tapHintHi = "खाद और N-P-K नियम देखने के लिए अपनी फसल कार्ड टैप करें",
            tapHintPa = "ਖਾਦ ਅਤੇ N-P-K ਨਿਯਮ ਵੇਖਣ ਲਈ ਆਪਣੀ ਫ਼ਸਲ ਕਾਰਡ ਟੈਪ ਕਰੋ",
            voiceEn = "Your Crop Advisory focuses strictly on the crops planted in your parcels, giving exact N-P-K ratios, soil pH, and fertilizer schedules.",
            voiceHi = "फसल सलाह में केवल आपकी अपनी बोई हुई फसल की खाद, N-P-K और मिट्टी pH के सटीक नियम दिखाई देते हैं।",
            voicePa = "ਫ਼ਸਲ ਸਲਾਹ ਵਿੱਚ ਸਿਰਫ਼ ਤੁਹਾਡੀ ਆਪਣੀ ਬੀਜੀ ਫ਼ਸਲ ਦੀ ਖਾਦ ਅਤੇ ਮਿੱਟੀ pH ਦੇ ਨਿਯਮ ਦਿਸਦੇ ਹਨ।",
        ),
        AgroTourStepSpec(
            route = "assistant",
            pageLabelEn = "Kisan AI Chat",
            pageLabelHi = "किसान AI सहायक",
            pageLabelPa = "ਕਿਸਾਨ AI ਸਹਾਇਕ",
            titleEn = "11. Kisan AI Multilingual Starter Prompts",
            titleHi = "11. किसान AI और तैयार प्रश्न सुझाव",
            titlePa = "11. ਕਿਸਾਨ AI ਅਤੇ ਤਿਆਰ ਸਵਾਲ ਸੁਝਾਅ",
            bodyEn = "Ask crop or spray questions by typing or speaking in English, Hindi, or Punjabi. Tap one of the quick starter prompts for an immediate tailored answer.",
            bodyHi = "अंग्रेज़ी, हिन्दी या पंजाबी में लिखें या बोलें। तुरंत जवाब पाने के लिए ऊपर दिए त्वरित प्रश्न सुझावों में से किसी एक पर टैप करें।",
            bodyPa = "ਅੰਗਰੇਜ਼ੀ, ਹਿੰਦੀ ਜਾਂ ਪੰਜਾਬੀ ਵਿੱਚ ਲਿਖੋ ਜਾਂ ਬੋਲੋ। ਤੁਰੰਤ ਜਵਾਬ ਲਈ ਉੱਪਰ ਦਿੱਤੇ ਤਿਆਰ ਸਵਾਲਾਂ ਵਿੱਚੋਂ ਕਿਸੇ ਇੱਕ 'ਤੇ ਟੈਪ ਕਰੋ।",
            tapHintEn = "Tap one of the Starter Prompt chips inside Kisan AI",
            tapHintHi = "किसान AI में किसी भी त्वरित प्रश्न चिप पर टैप करें",
            tapHintPa = "ਕਿਸਾਨ AI ਵਿੱਚ ਕਿਸੇ ਵੀ ਸਵਾਲ ਚਿੱਪ 'ਤੇ ਟੈਪ ਕਰੋ",
            voiceEn = "In Kisan AI, tap any quick starter prompt chip or ask your own question by voice in English, Hindi, or Punjabi.",
            voiceHi = "किसान AI में किसी भी तैयार सुझाव पर टैप करें या अपनी आवाज़ में खेती से जुड़ा कोई भी सवाल पूछें।",
            voicePa = "ਕਿਸਾਨ AI ਵਿੱਚ ਕਿਸੇ ਵੀ ਸਵਾਲ ਸੁਝਾਅ 'ਤੇ ਟੈਪ ਕਰੋ ਜਾਂ ਆਪਣੀ ਆਵਾਜ਼ ਵਿੱਚ ਖੇਤੀ ਦਾ ਸਵਾਲ ਪੁੱਛੋ।",
        ),
        AgroTourStepSpec(
            route = "profile",
            pageLabelEn = "Profile · Parcels & Theme",
            pageLabelHi = "प्रोफ़ाइल · खेत और थीम",
            pageLabelPa = "ਪ੍ਰੋਫਾਈਲ · ਖੇਤ ਅਤੇ ਥੀਮ",
            titleEn = "12. Parcel Switcher, Add Farm & Theme",
            titleHi = "12. खेत स्विचर, नया खेत जोड़ें और थीम",
            titlePa = "12. ਖੇਤ ਸਵਿੱਚਰ, ਨਵਾਂ ਖੇਤ ਜੋੜੋ ਅਤੇ ਥੀਮ",
            bodyEn = "Switch active parcels smoothly in Profile, tap + Add Parcel to register another farm, set Light/Dark/System theme without losing language, or restore deleted farms within 30 days.",
            bodyHi = "प्रोफ़ाइल से सक्रिय खेत बदलें, '+ नया खेत जोड़ें' से दूसरा खेत पंजीकृत करें, लाइट/डार्क थीम चुनें या 30 दिनों के अंदर हटाए गए खेत वापस लाएं।",
            bodyPa = "ਪ੍ਰੋਫਾਈਲ ਤੋਂ ਖੇਤ ਬਦਲੋ, '+ ਨਵਾਂ ਖੇਤ ਜੋੜੋ' ਨਾਲ ਹੋਰ ਖੇਤ ਦਰਜ ਕਰੋ, ਲਾਈਟ/ਡਾਰਕ ਥੀਮ ਚੁਣੋ ਜਾਂ 30 ਦਿਨਾਂ ਵਿੱਚ ਹਟਾਏ ਖੇਤ ਬਹਾਲ ਕਰੋ।",
            tapHintEn = "Tap a Parcel Tile to switch farms or + Add Parcel",
            tapHintHi = "खेत बदलने के लिए किसी टाइल पर या '+ Add Parcel' पर टैप करें",
            tapHintPa = "ਖੇਤ ਬਦਲਣ ਲਈ ਕਿਸੇ ਟਾਈਲ 'ਤੇ ਜਾਂ '+ Add Parcel' 'ਤੇ ਟੈਪ ਕਰੋ",
            voiceEn = "Finally, in Farm Profile, switch between your registered parcels, tap Add Parcel to add another farm, or switch between Light and Dark theme. Replay this tour anytime from Dashboard.",
            voiceHi = "अंत में, फ़ार्म प्रोफ़ाइल से आप अपने खेत बदल सकते हैं, नया खेत जोड़ सकते हैं और लाइट या डार्क थीम चुन सकते हैं।",
            voicePa = "ਅੰਤ ਵਿੱਚ, ਫਾਰਮ ਪ੍ਰੋਫਾਈਲ ਤੋਂ ਤੁਸੀਂ ਖੇਤ ਬਦਲ ਸਕਦੇ ਹੋ, ਨਵਾਂ ਖੇਤ ਜੋੜ ਸਕਦੇ ਹੋ ਅਤੇ ਲਾਈਟ ਜਾਂ ਡਾਰਕ ਥੀਮ ਚੁਣ ਸਕਦੇ ਹੋ।",
        ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgroOnboardingTourDialog(
    langCode: String = "en",
    onNavigateRoute: ((String) -> Unit)? = null,
    onSelectLanguage: ((AppLanguage) -> Unit)? = null,
    onSpeakText: ((String, String) -> Unit)? = null,
    onStopSpeech: (() -> Unit)? = null,
    onSkip: () -> Unit,
    onComplete: () -> Unit,
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    var voiceEnabled by remember { mutableStateOf(true) }
    var autoAdvance by remember { mutableStateOf(false) }
    val steps = AgroTourCatalog.steps
    val cur = steps[stepIndex]
    val activeLang = AppLanguage.fromCode(langCode)
    val reduceMotion = rememberReducedMotion()
    val colors = AgroThemeTokens.colors
    val bodyScroll = rememberScrollState()

    val pulseScale = if (reduceMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "tour_tap")
        val anim by transition.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 800),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "tap_pulse",
        )
        anim
    }

    LaunchedEffect(stepIndex) {
        onNavigateRoute?.invoke(cur.route)
        bodyScroll.scrollTo(0)
    }

    LaunchedEffect(stepIndex, activeLang.code, voiceEnabled) {
        if (voiceEnabled) {
            val script = when (activeLang) {
                AppLanguage.HI -> cur.voiceHi
                AppLanguage.PA -> cur.voicePa
                AppLanguage.EN -> cur.voiceEn
            }
            delay(280)
            onSpeakText?.invoke(script, activeLang.code)
        } else {
            onStopSpeech?.invoke()
        }
    }

    LaunchedEffect(stepIndex, autoAdvance, voiceEnabled) {
        if (autoAdvance && stepIndex < steps.lastIndex) {
            delay(10500)
            stepIndex = (stepIndex + 1).coerceAtMost(steps.lastIndex)
        }
    }

    Dialog(
        onDismissRequest = {
            onStopSpeech?.invoke()
            onSkip()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.24f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp),
        ) {
            // Top active-area spotlight indicator pill so user sees live screen + target highlight
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale },
                    )
                    Text(
                        text = agroTr(activeLang.code, cur.pageLabelEn, cur.pageLabelHi, cur.pageLabelPa),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                tonalElevation = 8.dp,
                shadowElevation = 14.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .heightIn(max = 470.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Pinned Header: step pill + Skip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.statusGoodBg,
                            border = BorderStroke(1.dp, colors.statusGoodBorder),
                        ) {
                            Text(
                                text = "${agroTr(activeLang.code, "Step", "चरण", "ਕਦਮ")} ${stepIndex + 1}/${steps.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.statusGoodText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        TextButton(onClick = { onStopSpeech?.invoke(); onSkip() }) {
                            Text(agroTr(activeLang.code, "Skip Tour", "टूर छोड़ें", "ਟੂਰ ਛੱਡੋ"))
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (stepIndex + 1).toFloat() / steps.size.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)),
                    )

                    // Scrollable Middle Content so Back/Next never clip on small screens
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(bodyScroll),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppLanguage.entries.forEach { langOpt ->
                                val isSelected = langOpt == activeLang
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else colors.cardWarm,
                                    border = BorderStroke(1.dp, colors.borderDefault),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectLanguage?.invoke(langOpt) },
                                ) {
                                    Text(
                                        text = langOpt.shortBadge,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = agroTr(activeLang.code, cur.titleEn, cur.titleHi, cur.titlePa),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.textPrimary,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = agroTr(activeLang.code, cur.bodyEn, cur.bodyHi, cur.bodyPa),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.statusWarnBg,
                            border = BorderStroke(1.dp, colors.statusWarnBorder),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale }
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Outlined.TouchApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = agroTr(activeLang.code, cur.tapHintEn, cur.tapHintHi, cur.tapHintPa),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.statusWarnText,
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    voiceEnabled = !voiceEnabled
                                    if (!voiceEnabled) onStopSpeech?.invoke()
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                            ) {
                                Icon(
                                    imageVector = if (voiceEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (voiceEnabled) agroTr(activeLang.code, "Voice ON", "आवाज़ चालू", "ਆਵਾਜ਼ ਚਾਲੂ")
                                    else agroTr(activeLang.code, "Muted", "म्यूट", "ਮਿਊਟ"),
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    voiceEnabled = true
                                    val script = when (activeLang) {
                                        AppLanguage.HI -> cur.voiceHi
                                        AppLanguage.PA -> cur.voicePa
                                        AppLanguage.EN -> cur.voiceEn
                                    }
                                    onSpeakText?.invoke(script, activeLang.code)
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                            ) {
                                Text(agroTr(activeLang.code, "Replay Audio", "फिर सुनें", "ਦੁਬਾਰਾ ਸੁਣੋ"))
                            }
                            TextButton(onClick = { autoAdvance = !autoAdvance }) {
                                Text(
                                    if (autoAdvance) agroTr(activeLang.code, "Auto ON", "ऑटो चालू", "ਆਟੋ ਚਾਲੂ")
                                    else agroTr(activeLang.code, "Auto OFF", "ऑटो बंद", "ਆਟੋ ਬੰਦ"),
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.borderSubtle)

                    // Pinned Footer: Back & Next / Finish
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (stepIndex > 0) {
                            TextButton(onClick = { stepIndex-- }) {
                                Text(agroTr(activeLang.code, "← Back", "← पिछला", "← ਪਿਛਲਾ"))
                            }
                        } else {
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Button(
                            onClick = {
                                if (stepIndex < steps.lastIndex) {
                                    stepIndex++
                                } else {
                                    onStopSpeech?.invoke()
                                    onComplete()
                                }
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(
                                if (stepIndex < steps.lastIndex) agroTr(activeLang.code, "Next →", "अगला →", "ਅਗਲਾ →")
                                else agroTr(activeLang.code, "Finish Tour ✓", "टूर पूरा करें ✓", "ਟੂਰ ਪੂਰਾ ਕਰੋ ✓"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AgroNotificationMatrixSection(
    langCode: String = "en",
    matrix: Map<String, Map<String, Boolean>>,
    isSaving: Boolean,
    onToggle: (typeKey: String, channelKey: String, nextValue: Boolean) -> Unit,
) {
    val colors = AgroThemeTokens.colors
    val labels = mapOf(
        "diagnosis" to agroTr(langCode, "Crop Diagnosis Reports", "फसल रोग जांच रिपोर्ट", "ਫ਼ਸਲ ਜਾਂਚ ਰਿਪੋਰਟਾਂ"),
        "weather_spray" to agroTr(langCode, "Weather & Spray Windows", "मौसम और छिड़काव विंडो", "ਮੌਸਮ ਅਤੇ ਸਪਰੇਅ ਸਮਾਂ"),
        "system_updates" to agroTr(langCode, "Agronomic & App Updates", "कृषि और ऐप अपडेट", "ਖੇਤੀਬਾੜੀ ਅਤੇ ਐਪ ਅੱਪਡੇਟ"),
        "security_alerts" to agroTr(langCode, "Account & Security Alerts (Always On)", "खाता और सुरक्षा अलर्ट (हमेशा चालू)", "ਖਾਤਾ ਅਤੇ ਸੁਰੱਖਿਆ ਅਲਰਟ (ਹਮੇਸ਼ਾ ਚਾਲੂ)"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = agroTr(langCode, "Notification Channels by Alert Type", "अलर्ट प्रकार के अनुसार सूचना चैनल", "ਅਲਰਟ ਕਿਸਮ ਅਨੁਸਾਰ ਸੂਚਨਾ ਚੈਨਲ"),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
            text = agroTr(langCode, "Security alerts remain locked on across all channels.", "खाते की सुरक्षा के लिए सुरक्षा अलर्ट सभी चैनलों पर चालू रहते हैं।", "ਖਾਤੇ ਦੀ ਸੁਰੱਖਿਆ ਲਈ ਸੁਰੱਖਿਆ ਅਲਰਟ ਹਮੇਸ਼ਾ ਚਾਲੂ ਰਹਿੰਦੇ ਹਨ।"),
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
                            "in_app" -> agroTr(langCode, "In-App", "इन-ऐप", "ਐਪ-ਵਿੱਚ")
                            "push" -> agroTr(langCode, "Push/WA", "पुश/WA", "ਪੁਸ਼/WA")
                            else -> agroTr(langCode, "Email", "ईमेल", "ਈਮੇਲ")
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
