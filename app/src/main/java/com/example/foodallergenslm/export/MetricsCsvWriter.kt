package com.example.foodallergenslm.export

import android.content.Context
import java.io.File

object MetricsCsvWriter {

    private const val FILE_NAME = "model_metrics.csv"

    fun append(
        context: Context,
        modelName: String,
        datasetIndex: Int,
        precision: Double,
        recall: Double,
        f1: Double,
        fnr: Double,
        hammingLoss: Double,
        hallucinationRate: Double,
        overPredictionRate: Double,
        abstentionAccuracy: Double
    ) {
        val file = File(context.filesDir, FILE_NAME)

        if (!file.exists()) {
            file.writeText(
                "model,dataset,precision,recall,f1,fnr,hamming_loss,hallucination,over_prediction,abstention\n"
            )
        }

        file.appendText(
            "$modelName,$datasetIndex," +
                    "%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f\n"
                        .format(
                            precision,
                            recall,
                            f1,
                            fnr,
                            hammingLoss,
                            hallucinationRate,
                            overPredictionRate,
                            abstentionAccuracy
                        )
        )
    }
}
