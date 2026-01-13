package com.example.foodallergenslm

object PromptBuilder {
    fun build(ingredients: String): String {
        return """
        You are an allergen classifier.
    
        Ingredients:
        $ingredients

        From this list ONLY:
        milk, egg, peanut, tree nut, soy, wheat, sesame, fish, shellfish

        Output rules:
- Output ONLY a comma-separated list of allergens from the allowed list
- If no allergens are present, output exactly: none
- Do NOT explain
- Do NOT add any other text
        """.trimIndent()
    }
}

