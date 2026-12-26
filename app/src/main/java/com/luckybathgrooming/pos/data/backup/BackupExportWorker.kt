package com.luckybathgrooming.pos.data.backup

import android.content.Context
import androidx.work.CoroutineWorker
import kotlinx.coroutines.CancellationException
import androidx.work.WorkerParameters
import com.luckybathgrooming.pos.data.local.PosDatabase

/** Resumes queued local workbook exports even when the POS screen is not in the foreground. */
class BackupExportWorker(
    appContext: Context,
    parameters: WorkerParameters
) : CoroutineWorker(appContext, parameters) {
    override suspend fun doWork(): Result {
        return try {
            val database = PosDatabase.getInstance(applicationContext)
            val repository = BackupWorkbookRepository(
                applicationContext,
                database,
                database.backupJobDao()
            )
            if (repository.retryPending(scheduleOnFailure = false)) Result.success() else Result.retry()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
