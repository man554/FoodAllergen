package com.example.foodallergenslm

object PromptBuilder {

    fun build(ingredients: String): String {
        return """
You are a food allergy classifier.

ALLOWED ALLERGENS:
milk, egg, peanut, tree nut, wheat, soy, fish, shellfish, sesame

RULES:
1. Output ONLY comma-separated allergens from the list
2. If none, output exactly: none
3. No explanations, no extra text

Ingredients: $ingredients
Output:
""".trimIndent()
    }
}
