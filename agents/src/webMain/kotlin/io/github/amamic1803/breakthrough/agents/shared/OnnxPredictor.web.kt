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
        inputData: List<FloatArray>,
        inputShapes: List<LongArray>,
        inputNames: List<String>,
        outputNames: List<String>
    ): List<FloatArray> {
        return sessionMutex.withLock {
            initialize()

            val currentSession = session
                ?: throw IllegalStateException("ONNX session was not initialized.")

            val feeds: JsAny = createFeeds()

            for (i in inputData.indices) {
                val data = inputData[i]
                val shape = inputShapes[i]
                val name = inputNames[i]

                require(data.size.toLong() == shape.reduce { acc, dim -> acc * dim }) {
                    "Expected input size of ${shape.reduce { acc, dim -> acc * dim }} for shape ${shape.joinToString("x")}, got ${data.size}"
                }

                addFeed(feeds, name, Tensor(
                    "float32",
                    floatArrayToFloat32Array(data),
                    longArrayToJsArray(shape)
                ))
            }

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

            // If caller was canceled (e.g., restart), drop this result.
            currentCoroutineContext().ensureActive()

            val outputData: MutableList<FloatArray> = mutableListOf()
            for (outputName in outputNames) {
                val data: JsAny = getOutputData(results, outputName)
                outputData.add(jsFloatArrayToKotlin(data))
            }

            outputData
        }
    }

    actual fun close() {
        session = null
    }
}

// helper functions
private fun createOptions(): JsAny = js("({ executionProviders: ['wasm', 'webgpu'] })")
private fun createFeeds(): JsAny = js("({})")
private fun addFeed(feeds: JsAny, inputName: String, inputTensor: Tensor) {
    js("feeds[inputName] = inputTensor")
}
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
private fun longArrayToJsArray(longArray: LongArray): JsAny {
    val jsArray = initJsArray()
    for (i in longArray.indices) {
        addToJsArray(jsArray, longArray[i].toInt())
    }
    return jsArray
}
private fun initJsArray(): JsAny = js("([])")
private fun addToJsArray(jsArray: JsAny, value: Int) {
    js("jsArray.push(value)")
}
