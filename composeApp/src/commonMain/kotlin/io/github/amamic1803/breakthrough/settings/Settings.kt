package io.github.amamic1803.breakthrough.settings

import com.russhwolf.settings.Settings

abstract class Settings(protected val store: Settings = Settings(), protected val id: String = "settings") {
    abstract fun clear()
}
