package com.example.foodallergenslm.model

import com.example.foodallergenslm.metrics.InferenceMetrics
import java.io.Serializable

data class PredictionResult(
    val id: String,
    val name: String,
    val ingredients: String,
    val link: String,
    val mapped: String,
    val predicted: List<String>,
    val metrics: InferenceMetrics
) : Serializable
