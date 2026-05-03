# ONNX Runtime uses MethodHandle.invokeExact signatures that ProGuard cannot resolve reliably on desktop JDKs.
# Keep ONNX classes and suppress this known false-positive warning during release shrinking.
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.platform.Fp16Conversions

