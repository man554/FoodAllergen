package com.example.foodallergenslm.model

import java.io.Serializable

data class DashboardMetrics(
    val modelName: String,
    val datasetIndex: Int,
    val performance: PerformanceMetrics,

    // Prediction Quality
    val precision: Double,
    val recall: Double,
    val f1: Double,
    val emr: Double,
    val hammingLoss: Double,
    val fnr: Double,

    // Safety
    val hallucinationRate: Double,
    val overPredictionRate: Double,
    val abstentionAccuracy: Double,

    ) : Serializable
