package io.github.amamic1803.breakthrough.settings

import com.russhwolf.settings.Settings

/** User settings that persist between app launches. */
class AppSettings(store: Settings = Settings(), id: String = "app"): io.github.amamic1803.breakthrough.settings.Settings(store, id) {
    companion object {
        private const val DEFAULT_AUTO_RESTART = false
    }
    /** `null` means the user never chose a theme, so the system theme should be followed. */
    var darkTheme: Boolean?
        get() = store.getBooleanOrNull("$id.darkTheme")
        set(value) {
            if (value == null) store.remove("$id.darkTheme")
            else store.putBoolean("$id.darkTheme", value)
        }

    val agentWhite: AgentSettings = AgentSettings(store, "$id.agentWhite")
    val agentBlack: AgentSettings = AgentSettings(store, "$id.agentBlack")

    private var _autoRestart = store.getBoolean("$id.autoRestart", DEFAULT_AUTO_RESTART)

    var autoRestart: Boolean
        get() = _autoRestart
        set(value) {
            store.putBoolean("$id.autoRestart", value)
            _autoRestart = value
        }

    override fun clear() {
        store.remove("$id.darkTheme")
        agentWhite.clear()
        agentBlack.clear()
        store.remove("$id.autoRestart")
        _autoRestart = DEFAULT_AUTO_RESTART
    }
}
