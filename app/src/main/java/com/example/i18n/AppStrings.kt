package com.example.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

enum class AppLanguage(val code: String, val badgeLabel: String) {
    ENGLISH("en", "EN"),
    HINDI("hi", "हिंदी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.ENGLISH }

@Composable
fun tr(en: String, hi: String): String {
    return if (LocalAppLanguage.current == AppLanguage.HINDI) hi else en
}

fun trLang(lang: AppLanguage, en: String, hi: String): String {
    return if (lang == AppLanguage.HINDI) hi else en
}
