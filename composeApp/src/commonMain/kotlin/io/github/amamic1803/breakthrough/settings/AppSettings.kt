package io.github.amamic1803.breakthrough.settings

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings

/**
 * Creates and remembers the [AppSettings].
 * In IDE previews the settings are only kept in memory, since the persistent store is not available there.
 */
@Composable
fun rememberAppSettings(): AppSettings {
    val isPreview = LocalInspectionMode.current
    return remember { AppSettings(if (isPreview) MapSettings() else Settings()) }
}

/**
 * The root of all user settings in the app.
 *
 * @param store The key-value store the settings are read from and written to.
 * @param id The prefix of all keys used by these settings in the [store].
 */
class AppSettings(store: Settings = Settings(), id: String = "app"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private const val DEFAULT_AUTO_RESTART = false
    }

    private var _darkTheme by mutableStateOf(store.getBooleanOrNull("$id.darkTheme"))

    /**
     * Whether the dark theme is used.
     * `null` means the user never chose a theme, so the system theme should be followed.
     */
    var darkTheme: Boolean?
        get() = _darkTheme
        set(value) {
            if (value == null) {
                store.remove("$id.darkTheme")
            } else {
                store.putBoolean("$id.darkTheme", value)
            }
            _darkTheme = value
        }

    /**
     * Whether the App should be shown in dark theme.
     */
    @Composable
    fun isDarkTheme(): Boolean {
        return darkTheme ?: isSystemInDarkTheme()
    }

    /** Settings of the agent that plays as white. */
    val agentWhite: AgentSettings = AgentSettings(store, "$id.agentWhite")
    /** Settings of the agent that plays as black. */
    val agentBlack: AgentSettings = AgentSettings(store, "$id.agentBlack")

    private var _autoRestart by mutableStateOf(store.getBoolean("$id.autoRestart", DEFAULT_AUTO_RESTART))

    /** Whether a new game starts automatically when the current one ends. */
    var autoRestart: Boolean
        get() = _autoRestart
        set(value) {
            store.putBoolean("$id.autoRestart", value)
            _autoRestart = value
        }

    override fun clear() {
        store.remove("$id.darkTheme")
        _darkTheme = null
        agentWhite.clear()
        agentBlack.clear()
        store.remove("$id.autoRestart")
        _autoRestart = DEFAULT_AUTO_RESTART
    }
}
