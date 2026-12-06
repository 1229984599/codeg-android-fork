package app.codeg.android.core.datastore

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Light / Dark / System appearance, mirroring the iOS `AppearanceMode`. */
enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun from(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

/** Chat text size: a factor applied to the app's font scale (a client-only reading preference). */
enum class TextSizeMode(val id: String, val scale: Float) {
    SMALL("small", 0.85f),
    DEFAULT("default", 1.0f),
    LARGE("large", 1.15f);

    companion object {
        fun from(id: String?): TextSizeMode = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/** App-wide appearance preferences. [accentId] maps to a design-system palette. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentId: String = DEFAULT_ACCENT,
    /**
     * "Render HTML in chat": closed ```html fences in replies render as previews (the web's
     * per-device `workspace:chat-html-rendering`). Off by default.
     */
    val chatHtmlRendering: Boolean = false,
    /** Chat text size (scales the app's font scale). */
    val textSize: TextSizeMode = TextSizeMode.DEFAULT,
    /** Wrap long code lines instead of scrolling them sideways (client-only). */
    val codeWrap: Boolean = false,
    /** Keep the screen awake while a turn runs, so a long reply doesn't dim out (client-only). */
    val keepScreenOn: Boolean = false,
) {
    companion object {
        const val DEFAULT_ACCENT = "orange"
    }
}

/** The live settings, provided once at the root so any composable can read them. */
val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

/**
 * Persists appearance + reading settings (theme mode, accent, HTML-in-chat, text size, code
 * wrapping, keep-screen-on). Applied app-wide instantly; never synced to the server
 * (matches iOS).
 */
@Singleton
class AppSettingsStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = ThemeMode.from(prefs[MODE]),
            accentId = prefs[ACCENT] ?: AppSettings.DEFAULT_ACCENT,
            chatHtmlRendering = prefs[CHAT_HTML] ?: false,
            textSize = TextSizeMode.from(prefs[TEXT_SIZE]),
            codeWrap = prefs[CODE_WRAP] ?: false,
            keepScreenOn = prefs[KEEP_SCREEN_ON] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[MODE] = mode.id }
    }

    suspend fun setAccent(accentId: String) {
        dataStore.edit { it[ACCENT] = accentId }
    }

    suspend fun setChatHtmlRendering(enabled: Boolean) {
        dataStore.edit { it[CHAT_HTML] = enabled }
    }

    suspend fun setTextSize(mode: TextSizeMode) {
        dataStore.edit { it[TEXT_SIZE] = mode.id }
    }

    suspend fun setCodeWrap(enabled: Boolean) {
        dataStore.edit { it[CODE_WRAP] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        dataStore.edit { it[KEEP_SCREEN_ON] = enabled }
    }

    private companion object {
        val MODE = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent_id")
        val CHAT_HTML = booleanPreferencesKey("chat_html_rendering")
        val TEXT_SIZE = stringPreferencesKey("chat_text_size")
        val CODE_WRAP = booleanPreferencesKey("chat_code_wrap")
        val KEEP_SCREEN_ON = booleanPreferencesKey("chat_keep_screen_on")
    }
}
