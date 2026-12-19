package com.agrovision.agro.core.i18n

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * Coordinates Android per-app locales (`en`, `hi`, `pa`) via AppCompatDelegate.setApplicationLocales
 * and keeps FastAPI query/form `language` / `preferred_language` parameters synchronized.
 */
object LocaleManager {

    fun applyLanguage(language: AppLanguage) {
        val currentTag = getCurrentLanguage().code
        if (currentTag != language.code || AppCompatDelegate.getApplicationLocales().isEmpty) {
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(language.bcp47Tag)
            )
        }
    }

    fun getCurrentLanguage(): AppLanguage {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        val tag = if (!appLocales.isEmpty) {
            appLocales[0]?.language
        } else {
            Locale.getDefault().language
        }
        return AppLanguage.fromCode(tag)
    }

    /**
     * Resolves the canonical API language code (`en`, `hi`, or `pa`) sent in
     * `/api/predict` (`language` form field), `/api/chat` (`language`),
     * `/api/voice/tts` (`lang` query param), and `/api/auth/onboarding` (`preferred_language`).
     */
    fun syncedApiLanguageCode(sessionLanguage: String? = null): String {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (!appLocales.isEmpty) {
            return AppLanguage.fromCode(appLocales[0]?.language).code
        }
        if (!sessionLanguage.isNullOrBlank()) {
            return AppLanguage.fromCode(sessionLanguage).code
        }
        return getCurrentLanguage().code
    }
}
