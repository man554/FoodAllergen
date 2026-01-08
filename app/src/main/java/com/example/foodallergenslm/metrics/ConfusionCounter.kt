package com.example.foodallergenslm.metrics

data class ConfusionCounts(
    var tp: Int = 0,
    var fp: Int = 0,
    var fn: Int = 0,
    var tn: Int = 0
)

object ConfusionCounter {

    /**
     * Count TP, FP, FN, TN for one prediction
     */
    fun count(
        groundTruth: Set<String>,
        predicted: Set<String>,
        allAllergens: Set<String>
    ): ConfusionCounts {

        val counts = ConfusionCounts()

        for (allergen in allAllergens) {
            when {
                allergen in groundTruth && allergen in predicted -> counts.tp++
                allergen !in groundTruth && allergen in predicted -> counts.fp++
                allergen in groundTruth && allergen !in predicted -> counts.fn++
                allergen !in groundTruth && allergen !in predicted -> counts.tn++
            }
        }

        return counts
    }
}
