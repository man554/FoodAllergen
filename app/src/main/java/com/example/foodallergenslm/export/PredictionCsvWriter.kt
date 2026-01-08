package com.example.foodallergenslm.export

import android.content.Context
import com.example.foodallergenslm.model.FoodItem
import java.io.File

object PredictionCsvWriter {

    private const val FILE_NAME = "prediction_records.csv"

    fun append(
        context: Context,
        modelName: String,
        food: FoodItem,
        predicted: List<String>
    ) {
        val file = File(context.filesDir, FILE_NAME)

        if (!file.exists()) {
            file.writeText(
                "model,id,name,ingredients,ground truth,predicted\n"
            )
        }

        file.appendText(
            "\"$modelName\",${food.id}," +
                    "\"${food.name}\"," +
                    "\"${food.ingredients}\"," +
                    "\"${food.mappedAllergens}\"," +
                    "\"${predicted.joinToString(",")}\"\n"
        )
    }
}
