package com.example.foodallergenslm.util

object AllergenMapper {

    fun mapFromModelOutput(
        rawOutput: String,
        allowedAllergens: Set<String>
    ): List<String> {

        if (rawOutput.isBlank()) return emptyList()

        return rawOutput
            .lowercase()
            .replace("\n", ",")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filter { it in allowedAllergens }
            .distinct()
    }
}
