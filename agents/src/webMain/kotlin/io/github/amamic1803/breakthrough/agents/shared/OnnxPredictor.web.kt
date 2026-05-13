@file:OptIn(ExperimentalWasmJsInterop::class)

package io.github.amamic1803.breakthrough.agents.shared

import kotlinx.coroutines.await
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.js.JsAny

actual class OnnxPredictor actual constructor(private val modelBytes: ByteArray) {
    private var session: InferenceSession? = null
    private val sessionMutex = Mutex()

    private suspend fun initialize() {
        if (session == null) {
            val uint8Array: JsAny = byteArrayToUint8Array(modelBytes)
            val options: JsAny = createOptions()
            session = try {
                InferenceSession.create(uint8Array, options).await()
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                throw IllegalStateException(
                    "Failed to create ONNX web session (modelBytes=${modelBytes.size}).",
                    t
                )
            }
        }
    }

    actual suspend fun predict(
        inputData: FloatArray,
        inputName: String,
        outputName: String
    ): FloatArray {
        return sessionMutex.withLock {
            initialize()

            val currentSession = session
                ?: throw IllegalStateException("ONNX session was not initialized.")

            require(inputData.size == 192) { "Input must be exactly 192 floats for shape (1,3,8,8)" }

            val inputTensor = Tensor(
                "float32",
                floatArrayToFloat32Array(inputData),
                getTensorInputDimensions()
            )

            val feeds: JsAny = createFeeds(inputName, inputTensor)

            val results: JsAny = try {
                // Keep the session locked until JS inference fully completes.
                withContext(NonCancellable) {
                    val results = currentSession.run(feeds).await()
                        ?: throw IllegalStateException("ONNX inference returned null results.")
                    results
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                println("ONNX inference failed: ${t.message}")
                throw IllegalStateException("ONNX inference failed.", t)
            }

            // If caller was cancelled (e.g., restart), drop this result.
            currentCoroutineContext().ensureActive()

            val outputData: JsAny = getOutputData(results, outputName)

            jsFloatArrayToKotlin(outputData)
        }
    }

    actual fun close() {
        session = null
    }
}

// helper functions
private fun createOptions(): JsAny = js("({ executionProviders: ['wasm', 'webgpu'] })")
private fun getTensorInputDimensions(): JsAny = js("[1, 3, 8, 8]")
private fun createFeeds(inputName: String, inputTensor: Tensor): JsAny = js("({ [inputName]: inputTensor })")
private fun getOutputData(results: JsAny, outputName: String): JsAny = js("results?.[outputName]?.data ?? null")

private fun jsFloatArrayToKotlin(jsFloatArray: JsAny): FloatArray {
    val length: Int = getJsFloatArrayLength(jsFloatArray)
    val arr = FloatArray(length)
    for (i in 0 until length) {
        arr[i] = getJsFloatArrayValue(jsFloatArray, i)
    }
    return arr
}
private fun getJsFloatArrayLength(jsFloatArray: JsAny): Int = js("jsFloatArray.length")
private fun getJsFloatArrayValue(jsFloatArray: JsAny, index: Int): Float = js("jsFloatArray[index]")

private fun byteArrayToUint8Array(bytes: ByteArray): JsAny {
    val uint8arr = initUint8Array(bytes.size)
    for (i in bytes.indices) {
        setUint8ArrayValue(uint8arr, i, bytes[i])
    }
    return uint8arr
}
private fun initUint8Array(length: Int): JsAny = js("new Uint8Array(length)")
private fun setUint8ArrayValue(arr: JsAny, index: Int, value: Byte) {
    js("arr[index] = value")
}

private fun floatArrayToFloat32Array(floats: FloatArray): JsAny {
    val float32arr = initFloat32Array(floats.size)
    for (i in floats.indices) {
        setFloat32ArrayValue(float32arr, i, floats[i])
    }
    return float32arr
}
private fun initFloat32Array(length: Int): JsAny = js("new Float32Array(length)")
private fun setFloat32ArrayValue(arr: JsAny, index: Int, value: Float) {
    js("arr[index] = value")
}
