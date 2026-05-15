package com.example.foodallergenslm
import android.content.Intent
import com.example.foodallergenslm.model.PredictionResult

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.widget.*
import android.app.ActivityManager
import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import com.example.foodallergenslm.data.CsvLoader
import com.example.foodallergenslm.model.*
import com.example.foodallergenslm.ui.*
import com.example.foodallergenslm.util.*
import com.example.foodallergenslm.metrics.*
import com.example.foodallergenslm.export.*
import android.view.View
import com.example.foodallergenslm.ui.DashboardActivity
import com.example.foodallergenslm.ui.PredictionHistoryActivity

class MainActivity : AppCompatActivity() {
    private val allowedAllergens = setOf(
        "milk",
        "egg",
        "peanut",
        "tree nut",
        "soy",
        "wheat",
        "sesame",
        "fish",
        "shellfish",
        "none"
    )

    private lateinit var datasets: List<List<FoodItem>>
    private lateinit var selectedModel: ModelConfig
    private var selectedDatasetIndex = 0

    companion object {
        init {
            System.loadLibrary("native-lib")
            System.loadLibrary("ggml-base")
            System.loadLibrary("ggml-cpu")
            System.loadLibrary("ggml")
            System.loadLibrary("llama")
        }
    }

    external fun runInference(modelPath: String, prompt: String): String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val predictButton = findViewById<Button>(R.id.btnPredict)
        val benchmarkButton = findViewById<Button>(R.id.btnRunBenchmark)
        val spinner = findViewById<Spinner>(R.id.spinnerDataset)
        val resultContainer = findViewById<LinearLayout>(R.id.resultContainer)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)


        val allFood = CsvLoader.loadFoodData(this)
        datasets = splitInto20Datasets(allFood)

        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            (1..20).map { "Dataset $it" }
        )

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>, view: android.view.View?, position: Int, id: Long
            ) {
                selectedDatasetIndex = position
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        val modelSpinner = findViewById<Spinner>(R.id.spinnerModel)
        modelSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            AvailableModels.MODELS.map { it.displayName }
        )

        modelSpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {
                    selectedModel = AvailableModels.MODELS[position]
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }

        findViewById<Button>(R.id.btnViewDashboard).setOnClickListener {
            startActivity(Intent(this, DashboardActivity::class.java))
        }

        findViewById<Button>(R.id.btnViewHistory).setOnClickListener {
            startActivity(Intent(this, PredictionHistoryActivity::class.java))
        }


        predictButton.setOnClickListener {
            runPredictions(datasets[selectedDatasetIndex], selectedDatasetIndex)
        }

        benchmarkButton.setOnClickListener {
            val allSamples = datasets.flatten()
            runPredictions(allSamples, -1) // Use -1 to indicate a full benchmark
        }
    }

    private fun runPredictions(samples: List<FoodItem>, datasetIndex: Int) {
        val resultContainer = findViewById<LinearLayout>(R.id.resultContainer)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val predictButton = findViewById<Button>(R.id.btnPredict)
        val benchmarkButton = findViewById<Button>(R.id.btnRunBenchmark)
        val spinner = findViewById<Spinner>(R.id.spinnerDataset)
        val modelSpinner = findViewById<Spinner>(R.id.spinnerModel)

        resultContainer.removeAllViews()
        resultContainer.addView(loadingText("Running predictions..."))

        predictButton.isEnabled = false
        benchmarkButton.isEnabled = false
        progressBar.visibility = ProgressBar.VISIBLE
        spinner.isEnabled = false
        modelSpinner.isEnabled = false

        Thread {
            var firstItem = true
            var success = true
            var successCount = 0

            val modelPath = ModelUtils.copyModelFromAssets(
                context = this,
                assetFileName = selectedModel.assetFileName
            )

            samples.forEachIndexed { index, food ->
                try {
                    val currentDatasetIndex = if (datasetIndex == -1) index / 10 else datasetIndex

                    val prompt = food.ingredients
                    val groundTruth = food.mappedAllergens
                        .split(",")
                        .map { it.trim().lowercase() }
                        .filter { it.isNotEmpty() && it != "none" }
                        .toSet()

                    val (raw, metrics) =
                        InferenceUtils.runInferenceWithMetrics(
                            this,
                            modelPath,
                            prompt,
                            groundTruth,
                            allowedAllergens,
                            currentDatasetIndex,
                            ::runInference
                        )

                    val predictedAllergens = AllergenMapper.mapFromModelOutput(
                        rawOutput = raw,
                        allowedAllergens = allowedAllergens
                    ).ifEmpty { listOf("none") }

                    FirebaseUploader.upload(
                        selectedModel.displayName,
                        currentDatasetIndex,
                        food,
                        predictedAllergens,
                        metrics
                    )

                    successCount++

                    runOnUiThread {
                        if (firstItem) {
                            resultContainer.removeAllViews()
                            firstItem = false
                        }
                        val result = PredictionResult(
                            id = food.id,
                            name = food.name,
                            ingredients = food.ingredients,
                            link = food.link,
                            mapped = food.mappedAllergens,
                            predicted = predictedAllergens,
                            metrics = metrics
                        )
                        resultContainer.addView(
                            CardRenderer.summaryCard(this, result) {

                                val intent = Intent(this, DetailActivity::class.java)
                                intent.putExtra("result", result)
                                startActivity(intent)
                            }
                        )
                    }

                } catch (e: Exception) {
                    e.printStackTrace()
                    runOnUiThread {
                        Toast.makeText(
                            this,
                            "Error on item ${food.id}: ${e.message ?: "Unknown"}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            runOnUiThread {
                val message = "Benchmark complete. Processed $successCount / ${samples.size} samples."
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()

                predictButton.isEnabled = true
                benchmarkButton.isEnabled = true
                progressBar.visibility = ProgressBar.GONE
                spinner.isEnabled = true
                modelSpinner.isEnabled = true
            }
        }.start()
    }

    private fun loadingText(text: String) =
        TextView(this).apply {
            this.text = text
            setTextColor(Color.GRAY)
            textSize = 14f
        }

    private fun splitInto20Datasets(list: List<FoodItem>): List<List<FoodItem>> {
        val result = MutableList(20) { mutableListOf<FoodItem>() }
        for (i in 0 until minOf(list.size, 200)) {
            result[i / 10].add(list[i])
        }
        return result
    }
}