package com.ahsan.cyberlab.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Bengali / English toggle.
 * Language is stored in SharedPreferences and applied by wrapping the base
 * context in MainActivity.attachBaseContext.
 */
object LanguageManager {

    const val ENGLISH = "en"
    const val BENGALI = "bn"

    private const val PREFS = "ah_cyber_lab_prefs"
    private const val KEY_LANGUAGE = "language"

    fun currentLanguage(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, ENGLISH) ?: ENGLISH
    }

    fun setLanguage(context: Context, language: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANGUAGE, language).apply()
    }

    fun wrapContext(context: Context): Context {
        val lang = currentLanguage(context)
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }
}
