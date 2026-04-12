@file:JsModule("onnxruntime-web")
@file:OptIn(ExperimentalWasmJsInterop::class)

package io.github.amamic1803.breakthrough.agents.shared

import kotlin.js.JsAny
import kotlin.js.Promise

external class InferenceSession : JsAny {
    fun run(feeds: JsAny): Promise<JsAny?>

    companion object {
        fun create(model: JsAny, options: JsAny?): Promise<InferenceSession>
    }
}

external class Tensor : JsAny {
    constructor(type: String, data: JsAny, dims: JsAny)
}
