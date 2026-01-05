package com.example.foodallergenslm

import android.content.Context
import java.io.File

object ModelUtils {

    fun copyModelIfNeeded(context: Context): String {
        val modelName = "qwen2.5-1.5b-instruct-q4_k_m.gguf"
        val outFile = File(context.filesDir, modelName)

        if (!outFile.exists()) {
            context.assets.open(modelName).use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
        return outFile.absolutePath
    }
}
