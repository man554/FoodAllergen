package com.example.foodallergenslm.metrics

object MetricsCalculator {

    fun precision(tp: Int, fp: Int): Double {
        return if (tp + fp == 0) 0.0
        else tp.toDouble() / (tp + fp)
    }

    fun recall(tp: Int, fn: Int): Double {
        return if (tp + fn == 0) 0.0
        else tp.toDouble() / (tp + fn)
    }

    fun f1(tp: Int, fp: Int, fn: Int): Double {
        return if (2 * tp + fp + fn == 0) 0.0
        else (2.0 * tp) / (2 * tp + fp + fn)
    }

    fun falseNegativeRate(tp: Int, fn: Int): Double {
        return if (tp + fn == 0) 0.0
        else fn.toDouble() / (tp + fn)
    }

    fun hammingLoss(
        fp: Int,
        fn: Int,
        samples: Int,
        labels: Int
    ): Double {
        return if (samples == 0 || labels == 0) 0.0
        else (fp + fn).toDouble() / (samples * labels)
    }

    fun exactMatchRatio(
        exactMatches: Int,
        totalSamples: Int
    ): Double {
        return if (totalSamples == 0) 0.0
        else exactMatches.toDouble() / totalSamples
    }

}
