package com.example.foodallergenslm.metrics

import com.example.foodallergenslm.model.PerformanceMetrics

/**
 * Aggregates per-sample performance metrics
 * and computes dataset-level averages.
 */
class PerformanceAggregator {

    private var count = 0

    private var latencySum = 0L
    private var ttftSum = 0L
    private var totalTimeSum = 0L
    private var oetSum = 0L

    private var itpsSum = 0.0
    private var otpsSum = 0.0

    private var javaHeapSum = 0L
    private var nativeHeapSum = 0L
    private var totalPssSum = 0L

    fun add(metrics: PerformanceMetrics) {
        count++

        latencySum += metrics.latencyMs
        ttftSum += metrics.ttftMs
        totalTimeSum += metrics.totalTimeMs
        oetSum += metrics.outputEvalTimeMs

        itpsSum += metrics.inputTokensPerSec
        otpsSum += metrics.outputTokensPerSec

        javaHeapSum += metrics.javaHeapKb
        nativeHeapSum += metrics.nativeHeapKb
        totalPssSum += metrics.totalPssKb
    }

    fun average(): PerformanceMetrics {
        if (count == 0) {
            return PerformanceMetrics(
                latencyMs = 0,
                ttftMs = 0,
                totalTimeMs = 0,
                outputEvalTimeMs = 0,
                inputTokensPerSec = 0.0,
                outputTokensPerSec = 0.0,
                javaHeapKb = 0,
                nativeHeapKb = 0,
                totalPssKb = 0
            )
        }

        return PerformanceMetrics(
            latencyMs = latencySum / count,
            ttftMs = ttftSum / count,
            totalTimeMs = totalTimeSum / count,
            outputEvalTimeMs = oetSum / count,
            inputTokensPerSec = itpsSum / count,
            outputTokensPerSec = otpsSum / count,
            javaHeapKb = javaHeapSum / count,
            nativeHeapKb = nativeHeapSum / count,
            totalPssKb = totalPssSum / count
        )
    }
}
