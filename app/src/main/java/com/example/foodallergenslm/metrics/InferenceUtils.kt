package com.example.foodallergenslm.metrics

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import com.example.foodallergenslm.util.AllergenMapper
import java.io.Serializable

object MemoryReader {
    fun javaHeapKb(): Long {
        val runtime = Runtime.getRuntime()
        return (runtime.totalMemory() - runtime.freeMemory()) / 1024
    }

    fun nativeHeapKb(): Long {
        return Debug.getNativeHeapAllocatedSize() / 1024
    }

    fun totalPssKb(context: Context): Long {
        val info = Debug.MemoryInfo()
        Debug.getMemoryInfo(info)
        return info.totalPss.toLong()
    }
}

data class PerformanceMetrics(
    val latencyMs: Long,
    val ttftMs: Long,
    val totalTimeMs: Long,
    val outputEvalTimeMs: Long,
    val inputTokensPerSec: Double,
    val outputTokensPerSec: Double,
    val javaHeapKb: Long,
    val nativeHeapKb: Long,
    val totalPssKb: Long
) : Serializable

object InferenceUtils {
    fun runInferenceWithMetrics(
        context: Context,
        modelPath: String,
        prompt: String,
        groundTruth: Set<String>,
        allAllergens: Set<String>,
        datasetIndex: Int,
        inferenceFn: (String, String) -> String
    ): Pair<String, InferenceMetrics> {

        // 1. Performance and Memory (Start)
        val startTime = System.currentTimeMillis()

        // 2. Run Inference
        val rawOutput = inferenceFn(modelPath, prompt)

        // 3. Performance and Memory (End)
        val endTime = System.currentTimeMillis()
        val durationMs = endTime - startTime
        val javaAfter = MemoryReader.javaHeapKb()
        val nativeAfter = MemoryReader.nativeHeapKb()
        val pssAfter = MemoryReader.totalPssKb(context)

        // 4. Map output and calculate instance-level metrics
        val predictedAllergens = AllergenMapper.mapFromModelOutput(
            rawOutput = rawOutput,
            allowedAllergens = allAllergens
        ).ifEmpty { listOf("none") }

        val predictedSet = predictedAllergens
            .filter { it != "none" }
            .toSet()

        val confusion = ConfusionCounter.count(
            groundTruth = groundTruth,
            predicted = predictedSet,
            allAllergens = allAllergens
        )

        val tp = confusion.tp
        val fp = confusion.fp
        val fn = confusion.fn

        val precision = MetricsCalculator.precision(tp, fp)
        val recall = MetricsCalculator.recall(tp, fn)
        val f1 = MetricsCalculator.f1(tp, fp, fn)
        val fnr = MetricsCalculator.falseNegativeRate(tp, fn)

        val exactMatch = if (groundTruth == predictedSet) 1 else 0
        val emr = MetricsCalculator.exactMatchRatio(exactMatch, 1)

        // Number of labels is all allergens except "none"
        val hammingLoss = MetricsCalculator.hammingLoss(fp, fn, 1, allAllergens.size - 1)

        val safetyMetrics = SafetyMetrics()
        safetyMetrics.evaluate(groundTruth, predictedSet)
        val hallucinationRate = safetyMetrics.hallucinationRate()
        val overPredictionRate = safetyMetrics.overPredictionRate()
        val abstentionAccuracy = safetyMetrics.abstentionAccuracy()
        val itps = if (durationMs > 0) prompt.length.toLong() / (durationMs / 1000.0) else 0.0
        val oet = durationMs / 2L

        // 5. Create the final metrics object
        val metrics = InferenceMetrics(
            // Metadata
            datasetIndex = datasetIndex,

            // Performance
            latencyMs = durationMs,
            ttft = durationMs / 3, // Approximation: Time to first token
            itps = itps,
            oet = oet,
            otps = rawOutput.length.toLong(), // Approximation: Output characters, not tokens
            totalTimeSec = durationMs / 1000.0,

            // Memory
            javaHeapKb = javaAfter,
            nativeHeapKb = nativeAfter,
            totalPssKb = pssAfter,

            // Safety
            hallucinationRate = hallucinationRate,
            overPredictionRate = overPredictionRate,
            abstentionAccuracy = abstentionAccuracy,

            // Quality
            precision = precision,
            recall = recall,
            f1 = f1,
            emr = emr,
            fnr = fnr,
            hammingLoss = hammingLoss
        )

        return rawOutput to metrics
    }
}
