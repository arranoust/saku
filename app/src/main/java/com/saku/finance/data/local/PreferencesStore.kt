package com.saku.finance.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.saku.finance.data.model.CornerStyle
import com.saku.finance.data.model.CurrencyCode
import com.saku.finance.data.model.ThemeMode
import com.saku.finance.data.model.UserPreferences
import com.saku.finance.util.sanitizeHex
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sakuPrefsDataStore by preferencesDataStore(name = "saku_preferences")

class PreferencesStore(private val context: Context) {
    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val CURRENCY = stringPreferencesKey("currency")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val SEED_COLOR = stringPreferencesKey("seed_color")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CORNER_STYLE = stringPreferencesKey("corner_style")
        val MASKED = booleanPreferencesKey("masked")
    }

    val preferencesFlow: Flow<UserPreferences> = context.sakuPrefsDataStore.data.map { prefs ->
        UserPreferences(
            displayName = prefs[Keys.DISPLAY_NAME]?.takeIf { it.isNotBlank() } ?: "Pengguna Saku",
            currency = prefs[Keys.CURRENCY]
                ?.let { runCatching { CurrencyCode.valueOf(it) }.getOrNull() }
                ?: CurrencyCode.IDR,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
            seedColorHex = sanitizeHex(prefs[Keys.SEED_COLOR], "#2E6A4F"),
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            cornerStyle = prefs[Keys.CORNER_STYLE]
                ?.let { runCatching { CornerStyle.valueOf(it) }.getOrNull() }
                ?: CornerStyle.STANDARD,
            masked = prefs[Keys.MASKED] ?: false,
        )
    }

    suspend fun getCurrent(): UserPreferences = preferencesFlow.first()

    suspend fun update(transform: (UserPreferences) -> UserPreferences) {
        context.sakuPrefsDataStore.edit { prefs ->
            val current = UserPreferences(
                displayName = prefs[Keys.DISPLAY_NAME]?.takeIf { it.isNotBlank() } ?: "Pengguna Saku",
                currency = prefs[Keys.CURRENCY]
                    ?.let { runCatching { CurrencyCode.valueOf(it) }.getOrNull() }
                    ?: CurrencyCode.IDR,
                useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
                seedColorHex = sanitizeHex(prefs[Keys.SEED_COLOR], "#2E6A4F"),
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                cornerStyle = prefs[Keys.CORNER_STYLE]
                    ?.let { runCatching { CornerStyle.valueOf(it) }.getOrNull() }
                    ?: CornerStyle.STANDARD,
                masked = prefs[Keys.MASKED] ?: false,
            )
            val next = transform(current)
            prefs[Keys.DISPLAY_NAME] = next.displayName.trim().take(80).ifBlank { "Pengguna Saku" }
            prefs[Keys.CURRENCY] = next.currency.name
            prefs[Keys.USE_DYNAMIC_COLOR] = next.useDynamicColor
            prefs[Keys.SEED_COLOR] = sanitizeHex(next.seedColorHex, "#2E6A4F")
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.CORNER_STYLE] = next.cornerStyle.name
            prefs[Keys.MASKED] = next.masked
        }
    }
}
