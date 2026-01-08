package com.example.foodallergenslm.model

import java.io.Serializable

data class PerformanceMetrics(
    val latencyMs: Long,
    val ttftMs: Long,
    val totalTimeMs: Long,
    val javaHeapKb: Long
) : Serializable
