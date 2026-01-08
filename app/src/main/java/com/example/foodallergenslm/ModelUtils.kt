package com.example.foodallergenslm

import android.content.Context
import java.io.File

object ModelUtils {

    /**
     * Copies a model file from assets to internal storage if not already present.
     * Returns the absolute path to the copied model.
     */
    fun copyModelFromAssets(
        context: Context,
        assetFileName: String
    ): String {

        val outFile = File(context.filesDir, assetFileName)

        if (!outFile.exists()) {
            context.assets.open(assetFileName).use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }

        return outFile.absolutePath
    }
}
