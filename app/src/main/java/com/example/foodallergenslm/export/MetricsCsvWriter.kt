package com.example.foodallergenslm.export

import android.content.Context
import java.io.File
import java.util.Locale

object MetricsCsvWriter {

    private const val FILE_NAME = "model_metrics.csv"

    fun append(
        context: Context,
        modelName: String,
        datasetIndex: Int,

        // Quality
        precision: Double,
        recall: Double,
        f1: Double,
        emr: Double,
        fnr: Double,
        hammingLoss: Double,

        // Safety
        hallucinationRate: Double,
        overPredictionRate: Double,
        abstentionAccuracy: Double,

        // Efficiency
        latencyMs: Double,
        ttftMs: Double,
        totalTimeMs: Double,
        outputEvalTimeMs: Double,
        inputTokensPerSec: Double,
        outputTokensPerSec: Double,
        javaHeapKb: Long
    ) {
        val file = File(context.filesDir, FILE_NAME)

        if (!file.exists()) {
            file.writeText(
                "model,dataset," +
                        "precision,recall,f1,emr,fnr,hamming_loss," +
                        "hallucination,over_prediction,abstention," +
                        "latency_ms,ttft_ms,total_time_ms,output_eval_time_ms," +
                        "input_tps,output_tps,java_heap_kb\n"
            )
        }

        val row = listOf(
            modelName,
            datasetIndex.toString(),

            // Quality
            precision.format4(),
            recall.format4(),
            f1.format4(),
            emr.format4(),
            fnr.format4(),
            hammingLoss.format4(),

            // Safety
            hallucinationRate.format4(),
            overPredictionRate.format4(),
            abstentionAccuracy.format4(),

            // Efficiency
            latencyMs.format4(),
            ttftMs.format4(),
            totalTimeMs.format4(),
            outputEvalTimeMs.format4(),
            inputTokensPerSec.format4(),
            outputTokensPerSec.format4(),
            javaHeapKb.toString()
        ).joinToString(",")

        file.appendText("$row\n")
    }

    private fun Double.format4(): String =
        String.format(Locale.US, "%.4f", this)
}
