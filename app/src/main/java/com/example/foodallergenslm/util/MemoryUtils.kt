package com.example.foodallergenslm.util

object MemoryUtils {

    fun getJavaHeapKb(): Long {
        val runtime = Runtime.getRuntime()
        val usedBytes = runtime.totalMemory() - runtime.freeMemory()
        return usedBytes / 1024
    }
}
