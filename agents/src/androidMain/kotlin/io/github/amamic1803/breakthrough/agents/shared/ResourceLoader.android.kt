package io.github.amamic1803.breakthrough.agents.shared

actual object ResourceLoader {
    actual suspend fun readBytes(path: String): ByteArray {
        val stream = object {}.javaClass.classLoader!!.getResourceAsStream(path)
            ?: throw IllegalArgumentException("Missing resource: $path")
        return stream.use { it.readBytes() }
    }

    actual suspend fun readText(path: String): String =
        readBytes(path).decodeToString()
}
