package com.example.foodallergenslm.data

import android.content.Context
import com.example.foodallergenslm.model.FoodItem
import com.opencsv.CSVReaderBuilder
import java.io.InputStreamReader

object CsvLoader {
    fun loadFoodData(context: Context): List<FoodItem> {
        val foodItems = mutableListOf<FoodItem>()
        val assetManager = context.assets
        val inputStream = assetManager.open("foodpreprocessed.csv")
        val reader = CSVReaderBuilder(InputStreamReader(inputStream)).withSkipLines(1).build()
        var nextLine: Array<String>?
        while (reader.readNext().also { nextLine = it } != null) {
            nextLine?.let {
                if (it.size >= 5) {
                    foodItems.add(
                        FoodItem(
                            id = it[0],
                            name = it[1],
                            ingredients = it[2],
                            link = it[3],
                            allergensRaw = it[4],
                            mappedAllergens = it[5]
                        )
                    )
                }
            }
        }
        return foodItems
    }
}
