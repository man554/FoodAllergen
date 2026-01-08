package com.example.foodallergenslm.metrics

class ConfusionAggregator {

    var tp: Int = 0
        private set
    var fp: Int = 0
        private set
    var fn: Int = 0
        private set
    var tn: Int = 0
        private set

    fun add(counts: ConfusionCounts) {
        tp += counts.tp
        fp += counts.fp
        fn += counts.fn
        tn += counts.tn
    }

    fun reset() {
        tp = 0
        fp = 0
        fn = 0
        tn = 0
    }
}
