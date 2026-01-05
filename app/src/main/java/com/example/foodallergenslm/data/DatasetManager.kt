package com.example.foodallergenslm.data

import com.example.foodallergenslm.model.FoodItem

object DatasetManager {

    fun splitIntoDatasets(
        data: List<FoodItem>,
        parts: Int = 20
    ): List<List<FoodItem>> {

        val chunkSize = (data.size + parts - 1) / parts
        return data.chunked(chunkSize)
    }
}
