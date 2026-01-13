package com.example.foodallergenslm.util

object AllergenMapper {

    fun mapFromModelOutput(
        rawOutput: String,
        allowedAllergens: Set<String>
    ): List<String> {

        if (rawOutput.isBlank()) return emptyList()

        val text = rawOutput.lowercase()

        val detected = mutableSetOf<String>()

        for (allergen in allowedAllergens) {
            if (allergen != "none" && text.contains(allergen)) {
                detected.add(allergen)
            }
        }

        return detected.toList()
    }
}

