package com.crunchy.cero.services.camera

import android.net.Uri

interface CameraService {
    fun newPhotoUri(): Uri
    suspend fun capture(): Result<Uri>
}
