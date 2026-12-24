package com.example.v_movie.core.locale

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Forces Persian (RTL) as the app default language, keeps English as fallback and pins the
 * app resources to the dark uiMode so the dark look never depends on the system theme.
 * The language is stored in SharedPreferences so it can be switched later.
 */
object LocaleHelper {

    const val LANGUAGE_PERSIAN = "fa"
    const val LANGUAGE_ENGLISH = "en"

    private const val PREFS_NAME = "vmovie_prefs"
    private const val KEY_LANGUAGE = "app_language"

    fun wrap(base: Context): Context {
        val language = base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, LANGUAGE_PERSIAN)
            ?: LANGUAGE_PERSIAN
        val locale = Locale.forLanguageTag(language)
        Locale.setDefault(locale)

        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        configuration.forceNightMode()
        return base.createConfigurationContext(configuration)
    }

    /**
     * Replaces the night bits of [Configuration.uiMode] with [Configuration.UI_MODE_NIGHT_YES],
     * so `values-night` resources and `isSystemInDarkTheme()` stay dark even on a light system.
     */
    internal fun Configuration.forceNightMode(): Configuration {
        uiMode = forceNightUiMode(uiMode)
        return this
    }

    /** Pure part of [forceNightMode]: keeps the type bits, forces the night mode bits to YES. */
    internal fun forceNightUiMode(uiMode: Int): Int =
        (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES

    fun setLanguage(context: Context, language: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language)
            .apply()
    }
}
