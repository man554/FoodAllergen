package com.example.foodallergenslm.history

import com.example.foodallergenslm.metrics.InferenceMetrics
import java.io.Serializable

data class PredictionHistoryItem(
    val documentId: String,
    val modelName: String,
    val foodId: String,
    val foodName: String,
    val ingredients: String,
    val link: String,
    val mappedAllergens: String,
    val predictedAllergens: String,
    val timestamp: com.google.firebase.Timestamp,
    val metrics: InferenceMetrics
) : Serializable
