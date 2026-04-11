@file:OptIn(ExperimentalWasmJsInterop::class)

package io.github.amamic1803.breakthrough.agents.onnx

import kotlinx.coroutines.await
import kotlin.js.JsAny
import kotlin.js.Promise

actual class OnnxPredictor actual constructor(private val modelBytes: ByteArray) {
    private var session: InferenceSession? = null

    private suspend fun initialize() {
        if (session == null) {
            val uint8Array: JsAny = byteArrayToUint8Array(modelBytes)
            val options: JsAny = createOptions()

            val promise: JsAny = ort.InferenceSession.create(uint8Array, options)
            session = (promise as Promise<JsAny?>).await() as InferenceSession
        }
    }

    actual suspend fun predict(
        inputData: FloatArray,
        inputName: String,
        outputName: String
    ): FloatArray {
        initialize()

        require(inputData.size == 192) { "Input must be exactly 192 floats for shape (1,3,8,8)" }

        val inputTensor = ort.Tensor(
            "float32",
            floatArrayToFloat32Array(inputData),
            getTensorInputDimensions()
        )

        val feeds: JsAny = createFeeds(inputName, inputTensor as JsAny)

        val results: JsAny = (session!!.run(feeds) as Promise<JsAny?>).await()
        val outputData: JsAny = getOutputData(results, outputName)

        return jsFloatArrayToKotlin(outputData)  // returns 4096 floats
    }

    actual fun close() {
        session = null
    }
}

// helper functions
private fun createOptions(): JsAny = js("{ executionProviders: ['wasm', 'webgl'] }")
private fun getTensorInputDimensions(): JsAny = js("[1, 3, 8, 8]")
private fun createFeeds(inputName: String, inputTensor: JsAny): JsAny = js("({ [inputName]: inputTensor })")
private fun getOutputData(results: JsAny, outputName: String): JsAny = js("results[outputName].data")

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
