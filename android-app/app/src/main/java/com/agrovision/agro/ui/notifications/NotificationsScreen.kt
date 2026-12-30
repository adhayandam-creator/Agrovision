package com.agrovision.agro.ui.notifications

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agrovision.agro.R
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroOlive
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.core.theme.WhatsAppGreen
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroLoadingState
import com.agrovision.agro.ui.components.AgroProvenanceTag
import com.agrovision.agro.ui.components.AgroStatusBadge
import com.agrovision.agro.ui.components.PulseDot
import com.agrovision.agro.ui.components.SectionHeader
import com.agrovision.agro.ui.components.agroTr
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
    ) { granted ->
        hasPostNotifPermission = granted
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.notif_title),
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PulseDot(color = if (state.sseConnected) AgroOlive else colors.earth)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (state.sseConnected) R.string.notif_sse_live else R.string.notif_sse_reconnecting
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                    }
                },
            )
        }

        if (!hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.notif_enable_alerts),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(agroTr(lang, "Allow", "अनुमति दें", "ਮਨਜ਼ੂਰੀ ਦਿਓ"))
                        }
                    }
                }
            }
        }

        item {
            AgroCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = state.testPhoneInput,
                    onValueChange = viewModel::onTestPhoneChange,
                    label = { Text(agroTr(lang, "Recipient Mobile (WhatsApp / SMS)", "प्राप्तकर्ता मोबाइल (WhatsApp / SMS)", "ਪ੍ਰਾਪਤਕਰਤਾ ਮੋਬਾਈਲ (WhatsApp / SMS)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.customMessageInput,
                    onValueChange = viewModel::onCustomMessageChange,
                    label = { Text(agroTr(lang, "Custom Message (leave blank for live telemetry alert)", "कस्टम संदेश (लाइव अलर्ट के लिए खाली छोड़ें)", "ਸੁਨੇਹਾ (ਲਾਈਵ ਅਲਰਟ ਲਈ ਖਾਲੀ ਛੱਡੋ)")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { viewModel.sendTestAlert("both") },
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.notif_send_test))
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = state.simulateInboundInput,
                        onValueChange = viewModel::onSimulateInputChange,
                        label = { Text(agroTr(lang, "Inbound Reply Text", "प्राप्त उत्तर संदेश", "ਆਇਆ ਜਵਾਬ ਸੁਨੇਹਾ")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = viewModel::simulateInboundReply,
                        enabled = !state.isBusy,
                    ) {
                        Text(stringResource(R.string.notif_simulate_inbound))
                    }
                }

                state.statusMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = msg, style = MaterialTheme.typography.bodySmall, color = colors.oliveDeep)
                }
            }
        }

        state.config?.let { cfg ->
            item {
                AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                    Text(
                        text = agroTr(lang, "Gateway Channels & Bridge", "गेटवे चैनल और WhatsApp ब्रिज", "ਗੇਟਵੇ ਚੈਨਲ ਅਤੇ WhatsApp ਬ੍ਰਿਜ"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ConfigToggleRow(
                        label = "${agroTr(lang, "WhatsApp Alerts", "WhatsApp अलर्ट", "WhatsApp ਅਲਰਟ")} (${cfg.whatsappProvider})",
                        checked = cfg.whatsappEnabled,
                        onCheckedChange = { viewModel.toggleConfigFlag(whatsappEnabled = it) },
                    )
                    ConfigToggleRow(
                        label = "${agroTr(lang, "SMS Alerts", "SMS अलर्ट", "SMS ਅਲਰਟ")} (${cfg.smsProvider})",
                        checked = cfg.smsEnabled,
                        onCheckedChange = { viewModel.toggleConfigFlag(smsEnabled = it) },
                    )
                    ConfigToggleRow(
                        label = agroTr(lang, "Kisan AI Auto-Reply on Inbound", "इनबाउंड पर किसान AI ऑटो-रिप्लाई", "ਆਉਣ ਵਾਲੇ ਸੁਨੇਹੇ 'ਤੇ ਕਿਸਾਨ AI ਜਵਾਬ"),
                        checked = cfg.autoReplyEnabled,
                        onCheckedChange = { viewModel.toggleConfigFlag(autoReplyEnabled = it) },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AgroProvenanceTag(text = "WA Bridge: ${state.bridgeStatus?.status ?: "offline"}")
                        state.bridgeStatus?.pairingCode?.let { code ->
                            Text(text = "${agroTr(lang, "Code", "कोड", "ਕੋਡ")}: $code", style = AgroMonoMetricStyle)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = viewModel::connectWaBridge) { Text(agroTr(lang, "Connect", "जोड़ें", "ਜੋੜੋ")) }
                        TextButton(onClick = viewModel::requestPairingCode) { Text(agroTr(lang, "Pair Code", "पेयर कोड", "ਪੇਅਰ ਕੋਡ")) }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "All", "whatsapp" to "WhatsApp", "sms" to "SMS").forEach { (key, label) ->
                        FilterChip(
                            selected = state.channelFilter == key,
                            onClick = { viewModel.selectChannelFilter(key) },
                            label = { Text(label) },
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
        }

        state.errorMessage?.let { err ->
            item { AgroErrorBanner(message = err, onRetry = viewModel::refresh) }
        }

        if (state.isLoading && state.logs.isEmpty()) {
            item { AgroLoadingState() }
        }

        items(state.logs, key = { it.id }) { log ->
            val waUrl = log.detail["wa_url"]?.jsonPrimitive?.content
            val smsUrl = log.detail["sms_url"]?.jsonPrimitive?.content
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
                    text = "+91 ${log.phoneNumber} • ${log.provider}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = log.messageText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
                if (!waUrl.isNullOrBlank() || !smsUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!waUrl.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, waUrl.toUri()))
                                    }
                                },
                            ) {
                                Text(agroTr(lang, "Open WhatsApp", "WhatsApp खोलें", "WhatsApp ਖੋਲ੍ਹੋ"), color = WhatsAppGreen)
                            }
                        }
                        if (!smsUrl.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_SENDTO, smsUrl.toUri()))
                                    }
                                },
                            ) {
                                Text(agroTr(lang, "Open SMS", "SMS खोलें", "SMS ਖੋਲ੍ਹੋ"))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
