package io.github.amamic1803.breakthrough.agents.shared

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
        inputData: List<FloatArray>,
        inputShapes: List<LongArray>,
        inputNames: List<String>,
        outputNames: List<String>
    ): List<FloatArray> = withContext(Dispatchers.Default) {
        val inputs: MutableMap<String, OnnxTensor> = mutableMapOf()
        for (i in inputData.indices) {
            val data = inputData[i]
            val shape = inputShapes[i]
            val name = inputNames[i]

            require(data.size.toLong() == shape.reduce { acc, dim -> acc * dim }) {
                "Expected input size of ${shape.reduce { acc, dim -> acc * dim }} for shape ${
                    shape.joinToString(
                        "x"
                    )
                }, got ${data.size}"
            }

            val inputBuffer = FloatBuffer.wrap(data)
            inputs[name] = OnnxTensor.createTensor(env, inputBuffer, shape)
        }

        val outputs = session.run(inputs)
        outputs.use { outs ->
            val resultTensors = outs.map { (it as Map.Entry<*, *>).value as OnnxTensor }
            val results = resultTensors.map { it.floatBuffer.array().copyOf() }

            inputs.values.forEach { it.close() }

            results
        }
    }

    actual fun close() {
        session.close()
        env.close()
    }
}
