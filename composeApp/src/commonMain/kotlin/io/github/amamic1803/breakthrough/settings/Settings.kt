package io.github.amamic1803.breakthrough.settings

import com.russhwolf.settings.Settings

/**
 * Base class for a group of settings that persist between app launches.
 *
 * Values are read from the [store] once, when the object is created, and every change is written back immediately.
 * Subclasses keep the current values in Compose state, so composables that read them recompose when they change.
 * Because of that, share a single instance: separate instances with the same [id] do not see each other's changes.
 *
 * Groups can be nested by passing the same [store] and an extended [id] (e.g. `"$id.minimax"`) to the inner group.
 *
 * @param store The key-value store the settings are read from and written to.
 * @param id The prefix of all keys used by this group in the [store]. It must be unique within the store.
 */
abstract class Settings(protected val store: Settings = Settings(), protected val id: String = "settings") {
    /** Resets all settings in this group, including nested groups, to their default values. */
    abstract fun clear()
}
