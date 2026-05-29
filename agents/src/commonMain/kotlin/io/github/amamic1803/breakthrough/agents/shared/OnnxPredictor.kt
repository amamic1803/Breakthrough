package io.github.amamic1803.breakthrough.agents.shared

expect class OnnxPredictor {
    constructor(modelBytes: ByteArray)

    suspend fun predict(
        inputData: List<FloatArray>,
        inputShapes: List<LongArray>,
        inputNames: List<String>,
        outputNames: List<String>
    ): List<FloatArray>

    fun close()
}
