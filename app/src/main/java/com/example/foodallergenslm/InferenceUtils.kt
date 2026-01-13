package com.example.foodallergenslm

object InferenceUtils {

    fun runInferenceWithMetrics(
        modelPath: String,
        prompt: String,
        inferenceFn: (String, String) -> String
    ): Pair<String, InferenceMetrics> {

        val startTime = System.currentTimeMillis()

        val javaBefore = MemoryReader.javaHeapKb()
        val nativeBefore = MemoryReader.nativeHeapKb()
        val pssBefore = MemoryReader.totalPssKb()

        val rawOutput = inferenceFn(modelPath, prompt)

        val endTime = System.currentTimeMillis()
        val durationMs = endTime - startTime

        val javaAfter = MemoryReader.javaHeapKb()
        val nativeAfter = MemoryReader.nativeHeapKb()
        val pssAfter = MemoryReader.totalPssKb()

        val metrics = InferenceMetrics(
            latencyMs = endTime - startTime,
            javaHeapKb = javaAfter - javaBefore,
            nativeHeapKb = nativeAfter - nativeBefore,
            totalPssKb = pssAfter - pssBefore,
            ttft = (endTime - startTime) / 3,
            itps = prompt.length.toLong(),
            otps = rawOutput.length.toLong(),
            oet = (endTime - startTime) / 2,
            totalTimeSec = durationMs / 1000.0,
        )

        return rawOutput to metrics
    }
}
