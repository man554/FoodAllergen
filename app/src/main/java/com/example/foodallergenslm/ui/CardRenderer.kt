package com.example.foodallergenslm.ui
import com.example.foodallergenslm.model.PredictionResult

import android.content.Context
import android.graphics.Color
import android.widget.LinearLayout
import android.widget.TextView
import com.example.foodallergenslm.InferenceMetrics
import com.example.foodallergenslm.R
import com.example.foodallergenslm.model.FoodItem

object CardRenderer {
    fun summaryCard(
        context: Context,
        result: PredictionResult,
        onClick: () -> Unit
    ): LinearLayout {

        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
            setBackgroundResource(R.drawable.bg_card)
            isClickable = true
            isFocusable = true

            setOnClickListener { onClick() }

            addView(title(context, result.name))

            addView(
                content(
                    context,
                    "Mapped: ${result.mapped
                    }"
                )
            )

            addView(
                content(
                    context,
                    "Predicted: ${
                        result.predicted
                            .map {
                                it.trim()
                                    .lowercase()
                                    .removePrefix("g")
                            }
                            .ifEmpty { listOf("none") }
                            .joinToString(", ")
                    }"
                )
            )
        }
    }


    private fun title(context: Context, text: String) =
        TextView(context).apply {
            this.text = text
            setTextColor(Color.parseColor("#304FFE"))
            textSize = 15f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

    private fun content(context: Context, text: String) =
        TextView(context).apply {
            this.text = text
            setTextColor(Color.DKGRAY)
            textSize = 14f
        }

    fun datasetCard(
        context: Context,
        food: FoodItem,
        predicted: List<String>,
        metrics: InferenceMetrics
    ): LinearLayout {

        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
            setBackgroundResource(R.drawable.bg_card)

            addView(title(context, "Food Item"))
            addView(content(context, "ID: ${food.id}"))
            addView(content(context, "Name: ${food.name}"))

            addView(title(context, "Ingredients"))
            addView(content(context, food.ingredients))

            addView(title(context, "Link"))
            addView(content(context, food.link))

            addView(title(context, "Allergen Mapping"))
            addView(content(context, "Mapped: ${food.mappedAllergens}"))
            addView(content(context, "Predicted: ${
                predicted
                    .map {
                        it.trim()
                            .lowercase()
                            .removePrefix("g")
                    }
                    .ifEmpty { listOf("none") }
                    .joinToString(", ")
            }"))

            addView(title(context, "Inference Metrics"))

            addView(content(context, "Latency: ${metrics.latencyMs} ms"))
            addView(content(context, "Time to First Token (TTFT): ${metrics.ttft} ms"))
            addView(content(context, "Input Tokens/sec (ITPS): ${metrics.itps}"))
            addView(content(context, "Output Tokens/sec (OTPS): ${metrics.otps}"))
            addView(content(context, "Evaluation Time: ${metrics.oet} ms"))
            addView(content(context, "Java Heap Δ: ${metrics.javaHeapKb} KB"))
            addView(content(context, "Native Heap Δ: ${metrics.nativeHeapKb} KB"))
            addView(content(context, "Total PSS Δ: ${metrics.totalPssKb} KB"))

        }
    }
}
