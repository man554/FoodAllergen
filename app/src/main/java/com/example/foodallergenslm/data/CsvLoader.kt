package com.example.foodallergenslm.data

import android.content.Context
import com.example.foodallergenslm.model.FoodItem
import com.opencsv.CSVReader
import java.io.InputStreamReader

object CsvLoader {

    fun loadFoodData(context: Context): List<FoodItem> {
        val list = mutableListOf<FoodItem>()

        val inputStream = context.assets.open("foodpreprocessed.csv")
        val reader = CSVReader(InputStreamReader(inputStream))

        // Skip header
        reader.readNext()

        reader.forEach { row ->

            if (row.size < 6) return@forEach

            list.add(
                FoodItem(
                    id = row[0].trim(),
                    name = row[1].trim(),
                    ingredients = row[2].trim(),
                    link = row[3].trim(),
                    allergensRaw = row[4].trim(),
                    mappedAllergens = row[5].trim()
                )
            )
        }

        reader.close()
        return list
    }
}
