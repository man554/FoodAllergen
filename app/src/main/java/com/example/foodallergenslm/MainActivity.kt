package com.example.foodallergenslm
import android.content.Intent
import com.example.foodallergenslm.model.PredictionResult

import android.graphics.Color
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.foodallergenslm.data.CsvLoader
import com.example.foodallergenslm.model.FoodItem
import com.example.foodallergenslm.ui.CardRenderer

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

        val modelPath = ModelUtils.copyModelIfNeeded(this)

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

        predictButton.setOnClickListener {
            resultContainer.removeAllViews()
            resultContainer.addView(loadingText("Loading dataset prediction..."))

            Thread {
                var firstItem = true
                var success = true

                for (food in datasets[selectedDatasetIndex]) {
                    try {
                        val mapped = food.mappedAllergens

                        val prompt = PromptBuilder.build(food.ingredients)
                        val (raw, metrics) =
                            InferenceUtils.runInferenceWithMetrics(
                                modelPath,
                                prompt,
                                ::runInference
                            )

                        val normalizedRaw = raw
                            .lowercase()
                            .replace(Regex("[^a-z ]"), " ")
                            .trim()

                        val predictedAllergens = normalizedRaw
                            .split(" ")
                            .filter { it in allowedAllergens }
                            .distinct()
                            .ifEmpty { listOf("none") }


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
                    }
                }

                runOnUiThread {
                    Toast.makeText(
                        this,
                        if (success) "Dataset prediction completed successfully"
                        else "Dataset prediction completed with errors",
                        Toast.LENGTH_LONG
                    ).show()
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
