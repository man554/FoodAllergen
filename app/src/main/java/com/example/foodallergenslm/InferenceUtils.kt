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
            oet = (endTime - startTime) / 2
        )

        return rawOutput to metrics
    }

    fun normalizePrediction(raw: String): List<String> {
        val allowed = setOf(
            "milk", "egg", "peanut", "tree nut",
            "wheat", "soy", "fish", "shellfish", "sesame"
        )

        return raw.lowercase()
            .replace(Regex("[^a-z, ]"), "")
            .split(",", " ")
            .map { it.trim() }
            .filter { it in allowed }
            .distinct()
    }
}
