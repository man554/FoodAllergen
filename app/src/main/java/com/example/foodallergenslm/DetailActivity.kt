package com.example.foodallergenslm

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.example.foodallergenslm.model.FoodItem
import com.example.foodallergenslm.model.PredictionResult
import com.example.foodallergenslm.ui.CardRenderer

class DetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        val container = findViewById<LinearLayout>(R.id.detailContainer)

        val result = intent.getSerializableExtra("result") as? PredictionResult
            ?: run {
                finish()
                return
            }

        val foodItem = FoodItem(
            id = result.id,
            name = result.name,
            ingredients = result.ingredients,
            link = result.link,
            allergensRaw = result.mapped,
            mappedAllergens = result.mapped,
        )



        container.addView(
            CardRenderer.datasetCard(
                context = this,
                food = foodItem,
                predicted = result.predicted,
                metrics = result.metrics
            )
        )
    }
}
