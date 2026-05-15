package com.example.foodallergenslm.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object FileSharer {

    fun shareFile(context: Context, fileName: String, mimeType: String) {
        val file = File(context.filesDir, fileName)
        if (!file.exists()) return

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, "Share Metrics"))
    }
}