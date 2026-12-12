package com.crunchy.cero.services.camera

import android.net.Uri

interface CameraService {
    fun newPhotoUri(): Uri
    fun discard(uri: Uri)
    fun clear()
}
