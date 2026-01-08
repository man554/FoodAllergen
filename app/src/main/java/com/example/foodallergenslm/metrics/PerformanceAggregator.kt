package com.example.foodallergenslm.metrics

import com.example.foodallergenslm.model.PerformanceMetrics

class PerformanceAggregator {

    private var count = 0

    private var latencySum = 0L
    private var ttftSum = 0L
    private var totalTimeSum = 0L
    private var heapSum = 0L

    fun add(metrics: PerformanceMetrics) {
        count++
        latencySum += metrics.latencyMs
        ttftSum += metrics.ttftMs
        totalTimeSum += metrics.totalTimeMs
        heapSum += metrics.javaHeapKb
    }

    fun average(): PerformanceMetrics {
        if (count == 0) {
            return PerformanceMetrics(0, 0, 0, 0)
        }

        return PerformanceMetrics(
            latencyMs = latencySum / count,
            ttftMs = ttftSum / count,
            totalTimeMs = totalTimeSum / count,
            javaHeapKb = heapSum / count
        )
    }
}
