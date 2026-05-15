package com.example.foodallergenslm.metrics

import java.io.Serializable

/**
 * A data class holding all the metrics associated with a single inference run.
 */
data class InferenceMetrics(
    // Performance
    val latencyMs: Long,
    val ttft: Long,
    val itps: Double,
    val otps: Long,
    val oet: Long,
    val totalTimeSec: Double,

    // Memory
    val javaHeapKb: Long,
    val nativeHeapKb: Long,
    val totalPssKb: Long,

    // Safety
    val hallucinationRate: Double,
    val overPredictionRate: Double,
    val abstentionAccuracy: Double,

    // Quality
    val precision: Double,
    val recall: Double,
    val f1: Double,
    val emr: Double,
    val fnr: Double,
    val hammingLoss: Double,

    // Metadata
    val datasetIndex: Int
) : Serializable
