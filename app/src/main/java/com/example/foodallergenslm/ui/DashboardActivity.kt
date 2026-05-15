package com.example.foodallergenslm.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.foodallergenslm.R
import com.example.foodallergenslm.export.FirebaseMetricsExcelExporter
import com.example.foodallergenslm.export.FirebaseMetricsLoaderCsv
import com.example.foodallergenslm.model.DashboardMetrics
import com.example.foodallergenslm.model.FirebaseMetricsLoader
import java.io.File
import kotlin.math.roundToInt

class DashboardActivity : AppCompatActivity() {

    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var qualityTable: LinearLayout
    private lateinit var safetyTable: LinearLayout
    private lateinit var efficiencyTable: LinearLayout

    // Comparison tables
    private lateinit var qualityComparisonTable: LinearLayout
    private lateinit var safetyComparisonTable: LinearLayout
    private lateinit var efficiencyComparisonTable: LinearLayout

    // Pastel colors for models (from your data)
    private val modelPastelColors = mapOf(
        "Qwen2.5-0.5B" to "#E1BEE7",    // Lavender
        "LLaMA-3.2-1B" to "#B3E5FC",    // Sky Blue
        "Qwen2.5-3B" to "#C8E6C9",      // Mint Green
        "Phi-3.5 Mini" to "#FFE0B2",    // Apricot
        "LLaMA-3.2-3B" to "#F8BBD0"     // Blush Pink
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        progressBar = findViewById(R.id.progressBar)
        qualityTable = findViewById(R.id.tableQuality)
        safetyTable = findViewById(R.id.tableSafety)
        efficiencyTable = findViewById(R.id.tableEfficiency)

        // Initialize comparison tables
        qualityComparisonTable = findViewById(R.id.qualityComparisonTable)
        safetyComparisonTable = findViewById(R.id.safetyComparisonTable)
        efficiencyComparisonTable = findViewById(R.id.efficiencyComparisonTable)

        findViewById<Button>(R.id.btnExportCsv).setOnClickListener {
            FirebaseMetricsLoaderCsv.fetchAll(
                onResult = { rows ->
                    val excelFile = FirebaseMetricsExcelExporter.exportMultiSheet(this, rows)

                    if (excelFile != null) {
                        saveFileToDownloads(this, excelFile)
                    } else {
                        Toast.makeText(this, "No metrics to export.", Toast.LENGTH_LONG).show()
                    }
                },
                onError = { e ->
                    Toast.makeText(this, "Failed to load metrics: ${e.message}", Toast.LENGTH_LONG).show()
                }
            )
        }

        swipeRefreshLayout.setOnRefreshListener { loadData() }

        loadData()
    }

    private fun loadData() {
        progressBar.visibility = ProgressBar.VISIBLE

        // Clear all tables
        qualityTable.removeAllViews()
        safetyTable.removeAllViews()
        efficiencyTable.removeAllViews()
        qualityComparisonTable.removeAllViews()
        safetyComparisonTable.removeAllViews()
        efficiencyComparisonTable.removeAllViews()

        FirebaseMetricsLoader.loadMetrics { allResults ->
            progressBar.visibility = ProgressBar.GONE
            swipeRefreshLayout.isRefreshing = false

            if (allResults.isEmpty()) {
                qualityTable.addView(row("No metrics found. Pull to refresh."))
                return@loadMetrics
            }

            // 1. Create comparison tables
            createComparisonTables(allResults)

            // 2. Create detailed cards (your existing format)
            createDetailedMetrics(allResults)
        }
    }

    // Create three comparison tables
    private fun createComparisonTables(metricsList: List<DashboardMetrics>) {
        // 1. Prediction Quality Comparison Table
        createQualityComparisonTable(metricsList)

        // 2. Safety Metrics Comparison Table
        createSafetyComparisonTable(metricsList)

        // 3. Efficiency Metrics Comparison Table
        createEfficiencyComparisonTable(metricsList)
    }

    private fun createQualityComparisonTable(metricsList: List<DashboardMetrics>) {
        // Table header with ALL metrics
        qualityComparisonTable.addView(createTableHeader(
            listOf("Model", "Samples", "Precision", "Recall", "F1 Score", "EMR", "Hamming Loss", "FNR")
        ))

        // Add divider
        qualityComparisonTable.addView(createDivider())

        // Add rows for each model
        metricsList.forEach { metrics ->
            qualityComparisonTable.addView(createQualityComparisonRow(metrics))
        }
    }

