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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
                    placeholder = { Text(agroTr(langCode, "Search parcels, scans, or 104 crops…", "खेत, जांच या 104 फसलें खोजें…", "ਖੇਤ, ਜਾਂਚ ਜਾਂ 104 ਫ਼ਸਲਾਂ ਖੋਜੋ…")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 340.dp)) {
                    when {
                        query.isBlank() -> {
                            Text(
                                text = agroTr(langCode, "Search across your farm parcels, diagnostic history, and 104 crops.", "अपने खेतों, जांच इतिहास और 104 फसलों में खोजें।", "ਆਪਣੇ ਖੇਤਾਂ, ਜਾਂਚ ਇਤਿਹਾਸ ਅਤੇ 104 ਫ਼ਸਲਾਂ ਵਿੱਚ ਖੋਜੋ।"),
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
                                text = agroTr(langCode, "No matching parcels, scans, or crop protocols found.", "कोई मिलता हुआ खेत, जांच या फसल नहीं मिली।", "ਕੋਈ ਮੇਲ ਖਾਂਦਾ ਖੇਤ, ਜਾਂਚ ਜਾਂ ਫ਼ਸਲ ਨਹੀਂ ਮਿਲੀ।"),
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
                                    item { Text(agroTr(langCode, "104 Crops Guide", "104 फसल गाइड", "104 ਫ਼ਸਲਾਂ ਗਾਈਡ"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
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
            pageLabelEn = "Dashboard · Bar",
            pageLabelHi = "डैशबोर्ड · शीर्ष पट्टी",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · ਉੱਪਰੀ ਪੱਟੀ",
            titleEn = "1. Top Bar: Language, Search, Alerts & Help",
            titleHi = "1. शीर्ष पट्टी: भाषा, खोज, अलर्ट और सहायता",
            titlePa = "1. ਉੱਪਰੀ ਪੱਟੀ: ਭਾਸ਼ਾ, ਖੋਜ, ਅਲਰਟ ਅਤੇ ਮਦਦ",
            bodyEn = "Use the top bar icons anytime to switch English/Hindi/Punjabi, search parcels/reports/104 crops, check live WhatsApp & SMS alerts on the bell, or open Farm Profile.",
            bodyHi = "किसी भी समय अंग्रेज़ी/हिन्दी/पंजाबी बदलने, खेत/रिपोर्ट/104 फसलें खोजने, घंटी पर WhatsApp/SMS अलर्ट देखने या फ़ार्म प्रोफ़ाइल खोलने के लिए शीर्ष पट्टी टैप करें।",
            bodyPa = "ਕਿਸੇ ਵੀ ਵੇਲੇ ਅੰਗਰੇਜ਼ੀ/ਹਿੰਦੀ/ਪੰਜਾਬੀ ਬਦਲਣ, ਖੇਤ/ਰਿਪੋਰਟ/104 ਫ਼ਸਲਾਂ ਖੋਜਣ, ਘੰਟੀ ਵਿੱਚ WhatsApp/SMS ਅਲਰਟ ਵੇਖਣ ਜਾਂ ਪ੍ਰੋਫਾਈਲ ਖੋਲ੍ਹਣ ਲਈ ਉੱਪਰੀ ਪੱਟੀ ਵਰਤੋ।",
            tapHintEn = "Tap the Search, Bell, or Avatar icon at the top",
            tapHintHi = "शीर्ष पर खोज, घंटी या प्रोफ़ाइल आइकन टैप करें",
            tapHintPa = "ਉੱਪਰ ਖੋਜ, ਘੰਟੀ ਜਾਂ ਪ੍ਰੋਫਾਈਲ ਆਈਕਨ ਟੈਪ ਕਰੋ",
            voiceEn = "Welcome to AGROVISION. At the top bar, tap the language pill to switch English, Hindi, or Punjabi, tap search to jump anywhere, or tap the bell for live WhatsApp and SMS alerts.",
            voiceHi = "एग्रोविज़न में आपका स्वागत है। ऊपर की पट्टी से आप भाषा बदल सकते हैं, कोई भी खेत या फसल खोज सकते हैं और घंटी से WhatsApp अलर्ट देख सकते हैं।",
            voicePa = "ਐਗਰੋਵਿਜ਼ਨ ਵਿੱਚ ਤੁਹਾਡਾ ਸਵਾਗਤ ਹੈ। ਉੱਪਰ ਵਾਲੀ ਪੱਟੀ ਤੋਂ ਤੁਸੀਂ ਭਾਸ਼ਾ ਬਦਲ ਸਕਦੇ ਹੋ, ਖੇਤ ਜਾਂ ਫ਼ਸਲ ਖੋਜ ਸਕਦੇ ਹੋ ਅਤੇ ਘੰਟੀ ਵਿੱਚ ਅਲਰਟ ਵੇਖ ਸਕਦੇ ਹੋ।",
        ),
        AgroTourStepSpec(
            route = "dashboard",
            pageLabelEn = "Dashboard · Telemetry",
            pageLabelHi = "डैशबोर्ड · टेलीमेट्री",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · ਟੈਲੀਮੈਟਰੀ",
            titleEn = "2. Live Telemetry, SGI Risk & Voice Briefing",
            titleHi = "2. लाइव टेलीमेट्री, SGI जोखिम और वॉयस ब्रीफिंग",
            titlePa = "2. ਲਾਈਵ ਟੈਲੀਮੈਟਰੀ, SGI ਜੋਖ਼ਮ ਅਤੇ ਵਾਇਸ ਬ੍ਰੀਫਿੰਗ",
            bodyEn = "Green cards show healthy conditions; Amber/Red warn fungal risk. Sporulation SGI (0–10) predicts disease spread, phenology updates daily from sowing date, and Voice Briefing reads today's verdict aloud.",
            bodyHi = "हरा कार्ड सुरक्षित स्थिति और पीला/लाल कार्ड रोग खतरा दिखाता है। SGI (0–10) फफूंद फैलाव बताता है, फसल चरण हर दिन स्वतः बढ़ता है और वॉयस ब्रीफिंग आज की सलाह सुनाती है।",
            bodyPa = "ਹਰਾ ਕਾਰਡ ਸੁਰੱਖਿਅਤ ਸਥਿਤੀ ਅਤੇ ਪੀਲਾ/ਲਾਲ ਕਾਰਡ ਬਿਮਾਰੀ ਖ਼ਤਰਾ ਦੱਸਦਾ ਹੈ। SGI (0–10) ਉੱਲੀ ਫੈਲਾਅ ਦੱਸਦਾ ਹੈ, ਫ਼ਸਲ ਪੜਾਅ ਰੋਜ਼ ਆਪਣੇ-ਆਪ ਅੱਪਡੇਟ ਹੁੰਦਾ ਹੈ।",
            tapHintEn = "Tap Voice Briefing or inspect the 24h transpiration curve",
            tapHintHi = "सलाह सुनने के लिए वॉयस ब्रीफिंग टैप करें या 24 घंटे का वक्र देखें",
            tapHintPa = "ਸਲਾਹ ਸੁਣਨ ਲਈ ਵਾਇਸ ਬ੍ਰੀਫਿੰਗ ਟੈਪ ਕਰੋ ਜਾਂ 24 ਘੰਟੇ ਦਾ ਗ੍ਰਾਫ ਵੇਖੋ",
            voiceEn = "Your Dashboard shows real-time soil moisture, canopy health, Sporulation Risk SGI from 0 to 10, and daily phenology progress. Tap Voice Briefing anytime to hear today's advice aloud.",
            voiceHi = "डैशबोर्ड पर मिट्टी की नमी, फसल स्वास्थ्य, SGI सूचकांक और दैनिक फसल चरण दिखता है। आज की सलाह सुनने के लिए वॉयस ब्रीफिंग बटन दबाएं।",
            voicePa = "ਡੈਸ਼ਬੋਰਡ 'ਤੇ ਮਿੱਟੀ ਦੀ ਨਮੀ, ਫ਼ਸਲ ਸਿਹਤ, SGI ਸੂਚਕ ਅੰਕ ਅਤੇ ਰੋਜ਼ਾਨਾ ਪੜਾਅ ਦਿਸਦੇ ਹਨ। ਅੱਜ ਦੀ ਸਲਾਹ ਸੁਣਨ ਲਈ ਵਾਇਸ ਬ੍ਰੀਫਿੰਗ ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "diagnosis",
            pageLabelEn = "Diagnosis Lab",
            pageLabelHi = "निदान लैब",
            pageLabelPa = "ਜਾਂਚ ਲੈਬ",
            titleEn = "3. Vision AI Crop Diagnosis Lab",
            titleHi = "3. विज़न AI फसल रोग जांच लैब",
            titlePa = "3. ਵਿਜ਼ਨ AI ਫ਼ਸਲ ਬਿਮਾਰੀ ਜਾਂਚ ਲੈਬ",
            bodyEn = "We have switched to Diagnosis Lab. Capture a leaf photo with CameraX or pick an image/sample, select symptoms, and run Vision AI for confidence %, risk badge, treatment dose, and WhatsApp sharing.",
            bodyHi = "अब हम निदान लैब पर हैं। कैमरे से पत्ती की फ़ोटो लें या गैलरी से चुनें, लक्षण जोड़ें और रोग की सटीकता, जोखिम स्तर व उपचार की मात्रा प्राप्त करें।",
            bodyPa = "ਹੁਣ ਅਸੀਂ ਜਾਂਚ ਲੈਬ 'ਤੇ ਹਾਂ। ਕੈਮਰੇ ਨਾਲ ਪੱਤੇ ਦੀ ਫੋਟੋ ਲਓ ਜਾਂ ਗੈਲਰੀ ਤੋਂ ਚੁਣੋ, ਲੱਛਣ ਜੋੜੋ ਅਤੇ ਬਿਮਾਰੀ ਦੀ ਪਛਾਣ ਤੇ ਇਲਾਜ ਪ੍ਰਾਪਤ ਕਰੋ।",
            tapHintEn = "Tap Camera or Select Leaf Image to run AI diagnosis",
            tapHintHi = "जांच चलाने के लिए कैमरा या पत्ती की इमेज पर टैप करें",
            tapHintPa = "ਜਾਂਚ ਚਲਾਉਣ ਲਈ ਕੈਮਰਾ ਜਾਂ ਪੱਤੇ ਦੀ ਫੋਟੋ ਉੱਤੇ ਟੈਪ ਕਰੋ",
            voiceEn = "Here in the Vision AI Diagnosis Lab, take a clear leaf photo using the camera or pick an image. You will get instant disease identification, confidence percentage, and recommended treatment.",
            voiceHi = "विज़न AI निदान लैब में पत्ती की साफ़ फ़ोटो लें या चुनें। आपको तुरंत रोग की पहचान, प्रतिशत सटीकता और सटीक उपचार मिलेगा।",
            voicePa = "ਵਿਜ਼ਨ AI ਜਾਂਚ ਲੈਬ ਵਿੱਚ ਪੱਤੇ ਦੀ ਸਾਫ਼ ਫੋਟੋ ਲਓ ਜਾਂ ਚੁਣੋ। ਤੁਹਾਨੂੰ ਤੁਰੰਤ ਬਿਮਾਰੀ ਦੀ ਪਛਾਣ ਅਤੇ ਸਹੀ ਇਲਾਜ ਮਿਲੇਗਾ।",
        ),
        AgroTourStepSpec(
            route = "geospatial",
            pageLabelEn = "GIS Farm Map",
            pageLabelHi = "GIS खेत नक्शा",
            pageLabelPa = "GIS ਖੇਤ ਨਕਸ਼ਾ",
            titleEn = "4. GIS Farm Map & 5 km Contagion Buffers",
            titleHi = "4. GIS खेत मानचित्र और 5 किमी संक्रमण क्षेत्र",
            titlePa = "4. GIS ਖੇਤ ਨਕਸ਼ਾ ਅਤੇ 5 ਕਿਮੀ ਫੈਲਾਅ ਘੇਰਾ",
            bodyEn = "Now viewing the GIS Map. Green markers show healthy farms; amber/red markers indicate regional contagion zones within 5 km. Tap any parcel marker to inspect moisture, crop & risk.",
            bodyHi = "अब GIS नक्शा खुला है। हरे मार्कर स्वस्थ खेत और लाल/पीले मार्कर 5 किमी के संक्रमण जोखिम क्षेत्र दिखाते हैं। विवरण देखने के लिए किसी भी मार्कर पर टैप करें।",
            bodyPa = "ਹੁਣ GIS ਨਕਸ਼ਾ ਖੁੱਲ੍ਹਾ ਹੈ। ਹਰੇ ਨਿਸ਼ਾਨ ਸਿਹਤਮੰਦ ਖੇਤ ਅਤੇ ਲਾਲ/ਪੀਲੇ ਨਿਸ਼ਾਨ 5 ਕਿਲੋਮੀटर ਦੇ ਫੈਲਾਅ ਖ਼ਤਰੇ ਦੱਸਦੇ ਹਨ। ਵੇਰਵੇ ਲਈ ਕਿਸੇ ਵੀ ਨਿਸ਼ਾਨ 'ਤੇ ਟੈਪ ਕਰੋ।",
            tapHintEn = "Tap markers or region chips on the GIS map to inspect",
            tapHintHi = "जानकारी देखने के लिए नक्शे के पिन या क्षेत्र बटन टैप करें",
            tapHintPa = "ਵੇਰਵੇ ਲਈ ਨਕਸ਼ੇ ਦੇ ਪਿੰਨ ਜਾਂ ਖੇਤਰ ਬਟਨ ਟੈਪ ਕਰੋ",
            voiceEn = "On the GIS Farm Map, green pins are safe parcels while red pins warn of nearby disease activity within five kilometers. Tap any pin for live telemetry.",
            voiceHi = "GIS मानचित्र पर हरे पिन सुरक्षित खेत दिखाते हैं और लाल पिन पास के पांच किलोमीटर में रोग खतरा दर्शाते हैं।",
            voicePa = "GIS ਖੇਤ ਨਕਸ਼ੇ 'ਤੇ ਹਰੇ ਪਿੰਨ ਸੁਰੱਖਿਅਤ ਖੇਤ ਅਤੇ ਲਾਲ ਪਿੰਨ ਪੰਜ ਕਿਲੋਮੀटर ਅੰਦਰ ਬਿਮਾਰੀ ਦਾ ਖ਼ਤਰਾ ਦੱਸਦੇ ਹਨ।",
        ),
        AgroTourStepSpec(
            route = "analytics",
            pageLabelEn = "Climate & Mandi",
            pageLabelHi = "मौसम और मंडी",
            pageLabelPa = "ਮੌਸਮ ਅਤੇ ਮੰਡੀ",
            titleEn = "5. Daily Disease Prediction & Live Mandi Rates",
            titleHi = "5. दैनिक रोग पूर्वानुमान और लाइव मंडी भाव",
            titlePa = "5. ਰੋਜ਼ਾਨਾ ਬਿਮਾਰੀ ਭਵਿੱਖਬਾਣੀ ਅਤੇ ਲਾਈਵ ਮੰਡੀ ਭਾਅ",
            bodyEn = "Live weather telemetry predicts daily fungal infection probability, 7-day Spray OK vs Hold cards, and real-time Mandi spot rates compared with Government MSP.",
            bodyHi = "लाइव मौसम से रोज़ाना फफूंद संक्रमण संभावना, 7-दिन का छिड़काव मौसम और सरकारी MSP के साथ ताज़ा मंडी भाव दिखाई देते हैं।",
            bodyPa = "ਲਾਈਵ ਮੌਸਮ ਤੋਂ ਰੋਜ਼ਾਨਾ ਉੱਲੀ ਖ਼ਤਰਾ, 7-ਦਿਨ ਸਪਰੇਅ ਮੌਸਮ ਅਤੇ ਸਰਕਾਰੀ MSP ਸਮੇਤ ਤਾਜ਼ਾ ਮੰਡੀ ਭਾਅ ਮਿਲਦੇ ਹਨ।",
            tapHintEn = "Scroll to inspect 7-day spray cards and Mandi market trends",
            tapHintHi = "7-दिन स्प्रे कार्ड और मंडी बाज़ार भाव देखने के लिए स्क्रॉल करें",
            tapHintPa = "7-ਦਿਨ ਸਪਰੇਅ ਕਾਰਡ ਅਤੇ ਮੰਡੀ ਭਾਅ ਵੇਖਣ ਲਈ ਸਕ੍ਰੌਲ ਕਰੋ",
            voiceEn = "Climate Analytics calculates daily fungal sporulation probability from live temperature and leaf wetness, alongside seven-day spray advice and Mandi spot prices.",
            voiceHi = "जलवायु विश्लेषण हर दिन मौसम और पत्ती के गीलेपन से रोग पूर्वानुमान, 7-दिन स्प्रे सलाह और मंडी भाव दिखाता है।",
            voicePa = "ਮੌਸਮ ਵਿਸ਼ਲੇਸ਼ਣ ਹਰ ਰੋਜ਼ ਤਾਪਮਾਨ ਅਤੇ ਨਮੀ ਤੋਂ ਬਿਮਾਰੀ ਦਾ ਅੰਦਾਜ਼ਾ, 7-ਦਿਨ ਸਪਰੇਅ ਸਲਾਹ ਅਤੇ ਮੰਡੀ ਭਾਅ ਦਿਖਾਉਂਦਾ ਹੈ।",
        ),
        AgroTourStepSpec(
            route = "advisory",
            pageLabelEn = "104 Crops Guide",
            pageLabelHi = "104 फसल गाइड",
            pageLabelPa = "104 ਫ਼ਸਲਾਂ ਗਾਈਡ",
            titleEn = "6. 104 Crops Agronomic Protocols",
            titleHi = "6. 104 फसलों की वैज्ञानिक खेती गाइड",
            titlePa = "6. 104 ਫ਼ਸਲਾਂ ਦੀ ਵਿਗਿਆਨਕ ਗਾਈਡ",
            bodyEn = "Browse 104 Indian crops by category or search bar to check ideal N-P-K ratios, soil pH targets, fertilizer schedules, and key pathology protections.",
            bodyHi = "श्रेणी या खोज द्वारा 104 भारतीय फसलों के आदर्श N-P-K अनुपात, मिट्टी pH, खाद तालिका और रोग सुरक्षा नियम देखें।",
            bodyPa = "ਸ਼੍ਰੇਣੀ ਜਾਂ ਖੋਜ ਰਾਹੀਂ 104 ਭਾਰਤੀ ਫ਼ਸਲਾਂ ਦੀ N-P-K ਮਾਤਰਾ, ਸਹੀ pH, ਖਾਦ ਸ਼ਡਿਊਲ ਅਤੇ ਬਿਮਾਰੀ ਸੁਰੱਖਿਆ ਵੇਖੋ।",
            tapHintEn = "Tap any crop card in Advisory to view its complete protocol",
            tapHintHi = "पूर्ण कृषि नियम देखने के लिए किसी भी फसल कार्ड पर टैप करें",
            tapHintPa = "ਪੂਰੇ ਵੇਰਵੇ ਲਈ ਕਿਸੇ ਵੀ ਫ਼ਸਲ ਕਾਰਡ ਉੱਤੇ ਟੈਪ ਕਰੋ",
            voiceEn = "In the 104 Crops Guide, tap any crop to see exact N-P-K nutrients, optimal pH range, fertilizer schedules, and common diseases.",
            voiceHi = "104 फसल गाइड में किसी भी फसल पर टैप करके आदर्श खाद मात्रा, pH मान और रोग प्रबंधन देखें।",
            voicePa = "104 ਫ਼ਸਲਾਂ ਦੀ ਗਾਈਡ ਵਿੱਚ ਕਿਸੇ ਵੀ ਫ਼ਸਲ 'ਤੇ ਟੈਪ ਕਰਕੇ ਖਾਦ ਮਾਤਰਾ, pH ਅਤੇ ਬਿਮਾਰੀ ਰੋਕਥਾਮ ਵੇਖੋ।",
        ),
        AgroTourStepSpec(
            route = "assistant",
            pageLabelEn = "Kisan AI Chat",
            pageLabelHi = "किसान AI",
            pageLabelPa = "ਕਿਸਾਨ AI",
            titleEn = "7. Kisan AI Multilingual Voice Assistant",
            titleHi = "7. किसान AI बहुभाषी वॉयस और चैट सहायक",
            titlePa = "7. ਕਿਸਾਨ AI ਬਹੁ-ਭਾਸ਼ਾਈ ਵਾਇਸ ਅਤੇ ਚੈਟ ਸਹਾਇਕ",
            bodyEn = "Ask crop or pest questions by typing or speaking in English, Hindi, or Punjabi, and tap the speaker icon on any reply to hear it spoken clearly.",
            bodyHi = "अंग्रेज़ी, हिन्दी या पंजाबी में लिखकर या बोलकर खेती के सवाल पूछें और किसी भी उत्तर को सुनने के लिए स्पीकर आइकन दबाएं।",
            bodyPa = "ਅੰਗਰੇਜ਼ੀ, ਹਿੰਦੀ ਜਾਂ ਪੰਜਾਬੀ ਵਿੱਚ ਲਿਖ ਕੇ ਜਾਂ ਬੋਲ ਕੇ ਸਵਾਲ ਪੁੱਛੋ ਅਤੇ ਜਵਾਬ ਸੁਣਨ ਲਈ ਸਪੀਕਰ ਆਈਕਨ ਦਬਾਓ।",
            tapHintEn = "Tap a starter prompt or speaker icon inside Kisan AI",
            tapHintHi = "किसान AI में सुझाव या स्पीकर आइकन पर टैप करें",
            tapHintPa = "ਕਿਸਾਨ AI ਵਿੱਚ ਸਵਾਲ ਜਾਂ ਸਪੀਕਰ ਆਈਕਨ 'ਤੇ ਟੈਪ ਕਰੋ",
            voiceEn = "Kisan AI answers parcel questions in English, Hindi, and Punjabi. Tap the speaker icon next to any reply to listen hands-free.",
            voiceHi = "किसान AI आपकी भाषा में खेती के सभी सवालों का जवाब देता है और हर जवाब को बोलकर सुना सकता है।",
            voicePa = "ਕਿਸਾਨ AI ਤੁਹਾਡੀ ਭਾਸ਼ਾ ਵਿੱਚ ਖੇਤੀ ਸਵਾਲਾਂ ਦੇ ਜਵਾਬ ਦਿੰਦਾ ਹੈ ਅਤੇ ਹਰ ਜਵਾਬ ਬੋਲ ਕੇ ਸੁਣਾ ਸਕਦਾ ਹੈ।",
        ),
        AgroTourStepSpec(
            route = "profile",
            pageLabelEn = "Profile & Parcels",
            pageLabelHi = "प्रोफ़ाइल और खेत",
            pageLabelPa = "ਪ੍ਰੋਫਾਈਲ ਅਤੇ ਖੇਤ",
            titleEn = "8. Parcel Switcher, Dark Theme & 30-Day Trash",
            titleHi = "8. खेत बदलें, डार्क थीम और 30-दिन रिकवरी",
            titlePa = "8. ਖੇਤ ਬਦਲੋ, ਡਾਰਕ ਥੀਮ ਅਤੇ 30-ਦਿਨ ਰਿਕਵਰੀ",
            bodyEn = "Tap any farm tile in Profile to switch your whole app to that parcel, customize Light/Dark/System theme, set notification channels (Security Alerts stay ON), or restore removed parcels within 30 days.",
            bodyHi = "प्रोफ़ाइल में किसी भी खेत टाइल पर टैप करके खेत बदलें, डार्क/लाइट थीम चुनें, अलर्ट चैनल सेट करें या 30 दिनों के अंदर हटाए गए खेत वापस लाएं।",
            bodyPa = "ਪ੍ਰੋਫਾਈਲ ਵਿੱਚ ਕਿਸੇ ਵੀ ਖੇਤ ਟਾਈਲ 'ਤੇ ਟੈਪ ਕਰਕੇ ਖੇਤ ਬਦਲੋ, ਡਾਰਕ/ਲਾਈਟ ਥੀਮ ਚੁਣੋ, ਅਲਰਟ ਸੈੱਟ ਕਰੋ ਜਾਂ 30 ਦਿਨਾਂ ਵਿੱਚ ਹਟਾਏ ਖੇਤ ਬਹਾਲ ਕਰੋ।",
            tapHintEn = "Tap a parcel tile, Color Theme chip, or Alert switch",
            tapHintHi = "खेत टाइल, थीम बटन या अलर्ट स्विच पर टैप करें",
            tapHintPa = "ਖੇਤ ਟਾਈਲ, ਥੀਮ ਬਟਨ ਜਾਂ ਅਲਰਟ ਸਵਿੱਚ 'ਤੇ ਟੈਪ ਕਰੋ",
            voiceEn = "Finally, in Farm Profile, tap any parcel tile to switch farms, pick Light or Dark mode, customize alerts, or restore deleted parcels within thirty days. Replay this tour anytime from the question mark icon.",
            voiceHi = "अंत में, फ़ार्म प्रोफ़ाइल से आप खेत बदल सकते हैं, डार्क थीम चुन सकते हैं, अलर्ट नियंत्रित कर सकते हैं और हटाए गए खेत वापस ला सकते हैं।",
            voicePa = "ਅੰਤ ਵਿੱਚ, ਫਾਰਮ ਪ੍ਰੋਫਾਈਲ ਤੋਂ ਤੁਸੀਂ ਖੇਤ ਬਦਲ ਸਕਦੇ ਹੋ, ਡਾਰਕ ਥੀਮ ਚੁਣ ਸਕਦੇ ਹੋ ਅਤੇ ਹਟਾਏ ਖੇਤ ਬਹਾਲ ਕਰ ਸਕਦੇ ਹੋ।",
        ),
    )
}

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

    val pulseScale = if (reduceMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "tour_tap")
        val anim by transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "tap_pulse",
        )
        anim
    }

    LaunchedEffect(stepIndex) {
        onNavigateRoute?.invoke(cur.route)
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
                .background(Color.Black.copy(alpha = 0.32f))
                .padding(horizontal = 14.dp, vertical = 20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                                text = "${agroTr(activeLang.code, cur.pageLabelEn, cur.pageLabelHi, cur.pageLabelPa)} · ${stepIndex + 1}/${steps.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.statusGoodText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        TextButton(onClick = { onStopSpeech?.invoke(); onSkip() }) {
                            Text(agroTr(activeLang.code, "Skip", "छोड़ें", "ਛੱਡੋ"))
                        }
                    }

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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = {
                                voiceEnabled = !voiceEnabled
                                if (!voiceEnabled) onStopSpeech?.invoke()
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp),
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
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                        ) {
                            Text(agroTr(activeLang.code, "Replay Audio", "फिर सुनें", "ਦੁਬਾਰਾ ਸੁਣੋ"))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = { autoAdvance = !autoAdvance }) {
                            Text(
                                if (autoAdvance) agroTr(activeLang.code, "Auto ON", "ऑटो चालू", "ਆਟੋ ਚਾਲੂ")
                                else agroTr(activeLang.code, "Auto OFF", "ऑटो बंद", "ਆਟੋ ਬੰਦ"),
                            )
                        }
                    }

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
