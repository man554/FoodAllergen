package com.example.foodallergenslm.metrics

class SafetyMetrics {

    var hallucinationCount: Int = 0
        private set

    var overPredictionCount: Int = 0
        private set

    var totalSamples: Int = 0
        private set

    private var noAllergenCases: Int = 0
    private var correctAbstentions: Int = 0

    /**
     * Evaluate one prediction for safety behavior
     */
    fun evaluate(
        groundTruth: Set<String>,
        predicted: Set<String>
    ) {
        totalSamples++

        val hasNoAllergen = groundTruth.isEmpty()

        // Hallucination
        if (predicted.any { it !in groundTruth }) {
            hallucinationCount++
        }

        // Over-prediction
        if (predicted.size > groundTruth.size) {
            overPredictionCount++
        }

        // Abstention accuracy (no-allergen case)
        if (hasNoAllergen) {
            noAllergenCases++
            if (predicted.isEmpty()) {
                correctAbstentions++
            }
        }
    }

    fun hallucinationRate(): Double {
        return if (totalSamples == 0) 0.0
        else hallucinationCount.toDouble() / totalSamples
    }

    fun overPredictionRate(): Double {
        return if (totalSamples == 0) 0.0
        else overPredictionCount.toDouble() / totalSamples
    }

    /**
     * Abstention (No-Allergen) Accuracy
     * Correct empty predictions / actual no-allergen cases
     */
    fun abstentionAccuracy(): Double {
        return if (noAllergenCases == 0) 0.0
        else correctAbstentions.toDouble() / noAllergenCases
    }

    fun reset() {
        hallucinationCount = 0
        overPredictionCount = 0
        totalSamples = 0
    }
}