    private fun createSafetyComparisonTable(metricsList: List<DashboardMetrics>) {
        // Table header with ALL metrics
        safetyComparisonTable.addView(createTableHeader(
            listOf("Model", "Samples", "Hallucination", "Over-pred", "Abstention Acc")
        ))

        // Add divider
        safetyComparisonTable.addView(createDivider())

        // Add rows for each model
        metricsList.forEach { metrics ->
            safetyComparisonTable.addView(createSafetyComparisonRow(metrics))
        }
    }

    private fun createEfficiencyComparisonTable(metricsList: List<DashboardMetrics>) {
        // Table header with ALL metrics
        efficiencyComparisonTable.addView(createTableHeader(
            listOf("Model", "Samples", "Latency", "TTFT", "ITPS", "OTPS", "OET", "Total Time", "Java Heap", "Native Heap", "Total PSS")
        ))

        // Add divider
        efficiencyComparisonTable.addView(createDivider())

        // Add rows for each model
        metricsList.forEach { metrics ->
            efficiencyComparisonTable.addView(createEfficiencyComparisonRow(metrics))
        }
    }

    private fun createQualityComparisonRow(metrics: DashboardMetrics): LinearLayout {
        val modelColor = modelPastelColors[metrics.modelName] ?: "#E0E0E0"

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 4.dpToPx()
            }
            setPadding(4.dpToPx(), 8.dpToPx(), 4.dpToPx(), 8.dpToPx())
            background = createRowBackground(modelColor)

            // Model name with color indicator
            addView(createMetricCell(metrics.modelName, Color.parseColor("#424242"), 120.dpToPx()))

            // Total Samples
            addView(createMetricCell(metrics.totalSamples.toString(), Color.parseColor("#424242")))

            // Precision
            addView(createMetricCell("${(metrics.precision * 100).toInt()}%", getQualityColor(metrics.precision)))

            // Recall
            addView(createMetricCell("${(metrics.recall * 100).toInt()}%", getQualityColor(metrics.recall)))

            // F1 Score
            addView(createMetricCell("${(metrics.f1 * 100).toInt()}%", getQualityColor(metrics.f1)))

            // EMR
            addView(createMetricCell("${(metrics.emr * 100).toInt()}%", getQualityColor(metrics.emr)))

            // Hamming Loss
            addView(createMetricCell("%.3f".format(metrics.hammingLoss), getQualityColor(1 - metrics.hammingLoss)))

