package com.example.foodallergenslm.model

import java.io.Serializable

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
