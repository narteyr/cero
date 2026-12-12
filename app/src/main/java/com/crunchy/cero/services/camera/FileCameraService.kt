package com.crunchy.cero.services.camera

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FileCameraService @Inject constructor(
    @ApplicationContext private val context: Context,
) : CameraService {

    private val folder: File get() = File(context.cacheDir, FOLDER).apply { mkdirs() }

    override fun newPhotoUri(): Uri {
        val file = File(folder, "${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    override fun discard(uri: Uri) {
        if (uri.scheme != "file") return
        val file = File(uri.path ?: return).canonicalFile
        if (file.path.startsWith(context.cacheDir.canonicalPath)) file.delete()
    }

    override fun clear() {
        File(context.cacheDir, FOLDER).deleteRecursively()
    }

    private companion object {
        const val FOLDER = "receipts"
    }
}
