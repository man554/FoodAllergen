package com.example.foodallergenslm
import android.content.Intent
import com.example.foodallergenslm.model.PredictionResult

import android.graphics.Color
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.foodallergenslm.data.CsvLoader
import com.example.foodallergenslm.model.*
import com.example.foodallergenslm.ui.*
import com.example.foodallergenslm.util.*
import com.example.foodallergenslm.metrics.*
import com.example.foodallergenslm.export.*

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
        val spinner = findViewById<Spinner>(R.id.spinnerDataset)
        val resultContainer = findViewById<LinearLayout>(R.id.resultContainer)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)

        val modelPath = ModelUtils.copyModelFromAssets(
            context = this,
            assetFileName = selectedModel.assetFileName
        )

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


        predictButton.setOnClickListener {
            resultContainer.removeAllViews()
            resultContainer.addView(loadingText("Loading dataset prediction..."))

            predictButton.isEnabled = false
            progressBar.visibility = ProgressBar.VISIBLE
            spinner.isEnabled = false


            Thread {
                var firstItem = true
                var success = true

                val aggregator = ConfusionAggregator()
                val safetyMetrics = SafetyMetrics()
                val abstentionAccuracy = safetyMetrics.abstentionAccuracy()
                val performanceAggregator = PerformanceAggregator()

                for (food in datasets[selectedDatasetIndex]) {
                    try {

                        val prompt = PromptBuilder.build(food.ingredients)
                        val startTime = System.nanoTime()
                        val (raw, metrics) =
                            InferenceUtils.runInferenceWithMetrics(
                                modelPath,
                                prompt,
                                ::runInference
                            )

                        val endTime = System.nanoTime()
                        val latencyMs = (endTime - startTime) / 1_000_000
                        val ttftMs = metrics.ttft
                        val totalTimeMs = metrics.latencyMs
                        val javaHeapKb = MemoryUtils.getJavaHeapKb()
                        val performanceMetrics = PerformanceMetrics(
                            latencyMs = latencyMs,
                            ttftMs = ttftMs,
                            totalTimeMs = totalTimeMs,
                            javaHeapKb = javaHeapKb
                        )
                        performanceAggregator.add(performanceMetrics)

                        val predictedAllergens = AllergenMapper.mapFromModelOutput(
                            rawOutput = raw,
                            allowedAllergens = allowedAllergens
                        ).ifEmpty { listOf("none") }

                        val groundTruth = food.mappedAllergens
                            .split(",")
                            .map { it.trim().lowercase() }
                            .filter { it.isNotEmpty() && it != "none" }
                            .toSet()
                        val predictedSet = predictedAllergens
                            .filter { it != "none" }
                            .toSet()

                        val confusion = ConfusionCounter.count(
                            groundTruth = groundTruth,
                            predicted = predictedSet,
                            allAllergens = allowedAllergens
                        )
                        aggregator.add(confusion)

                        safetyMetrics.evaluate(
                            groundTruth = groundTruth,
                            predicted = predictedSet
                        )

                        PredictionCsvWriter.append(
                            context = this,
                            modelName = selectedModel.displayName,
                            food = food,
                            predicted = predictedAllergens
                        )

                        FirebaseUploader.upload(food,predictedAllergens, metrics)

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
                        success = false
                        e.printStackTrace()

                        runOnUiThread {
                            Toast.makeText(
                                this,
                                "Error: ${e.message ?: "Unknown error"}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                }

                runOnUiThread {
                    val hallucinationRate = safetyMetrics.hallucinationRate()
                    val overPredictionRate = safetyMetrics.overPredictionRate()

                    val precision = MetricsCalculator.precision(
                        tp = aggregator.tp,
                        fp = aggregator.fp
                    )

                    val recall = MetricsCalculator.recall(
                        tp = aggregator.tp,
                        fn = aggregator.fn
                    )

                    val f1 = MetricsCalculator.f1(
                        tp = aggregator.tp,
                        fp = aggregator.fp,
                        fn = aggregator.fn
                    )

                    val fnr = MetricsCalculator.falseNegativeRate(
                        tp = aggregator.tp,
                        fn = aggregator.fn
                    )

                    val hammingLoss = MetricsCalculator.hammingLoss(
                        fp = aggregator.fp,
                        fn = aggregator.fn,
                        samples = datasets[selectedDatasetIndex].size,
                        labels = allowedAllergens.size
                    )

                    Toast.makeText(
                        this,
                        if (success) "Dataset prediction completed successfully"
                        else "Dataset prediction completed with errors",
                        Toast.LENGTH_LONG
                    ).show()

                    val avgPerformance = performanceAggregator.average()
                    val dashboardMetrics = DashboardMetrics(
                        modelName = selectedModel.displayName,
                        datasetIndex = selectedDatasetIndex + 1,
                        precision = precision,
                        recall = recall,
                        f1 = f1,
                        fnr = fnr,
                        hammingLoss = hammingLoss,
                        hallucinationRate = hallucinationRate,
                        overPredictionRate = overPredictionRate,
                        abstentionAccuracy = abstentionAccuracy,
                        performance = avgPerformance
                    )

                    val intent = Intent(this, DashboardActivity::class.java)
                    intent.putExtra("metrics", dashboardMetrics)
                    startActivity(intent)

                    MetricsCsvWriter.append(
                        context = this,
                        modelName = selectedModel.displayName,
                        datasetIndex = selectedDatasetIndex + 1,
                        precision = precision,
                        recall = recall,
                        f1 = f1,
                        fnr = fnr,
                        hammingLoss = hammingLoss,
                        hallucinationRate = hallucinationRate,
                        overPredictionRate = overPredictionRate,
                        abstentionAccuracy = abstentionAccuracy
                    )
                    predictButton.isEnabled = true
                    progressBar.visibility = ProgressBar.GONE
                    spinner.isEnabled = true
                }
            }.start()
        }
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
