package com.crunchy.cero.ai

import android.net.Uri
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class ReceiptBatchExport {

    @Test
    fun exportFolder() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val root = File(context.getExternalFilesDir(null), "receipt_batch")
        val input = File(root, "in").apply { mkdirs() }
        val output = File(root, "out").apply { mkdirs() }
        val images = input.listFiles { file -> file.extension.lowercase() in IMAGE_TYPES }.orEmpty().sortedBy { it.name }
        assumeTrue("No images in ${input.path}", images.isNotEmpty())

        val store = TrainingScanStore(context)
        val reader = MlKitReceiptReader(context, store)
        val failed = mutableListOf<String>()
        var exported = 0
        for (image in images) {
            val id = image.nameWithoutExtension
            if (File(output, "$id.json").exists()) continue
            val scan = reader.scan(Uri.fromFile(image))
            if (scan == null) {
                failed += image.name
                continue
            }
            store.writeExport(output, id, image.name, SOURCE, scan, LocalDateTime.now(), null)
            exported++
        }
        Log.i(TAG, "Exported $exported of ${images.size} images, failed: $failed")
    }

    private companion object {
        const val TAG = "ReceiptBatch"
        const val SOURCE = "batch"
        val IMAGE_TYPES = setOf("jpg", "jpeg", "png", "webp")
    }
}
