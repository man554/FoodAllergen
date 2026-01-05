package com.example.foodallergenslm.model

data class FoodItem(
    val id: String,
    val name: String,
    val ingredients: String,
    val link: String,
    val allergensRaw: String,
    val mappedAllergens: String
)
