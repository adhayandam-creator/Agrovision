package com.agrovision.agro.core.i18n

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val shortBadge: String,
    val bcp47Tag: String,
    val speechLocaleTag: String,
) {
    EN(
        code = "en",
        nativeName = "English",
        shortBadge = "EN",
        bcp47Tag = "en",
        speechLocaleTag = "en-IN",
    ),
    HI(
        code = "hi",
        nativeName = "हिन्दी",
        shortBadge = "हिं",
        bcp47Tag = "hi",
        speechLocaleTag = "hi-IN",
    ),
    PA(
        code = "pa",
        nativeName = "ਪੰਜਾਬੀ",
        shortBadge = "ਪੰ",
        bcp47Tag = "pa",
        speechLocaleTag = "pa-IN",
    );

    companion object {
        fun fromCode(code: String?): AppLanguage {
            val normalized = code?.trim()?.lowercase()?.substringBefore("-")?.substringBefore("_")
            return entries.firstOrNull { it.code == normalized } ?: EN
        }
    }
}
