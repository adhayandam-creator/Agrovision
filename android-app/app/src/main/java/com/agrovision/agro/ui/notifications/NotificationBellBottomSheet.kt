package com.agrovision.agro.ui.notifications

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agrovision.agro.R
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.notifications.HourlyFarmAlertWorker
import com.agrovision.agro.core.theme.AgroOlive
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.core.theme.WhatsAppGreen
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroLoadingState
import com.agrovision.agro.ui.components.AgroProvenanceTag
import com.agrovision.agro.ui.components.AgroStatusBadge
import com.agrovision.agro.ui.components.PulseDot
import com.agrovision.agro.ui.components.agroTr
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationBellBottomSheet(
    onDismiss: () -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code

    var hasPostNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> hasPostNotifPermission = granted }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.notif_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PulseDot(color = if (state.sseConnected) AgroOlive else colors.earth)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (state.sseConnected) R.string.notif_sse_live else R.string.notif_sse_reconnecting
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
                Row {
                    IconButton(onClick = viewModel::markAllRead) {
                        Icon(Icons.Outlined.DoneAll, contentDescription = stringResource(R.string.notif_mark_read))
                    }
                    IconButton(onClick = viewModel::clearLogs) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear logs")
                    }
                }
            }

            if (!hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.notif_enable_alerts),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(agroTr(lang, "Allow", "अनुमति दें", "ਮਨਜ਼ੂਰੀ ਦਿਓ"))
                        }
                    }
                }
            }

            AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = agroTr(lang, "Hourly Auto-Alerts • Active", "प्रति घंटा ऑटो-अलर्ट • सक्रिय", "ਹਰ ਘੰਟੇ ਆਟੋ-ਅਲਰਟ • ਚਾਲੂ"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = agroTr(lang, "Sends live weather, SGI & spray updates every hour.", "हर घंटे लाइव मौसम, SGI और छिड़काव अपडेट भेजता है।", "ਹਰ ਘੰਟੇ ਲਾਈਵ ਮੌਸਮ, SGI ਅਤੇ ਸਪਰੇਅ ਅੱਪਡੇਟ ਭੇਜਦਾ ਹੈ।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    OutlinedButton(
                        onClick = { HourlyFarmAlertWorker.sendNow(context) },
                    ) {
                        Text(agroTr(lang, "Send Now", "अभी भेजें", "ਹੁਣੇ ਭੇਜੋ"))
                    }
                }
            }

            AgroCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = state.testPhoneInput,
                    onValueChange = viewModel::onTestPhoneChange,
                    label = { Text(agroTr(lang, "WhatsApp Recipient", "WhatsApp प्राप्तकर्ता", "WhatsApp ਪ੍ਰਾਪਤਕਰਤਾ")) },
                    placeholder = { Text("9382657200") },
                    prefix = { Text("+91 ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.customMessageInput,
                    onValueChange = viewModel::onCustomMessageChange,
                    label = { Text(agroTr(lang, "Alert Message (optional)", "अलर्ट संदेश (वैकल्पिक)", "ਅਲਰਟ ਸੁਨੇਹਾ (ਵਿਕਲਪਿਕ)")) },
                    placeholder = { Text(agroTr(lang, "Leave blank for live parcel spray alert", "लाइव छिड़काव अलर्ट के लिए खाली छोड़ें", "ਲਾਈਵ ਸਪਰੇਅ ਅਲਰਟ ਲਈ ਖਾਲੀ ਛੱਡੋ")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { viewModel.sendTestAlert("whatsapp") },
                        enabled = !state.isBusy,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(agroTr(lang, "Send Alert", "अलर्ट भेजें", "ਅਲਰਟ ਭੇਜੋ"))
                    }
                    OutlinedButton(
                        onClick = {
                            val digits = state.testPhoneInput.filter { it.isDigit() }.takeLast(10)
                                .ifBlank { "9382657200" }
                            val msg = state.customMessageInput.ifBlank {
                                "AGROVISION Crop & Spray Alert update"
                            }
                            val encoded = URLEncoder.encode(msg, StandardCharsets.UTF_8.name())
                            val waUri = "https://wa.me/91$digits?text=$encoded".toUri()
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, waUri)) }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = WhatsAppGreen,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WhatsApp", color = WhatsAppGreen)
                    }
                }
                state.statusMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = msg, style = MaterialTheme.typography.bodySmall, color = colors.oliveDeep)
                }
            }

            state.errorMessage?.let { err ->
                AgroErrorBanner(message = err, onRetry = viewModel::refresh)
            }

            if (state.isLoading && state.logs.isEmpty()) {
                AgroLoadingState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.logs, key = { it.id }) { log ->
                        val waUrl = log.detail["wa_url"]?.jsonPrimitive?.content
                        AgroCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AgroProvenanceTag(text = "${log.channel.uppercase()} • ${log.direction.uppercase()}")
                                    if (!log.read) PulseDot(color = colors.olive)
                                }
                                AgroStatusBadge(
                                    text = log.status,
                                    level = when (log.status) {
                                        "FAILED" -> "High"
                                        "DELIVERED", "RECEIVED" -> "Optimal"
                                        else -> "Moderate"
                                    },
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = log.messageText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                            )
                            if (!waUrl.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, waUrl.toUri()))
                                        }
                                    },
                                ) {
                                    Text(agroTr(lang, "Open wa.me", "WhatsApp खोलें", "WhatsApp ਖੋਲ੍ਹੋ"), color = WhatsAppGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
