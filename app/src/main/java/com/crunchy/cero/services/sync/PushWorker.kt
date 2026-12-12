package com.crunchy.cero.services.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.crunchy.cero.exceptions.NotSignedInException
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class PushWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncService: SyncService,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val error = syncService.push().exceptionOrNull()
        return when {
            error == null || error is NotSignedInException -> Result.success()
            runAttemptCount >= MAX_ATTEMPTS -> Result.failure()
            else -> Result.retry()
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 10
    }
}
