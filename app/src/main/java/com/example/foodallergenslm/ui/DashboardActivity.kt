package com.example.foodallergenslm.ui

import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.foodallergenslm.R
import com.example.foodallergenslm.model.DashboardStore
import android.graphics.Color
import com.example.foodallergenslm.export.CsvExporter


class DashboardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)
        findViewById<Button>(R.id.btnExportCsv).setOnClickListener {
            CsvExporter.export(this, "model_metrics.csv")
        }

        findViewById<Button>(R.id.btnClearResults).setOnClickListener {
            DashboardStore.clear()
            recreate()
        }

        val allResults = DashboardStore.getAll()

        val qualityTable = findViewById<LinearLayout>(R.id.tableQuality)
        val safetyTable = findViewById<LinearLayout>(R.id.tableSafety)
        val efficiencyTable = findViewById<LinearLayout>(R.id.tableEfficiency)

        allResults.forEach { metrics ->

            // ---------- Prediction Quality ----------
            qualityTable.addView(row("""
                Model:${metrics.modelName}
                Precision: ${"%.2f".format(metrics.precision)}
                Recall: ${"%.2f".format(metrics.recall)}
                F1 Score: ${"%.2f".format(metrics.f1)}
                EMR: ${"%.2f".format(metrics.emr * 100)}%
                Hamming Loss: ${"%.3f".format(metrics.hammingLoss)}
                FNR: ${"%.2f".format(metrics.fnr * 100)}%
            """))

            // ---------- Safety Metrics ----------
            safetyTable.addView(row("""
                Model:${metrics.modelName}
                Hallucination: ${"%.2f".format(metrics.hallucinationRate)}
                Over-prediction: ${"%.2f".format(metrics.overPredictionRate)}
                Abstention: ${"%.2f".format(metrics.abstentionAccuracy)}
            """))

            // ---------- Efficiency Metrics ----------
            efficiencyTable.addView(row("""
                Model: ${metrics.modelName}
                Latency: ${metrics.performance.latencyMs} ms
                TTFT: ${metrics.performance.ttftMs} ms
                Total Time: ${"%.2f".format(metrics.performance.totalTimeMs / 1000.0)} s
                Output Eval Time: ${metrics.performance.outputEvalTimeMs} ms
                Input TPS: ${"%.2f".format(metrics.performance.inputTokensPerSec)}
                Output TPS: ${"%.2f".format(metrics.performance.outputTokensPerSec)}
                Java Heap: ${metrics.performance.javaHeapKb} KB
                """.trimIndent()))
        }
    }

    private fun row(text: String): TextView =
        TextView(this).apply {
            this.text = text.trimIndent()
            textSize = 14f
            setPadding(16, 16, 16, 16)
            setTextColor(Color.BLACK)
        }
}
