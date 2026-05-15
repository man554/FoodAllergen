package com.example.foodallergenslm.export

import android.content.Context
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream

object FirebaseMetricsExcelExporter {

    fun exportMultiSheet(context: Context, rows: List<Map<String, Any>>): File? {
        if (rows.isEmpty()) {
            return null
        }

        val workbook = XSSFWorkbook()

        val validRows = rows.filter { it.containsKey("model_name") && it["model_name"] != null }
        val rowsByModel = validRows.groupBy { it["model_name"]!!.toString() }

        rowsByModel.forEach { (modelName, modelRows) ->
            val safeSheetName = modelName.replace(Regex("""[\\/*?\[\]]"""), "_").take(31)
            val sheet = workbook.createSheet(safeSheetName)

            val headers = listOf(
                "dataset", "precision", "recall", "f1", "emr", "fnr", "hamming_loss",
                "hallucination", "over_pred", "abstention", "latency_ms", "ttft_ms",
                "total_time", "output_eval_ms", "input_tps", "output_tps", "java_heap_kb",
                "native_heap_kb", "total_pss_kb"
            )
            val headerRow = sheet.createRow(0)
            headers.forEachIndexed { index, header ->
                headerRow.createCell(index).setCellValue(header)
            }

            modelRows.forEachIndexed { rowIndex, data ->
                val metrics = data["inference_metrics"] as? Map<*, *> ?: return@forEachIndexed
                val row = sheet.createRow(rowIndex + 1)

                val rowData = listOf(
                    data["dataset_index"],
                    metrics["precision"],
                    metrics["recall"],
                    metrics["f1"],
                    metrics["emr"],
                    metrics["fnr"],
                    metrics["hammingLoss"],
                    metrics["hallucinationRate"],
                    metrics["overPredictionRate"],
                    metrics["abstentionAccuracy"],
                    metrics["latencyMs"],
                    metrics["ttft"],
                    metrics["totalTimeSec"],
                    metrics["oet"],
                    metrics["itps"],
                    metrics["otps"],
                    metrics["javaHeapKb"],
                    metrics["nativeHeapKb"],
                    metrics["totalPssKb"]
                )

                rowData.forEachIndexed { cellIndex, cellData ->
                    val cell = row.createCell(cellIndex)
                    when (cellData) {
                        is Number -> cell.setCellValue(cellData.toDouble())
                        else -> cell.setCellValue(cellData?.toString() ?: "")
                    }
                }
            }
        }

        val file = File(context.filesDir, "metrics.xlsx")
        return try {
            FileOutputStream(file).use { workbook.write(it) }
            workbook.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            workbook.close()
            null
        }
    }
}