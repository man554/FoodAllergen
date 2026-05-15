package com.example.foodallergenslm.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.foodallergenslm.databinding.ActivityPredictionHistoryBinding
import com.example.foodallergenslm.history.PredictionHistoryAdapter
import com.example.foodallergenslm.history.PredictionHistoryItem
import com.example.foodallergenslm.metrics.InferenceMetrics
import com.example.foodallergenslm.model.AvailableModels
import com.example.foodallergenslm.model.PredictionResult
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.example.foodallergenslm.DetailActivity

class PredictionHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPredictionHistoryBinding
    private lateinit var adapter: PredictionHistoryAdapter
    private var selectedModel: String = "All Models"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPredictionHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupSpinner()
        setupRecyclerView()

        binding.swipeRefreshHistory.setOnRefreshListener { fetchPredictionHistory() }

        fetchPredictionHistory()
    }

    private fun setupSpinner() {
        val models = listOf("All Models") + AvailableModels.MODELS.map { it.displayName }
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, models)
        binding.spinnerModelHistory.adapter = spinnerAdapter

        binding.spinnerModelHistory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedModel = models[position]
                fetchPredictionHistory()
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun setupRecyclerView() {
        adapter = PredictionHistoryAdapter(mutableListOf()) { item ->
            val intent = Intent(this, DetailActivity::class.java).apply {
                val predictionResult = PredictionResult(
                    id = item.foodId,
                    name = item.foodName,
                    ingredients = item.ingredients,
                    link = item.link,
                    mapped = item.mappedAllergens,
                    predicted = item.predictedAllergens.split(","),
                    metrics = item.metrics
                )
                putExtra("result", predictionResult)
            }
            startActivity(intent)
        }
        binding.recyclerViewHistory.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewHistory.adapter = adapter
    }

    private fun fetchPredictionHistory() {
        binding.progressBarHistory.visibility = View.VISIBLE
        binding.swipeRefreshHistory.isRefreshing = true

        val db = FirebaseFirestore.getInstance()
        var query: Query = db.collection("food_predictions").orderBy("timestamp", Query.Direction.DESCENDING)

        if (selectedModel != "All Models") {
            query = query.whereEqualTo("model_name", selectedModel)
        }

        query.get()
            .addOnSuccessListener { documents ->
                binding.progressBarHistory.visibility = View.GONE
                binding.swipeRefreshHistory.isRefreshing = false

                val historyItems = documents.mapNotNull { doc ->
                    try {
                        val metricsMap = doc.get("inference_metrics") as Map<String, Any>
                        val metrics = InferenceMetrics(
                            latencyMs = (metricsMap["latencyMs"] as? Long) ?: 0,
                            ttft = (metricsMap["ttft"] as? Long) ?: 0,
                            itps = (metricsMap["itps"] as? Double) ?: 0.0,
                            otps = (metricsMap["otps"] as? Long) ?: 0,
                            oet = (metricsMap["oet"] as? Long) ?: 0,
                            totalTimeSec = (metricsMap["totalTimeSec"] as? Double) ?: 0.0,
                            javaHeapKb = (metricsMap["javaHeapKb"] as? Long) ?: 0,
                            nativeHeapKb = (metricsMap["nativeHeapKb"] as? Long) ?: 0,
                            totalPssKb = (metricsMap["totalPssKb"] as? Long) ?: 0,
                            hallucinationRate = (metricsMap["hallucinationRate"] as? Double) ?: 0.0,
                            overPredictionRate = (metricsMap["overPredictionRate"] as? Double) ?: 0.0,
                            abstentionAccuracy = (metricsMap["abstentionAccuracy"] as? Double) ?: 0.0,
                            precision = (metricsMap["precision"] as? Double) ?: 0.0,
                            recall = (metricsMap["recall"] as? Double) ?: 0.0,
                            f1 = (metricsMap["f1"] as? Double) ?: 0.0,
                            emr = (metricsMap["emr"] as? Double) ?: 0.0,
                            fnr = (metricsMap["fnr"] as? Double) ?: 0.0,
                            hammingLoss = (metricsMap["hammingLoss"] as? Double) ?: 0.0,
                            datasetIndex = (doc.getLong("dataset_index")?.toInt()) ?: 0
                        )

                        PredictionHistoryItem(
                            documentId = doc.id,
                            modelName = doc.getString("model_name") ?: "",
                            foodId = doc.getString("data_id") ?: doc.id,
                            foodName = doc.getString("name") ?: "",
                            ingredients = doc.getString("ingredients") ?: "",
                            link = doc.getString("link") ?: "", // Added link
                            mappedAllergens = doc.getString("mapped_allergens") ?: "",
                            predictedAllergens = doc.getString("predicted_allergens") ?: "",
                            timestamp = doc.getTimestamp("timestamp")!!,
                            metrics = metrics
                        )
                    } catch (e: Exception) {
                        Log.e("HistoryActivity", "Error parsing document: ${doc.id}", e)
                        null
                    }
                }

                adapter.updateData(historyItems)
                binding.tvTotalSamples.text = "Total Samples: ${historyItems.size}"
            }
            .addOnFailureListener { e ->
                binding.progressBarHistory.visibility = View.GONE
                binding.swipeRefreshHistory.isRefreshing = false
                if (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                    Toast.makeText(this, "Query requires a composite index. Check Logcat for a link to create it.", Toast.LENGTH_LONG).show()
                }
                Log.e("HistoryActivity", "Error fetching history: ${e.message}", e)
            }
    }
}