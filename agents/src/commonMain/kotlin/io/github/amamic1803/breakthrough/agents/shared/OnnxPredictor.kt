package io.github.amamic1803.breakthrough.agents.shared

expect class OnnxPredictor {
    constructor(modelBytes: ByteArray)

    suspend fun predict(
        inputData: FloatArray,
        inputName: String = "input",
        outputName: String = "output"
    ): FloatArray

    fun close()
}