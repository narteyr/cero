package com.crunchy.cero.di

import com.crunchy.cero.ai.MlKitReceiptReader
import com.crunchy.cero.ai.ReceiptReader
import com.crunchy.cero.services.camera.CameraService
import com.crunchy.cero.services.camera.FileCameraService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
abstract class AiModule {

    @Binds
    @Singleton
    abstract fun bindCameraService(impl: FileCameraService): CameraService

    @Binds
    @Singleton
    abstract fun bindReceiptReader(impl: MlKitReceiptReader): ReceiptReader
}
