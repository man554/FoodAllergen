package com.example.foodallergenslm.metrics

object ConfusionCounter {

    fun count(
        groundTruth: Set<String>,
        predicted: Set<String>,
        allAllergens: Set<String>
    ): Confusion {

        val tp = (groundTruth intersect predicted).size
        val fp = (predicted - groundTruth).size
        val fn = (groundTruth - predicted).size

        return Confusion(tp = tp, fp = fp, fn = fn)
    }
}
