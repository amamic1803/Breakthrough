@file:OptIn(ExperimentalWasmJsInterop::class)


package io.github.amamic1803.breakthrough.agents.shared

import kotlinx.browser.window
import kotlinx.coroutines.await
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.w3c.fetch.Response

actual object ResourceLoader {
    actual suspend fun readBytes(path: String): ByteArray {
        val response = window.fetch(path).await<Response>()
        return response.arrayBuffer().await<ArrayBuffer>().let { buffer ->
            Uint8Array(buffer).toByteArray()
        }
    }

    actual suspend fun readText(path: String): String {
        val bytes: ByteArray = readBytes(path)
        return bytes.decodeToString()
    }
}

private fun Uint8Array.toByteArray(): ByteArray {
    val result = ByteArray(length)
    for (i in 0 until length) {
        result[i] = this[i]
    }
    return result
}
