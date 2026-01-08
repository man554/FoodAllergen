package com.example.foodallergenslm.ui

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.foodallergenslm.R
import com.example.foodallergenslm.model.DashboardMetrics

class DashboardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        val metrics =
            intent.getSerializableExtra("metrics") as DashboardMetrics

        findViewById<TextView>(R.id.tvModel).text =
            "Model: ${metrics.modelName}"

        findViewById<TextView>(R.id.tvDataset).text =
            "Dataset: ${metrics.datasetIndex}"

        findViewById<TextView>(R.id.tvQuality).text =
            """
            Precision: ${"%.2f".format(metrics.precision)}
            Recall: ${"%.2f".format(metrics.recall)}
            F1: ${"%.2f".format(metrics.f1)}
            FNR: ${"%.2f".format(metrics.fnr)}
            Hamming Loss: ${"%.3f".format(metrics.hammingLoss)}
            """.trimIndent()

        findViewById<TextView>(R.id.tvSafety).text =
            """
            Hallucination Rate: ${"%.2f".format(metrics.hallucinationRate)}
            Over-Prediction Rate: ${"%.2f".format(metrics.overPredictionRate)}
            Abstention Accuracy: ${"%.2f".format(metrics.abstentionAccuracy)}
            """.trimIndent()

        findViewById<TextView>(R.id.tvPerformance).text =
            """
            Latency: ${metrics.performance.latencyMs} ms
            TTFT: ${metrics.performance.ttftMs} ms
            Total Time: ${metrics.performance.totalTimeMs} ms
            Java Heap: ${metrics.performance.javaHeapKb} KB
            """.trimIndent()
    }
}
