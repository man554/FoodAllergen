package com.example.foodallergenslm.model

import com.example.foodallergenslm.metrics.PerformanceMetrics
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseMetricsLoader {

    fun loadMetrics(callback: (List<DashboardMetrics>) -> Unit) {
        val db = FirebaseFirestore.getInstance()

        db.collection("food_predictions")
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    callback(emptyList())
                    return@addOnSuccessListener
                }

                val resultsByModel = snapshot.documents.groupBy {
                    it.getString("model_name") ?: "Unknown Model"
                }

                val dashboardMetrics = resultsByModel.map { (modelName, documents) ->

                    var totalLatency = 0.0
                    var totalTtft = 0.0
                    var totalOet = 0.0
                    var totalItps = 0.0
                    var totalOtps = 0.0
                    var totalJavaHeap = 0.0
                    var totalNativeHeap = 0.0
                    var totalPss = 0.0

                    var totalPrecision = 0.0
                    var totalRecall = 0.0
                    var totalF1 = 0.0
                    var totalEmr = 0.0
                    var totalFnr = 0.0
                    var totalHamming = 0.0

                    var totalHallucination = 0.0
                    var totalOverPrediction = 0.0
                    var totalAbstention = 0.0

                    var validCount = 0

                    for (doc in documents) {

                        val metrics = doc.get("inference_metrics") as? Map<*, *> ?: continue

                        totalLatency += (metrics["latencyMs"] as? Number)?.toDouble() ?: 0.0
                        totalTtft += (metrics["ttft"] as? Number)?.toDouble() ?: 0.0
                        totalOet += (metrics["oet"] as? Number)?.toDouble() ?: 0.0
                        totalItps += (metrics["itps"] as? Number)?.toDouble() ?: 0.0
                        totalOtps += (metrics["otps"] as? Number)?.toDouble() ?: 0.0
                        totalJavaHeap += (metrics["javaHeapKb"] as? Number)?.toDouble() ?: 0.0
                        totalNativeHeap += (metrics["nativeHeapKb"] as? Number)?.toDouble() ?: 0.0
                        totalPss += (metrics["totalPssKb"] as? Number)?.toDouble() ?: 0.0

                        totalPrecision += (metrics["precision"] as? Number)?.toDouble() ?: 0.0
                        totalRecall += (metrics["recall"] as? Number)?.toDouble() ?: 0.0
                        totalF1 += (metrics["f1"] as? Number)?.toDouble() ?: 0.0
                        totalEmr += (metrics["emr"] as? Number)?.toDouble() ?: 0.0
                        totalFnr += (metrics["fnr"] as? Number)?.toDouble() ?: 0.0
                        totalHamming += (metrics["hammingLoss"] as? Number)?.toDouble() ?: 0.0

                        totalHallucination += (metrics["hallucinationRate"] as? Number)?.toDouble() ?: 0.0
                        totalOverPrediction += (metrics["overPredictionRate"] as? Number)?.toDouble() ?: 0.0
                        totalAbstention += (metrics["abstentionAccuracy"] as? Number)?.toDouble() ?: 0.0

                        validCount++
                    }

                    if (validCount == 0) return@map null

                    DashboardMetrics(
                        modelName = modelName,
                        totalSamples = validCount,
                        datasetIndex = -1, // aggregated
                        precision = totalPrecision / validCount,
                        recall = totalRecall / validCount,
                        f1 = totalF1 / validCount,
                        emr = totalEmr / validCount,
                        fnr = totalFnr / validCount,
                        hammingLoss = totalHamming / validCount,
                        hallucinationRate = totalHallucination / validCount,
                        overPredictionRate = totalOverPrediction / validCount,
                        abstentionAccuracy = totalAbstention / validCount,
                        performance = PerformanceMetrics(
                            latencyMs = (totalLatency / validCount).toLong(),
                            ttftMs = (totalTtft / validCount).toLong(),
                            totalTimeMs = (totalLatency / validCount).toLong(),
                            outputEvalTimeMs = (totalOet / validCount).toLong(),
                            inputTokensPerSec = totalItps / validCount,
                            outputTokensPerSec = totalOtps / validCount,
                            javaHeapKb = (totalJavaHeap / validCount).toLong(),
                            nativeHeapKb = (totalNativeHeap / validCount).toLong(),
                            totalPssKb = (totalPss / validCount).toLong()
                        )
                    )
                }.filterNotNull()

                callback(dashboardMetrics)
            }
            .addOnFailureListener {
                callback(emptyList())
            }
    }
}
