package com.agrovision.agro.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.agrovision.agro.core.i18n.AppLanguage
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun rememberGpsFetcher(
    onLocation: (Double, Double) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                fetchCurrentLocation(context, onLocation, onError)
            }
        } else {
            onError("Location permission denied. Enter coordinates or search village.")
        }
    }

    return remember(context) {
        {
            val fineGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            val coarseGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            if (fineGranted || coarseGranted) {
                scope.launch { fetchCurrentLocation(context, onLocation, onError) }
            } else {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    )
                )
            }
        }
    }
}

@SuppressLint("MissingPermission")
private suspend fun fetchCurrentLocation(
    context: Context,
    onLocation: (Double, Double) -> Unit,
    onError: (String) -> Unit,
) {
    try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val token = CancellationTokenSource()
        val current = runCatching {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token).await()
        }.getOrNull() ?: client.lastLocation.await()

        if (current != null) {
            onLocation(current.latitude, current.longitude)
        } else {
            onError("GPS fix unavailable right now. Try setting Emulator location or search village.")
        }
    } catch (e: Exception) {
        onError(e.localizedMessage ?: "Failed to read GPS coordinates.")
    }
}

data class SpeechRecognizerController(
    val isListening: Boolean,
    val toggleListening: () -> Unit,
)

@Composable
fun rememberSpeechRecognizerController(
    languageCode: String,
    onTranscript: (String) -> Unit,
    onError: (String) -> Unit,
): SpeechRecognizerController {
    val context = LocalContext.current
    val latestOnTranscript by rememberUpdatedState(onTranscript)
    val latestOnError by rememberUpdatedState(onError)
    val latestLang by rememberUpdatedState(languageCode)

    var isListening by remember { mutableStateOf(false) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(speechRecognizer) {
        if (speechRecognizer != null) {
            speechRecognizer.setRecognitionListener(
                object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListening = true
                    }

                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        isListening = false
                    }

                    override fun onError(error: Int) {
                        isListening = false
                        if (error != SpeechRecognizer.ERROR_CLIENT) {
                            latestOnError("Voice recognition did not catch speech (code $error). Try again.")
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            latestOnTranscript(text)
                        } else {
                            latestOnError("No speech recognized. Please try speaking again.")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                },
            )
        }
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    val intentFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        isListening = false
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                latestOnTranscript(text)
            } else {
                latestOnError("No speech recognized. Please try speaking again.")
            }
        }
    }

    fun startOrStopSpeech() {
        if (speechRecognizer != null) {
            if (isListening) {
                isListening = false
                runCatching { speechRecognizer.stopListening() }
                return
            }
            val localeTag = AppLanguage.fromCode(latestLang).speechLocaleTag
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            isListening = true
            runCatching {
                speechRecognizer.startListening(intent)
            }.onFailure {
                isListening = false
                latestOnError("Speech recognition service unavailable on this device.")
            }
        } else {
            val localeTag = AppLanguage.fromCode(latestLang).speechLocaleTag
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in ${AppLanguage.fromCode(latestLang).nativeName}")
            }
            runCatching {
                intentFallbackLauncher.launch(intent)
            }.onFailure {
                latestOnError("Speech recognition service unavailable on this device.")
            }
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            startOrStopSpeech()
        } else {
            latestOnError("Microphone permission (RECORD_AUDIO) is required for voice input.")
        }
    }

    val toggle = remember(context, speechRecognizer) {
        {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                startOrStopSpeech()
            } else {
                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    return SpeechRecognizerController(
        isListening = isListening,
        toggleListening = toggle,
    )
}

@Composable
fun rememberVoiceInputLauncher(
    languageCode: String,
    onTranscript: (String) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    return rememberSpeechRecognizerController(
        languageCode = languageCode,
        onTranscript = onTranscript,
        onError = onError,
    ).toggleListening
}
