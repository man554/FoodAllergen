package com.example.foodallergenslm.model

object DashboardStore {

    private val results = mutableListOf<DashboardMetrics>()

    fun addOrUpdate(metrics: DashboardMetrics) {
        // remove old entry for same model (if exists)
        results.removeAll { it.modelName == metrics.modelName }
        results.add(metrics)
    }

    fun getAll(): List<DashboardMetrics> {
        return results.toList()
    }

    fun clear() {
        results.clear()
    }
}
