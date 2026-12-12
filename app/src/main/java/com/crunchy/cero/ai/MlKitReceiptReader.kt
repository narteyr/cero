package com.crunchy.cero.ai

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.crunchy.cero.ai.model.LabelledLine
import com.crunchy.cero.ai.model.ModelReading
import com.crunchy.cero.ai.model.ReceiptModel
import com.crunchy.cero.BuildConfig
import android.net.Uri
import com.crunchy.cero.exceptions.ReceiptUnreadableException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import kotlinx.coroutines.delay
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

class ReceiptScan(
    val width: Int,
    val height: Int,
    val rawLines: List<RawLine>,
    val labels: List<LabelledLine>?,
    val receipt: ScannedReceipt,
)

@Singleton
class MlKitReceiptReader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val trainingScans: TrainingScanStore,
) : ReceiptReader {

    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val model by lazy { loadModel() }

    override suspend fun read(image: Uri): Result<ScannedReceipt> {
        val scan = scan(image) ?: return Result.failure(ReceiptUnreadableException())
        trainingScans.keep(image, scan)
        val nothingFound = scan.receipt.items.isEmpty() && scan.receipt.totalCents <= 0
        return if (nothingFound) Result.failure(ReceiptUnreadableException()) else Result.success(scan.receipt)
    }

    private suspend fun ensureRecognizerReady() {
        val modules = ModuleInstall.getClient(context)
        suspend fun ready() = modules.areModulesAvailable(recognizer).await().areModulesAvailable()
        if (ready()) return
        modules.installModules(ModuleInstallRequest.newBuilder().addApi(recognizer).build()).await()
        repeat(MODULE_WAIT_ATTEMPTS) {
            if (ready()) return
            delay(MODULE_WAIT_MILLIS)
        }
    }

    suspend fun scan(image: Uri): ReceiptScan? {
        val input = try {
            withContext(Dispatchers.IO) { InputImage.fromFilePath(context, image) }
        } catch (e: IOException) {
            debugLog("Could not open image $image", e)
            return null
        }
        val text = try {
            ensureRecognizerReady()
            recognizer.process(input).await()
        } catch (e: Exception) {
            debugLog("Text recognition failed", e)
            return null
        }
        val rawLines = text.textBlocks.flatMap { block -> block.lines }.mapNotNull { line ->
            val points = line.cornerPoints?.map { Corner(it.x.toDouble(), it.y.toDouble()) }
                ?: line.boundingBox?.let { box ->
                    listOf(
                        Corner(box.left.toDouble(), box.top.toDouble()),
                        Corner(box.right.toDouble(), box.top.toDouble()),
                        Corner(box.right.toDouble(), box.bottom.toDouble()),
                        Corner(box.left.toDouble(), box.bottom.toDouble()),
                    )
                }
                ?: return@mapNotNull null
            RawLine(line.text, points)
        }
        if (BuildConfig.DEBUG) Log.d(TAG, "Image ${input.width}x${input.height}, ${rawLines.size} lines")
        val reading = withContext(Dispatchers.Default) { readWithModel(rawLines) }
        val receipt = reading?.receipt?.takeIf { it.items.isNotEmpty() || it.totalCents > 0 }
            ?: withContext(Dispatchers.Default) { readWithRules(rawLines) }
        return ReceiptScan(
            width = input.width,
            height = input.height,
            rawLines = rawLines,
            labels = reading?.lines?.takeIf { reading.receipt === receipt },
            receipt = receipt,
        )
    }

    private fun readWithModel(rawLines: List<RawLine>): ModelReading? {
        val model = model ?: return null
        val started = SystemClock.elapsedRealtime()
        val reading = try {
            model.read(rawLines)
        } catch (e: Exception) {
            debugLog("Receipt model failed", e)
            return null
        }
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "model took ${SystemClock.elapsedRealtime() - started} ms")
            reading.lines.forEach { Log.d(TAG, "${it.label.padEnd(LABEL_WIDTH)} ${it.text}") }
            Log.d(TAG, "model parsed: ${reading.receipt}")
        }
        return reading
    }

    private fun readWithRules(rawLines: List<RawLine>): ScannedReceipt {
        val lines = Deskew.straighten(rawLines)
        val receipt = ReceiptParser.parse(lines)
        if (BuildConfig.DEBUG) {
            ReceiptParser.groupRows(lines).forEach { row -> Log.d(TAG, "row: $row") }
            Log.d(TAG, "rules parsed: $receipt")
        }
        return receipt
    }

    private fun loadModel(): ReceiptModel? = try {
        val started = SystemClock.elapsedRealtime()
        val assets = context.assets
        ReceiptModel.load(
            assets.open("$MODEL_DIR/trees.json").bufferedReader().use { it.readText() },
            assets.open("$MODEL_DIR/metadata.json").bufferedReader().use { it.readText() },
        ).also {
            if (BuildConfig.DEBUG) Log.d(TAG, "model loaded in ${SystemClock.elapsedRealtime() - started} ms")
        }
    } catch (e: Exception) {
        debugLog("Could not load the receipt model", e)
        null
    }

    private fun debugLog(message: String, error: Throwable) {
        if (BuildConfig.DEBUG) Log.w(TAG, message, error)
    }

    private companion object {
        const val TAG = "Receipt"
        const val MODEL_DIR = "receipt_model"
        const val LABEL_WIDTH = 12
        const val MODULE_WAIT_ATTEMPTS = 60
        const val MODULE_WAIT_MILLIS = 500L
    }
}
