package com.agrovision.agro.core.i18n

import androidx.compose.runtime.compositionLocalOf
import java.util.Locale

val LocalAppLanguage = compositionLocalOf { AppLanguage.EN }

/**
 * Coordinates runtime app language (`en`, `hi`, `pa`) in-place without forcing
 * Activity.recreate(), preventing hard reloads and theme flashes while keeping
 * API `language` / `preferred_language` parameters synchronized.
 */
object LocaleManager {

    @Volatile
    private var runtimeLanguage: AppLanguage = AppLanguage.EN

    fun applyLanguage(language: AppLanguage) {
        runtimeLanguage = language
        Locale.setDefault(Locale.forLanguageTag(language.bcp47Tag))
    }

    fun getCurrentLanguage(): AppLanguage = runtimeLanguage

    /**
     * Resolves the canonical API language code (`en`, `hi`, or `pa`) sent in
     * `/api/predict` (`language` form field), `/api/chat` (`language`),
     * `/api/voice/tts` (`lang` query param), and `/api/auth/onboarding` (`preferred_language`).
     */
    fun syncedApiLanguageCode(sessionLanguage: String? = null): String {
        if (!sessionLanguage.isNullOrBlank()) {
            return AppLanguage.fromCode(sessionLanguage).code
        }
        return runtimeLanguage.code
    }
}