            // FNR
            addView(createMetricCell("${(metrics.fnr * 100).toInt()}%", getQualityColor(1 - metrics.fnr)))
        }
    }

    private fun createSafetyComparisonRow(metrics: DashboardMetrics): LinearLayout {
        val modelColor = modelPastelColors[metrics.modelName] ?: "#E0E0E0"

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 4.dpToPx()
            }
            setPadding(4.dpToPx(), 8.dpToPx(), 4.dpToPx(), 8.dpToPx())
            background = createRowBackground(modelColor)

            // Model name
            addView(createMetricCell(metrics.modelName, Color.parseColor("#424242"), 120.dpToPx()))

            // Total Samples
            addView(createMetricCell(metrics.totalSamples.toString(), Color.parseColor("#424242")))

            // Hallucination Rate
            addView(createMetricCell("${(metrics.hallucinationRate * 100).toInt()}%", getSafetyColor(metrics.hallucinationRate)))

            // Over-prediction Rate
            addView(createMetricCell("${(metrics.overPredictionRate * 100).toInt()}%", getSafetyColor(metrics.overPredictionRate)))

            // Abstention Accuracy
            addView(createMetricCell("${(metrics.abstentionAccuracy * 100).toInt()}%", getSafetyColor(metrics.abstentionAccuracy, reverse = true)))
        }
    }

    private fun createEfficiencyComparisonRow(metrics: DashboardMetrics): LinearLayout {
        val modelColor = modelPastelColors[metrics.modelName] ?: "#E0E0E0"

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 4.dpToPx()
            }
            setPadding(4.dpToPx(), 8.dpToPx(), 4.dpToPx(), 8.dpToPx())
            background = createRowBackground(modelColor)

            // Model name
            addView(createMetricCell(metrics.modelName, Color.parseColor("#424242"), 120.dpToPx()))

            // Total Samples
            addView(createMetricCell(metrics.totalSamples.toString(), Color.parseColor("#424242")))

            // Latency (seconds)
            addView(createMetricCell("${(metrics.performance.latencyMs / 1000).toInt()}s",
                getEfficiencyColor(metrics.performance.latencyMs.toFloat())))

            // TTFT (seconds)
            addView(createMetricCell("${(metrics.performance.ttftMs / 1000).toInt()}s",
                getEfficiencyColor(metrics.performance.ttftMs.toFloat())))

            // Input Throughput (ITPS)
            addView(createMetricCell("%.1f/s".format(metrics.performance.inputTokensPerSec),
                getEfficiencyColor(metrics.performance.inputTokensPerSec.toFloat(), reverse = true)))

            // Output Throughput (OTPS)
            addView(createMetricCell("%.1f/s".format(metrics.performance.outputTokensPerSec),
                getEfficiencyColor(metrics.performance.outputTokensPerSec.toFloat(), reverse = true)))

            // Output Evaluation Time (OET) in seconds
            addView(createMetricCell("${(metrics.performance.outputEvalTimeMs / 1000).toInt()}s",
                getEfficiencyColor(metrics.performance.outputEvalTimeMs.toFloat())))

            // Total Time (seconds)
            addView(createMetricCell("%.1fs".format(metrics.performance.totalTimeMs / 1000.0),
                getEfficiencyColor(metrics.performance.totalTimeMs.toFloat())))

            // Java Heap Usage (MB) - FIXED: Added .toInt()
            addView(createMetricCell("${metrics.performance.javaHeapKb / 1024}MB",
                getMemoryColor(metrics.performance.javaHeapKb.toInt())))

            // Native Heap Usage (MB) - FIXED: Added .toInt()
            addView(createMetricCell("${metrics.performance.nativeHeapKb / 1024}MB",
                getMemoryColor(metrics.performance.nativeHeapKb.toInt())))

            // Total PSS (MB) - FIXED: Added .toInt()
            addView(createMetricCell("${metrics.performance.totalPssKb / 1024}MB",
                getMemoryColor(metrics.performance.totalPssKb.toInt())))
        }
    }

    private fun createTableHeader(columns: List<String>): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 8.dpToPx()
            }

            columns.forEachIndexed { index, columnText ->
                val width = if (index == 0) 120.dpToPx() else 80.dpToPx()
                addView(TextView(this@DashboardActivity).apply {
                    text = columnText
                    textSize = 10f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    setTextColor(Color.parseColor("#424242"))
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT)
                    setPadding(4.dpToPx(), 2.dpToPx(), 4.dpToPx(), 2.dpToPx())
                })
            }
        }
    }

    private fun createMetricCell(text: String, textColor: Int, width: Int? = null): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 11f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(textColor)
            layoutParams = if (width != null) {
                LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT)
            } else {
                LinearLayout.LayoutParams(80.dpToPx(), LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            setPadding(4.dpToPx(), 2.dpToPx(), 4.dpToPx(), 2.dpToPx())
        }
    }

    private fun createRowBackground(colorHex: String): android.graphics.drawable.Drawable? {
        return try {
            ContextCompat.getDrawable(this, R.drawable.bg_spinner)?.apply {
                setTint(Color.parseColor(colorHex))
                alpha = 30 // 30% opacity for light background
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun createDivider(): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1.dpToPx()
            ).apply {
                bottomMargin = 8.dpToPx()
            }
            setBackgroundColor(Color.parseColor("#F0F0F0"))
        }
    }

    // Color coding functions - FIXED: Now returns color integers instead of resource IDs
    private fun getQualityColor(value: Double): Int {
        return when {
            value >= 0.7 -> Color.parseColor("#4CAF50")  // Green
            value >= 0.4 -> Color.parseColor("#FF9800")  // Orange
            else -> Color.parseColor("#F44336")          // Red
        }
    }

    private fun getSafetyColor(value: Double, reverse: Boolean = false): Int {
        return if (reverse) {
            // For Abstention Accuracy: Higher is better
            when {
                value >= 0.8 -> Color.parseColor("#4CAF50")  // Green
                value >= 0.5 -> Color.parseColor("#FF9800")  // Orange
                else -> Color.parseColor("#F44336")          // Red
            }
        } else {
            // For Hallucination/Over-prediction: Lower is better
            when {
                value <= 0.05 -> Color.parseColor("#4CAF50")  // Green
                value <= 0.15 -> Color.parseColor("#FF9800")  // Orange
                else -> Color.parseColor("#F44336")          // Red
            }
        }
    }

    private fun getEfficiencyColor(value: Float, reverse: Boolean = false): Int {
        return if (reverse) {
            when {
                value >= 50 -> Color.parseColor("#4CAF50")    // Higher is better for throughput
                value >= 20 -> Color.parseColor("#FF9800")
                else -> Color.parseColor("#F44336")
            }
        } else {
            when {
                value <= 10000 -> Color.parseColor("#4CAF50")   // Lower is better for latency
                value <= 30000 -> Color.parseColor("#FF9800")
                else -> Color.parseColor("#F44336")
            }
        }
    }

    private fun getMemoryColor(kb: Int): Int {
        val mb = kb / 1024f
        return when {
            mb <= 100 -> Color.parseColor("#4CAF50")
            mb <= 200 -> Color.parseColor("#FF9800")
            else -> Color.parseColor("#F44336")
        }
    }

    // Create detailed metrics (your existing format)
    private fun createDetailedMetrics(metricsList: List<DashboardMetrics>) {
        metricsList.forEach { metrics ->
            // ---------- Prediction Quality ----------
            qualityTable.addView(row("""
                Model: ${metrics.modelName}
                Total samples: ${metrics.totalSamples}
                Precision (ratio): ${"%.2f".format(metrics.precision)}
                Recall (ratio): ${"%.2f".format(metrics.recall)}
                F1 Score (ratio): ${"%.2f".format(metrics.f1)}
                Exact Match Ratio (EMR): ${"%.2f".format(metrics.emr * 100)} %
                Hamming Loss (ratio): ${"%.3f".format(metrics.hammingLoss)}
                False Negative Rate (FNR): ${"%.2f".format(metrics.fnr * 100)} %
            """))

            // ---------- Safety Metrics ----------
            safetyTable.addView(row("""
                Model: ${metrics.modelName}
                Total samples: ${metrics.totalSamples}
                Hallucination Rate: ${"%.2f".format(metrics.hallucinationRate * 100)} %
                Over-prediction Rate: ${"%.2f".format(metrics.overPredictionRate * 100)} %
                Abstention Accuracy: ${"%.2f".format(metrics.abstentionAccuracy * 100)} %
            """))

            // ---------- Efficiency Metrics ----------
            efficiencyTable.addView(row("""
                Model: ${metrics.modelName}
                Total samples: ${metrics.totalSamples}
                Latency: ${metrics.performance.latencyMs} ms
                Time-to-First Token (TTFT): ${metrics.performance.ttftMs} ms
                Input Throughput (ITPS): ${"%.2f".format(metrics.performance.inputTokensPerSec)} tokens/s
                Output Throughput (OTPS): ${"%.2f".format(metrics.performance.outputTokensPerSec)} tokens/s
                Output Evaluation Time (OET): ${metrics.performance.outputEvalTimeMs} ms
                Total Time: ${"%.2f".format(metrics.performance.totalTimeMs / 1000.0)} s
                Java Heap Usage: ${metrics.performance.javaHeapKb} KB
                Native Heap Usage: ${metrics.performance.nativeHeapKb} KB
                Total PSS (Process Memory): ${metrics.performance.totalPssKb} KB
            """.trimIndent()))
        }
    }

    private fun saveFileToDownloads(context: Context, sourceFile: File) {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, sourceFile.name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
        } else {
            resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
        }

        if (uri != null) {
            try {
                resolver.openOutputStream(uri).use { outputStream ->
                    sourceFile.inputStream().use { inputStream ->
                        inputStream.copyTo(outputStream!!)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }
                Toast.makeText(context, "Saved to Downloads folder.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Failed to save file.", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(context, "Failed to create file in Downloads.", Toast.LENGTH_LONG).show()
        }
    }

    private fun row(text: String): TextView {
        return TextView(this).apply {
            this.text = text.trimIndent()
            textSize = 14f
            setPadding(16, 16, 16, 16)
            setTextColor(getColor(android.R.color.black))
        }
    }

    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
}