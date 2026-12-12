package com.crunchy.cero.ai

import android.content.Context
import android.net.Uri
import android.os.Build
import com.crunchy.cero.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class ExportedLine(
    val text: String,
    val corners: List<List<Double>>,
    @SerialName("predicted_label") val predictedLabel: String?,
)

@Serializable
private data class ExportedItem(
    val name: String,
    @SerialName("amount_cents") val amountCents: Long,
)

@Serializable
private data class ExportedReceipt(
    val merchant: String?,
    val items: List<ExportedItem>,
    @SerialName("subtotal_cents") val subtotalCents: Long?,
    @SerialName("extras_cents") val extrasCents: Long,
    @SerialName("total_cents") val totalCents: Long,
    val currency: String?,
)

@Serializable
private data class ExportedScan(
    val id: String,
    val source: String,
    val image: String,
    @SerialName("image_width") val imageWidth: Int,
    @SerialName("image_height") val imageHeight: Int,
    val device: String,
    @SerialName("captured_at") val capturedAt: String,
    val parser: String,
    val lines: List<ExportedLine>,
    @SerialName("app_output") val appOutput: ExportedReceipt,
    @SerialName("user_corrected") val userCorrected: ExportedReceipt?,
)

@Singleton
class TrainingScanStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private class PendingScan(val scan: ReceiptScan, val capturedAt: LocalDateTime)

    private var pending: PendingScan? = null

    private val pendingImage: File get() = File(File(context.cacheDir, PENDING_FOLDER).apply { mkdirs() }, PENDING_IMAGE)

    val isEnabled: Boolean get() = BuildConfig.DEBUG

    suspend fun keep(image: Uri, scan: ReceiptScan) {
        if (!isEnabled) return
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(image)?.use { input ->
                    pendingImage.outputStream().use { input.copyTo(it) }
                }
                pending = PendingScan(scan, LocalDateTime.now())
            }
        }
    }

    suspend fun save(corrected: ScannedReceipt): File? {
        val pending = pending ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val folder = File(context.getExternalFilesDir(null), EXPORT_FOLDER).apply { mkdirs() }
                val id = "scan_" + pending.capturedAt.format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                val imageName = "$id.jpg"
                pendingImage.copyTo(File(folder, imageName), overwrite = true)
                writeExport(folder, id, imageName, SOURCE_OWN, pending.scan, pending.capturedAt, corrected)
                folder
            }.getOrNull()
        }
    }

    fun writeExport(
        folder: File,
        id: String,
        imageName: String,
        source: String,
        scan: ReceiptScan,
        capturedAt: LocalDateTime,
        corrected: ScannedReceipt?,
    ): File {
        val labelByLine = scan.labels?.associate { it.sourceIndex to it.label }.orEmpty()
        val export = ExportedScan(
            id = id,
            source = source,
            image = imageName,
            imageWidth = scan.width,
            imageHeight = scan.height,
            device = Build.MODEL,
            capturedAt = capturedAt.toString(),
            parser = if (scan.labels != null) "model" else "rules",
            lines = scan.rawLines.mapIndexed { i, line ->
                ExportedLine(line.text, line.corners.map { listOf(it.x, it.y) }, labelByLine[i])
            },
            appOutput = scan.receipt.toExport(),
            userCorrected = corrected?.toExport(),
        )
        return File(folder, "$id.json").apply { writeText(json.encodeToString(ExportedScan.serializer(), export)) }
    }

    fun discard() {
        pending = null
        File(context.cacheDir, PENDING_FOLDER).deleteRecursively()
    }

    private fun ScannedReceipt.toExport() = ExportedReceipt(
        merchant = merchant,
        items = items.map { ExportedItem(it.name, it.amountCents) },
        subtotalCents = subtotalCents,
        extrasCents = extrasCents,
        totalCents = totalCents,
        currency = currency,
    )

    private companion object {
        const val PENDING_FOLDER = "training_scan"
        const val PENDING_IMAGE = "pending.jpg"
        const val EXPORT_FOLDER = "receipt_scans"
        const val SOURCE_OWN = "own"
        val json = Json { prettyPrint = true }
    }
}
