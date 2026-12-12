package com.crunchy.cero.services.category

import android.content.Context
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.text.textembedder.TextEmbedder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface TextEmbeddingEngine {
    suspend fun embed(text: String): FloatArray?
}

@Singleton
class MediaPipeTextEmbeddingEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) : TextEmbeddingEngine {

    private val mutex = Mutex()
    private var embedder: TextEmbedder? = null
    private var unavailable = false

    override suspend fun embed(text: String): FloatArray? = withContext(Dispatchers.Default) {
        mutex.withLock {
            val model = embedder ?: load() ?: return@withLock null
            runCatching {
                model.embed(text).embeddingResult().embeddings().first().floatEmbedding()
            }.getOrNull()
        }
    }

    private fun load(): TextEmbedder? {
        if (unavailable) return null
        return runCatching {
            val options = TextEmbedder.TextEmbedderOptions.builder()
                .setBaseOptions(BaseOptions.builder().setModelAssetPath(MODEL_ASSET).build())
                .setL2Normalize(true)
                .build()
            TextEmbedder.createFromOptions(context, options)
        }.onFailure { unavailable = true }.getOrNull()?.also { embedder = it }
    }

    private companion object {
        const val MODEL_ASSET = "universal_sentence_encoder.tflite"
    }
}
