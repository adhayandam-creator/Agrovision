package com.agrovision.agro.ui.assistant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agrovision.agro.R
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroProvenanceTag
import com.agrovision.agro.ui.components.AgroReveal
import com.agrovision.agro.ui.components.SectionHeader
import com.agrovision.agro.ui.components.agroTourTarget
import com.agrovision.agro.ui.components.agroTr
import com.agrovision.agro.ui.components.rememberSpeechRecognizerController

@Composable
fun AssistantScreen(
    viewModel: AssistantViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isAudioPlaying.collectAsStateWithLifecycle()
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code

    val speechController = rememberSpeechRecognizerController(
        languageCode = state.languageCode,
        onTranscript = { transcript -> viewModel.sendMessage(transcript) },
        onError = viewModel::setError,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            SectionHeader(
                title = stringResource(R.string.assistant_title),
                subtitle = stringResource(R.string.assistant_sub),
            )
            state.activeCrop?.let { crop ->
                Spacer(modifier = Modifier.height(6.dp))
                AgroProvenanceTag(text = "$crop • ${state.activeStage.orEmpty()} • ${state.activeLocation.orEmpty()}")
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.messages.isEmpty()) {
                item {
                    AgroReveal(index = 0) {
                        AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                            Text(
                                text = agroTr(
                                    lang,
                                    "Tap the microphone to ask about leaf spots, NPK fertilizer dosage, spray windows, or pest IPM in English, Hindi, or Punjabi.",
                                    "पत्ती के धब्बों, NPK खाद मात्रा, छिड़काव समय या कीट नियंत्रण के बारे में अंग्रेज़ी, हिन्दी या पंजाबी में पूछने के लिए माइक दबाएं।",
                                    "ਪੱਤਿਆਂ ਦੇ ਧੱਬਿਆਂ, NPK ਖਾਦ ਮਾਤਰਾ, ਸਪਰੇਅ ਸਮੇਂ ਜਾਂ ਕੀਟ ਕੰਟਰੋਲ ਬਾਰੇ ਅੰਗਰੇਜ਼ੀ, ਹਿੰਦੀ ਜਾਂ ਪੰਜਾਬੀ ਵਿੱਚ ਪੁੱਛਣ ਲਈ ਮਾਈਕ ਦਬਾਓ।",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }

            items(state.messages, key = { it.id }) { bubble ->
                Box(modifier = Modifier.animateItem()) {
                    ChatBubbleItem(
                        bubble = bubble,
                        isAudioPlaying = isPlaying,
                        onSpeak = { viewModel.speakBubble(bubble) },
                        onQuickOption = { viewModel.sendMessage(it) },
                    )
                }
            }

            if (state.isSending) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.common_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }
        }

        state.errorMessage?.let { err ->
            AgroErrorBanner(
                message = err,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .agroTourTarget("tour_kisan_prompt")
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.quickSuggestions.forEach { suggestion ->
                SuggestionChip(
                    onClick = { viewModel.sendMessage(suggestion) },
                    label = { Text(suggestion) },
                )
            }
        }

        if (speechController.isListening) {
            Text(
                text = "${agroTr(lang, "Listening", "सुन रहा है", "ਸੁਣ ਰਿਹਾ ਹੈ")} (${state.languageCode.uppercase()})... ${agroTr(lang, "tap mic to stop", "रोकने के लिए माइक दबाएं", "ਰੋਕਣ ਲਈ ਮਾਈਕ ਦਬਾਓ")}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.statusDangerText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, colors.borderDefault),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = speechController.toggleListening) {
                    Icon(
                        imageVector = if (speechController.isListening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                        contentDescription = stringResource(R.string.diag_voice_btn),
                        tint = if (speechController.isListening) colors.statusDangerText else colors.oliveDeep,
                    )
                }
                OutlinedTextField(
                    value = state.inputText,
                    onValueChange = viewModel::onInputChange,
                    placeholder = { Text(stringResource(R.string.assistant_input_hint)) },
                    maxLines = 3,
                    modifier = Modifier.weight(1f),
                )
                FilledIconButton(
                    onClick = { viewModel.sendMessage() },
                    enabled = state.inputText.isNotBlank() && !state.isSending,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = stringResource(R.string.assistant_send),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    bubble: AssistantBubble,
    isAudioPlaying: Boolean,
    onSpeak: () -> Unit,
    onQuickOption: (String) -> Unit,
) {
    val colors = AgroThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (bubble.isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = if (bubble.isUser) {
                RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
            } else {
                RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
            },
            color = if (bubble.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = if (bubble.isUser) null else BorderStroke(1.dp, colors.borderDefault),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = bubble.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (bubble.isUser) Color.White else colors.textPrimary,
                )

                if (!bubble.isUser) {
                    if (bubble.actions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        bubble.actions.forEach { step ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = colors.cardWarm,
                                border = BorderStroke(1.dp, colors.borderSubtle),
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = "${step.stepNumber}. ${step.title}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.oliveDeep,
                                    )
                                    Text(
                                        text = step.instruction,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                    step.dosageOrMetric?.let { d ->
                                        val lang = LocalAppLanguage.current.code
                                        Text(
                                            text = "${agroTr(lang, "Dosage", "मात्रा", "ਮਾਤਰਾ")}: $d",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.earthDark,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    bubble.clarifyingQuestion?.let { cq ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = cq.question, style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            cq.options.forEach { opt ->
                                SuggestionChip(onClick = { onQuickOption(opt) }, label = { Text(opt) })
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onSpeak) {
                            Icon(
                                imageVector = if (isAudioPlaying) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                stringResource(
                                    if (isAudioPlaying) R.string.report_stop_btn else R.string.report_listen_btn
                                )
                            )
                        }
                        bubble.sourceAttribution?.let { src ->
                            Text(
                                text = src,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}
