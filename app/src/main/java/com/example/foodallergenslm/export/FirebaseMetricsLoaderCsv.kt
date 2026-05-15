package com.example.foodallergenslm.export

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseMetricsLoaderCsv {

    fun fetchAll(
        onResult: (List<Map<String, Any>>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()

        db.collection("food_predictions")
            .get()
            .addOnSuccessListener { snapshot ->

                // DEBUG: how many documents?
                Log.d("CSV_DEBUG", "Firestore docs = ${snapshot.size()}")

                val rows = snapshot.documents.mapNotNull { it.data }

                // DEBUG: how many rows mapped?
                Log.d("CSV_DEBUG", "Rows loaded = ${rows.size}")

                if (rows.isNotEmpty()) {
                    // PRINT FULL FIRST ROW
                    Log.d("CSV_DEBUG", "FIRST ROW FULL = ${rows.first()}")
                }

                onResult(rows)
            }
            .addOnFailureListener { e ->
                onError(e)
            }
    }
}
