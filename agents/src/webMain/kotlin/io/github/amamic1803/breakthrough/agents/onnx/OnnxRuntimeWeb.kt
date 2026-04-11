@file:JsModule("onnxruntime-web")
@file:OptIn(ExperimentalWasmJsInterop::class)

package io.github.amamic1803.breakthrough.agents.onnx

import kotlin.js.JsAny

external object ort {
    class InferenceSession {
        companion object {
            fun create(model: JsAny, options: JsAny?): JsAny  // returns JS Promise
        }
    }

    class Tensor : JsAny {
        constructor(type: String, data: JsAny, dims: JsAny)
    }
}

external class InferenceSession {
    fun run(feeds: JsAny): JsAny  // returns JS Promise
}