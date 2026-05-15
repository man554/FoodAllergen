package com.example.foodallergenslm.history

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import com.example.foodallergenslm.R
import com.example.foodallergenslm.model.PredictionResult
import com.example.foodallergenslm.ui.CardRenderer

class PredictionHistoryAdapter(
    private val predictions: MutableList<PredictionHistoryItem>,
    private val onItemClick: (PredictionHistoryItem) -> Unit
) : RecyclerView.Adapter<PredictionHistoryAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_prediction_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = predictions[position]
        holder.bind(item, onItemClick)
    }

    override fun getItemCount(): Int = predictions.size

    fun updateData(newPredictions: List<PredictionHistoryItem>) {
        predictions.clear()
        predictions.addAll(newPredictions)
        notifyDataSetChanged()
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val container: LinearLayout = itemView.findViewById(R.id.cardContainer)

        fun bind(item: PredictionHistoryItem, onItemClick: (PredictionHistoryItem) -> Unit) {
            val predictionResult = PredictionResult(
                id = item.documentId,
                name = item.foodName,
                ingredients = item.ingredients,
                link = "", // Link is not available in the history item
                mapped = item.mappedAllergens,
                predicted = item.predictedAllergens.split(","),
                metrics = item.metrics
            )

            val card = CardRenderer.summaryCard(itemView.context, predictionResult) {
                onItemClick(item)
            }
            container.removeAllViews()
            container.addView(card)
        }
    }
}