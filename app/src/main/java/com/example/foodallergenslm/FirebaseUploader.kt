package com.example.foodallergenslm

import com.example.foodallergenslm.metrics.InferenceMetrics
import com.example.foodallergenslm.model.FoodItem
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseUploader {

    private val db = FirebaseFirestore.getInstance()

    fun upload(
        modelName: String,
        datasetIndex: Int, // Added datasetIndex
        food: FoodItem,
        predicted: List<String>,
        metrics: InferenceMetrics
    ) {
        db.collection("food_predictions").add(
            hashMapOf(
                "model_name" to modelName,
                "dataset_index" to datasetIndex + 1,
                "data_id" to food.id,
                "name" to food.name,
                "ingredients" to food.ingredients,
                "link" to food.link,
                "allergens" to food.allergensRaw,
                "mapped_allergens" to food.mappedAllergens,
                "predicted_allergens" to predicted.joinToString(", "),
                "inference_metrics" to hashMapOf(
                    // Performance
                    "latencyMs" to metrics.latencyMs,
                    "ttft" to metrics.ttft,
                    "itps" to metrics.itps,
                    "otps" to metrics.otps,
                    "oet" to metrics.oet,
                    "totalTimeSec" to metrics.totalTimeSec,

                    // Memory
                    "javaHeapKb" to metrics.javaHeapKb,
                    "nativeHeapKb" to metrics.nativeHeapKb,
                    "totalPssKb" to metrics.totalPssKb,

                    // Safety
                    "hallucinationRate" to metrics.hallucinationRate,
                    "overPredictionRate" to metrics.overPredictionRate,
                    "abstentionAccuracy" to metrics.abstentionAccuracy,

                    // Quality
                    "precision" to metrics.precision,
                    "recall" to metrics.recall,
                    "f1" to metrics.f1,
                    "emr" to metrics.emr,
                    "fnr" to metrics.fnr,
                    "hammingLoss" to metrics.hammingLoss
                ),
                "timestamp" to FieldValue.serverTimestamp()
            )
        )
    }
}
