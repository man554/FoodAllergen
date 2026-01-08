package com.example.foodallergenslm.model

import java.io.Serializable

data class DashboardMetrics(
    val modelName: String,
    val datasetIndex: Int,
    val precision: Double,
    val recall: Double,
    val f1: Double,
    val fnr: Double,
    val hammingLoss: Double,
    val hallucinationRate: Double,
    val overPredictionRate: Double,
    val abstentionAccuracy: Double,
    val performance: PerformanceMetrics
) : Serializable
