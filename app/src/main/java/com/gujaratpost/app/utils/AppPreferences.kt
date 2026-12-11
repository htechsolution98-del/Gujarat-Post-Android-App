package com.gujaratpost.app.utils

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object AppPreferences {
    private const val PREFS_NAME = "gujarat_post_app_prefs"
    private const val KEY_LANGUAGE = "app_language"
    private const val KEY_FONT_LEVEL = "reader_font_level"
    private const val KEY_THEME_MODE = "app_theme_mode"

    const val LANG_GU = "gu"
    const val LANG_HI = "hi"
    const val LANG_EN = "en"

    const val THEME_SYSTEM = 0
    const val THEME_LIGHT = 1
    const val THEME_DARK = 2

    @Volatile
    var currentLanguage: String = LANG_GU
        private set

    @Volatile
    var fontLevel: Int = 1 // 0=Small(15sp), 1=Normal(17sp), 2=Large(19.5sp), 3=XL(22sp)
        private set

    @Volatile
    var themeMode: Int = THEME_SYSTEM
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedLang = prefs.getString(KEY_LANGUAGE, LANG_GU)
        currentLanguage = if (savedLang == LANG_HI || savedLang == LANG_EN || savedLang == LANG_GU) {
            savedLang
        } else {
            LANG_GU
        }
        fontLevel = prefs.getInt(KEY_FONT_LEVEL, 1).coerceIn(0, 3)
        themeMode = prefs.getInt(KEY_THEME_MODE, THEME_SYSTEM).coerceIn(0, 2)
    }

    fun setLanguage(context: Context, lang: String) {
        val valid = if (lang == LANG_HI || lang == LANG_EN || lang == LANG_GU) lang else LANG_GU
        currentLanguage = valid
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, valid)
            .apply()
    }

    fun cycleLanguage(context: Context): String {
        val next = when (currentLanguage) {
            LANG_GU -> LANG_HI
            LANG_HI -> LANG_EN
            else -> LANG_GU
        }
        setLanguage(context, next)
        return next
    }

    fun getLanguageShortBadge(): String = when (currentLanguage) {
        LANG_HI -> "हिं"
        LANG_EN -> "EN"
        else -> "ગુ"
    }

    fun getLanguageDisplayName(): String = when (currentLanguage) {
        LANG_HI -> "हिन्दी"
        LANG_EN -> "English"
        else -> "ગુજરાતી"
    }

    fun cycleFontLevel(context: Context): Int {
        val next = (fontLevel + 1) % 4
        fontLevel = next
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_FONT_LEVEL, next)
            .apply()
        return next
    }

    fun getReaderBodyTextSizeSp(): Float = when (fontLevel) {
        0 -> 15f
        2 -> 19.5f
        3 -> 22f
        else -> 17f
    }

    fun getReaderExcerptTextSizeSp(): Float = when (fontLevel) {
        0 -> 13.5f
        2 -> 17.5f
        3 -> 19.5f
        else -> 15.5f
    }

    fun setThemeMode(context: Context, mode: Int) {
        val valid = mode.coerceIn(0, 2)
        themeMode = valid
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_THEME_MODE, valid)
            .apply()
        applyThemeMode(valid)
    }

    fun applyThemeMode(mode: Int = themeMode) {
        val delegateMode = when (mode) {
            THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(delegateMode)
    }

    fun ui(gu: String, hi: String, en: String): String = when (currentLanguage) {
        LANG_HI -> hi
        LANG_EN -> en
        else -> gu
    }
}
