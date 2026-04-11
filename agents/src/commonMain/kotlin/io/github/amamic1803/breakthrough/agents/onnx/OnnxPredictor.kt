package io.github.amamic1803.breakthrough.agents.onnx

expect class OnnxPredictor {
    constructor(modelBytes: ByteArray)

    suspend fun predict(
        inputData: FloatArray,
        inputName: String = "input",
        outputName: String = "output"
    ): FloatArray

    fun close()
}