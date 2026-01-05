package com.example.foodallergenslm

import com.example.foodallergenslm.model.FoodItem
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseUploader {

    private val db = FirebaseFirestore.getInstance()

    fun upload(
        food: FoodItem,
        predicted: List<String>,
        metrics: InferenceMetrics
    ) {
        db.collection("food_predictions").add(
            hashMapOf(
                "data_id" to food.id,
                "name" to food.name,
                "ingredients" to food.ingredients,
                "link" to food.link,
                "allergens" to food.allergensRaw,
                "mapped_allergens" to food.mappedAllergens,
                "predicted_allergens" to predicted,
                "inference_metrics" to hashMapOf(
                    "latencyMs" to metrics.latencyMs,
                    "ttft" to metrics.ttft,
                    "itps" to metrics.itps,
                    "otps" to metrics.otps,
                    "oet" to metrics.oet,
                    "javaHeapKb" to metrics.javaHeapKb,
                    "nativeHeapKb" to metrics.nativeHeapKb,
                    "totalPssKb" to metrics.totalPssKb
                ),
                "timestamp" to FieldValue.serverTimestamp()
            )
        )
    }
}
