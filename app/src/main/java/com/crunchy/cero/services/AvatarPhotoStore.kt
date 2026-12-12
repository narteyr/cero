package com.crunchy.cero.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.exifinterface.media.ExifInterface
import com.crunchy.cero.ui.components.AvatarPhoto
import com.crunchy.cero.ui.components.AvatarPhotoSource
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class AvatarPhotoStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val supabase: SupabaseClient,
) : AvatarPhotoSource {

    private val memory = LruCache<AvatarPhoto, ImageBitmap>(MEMORY_ENTRIES)
    private val failed = mutableSetOf<AvatarPhoto>()
    private val mutex = Mutex()

    private val folder: File get() = File(context.filesDir, FOLDER).apply { mkdirs() }

    override fun cached(photo: AvatarPhoto): ImageBitmap? = memory.get(photo)

    override suspend fun load(photo: AvatarPhoto): ImageBitmap? = mutex.withLock {
        memory.get(photo)?.let { return@withLock it }
        if (photo in failed) return@withLock null
        val bitmap = withContext(Dispatchers.IO) {
            val file = fileFor(photo)
            if (!file.exists()) {
                val bytes = try {
                    supabase.storage.from(BUCKET).downloadAuthenticated(pathFor(photo.userId))
                } catch (e: Exception) {
                    null
                } ?: return@withContext null
                writeAndPrune(photo, bytes)
            }
            BitmapFactory.decodeFile(file.path)?.asImageBitmap()
        }
        if (bitmap != null) memory.put(photo, bitmap) else failed += photo
        bitmap
    }

    suspend fun upload(userId: String, version: Long, jpeg: ByteArray) {
        supabase.storage.from(BUCKET).upload(pathFor(userId), jpeg) {
            upsert = true
            contentType = ContentType.Image.JPEG
        }
        withContext(Dispatchers.IO) { writeAndPrune(AvatarPhoto(userId, version), jpeg) }
        mutex.withLock { failed.removeAll { it.userId == userId } }
    }

    suspend fun remove(userId: String) {
        try {
            supabase.storage.from(BUCKET).delete(pathFor(userId))
        } catch (e: Exception) {
        }
    }

    suspend fun prepare(uri: Uri): PreparedPhoto? = withContext(Dispatchers.Default) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val shortest = minOf(bounds.outWidth, bounds.outHeight)
        if (shortest <= 0) return@withContext null
        var sample = 1
        while (shortest / (sample * 2) >= TARGET_SIZE) sample *= 2
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@withContext null
        val rotation = context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).rotationDegrees
        } ?: 0
        val side = minOf(decoded.width, decoded.height)
        val scale = minOf(1f, TARGET_SIZE.toFloat() / side)
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postRotate(rotation.toFloat())
        }
        val square = Bitmap.createBitmap(
            decoded,
            (decoded.width - side) / 2,
            (decoded.height - side) / 2,
            side,
            side,
            matrix,
            true,
        )
        val bytes = ByteArrayOutputStream().use { out ->
            square.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        }
        PreparedPhoto(bytes, square.asImageBitmap())
    }

    fun clear() {
        memory.evictAll()
        failed.clear()
        File(context.filesDir, FOLDER).deleteRecursively()
    }

    private fun writeAndPrune(photo: AvatarPhoto, bytes: ByteArray) {
        folder.listFiles { file -> file.name.startsWith("${photo.userId}-") }?.forEach { it.delete() }
        fileFor(photo).writeBytes(bytes)
    }

    private fun fileFor(photo: AvatarPhoto) = File(folder, "${photo.userId}-${photo.version}.jpg")

    private fun pathFor(userId: String) = "$userId.jpg"

    private companion object {
        const val BUCKET = "avatars"
        const val FOLDER = "avatars"
        const val TARGET_SIZE = 512
        const val JPEG_QUALITY = 85
        const val MEMORY_ENTRIES = 64
    }
}

class PreparedPhoto(val jpeg: ByteArray, val preview: ImageBitmap)
