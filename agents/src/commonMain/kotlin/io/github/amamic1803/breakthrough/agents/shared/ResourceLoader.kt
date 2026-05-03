package io.github.amamic1803.breakthrough.agents.shared

expect object ResourceLoader {
    suspend fun readBytes(path: String): ByteArray
    suspend fun readText(path: String): String
}
