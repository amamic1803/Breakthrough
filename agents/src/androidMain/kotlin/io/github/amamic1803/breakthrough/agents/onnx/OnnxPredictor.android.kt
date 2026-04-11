package io.github.amamic1803.breakthrough.agents.onnx

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.FloatBuffer


actual class OnnxPredictor {
    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val session: OrtSession

    actual constructor(modelBytes: ByteArray) {
        this.session = env.createSession(modelBytes)
    }

    actual suspend fun predict(
        inputData: FloatArray,
        inputName: String,
        outputName: String
    ): FloatArray = withContext(Dispatchers.Default) {
        require(inputData.size == 3 * 8 * 8) {
            "Expected input size of 192 (3x8x8), got ${inputData.size}"
        }

        val inputBuffer = FloatBuffer.wrap(inputData)
        val tensor = OnnxTensor.createTensor(env, inputBuffer, longArrayOf(1L, 3L, 8L, 8L))
        val inputs = mapOf(inputName to tensor)
        val outputs = session.run(inputs)

        val resultTensor = outputs[0] as OnnxTensor
        val result = resultTensor.floatBuffer.array().copyOf()

        tensor.close()
        resultTensor.close()
        result
    }

    actual fun close() {
        session.close()
        env.close()
    }
}
