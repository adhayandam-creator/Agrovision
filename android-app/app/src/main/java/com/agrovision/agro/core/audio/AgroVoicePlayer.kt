package com.agrovision.agro.core.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.network.BaseUrlProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Streams native MP3 voice audio from FastAPI (`/api/voice/tts` and `/api/voice/advisory-speech`)
 * using Jetpack Media3 ExoPlayer, falling back to Android TextToSpeech when offline.
 */
class AgroVoicePlayer(
    private val context: Context,
    private val baseUrlProvider: BaseUrlProvider,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var exoPlayer: ExoPlayer? = null
    private var deviceTts: TextToSpeech? = null
    private var deviceTtsReady: Boolean = false

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _activeUtteranceId = MutableStateFlow<String?>(null)
    val activeUtteranceId: StateFlow<String?> = _activeUtteranceId.asStateFlow()

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun ensureDeviceTts(onReady: (() -> Unit)? = null) {
        if (deviceTts != null) {
            if (deviceTtsReady) onReady?.invoke()
            return
        }
        deviceTts = TextToSpeech(context.applicationContext) { status ->
            deviceTtsReady = (status == TextToSpeech.SUCCESS)
            if (deviceTtsReady) onReady?.invoke()
        }
    }

    fun playText(text: String, languageCode: String, utteranceId: String = "default") {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        val lang = AppLanguage.fromCode(languageCode)
        val encodedText = URLEncoder.encode(cleanText.take(800), StandardCharsets.UTF_8.name())
        val streamUrl = "${baseUrlProvider.getBaseUrl().trimEnd('/')}/api/voice/tts?text=$encodedText&lang=${lang.code}"
        playStreamUrl(
            streamUrl = streamUrl,
            fallbackText = cleanText,
            language = lang,
            utteranceId = utteranceId,
        )
    }

    fun playAdvisorySpeech(
        condition: String,
        crop: String,
        risk: String,
        languageCode: String,
        utteranceId: String = "advisory",
    ) {
        val lang = AppLanguage.fromCode(languageCode)
        val encCond = URLEncoder.encode(condition, StandardCharsets.UTF_8.name())
        val encCrop = URLEncoder.encode(crop, StandardCharsets.UTF_8.name())
        val encRisk = URLEncoder.encode(risk, StandardCharsets.UTF_8.name())
        val streamUrl = "${baseUrlProvider.getBaseUrl().trimEnd('/')}/api/voice/advisory-speech?condition=$encCond&crop=$encCrop&risk=$encRisk&lang=${lang.code}"
        val fallback = "$condition in $crop. Risk level: $risk."
        playStreamUrl(
            streamUrl = streamUrl,
            fallbackText = fallback,
            language = lang,
            utteranceId = utteranceId,
        )
    }

    private fun playStreamUrl(
        streamUrl: String,
        fallbackText: String,
        language: AppLanguage,
        utteranceId: String,
    ) {
        runOnMain {
            stopInternal()
            _activeUtteranceId.value = utteranceId
            _isPlaying.value = true

            try {
                val player = exoPlayer ?: ExoPlayer.Builder(context.applicationContext)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                            .setUsage(C.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .build(),
                        true,
                    )
                    .build()
                    .also { exoPlayer = it }

                player.clearMediaItems()
                player.setMediaItem(MediaItem.fromUri(streamUrl))
                player.addListener(
                    object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                                _isPlaying.value = false
                                _activeUtteranceId.value = null
                            }
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            player.removeListener(this)
                            fallbackToDeviceTts(fallbackText, language)
                        }
                    },
                )
                player.prepare()
                player.play()
            } catch (_: Exception) {
                fallbackToDeviceTts(fallbackText, language)
            }
        }
    }

    private fun fallbackToDeviceTts(text: String, language: AppLanguage) {
        ensureDeviceTts {
            val tts = deviceTts ?: run {
                _isPlaying.value = false
                _activeUtteranceId.value = null
                return@ensureDeviceTts
            }
            tts.language = Locale.forLanguageTag(language.speechLocaleTag)
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "agro_tts_${System.currentTimeMillis()}")
            _isPlaying.value = false
            _activeUtteranceId.value = null
        }
    }

    fun stop() {
        runOnMain { stopInternal() }
    }

    private fun stopInternal() {
        runCatching { exoPlayer?.stop() }
        runCatching { deviceTts?.stop() }
        _isPlaying.value = false
        _activeUtteranceId.value = null
    }

    fun release() {
        runOnMain {
            stopInternal()
            runCatching { exoPlayer?.release() }
            exoPlayer = null
            runCatching { deviceTts?.shutdown() }
            deviceTts = null
            deviceTtsReady = false
        }
    }
}
