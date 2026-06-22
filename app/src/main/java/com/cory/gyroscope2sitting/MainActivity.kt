package com.cory.gyroscope2sitting

import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cory.gyroscope2sitting.ui.SensorApp
import java.nio.charset.StandardCharsets

class MainActivity : ComponentActivity() {
    private var importedCsv by mutableStateOf<String?>(null)
    private var activityError by mutableStateOf<String?>(null)
    private var pendingExportCsv: String? = null

    private val createCsvDocument = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val csv = pendingExportCsv
        pendingExportCsv = null
        if (uri == null || csv == null) return@registerForActivityResult

        runCatching {
            contentResolver.openOutputStream(uri)?.use { output ->
                output.write(csv.toByteArray(StandardCharsets.UTF_8))
            } ?: error("Unable to open selected export file")
        }.onFailure { throwable ->
            activityError = throwable.message ?: "CSV export failed"
        }
    }

    private val openCsvDocument = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@registerForActivityResult

        runCatching {
            contentResolver.openInputStream(uri)?.bufferedReader(StandardCharsets.UTF_8)?.use {
                it.readText()
            } ?: error("Unable to open selected CSV file")
        }.onSuccess { csv ->
            importedCsv = csv
            activityError = null
        }.onFailure { throwable ->
            activityError = throwable.message ?: "CSV import failed"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SensorApp(
                importedCsv = importedCsv,
                externalErrorMessage = activityError,
                onImportedCsvConsumed = { importedCsv = null },
                onOpenReplay = {
                    openCsvDocument.launch(arrayOf("text/*", "application/csv"))
                },
                onExportCsv = { csv ->
                    pendingExportCsv = csv
                    createCsvDocument.launch("sensor-recording-${System.currentTimeMillis()}.csv")
                },
            )
        }
    }
}
