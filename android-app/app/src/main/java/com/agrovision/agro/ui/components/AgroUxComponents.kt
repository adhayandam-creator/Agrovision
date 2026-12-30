package com.agrovision.agro.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt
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

@Stable
class AgroTourTargetRegistry {
    val bounds = mutableStateMapOf<String, Rect>()

    fun register(key: String, rect: Rect) {
        if (rect.width > 0f && rect.height > 0f) {
            bounds[key] = rect
        }
    }

    fun unregister(key: String) {
        bounds.remove(key)
    }
}

val LocalAgroTourRegistry = compositionLocalOf<AgroTourTargetRegistry?> { null }
val LocalAgroTourActiveTargetKey = compositionLocalOf<String?> { null }

fun Modifier.agroTourTarget(key: String): Modifier = composed {
    val registry = LocalAgroTourRegistry.current
    DisposableEffect(key, registry) {
        onDispose { registry?.unregister(key) }
    }
    if (registry == null) {
        this
    } else {
        this.onGloballyPositioned { coords ->
            if (coords.isAttached) {
                registry.register(key, coords.boundsInRoot())
            }
        }
    }
}

data class AgroTourStepSpec(
    val route: String,
    val targetKey: String,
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
            targetKey = "tour_lang_pill",
            pageLabelEn = "Dashboard · Language",
            pageLabelHi = "डैशबोर्ड · भाषा",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · ਭਾਸ਼ਾ",
            titleEn = "1. Language Switcher, Alerts & Profile",
            titleHi = "1. भाषा चुनें, अलर्ट घंटी और प्रोफ़ाइल",
            titlePa = "1. ਭਾਸ਼ਾ ਬਦਲੋ, ਅਲਰਟ ਘੰਟੀ ਅਤੇ ਪ੍ਰੋਫਾਈਲ",
            bodyEn = "Tap the highlighted EN / हिं / ਪੰ button above to change language anytime without reloading.",
            bodyHi = "बिना रीलोड हुए कभी भी अंग्रेज़ी, हिन्दी या पंजाबी चुनने के लिए ऊपर हाइलाइट किए गए EN / हिं / ਪੰ बटन को दबाएँ।",
            bodyPa = "ਬਿਨਾਂ ਰੀਲੋਡ ਕੀਤੇ ਅੰਗਰੇਜ਼ੀ, ਹਿੰਦੀ ਜਾਂ ਪੰਜਾਬੀ ਚੁਣਨ ਲਈ ਉੱਪਰ ਦਿਖਾਏ EN / हिं / ਪੰ ਬਟਨ ਨੂੰ ਦਬਾਓ।",
            tapHintEn = "Tap inside the glowing box to switch Language",
            tapHintHi = "भाषा बदलने के लिए चमकते बॉक्स के अंदर दबाएँ",
            tapHintPa = "ਭਾਸ਼ਾ ਬਦਲਣ ਲਈ ਚਮਕਦੇ ਬਾਕਸ ਦੇ ਅੰਦਰ ਦਬਾਓ",
            voiceEn = "Welcome to AGROVISION. Tap inside the highlighted language box at the top bar to switch English, Hindi, or Punjabi instantaneously.",
            voiceHi = "एग्रोविज़न में आपका स्वागत है। ऊपर हाइलाइट किए गए भाषा बटन को दबाकर आप तुरंत हिन्दी या पंजाबी चुन सकते हैं।",
            voicePa = "ਐਗਰੋਵਿਜ਼ਨ ਵਿੱਚ ਤੁਹਾਡਾ ਸਵਾਗਤ ਹੈ। ਉੱਪਰ ਦਿਖਾਏ ਭਾਸ਼ਾ ਬਟਨ ਨੂੰ ਦਬਾ ਕੇ ਤੁਸੀਂ ਤੁਰੰਤ ਭਾਸ਼ਾ ਬਦਲ ਸਕਦੇ ਹੋ।",
        ),
        AgroTourStepSpec(
            route = "dashboard",
            targetKey = "tour_search_btn",
            pageLabelEn = "Dashboard · Search",
            pageLabelHi = "डैशबोर्ड · खोज",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · ਖੋਜ",
            titleEn = "2. Instant Global Search",
            titleHi = "2. त्वरित वैश्विक खोज",
            titlePa = "2. ਤੁਰੰਤ ਗਲੋਬਲ ਖੋਜ",
            bodyEn = "Tap the highlighted Magnifier button to open Global Search for parcels, scan reports, and your planted crop.",
            bodyHi = "अपने खेत, जांच रिपोर्ट और बोई गई फसल खोजने के लिए ऊपर हाइलाइट किए गए खोज लेंस आइकन को दबाएँ।",
            bodyPa = "ਆਪਣੇ ਖੇਤ, ਜਾਂਚ ਰਿਪੋਰਟਾਂ ਅਤੇ ਬੀਜੀ ਫ਼ਸਲ ਲੱਭਣ ਲਈ ਉੱਪਰ ਦਿਖਾਏ ਖੋਜ ਆਈਕਨ ਨੂੰ ਦਬਾਓ।",
            tapHintEn = "Tap inside the glowing box to open Global Search",
            tapHintHi = "खोज बार खोलने के लिए चमकता आइकन दबाएँ",
            tapHintPa = "ਖੋਜ ਖੋਲ੍ਹਣ ਲਈ ਚਮਕਦਾ ਆਈਕਨ ਦਬਾਓ",
            voiceEn = "Tap the highlighted search button at the top bar anytime to jump straight to any farm parcel, scan report, or your planted crop.",
            voiceHi = "ऊपर हाइलाइट किए गए खोज आइकन को दबाकर आप तुरंत अपने खेत, रिपोर्ट या फसल की जानकारी खोल सकते हैं।",
            voicePa = "ਉੱਪਰ ਦਿਖਾਏ ਖੋਜ ਬਟਨ ਨੂੰ ਦਬਾ ਕੇ ਤੁਸੀਂ ਤੁਰੰਤ ਆਪਣੇ ਖੇਤ, ਰਿਪੋਰਟ ਜਾਂ ਫ਼ਸਲ ਤੱਕ ਜਾ ਸਕਦੇ ਹੋ।",
        ),
        AgroTourStepSpec(
            route = "dashboard",
            targetKey = "tour_sgi_btn",
            pageLabelEn = "Dashboard · SGI Risk",
            pageLabelHi = "डैशबोर्ड · SGI जोखिम",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · SGI ਜੋਖ਼ਮ",
            titleEn = "3. Sporulation SGI Risk (?)",
            titleHi = "3. SGI रोग सूचकांक (?)",
            titlePa = "3. SGI ਬਿਮਾਰੀ ਸੂਚਕ ਅੰਕ (?)",
            bodyEn = "Tap the highlighted (?) button beside Sporulation SGI to open and read the full fungal germination breakdown.",
            bodyHi = "फफूंद रोग जोखिम (0–10) का पूरा विवरण पढ़ने के लिए हाइलाइट किए गए (?) आइकन को दबाएँ।",
            bodyPa = "ਉੱਲੀ ਬਿਮਾਰੀ ਖ਼ਤਰੇ (0–10) ਦਾ ਵੇਰਵਾ ਪੜ੍ਹਨ ਲਈ ਦਿਖਾਏ (?) ਆਈਕਨ ਨੂੰ ਦਬਾਓ।",
            tapHintEn = "Tap the glowing (?) icon to inspect SGI details",
            tapHintHi = "SGI जानकारी देखने के लिए चमकता (?) बटन दबाएँ",
            tapHintPa = "SGI ਵੇਰਵੇ ਵੇਖਣ ਲਈ ਚਮਕਦਾ (?) ਬਟਨ ਦਬਾਓ",
            voiceEn = "Tap the highlighted question mark inside the Sporulation SGI card to read the fungal spread explanation.",
            voiceHi = "SGI जोखिम को विस्तार से समझने के लिए चमकते (?) बटन को दबाएँ।",
            voicePa = "SGI ਖ਼ਤਰੇ ਨੂੰ ਸਮਝਣ ਲਈ ਚਮਕਦੇ (?) ਬਟਨ ਨੂੰ ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "diagnosis",
            targetKey = "tour_diag_capture",
            pageLabelEn = "Diagnosis Lab",
            pageLabelHi = "निदान लैब",
            pageLabelPa = "ਜਾਂਚ ਲੈਬ",
            titleEn = "4. Vision AI Crop Diagnosis Lab",
            titleHi = "4. विज़न AI फसल रोग जांच लैब",
            titlePa = "4. ਵਿਜ਼ਨ AI ਫ਼ਸਲ ਬਿਮਾਰੀ ਜਾਂਚ ਲੈਬ",
            bodyEn = "First-time scans begin here! Tap Camera or Gallery inside the highlighted box to scan a leaf and get disease confidence & treatment.",
            bodyHi = "पहली जांच यहाँ से शुरू करें! पत्ती की फ़ोटो लेने या चुनने के लिए चमकते कैमरा / गैलरी बॉक्स में दबाएँ।",
            bodyPa = "ਪਹਿਲੀ ਜਾਂਚ ਇੱਥੋਂ ਸ਼ੁਰੂ ਕਰੋ! ਪੱਤੇ ਦੀ ਫੋਟੋ ਲੈਣ ਜਾਂ ਚੁਣਨ ਲਈ ਚਮਕਦੇ ਕੈਮਰਾ / ਗੈਲਰੀ ਬਾਕਸ ਵਿੱਚ ਦਬਾਓ।",
            tapHintEn = "Tap Camera or Pick Image inside the glowing box",
            tapHintHi = "बॉक्स के अंदर कैमरा या गैलरी बटन दबाएँ",
            tapHintPa = "ਬਾਕਸ ਅੰਦਰ ਕੈਮਰਾ ਜਾਂ ਗੈਲਰੀ ਬਟਨ ਦਬਾਓ",
            voiceEn = "First-time scans begin in Vision AI Diagnosis Lab. Tap inside the highlighted box to take a leaf photo or select one from gallery.",
            voiceHi = "पहली जांच निदान लैब में होती है। पत्ती की फ़ोटो लेने के लिए चमकते बॉक्स के अंदर दबाएँ।",
            voicePa = "ਪਹਿਲੀ ਜਾਂਚ ਨਿਦਾਨ ਲੈਬ ਵਿੱਚ ਹੁੰਦੀ ਹੈ। ਪੱਤੇ ਦੀ ਫੋਟੋ ਲੈਣ ਲਈ ਦਿਖਾਏ ਬਾਕਸ ਵਿੱਚ ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "dashboard",
            targetKey = "tour_recent_reports",
            pageLabelEn = "Dashboard · Recent Scans",
            pageLabelHi = "डैशबोर्ड · हालिया जांच",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · ਤਾਜ਼ਾ ਜਾਂਚਾਂ",
            titleEn = "5. Recent Reports & View Report",
            titleHi = "5. हालिया जांच और रिपोर्ट देखें",
            titlePa = "5. ਤਾਜ਼ਾ ਜਾਂਚਾਂ ਅਤੇ ਰਿਪੋਰਟ ਵੇਖੋ",
            bodyEn = "After scanning a leaf, reports appear in the highlighted section below. Tap View Report on any card for full treatment & PDF.",
            bodyHi = "पत्ती स्कैन करने के बाद रिपोर्ट नीचे इस खंड में दिखती हैं। पूरा उपचार देखने के लिए कार्ड पर 'View Report' दबाएँ।",
            bodyPa = "ਪੱਤਾ ਸਕੈਨ ਕਰਨ ਤੋਂ ਬਾਅਦ ਰਿਪੋਰਟਾਂ ਹੇਠਾਂ ਇਸ ਹਿੱਸੇ ਵਿੱਚ ਦਿਸਦੀਆਂ ਹਨ। ਵੇਰਵੇ ਲਈ 'View Report' ਦਬਾਓ।",
            tapHintEn = "Tap inside the highlighted Recent Reports section",
            tapHintHi = "रिपोर्ट खोलने के लिए हाइलाइट किए गए कार्ड पर दबाएँ",
            tapHintPa = "ਰਿਪੋਰਟ ਖੋਲ੍ਹਣ ਲਈ ਦਿਖਾਏ ਕਾਰਡ 'ਤੇ ਦਬਾਓ",
            voiceEn = "Completed scans stay here under Recent Diagnosis Reports. Tap View Report inside the highlighted section to inspect treatment and dosage.",
            voiceHi = "जांच पूरी होने के बाद सभी रिपोर्ट यहाँ दिखती हैं। पूरा विवरण देखने के लिए हाइलाइट किए गए कार्ड पर टैप करें।",
            voicePa = "ਜਾਂਚ ਤੋਂ ਬਾਅਦ ਰਿਪੋਰਟਾਂ ਇੱਥੇ ਦਿਸਦੀਆਂ ਹਨ। ਪੂਰਾ ਵੇਰਵਾ ਵੇਖਣ ਲਈ ਦਿਖਾਏ ਕਾਰਡ 'ਤੇ ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "dashboard",
            targetKey = "tour_voice_briefing",
            pageLabelEn = "Dashboard · Voice Briefing",
            pageLabelHi = "डैशबोर्ड · वॉयस सलाह",
            pageLabelPa = "ਡੈਸ਼ਬੋਰਡ · ਵਾਇਸ ਸਲਾਹ",
            titleEn = "6. Listen Advisory & 24h Curve",
            titleHi = "6. सलाह सुनें और 24-घंटे वक्र",
            titlePa = "6. ਸਲਾਹ ਸੁਣੋ ਅਤੇ 24-ਘੰਟੇ ਗ੍ਰਾਫ",
            bodyEn = "Tap the highlighted Listen Advisory button to hear today's irrigation and spray recommendations spoken in your chosen language.",
            bodyHi = "आज की खेती सलाह अपनी भाषा में सुनने के लिए हाइलाइट किए गए 'Listen' बटन को दबाएँ।",
            bodyPa = "ਅੱਜ ਦੀ ਖੇਤੀ ਸਲਾਹ ਆਪਣੀ ਭਾਸ਼ਾ ਵਿੱਚ ਸੁਣਨ ਲਈ ਦਿਖਾਏ 'Listen' ਬਟਨ ਨੂੰ ਦਬਾਓ।",
            tapHintEn = "Tap the glowing Listen button to test voice advisory",
            tapHintHi = "आवाज़ में सलाह सुनने के लिए चमकते Listen बटन को दबाएँ",
            tapHintPa = "ਆਵਾਜ਼ ਵਿੱਚ ਸਲਾਹ ਸੁਣਨ ਲਈ ਚਮਕਦੇ Listen ਬਟਨ ਨੂੰ ਦਬਾਓ",
            voiceEn = "Tap the highlighted Listen button anytime to hear today's agronomic and spray advisory spoken aloud.",
            voiceHi = "आज की खेती सलाह बोलकर सुनने के लिए हाइलाइट किए गए बटन को दबाएँ।",
            voicePa = "ਅੱਜ ਦੀ ਸਲਾਹ ਬੋਲ ਕੇ ਸੁਣਨ ਲਈ ਦਿਖਾਏ ਬਟਨ ਨੂੰ ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "geospatial",
            targetKey = "tour_gis_satellite",
            pageLabelEn = "GIS Satellite Map",
            pageLabelHi = "GIS सैटेलाइट नक्शा",
            pageLabelPa = "GIS ਸੈਟੇਲਾਈਟ ਨਕਸ਼ਾ",
            titleEn = "7. Satellite GIS Centered on Your Parcel",
            titleHi = "7. आपके खेत पर केंद्रित सैटेलाइट GIS",
            titlePa = "7. ਤੁਹਾਡੇ ਖੇਤ 'ਤੇ ਕੇਂਦਰਿਤ ਸੈਟੇਲਾਈਟ GIS",
            bodyEn = "Opens on Satellite view focused on your parcel! Tap Satellite / Street chips inside the highlighted box to switch layers.",
            bodyHi = "नक्शा सीधे आपके खेत पर सैटेलाइट व्यू के साथ खुलता है। परत बदलने के लिए चमकते बॉक्स के अंदर दबाएँ।",
            bodyPa = "ਨਕਸ਼ਾ ਤੁਹਾਡੇ ਖੇਤ 'ਤੇ ਸੈਟੇਲਾਈਟ ਦ੍ਰਿਸ਼ ਨਾਲ ਖੁੱਲ੍ਹਦਾ ਹੈ। ਪਰਤ ਬਦਲਣ ਲਈ ਚਮਕਦੇ ਬਾਕਸ ਅੰਦਰ ਦਬਾਓ।",
            tapHintEn = "Tap Satellite / Street in the glowing box",
            tapHintHi = "चमकते बॉक्स में सैटेलाइट / स्ट्रीट चिप दबाएँ",
            tapHintPa = "ਚਮਕਦੇ ਬਾਕਸ ਵਿੱਚ ਸੈਟੇਲਾਈਟ / ਸਟ੍ਰੀਟ ਦਬਾਓ",
            voiceEn = "Your GIS Farm Map defaults to Satellite imagery focused on your parcel. Tap the highlighted layer controls to switch map views.",
            voiceHi = "GIS मानचित्र सैटेलाइट दृश्य पर खुलता है। व्यू बदलने के लिए हाइलाइट किए गए बटन दबाएँ।",
            voicePa = "GIS ਨਕਸ਼ਾ ਸੈਟੇਲਾਈਟ ਦ੍ਰਿਸ਼ 'ਤੇ ਖੁੱਲ੍ਹਦਾ ਹੈ। ਨਕਸ਼ਾ ਬਦਲਣ ਲਈ ਦਿਖਾਏ ਬਟਨ ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "analytics",
            targetKey = "tour_analytics_sync",
            pageLabelEn = "Analytics · Sync Now",
            pageLabelHi = "एनालिटिक्स · सिंक",
            pageLabelPa = "ਵਿਸ਼ਲੇਸ਼ਣ · ਸਿੰਕ",
            titleEn = "8. Daily Sporulation Prediction Sync",
            titleHi = "8. दैनिक रोग पूर्वानुमान सिंक",
            titlePa = "8. ਰੋਜ਼ਾਨਾ ਭਵਿੱਖਬਾਣੀ ਸਿੰਕ",
            bodyEn = "Tap the highlighted Sync Now button to pull fresh live Open-Meteo weather and recompute 7-day disease risk for your parcel.",
            bodyHi = "अपने खेत के लिए ताज़ा मौसम और 7-दिन रोग पूर्वानुमान अपडेट करने के लिए चमकते 'Sync Now' बटन को दबाएँ।",
            bodyPa = "ਆਪਣੇ ਖੇਤ ਲਈ ਤਾਜ਼ਾ ਮੌਸਮ ਅਤੇ 7-ਦਿਨ ਬਿਮਾਰੀ ਅਨੁਮਾਨ ਲੈਣ ਲਈ ਚਮਕਦੇ 'Sync Now' ਬਟਨ ਨੂੰ ਦਬਾਓ।",
            tapHintEn = "Tap the glowing Sync Now button",
            tapHintHi = "डेटा सिंक करने के लिए चमकता 'Sync Now' बटन दबाएँ",
            tapHintPa = "ਡਾਟਾ ਸਿੰਕ ਕਰਨ ਲਈ ਚਮਕਦਾ 'Sync Now' ਬਟਨ ਦਬਾਓ",
            voiceEn = "In Analytics, tap the highlighted Sync Now button to pull live meteorology and update seven-day sporulation risk.",
            voiceHi = "ताज़ा मौसम और रोग पूर्वानुमान अपडेट करने के लिए चमकते 'Sync Now' बटन को दबाएँ।",
            voicePa = "ਤਾਜ਼ਾ ਮੌਸਮ ਅਤੇ ਬਿਮਾਰੀ ਅਨੁਮਾਨ ਲਈ ਚਮਕਦੇ 'Sync Now' ਬਟਨ ਨੂੰ ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "analytics",
            targetKey = "tour_mandi_refresh",
            pageLabelEn = "Analytics · Live Mandi",
            pageLabelHi = "एनालिटिक्स · लाइव मंडी",
            pageLabelPa = "ਵਿਸ਼ਲੇਸ਼ਣ · ਲਾਈਵ ਮੰਡੀ",
            titleEn = "9. Live Mandi Spot Rates Refresh",
            titleHi = "9. लाइव मंडी भाव रीफ़्रेश",
            titlePa = "9. ਲਾਈਵ ਮੰਡੀ ਭਾਅ ਰੀਫ੍ਰੈਸ਼",
            bodyEn = "Viewing Mandi MSP rates against Government MSP. Tap the highlighted Refresh icon anytime for instantaneous spot price updates.",
            bodyHi = "सरकारी MSP के साथ ताज़ा मंडी भाव देखें। तुरंत नए भाव लाने के लिए ऊपर चमकते रीफ़्रेश आइकन को दबाएँ।",
            bodyPa = "ਸਰਕਾਰੀ MSP ਦੇ ਨਾਲ ਤਾਜ਼ਾ ਮੰਡੀ ਭਾਅ ਵੇਖੋ। ਤੁਰੰਤ ਨਵੇਂ ਭਾਅ ਲਈ ਚਮਕਦੇ ਰੀਫ੍ਰੈਸ਼ ਆਈਕਨ ਨੂੰ ਦਬਾਓ।",
            tapHintEn = "Tap the glowing Refresh icon to update Mandi rates",
            tapHintHi = "भाव ताज़ा करने के लिए चमकता रीफ़्रेश आइकन दबाएँ",
            tapHintPa = "ਭਾਅ ਤਾਜ਼ਾ ਕਰਨ ਲਈ ਚਮਕਦਾ ਰੀਫ੍ਰੈਸ਼ ਆਈਕਨ ਦਬਾਓ",
            voiceEn = "Under the Mandi MSP tab, compare live market rates with support prices, and tap the highlighted refresh button anytime.",
            voiceHi = "मंडी MSP टैब में ताज़ा भाव अपडेट करने के लिए हाइलाइट किए गए रीफ़्रेश आइकन को दबाएँ।",
            voicePa = "ਮੰਡੀ MSP ਟੈਬ ਵਿੱਚ ਤਾਜ਼ਾ ਭਾਅ ਲਈ ਦਿਖਾਏ ਰੀਫ੍ਰੈਸ਼ ਬਟਨ ਨੂੰ ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "advisory",
            targetKey = "tour_my_crop",
            pageLabelEn = "My Planted Crop",
            pageLabelHi = "मेरी फसल सलाह",
            pageLabelPa = "ਮੇਰੀ ਫ਼ਸਲ ਸਲਾਹ",
            titleEn = "10. Scoped My Planted Crop Guide",
            titleHi = "10. मेरी बोई गई फसल गाइड",
            titlePa = "10. ਮੇਰੀ ਬੀਜੀ ਫ਼ਸਲ ਗਾਈਡ",
            bodyEn = "Focused strictly on crops planted in your parcels. Tap the highlighted crop card for N-P-K doses, soil pH, and fertilizers.",
            bodyHi = "यहाँ केवल आपके खेत में बोई फसल का विवरण दिखता है। N-P-K और खाद नियम देखने के लिए हाइलाइट किए गए कार्ड को दबाएँ।",
            bodyPa = "ਇੱਥੇ ਸਿਰਫ਼ ਤੁਹਾਡੇ ਖੇਤਾਂ ਵਿੱਚ ਬੀਜੀ ਫ਼ਸਲ ਦਾ ਵੇਰਵਾ ਦਿਸਦਾ ਹੈ। ਵੇਰਵੇ ਲਈ ਦਿਖਾਏ ਕਾਰਡ ਨੂੰ ਦਬਾਓ।",
            tapHintEn = "Tap the highlighted crop card inside the glowing box",
            tapHintHi = "नियम खोलने के लिए चमकते बॉक्स में फसल कार्ड दबाएँ",
            tapHintPa = "ਨਿਯਮ ਖੋਲ੍ਹਣ ਲਈ ਚਮਕਦੇ ਬਾਕਸ ਵਿੱਚ ਫ਼ਸਲ ਕਾਰਡ ਦਬਾਓ",
            voiceEn = "Your Crop Guide shows protocols strictly for the crops planted in your parcels. Tap the highlighted card to open its full sheet.",
            voiceHi = "फ़सल गाइड में केवल आपकी बोई गई फसल की जानकारी दिखती है। पूरा विवरण खोलने के लिए कार्ड पर टैप करें।",
            voicePa = "ਫ਼ਸਲ ਗਾਈਡ ਵਿੱਚ ਸਿਰਫ਼ ਤੁਹਾਡੀ ਬੀਜੀ ਫ਼ਸਲ ਦਾ ਵੇਰਵਾ ਦਿਸਦਾ ਹੈ। ਪੂਰੀ ਜਾਣਕਾਰੀ ਲਈ ਕਾਰਡ 'ਤੇ ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "assistant",
            targetKey = "tour_kisan_prompt",
            pageLabelEn = "Kisan AI Chat",
            pageLabelHi = "किसान AI सहायक",
            pageLabelPa = "ਕਿਸਾਨ AI ਸਹਾਇਕ",
            titleEn = "11. Kisan AI Quick Starter Prompts",
            titleHi = "11. किसान AI और त्वरित सुझाव",
            titlePa = "11. ਕਿਸਾਨ AI ਅਤੇ ਤਿਆਰ ਸਵਾਲ",
            bodyEn = "Tap any starter prompt inside the highlighted bar (or use the mic) to get instant multilingual advice for your crop.",
            bodyHi = "तुरंत खेती सलाह पाने के लिए हाइलाइट किए गए बॉक्स में किसी भी प्रश्न चिप को दबाएँ या माइक का उपयोग करें।",
            bodyPa = "ਤੁਰੰਤ ਸਲਾਹ ਲੈਣ ਲਈ ਦਿਖਾਏ ਬਾਕਸ ਵਿੱਚ ਕਿਸੇ ਵੀ ਸਵਾਲ ਚਿੱਪ ਨੂੰ ਦਬਾਓ ਜਾਂ ਮਾਈਕ ਵਰਤੋ।",
            tapHintEn = "Tap a Starter Prompt chip inside the glowing box",
            tapHintHi = "चमकते बॉक्स के अंदर कोई भी त्वरित प्रश्न चिप दबाएँ",
            tapHintPa = "ਚਮਕਦੇ ਬਾਕਸ ਅੰਦਰ ਕੋਈ ਵੀ ਸਵਾਲ ਚਿੱਪ ਦਬਾਓ",
            voiceEn = "In Kisan AI, tap any quick starter prompt inside the highlighted bar for an instant tailored response.",
            voiceHi = "किसान AI में तुरंत जवाब पाने के लिए हाइलाइट की गई पट्टी में किसी भी सुझाव को दबाएँ।",
            voicePa = "ਕਿਸਾਨ AI ਵਿੱਚ ਤੁਰੰਤ ਜਵਾਬ ਲਈ ਦਿਖਾਈ ਗਈ ਪੱਟੀ ਵਿੱਚ ਕਿਸੇ ਵੀ ਸਵਾਲ ਨੂੰ ਦਬਾਓ।",
        ),
        AgroTourStepSpec(
            route = "profile",
            targetKey = "tour_parcel_switcher",
            pageLabelEn = "Profile · Parcels",
            pageLabelHi = "प्रोफ़ाइल · खेत",
            pageLabelPa = "ਪ੍ਰੋਫਾਈਲ · ਖੇਤ",
            titleEn = "12. Parcel Switcher, Add Farm & Theme",
            titleHi = "12. खेत स्विचर, नया खेत और थीम",
            titlePa = "12. ਖੇਤ ਸਵਿੱਚਰ, ਨਵਾਂ ਖੇਤ ਅਤੇ ਥੀਮ",
            bodyEn = "Tap a parcel tile in the highlighted switcher to monitor it across the app, or tap + Add Farm to register another parcel.",
            bodyHi = "सक्रिय खेत बदलने या नया खेत जोड़ने के लिए हाइलाइट किए गए बॉक्स में किसी टाइल या '+ Add Farm' को दबाएँ।",
            bodyPa = "ਖੇਤ ਬਦਲਣ ਜਾਂ ਨਵਾਂ ਖੇਤ ਜੋੜਨ ਲਈ ਦਿਖਾਏ ਬਾਕਸ ਵਿੱਚ ਟਾਈਲ ਜਾਂ '+ Add Farm' ਦਬਾਓ।",
            tapHintEn = "Tap a parcel tile or + Add inside the glowing box",
            tapHintHi = "बॉक्स के अंदर किसी खेत टाइल या '+' को दबाएँ",
            tapHintPa = "ਬਾਕਸ ਅੰਦਰ ਕਿਸੇ ਖੇਤ ਟਾਈਲ ਜਾਂ '+' ਨੂੰ ਦਬਾਓ",
            voiceEn = "Finally, in Farm Profile, tap any highlighted parcel tile to switch farms or add a new parcel. Tap Finish to exit the tour.",
            voiceHi = "अंत में, फ़ार्म प्रोफ़ाइल से आप खेत बदल सकते हैं या नया खेत जोड़ सकते हैं। बाहर निकलने के लिए 'टूर पूरा करें' दबाएँ।",
            voicePa = "ਅੰਤ ਵਿੱਚ, ਫਾਰਮ ਪ੍ਰੋਫਾਈਲ ਤੋਂ ਤੁਸੀਂ ਖੇਤ ਬਦਲ ਸਕਦੇ ਹੋ ਜਾਂ ਨਵਾਂ ਖੇਤ ਜੋੜ ਸਕਦੇ ਹੋ।",
        ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgroOnboardingTourOverlay(
    stepIndex: Int,
    onStepChange: (Int) -> Unit,
    targetRect: Rect?,
    langCode: String = "en",
    onNavigateRoute: ((String) -> Unit)? = null,
    onSelectLanguage: ((AppLanguage) -> Unit)? = null,
    onSpeakText: ((String, String) -> Unit)? = null,
    onStopSpeech: (() -> Unit)? = null,
    onSkip: () -> Unit,
    onComplete: () -> Unit,
) {
    var voiceEnabled by remember { mutableStateOf(true) }
    var autoAdvance by remember { mutableStateOf(false) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }

    val steps = AgroTourCatalog.steps
    val safeIdx = stepIndex.coerceIn(0, steps.lastIndex)
    val cur = steps[safeIdx]
    val activeLang = AppLanguage.fromCode(langCode)
    val reduceMotion = rememberReducedMotion()
    val colors = AgroThemeTokens.colors
    val density = LocalDensity.current
    val bodyScroll = rememberScrollState()

    val pulseProgress = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "tour_enclosure")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "enclosure_pulse",
        )
        anim
    }

    LaunchedEffect(safeIdx) {
        onNavigateRoute?.invoke(cur.route)
        bodyScroll.scrollTo(0)
    }

    LaunchedEffect(safeIdx, activeLang.code, voiceEnabled) {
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

    LaunchedEffect(safeIdx, autoAdvance, voiceEnabled) {
        if (autoAdvance && safeIdx < steps.lastIndex) {
            delay(10500)
            onStepChange((safeIdx + 1).coerceAtMost(steps.lastIndex))
        }
    }

    val padPx = with(density) { 6.dp.toPx() }
    val cornerPx = with(density) { 14.dp.toPx() }
    val localCutout: Rect? = remember(targetRect, overlayOrigin, rootSize) {
        if (targetRect == null || rootSize.width <= 0 || rootSize.height <= 0) {
            null
        } else {
            val shifted = targetRect.translate(-overlayOrigin.x, -overlayOrigin.y)
            Rect(
                left = (shifted.left - padPx).coerceIn(0f, rootSize.width.toFloat()),
                top = (shifted.top - padPx).coerceIn(0f, rootSize.height.toFloat()),
                right = (shifted.right + padPx).coerceIn(0f, rootSize.width.toFloat()),
                bottom = (shifted.bottom + padPx).coerceIn(0f, rootSize.height.toFloat()),
            ).takeIf { it.width > 4f && it.height > 4f }
        }
    }

    val targetInLowerHalf = localCutout != null && rootSize.height > 0 && localCutout.center.y >= rootSize.height * 0.52f
    val ringColor = MaterialTheme.colorScheme.primary
    val outerGlowColor = Color(0xFFDCE89A)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
            .onGloballyPositioned { coords ->
                if (coords.isAttached) overlayOrigin = coords.positionInRoot()
            },
    ) {
        // 1. Visual Dim Scrim with Clear Cutout + Glowing Pulsing Enclosure Box
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.44f))
            if (localCutout != null) {
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(localCutout.left, localCutout.top),
                    size = Size(localCutout.width, localCutout.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear,
                )
                val pulseWidth = (3f + 3f * pulseProgress) * density.density
                drawRoundRect(
                    color = outerGlowColor.copy(alpha = 0.45f + 0.35f * pulseProgress),
                    topLeft = Offset(localCutout.left - 3f, localCutout.top - 3f),
                    size = Size(localCutout.width + 6f, localCutout.height + 6f),
                    cornerRadius = CornerRadius(cornerPx + 3f, cornerPx + 3f),
                    style = Stroke(width = pulseWidth + 4f),
                )
                drawRoundRect(
                    color = ringColor,
                    topLeft = Offset(localCutout.left, localCutout.top),
                    size = Size(localCutout.width, localCutout.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }

        // 2. Absorb stray taps ONLY outside cutout so touches inside the cutout hit the real button directly!
        if (localCutout != null && rootSize.width > 0 && rootSize.height > 0) {
            val eatStrayTaps = Modifier.pointerInput(localCutout) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            val wDp = with(density) { rootSize.width.toDp() }
            val cLeftDp = with(density) { localCutout.left.toDp() }
            val cTopDp = with(density) { localCutout.top.toDp() }
            val cHeightDp = with(density) { localCutout.height.toDp() }
            val remBottomDp = with(density) { (rootSize.height - localCutout.bottom).coerceAtLeast(0f).toDp() }
            val remRightDp = with(density) { (rootSize.width - localCutout.right).coerceAtLeast(0f).toDp() }

            if (localCutout.top > 0f) {
                Box(modifier = Modifier.fillMaxWidth().height(cTopDp).then(eatStrayTaps))
            }
            if (remBottomDp > 0.dp) {
                Box(modifier = Modifier.offset { IntOffset(0, localCutout.bottom.roundToInt()) }.width(wDp).height(remBottomDp).then(eatStrayTaps))
            }
            if (localCutout.left > 0f) {
                Box(modifier = Modifier.offset { IntOffset(0, localCutout.top.roundToInt()) }.width(cLeftDp).height(cHeightDp).then(eatStrayTaps))
            }
            if (remRightDp > 0.dp) {
                Box(modifier = Modifier.offset { IntOffset(localCutout.right.roundToInt(), localCutout.top.roundToInt()) }.width(remRightDp).height(cHeightDp).then(eatStrayTaps))
            }

            // Floating "Press this" cue badge anchored right next to the highlighted box
            val badgeBelow = localCutout.top < with(density) { 120.dp.toPx() }
            val badgeX = localCutout.left.roundToInt().coerceIn(
                with(density) { 8.dp.roundToPx() },
                (rootSize.width - with(density) { 160.dp.roundToPx() }).coerceAtLeast(with(density) { 8.dp.roundToPx() }),
            )
            val badgeY = if (badgeBelow) {
                (localCutout.bottom + with(density) { 6.dp.toPx() }).roundToInt()
            } else {
                (localCutout.top - with(density) { 36.dp.toPx() }).roundToInt().coerceAtLeast(with(density) { 28.dp.roundToPx() })
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 6.dp,
                modifier = Modifier.offset { IntOffset(badgeX, badgeY) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = agroTr(activeLang.code, "Press this", "इसे दबाएँ", "ਇਸ ਨੂੰ ਦਬਾਓ"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }

        // 3. Compact Smart-Positioned Tour Instruction Card (opposite half from target)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .align(if (targetInLowerHalf) Alignment.TopCenter else Alignment.BottomCenter)
                .then(if (targetInLowerHalf) Modifier.statusBarsPadding() else Modifier.navigationBarsPadding())
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .fillMaxWidth()
                .heightIn(max = 340.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                            text = "${agroTr(activeLang.code, cur.pageLabelEn, cur.pageLabelHi, cur.pageLabelPa)} · ${safeIdx + 1}/${steps.size}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.statusGoodText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    TextButton(onClick = { onStopSpeech?.invoke(); onSkip() }) {
                        Text(agroTr(activeLang.code, "Skip", "छोड़ें", "ਛੱਡੋ"))
                    }
                }

                LinearProgressIndicator(
                    progress = { (safeIdx + 1).toFloat() / steps.size.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)),
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(bodyScroll),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = agroTr(activeLang.code, cur.titleEn, cur.titleHi, cur.titlePa),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.textPrimary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = agroTr(activeLang.code, cur.bodyEn, cur.bodyHi, cur.bodyPa),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.statusWarnBg,
                        border = BorderStroke(1.dp, colors.statusWarnBorder),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Outlined.TouchApp,
                                contentDescription = null,
                                tint = colors.statusWarnText,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = agroTr(activeLang.code, cur.tapHintEn, cur.tapHintHi, cur.tapHintPa),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.statusWarnText,
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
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
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                voiceEnabled = !voiceEnabled
                                if (!voiceEnabled) onStopSpeech?.invoke()
                            },
                            modifier = Modifier.height(34.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = if (voiceEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (voiceEnabled) agroTr(activeLang.code, "Voice ON", "आवाज़ चालू", "ਆਵਾਜ਼ ਚਾਲੂ")
                                else agroTr(activeLang.code, "Muted", "म्यूट", "ਮਿਊਟ"),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        TextButton(
                            onClick = {
                                voiceEnabled = true
                                val script = when (activeLang) {
                                    AppLanguage.HI -> cur.voiceHi
                                    AppLanguage.PA -> cur.voicePa
                                    AppLanguage.EN -> cur.voiceEn
                                }
                                onSpeakText?.invoke(script, activeLang.code)
                            },
                            modifier = Modifier.height(34.dp),
                        ) {
                            Text(agroTr(activeLang.code, "Replay", "सुनें", "ਸੁਣੋ"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                HorizontalDivider(color = colors.borderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (safeIdx > 0) {
                        TextButton(onClick = { onStepChange(safeIdx - 1) }) {
                            Text(agroTr(activeLang.code, "← Back", "← पिछला", "← ਪਿਛਲਾ"))
                        }
                    } else {
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Button(
                        onClick = {
                            if (safeIdx < steps.lastIndex) {
                                onStepChange(safeIdx + 1)
                            } else {
                                onStopSpeech?.invoke()
                                onComplete()
                            }
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 42.dp),
                    ) {
                        Text(
                            if (safeIdx < steps.lastIndex) agroTr(activeLang.code, "Next →", "अगला →", "ਅਗਲਾ →")
                            else agroTr(activeLang.code, "Finish Tour ✓", "टूर पूरा करें ✓", "ਟੂਰ ਪੂਰਾ ਕਰੋ ✓"),
                        )
                    }
                }
            }
        }
    }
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
    val registry = LocalAgroTourRegistry.current
    val curKey = AgroTourCatalog.steps.getOrNull(stepIndex)?.targetKey
    AgroOnboardingTourOverlay(
        stepIndex = stepIndex,
        onStepChange = { stepIndex = it },
        targetRect = curKey?.let { registry?.bounds?.get(it) },
        langCode = langCode,
        onNavigateRoute = onNavigateRoute,
        onSelectLanguage = onSelectLanguage,
        onSpeakText = onSpeakText,
        onStopSpeech = onStopSpeech,
        onSkip = onSkip,
        onComplete = onComplete,
    )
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
