package com.luckybathgrooming.pos.data.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.luckybathgrooming.pos.data.local.BackupJobDao
import com.luckybathgrooming.pos.data.local.BackupJobEntity
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class BackupWorkbookRepository(
    private val context: Context,
    private val database: PosDatabase,
    private val jobs: BackupJobDao,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean = { false }
) {
    private val preferences = context.getSharedPreferences("luckypet_backup", Context.MODE_PRIVATE)
    private val writer = BackupWorkbookWriter(context, database)

    fun observePending(): Flow<List<BackupJobEntity>> = jobs.observePending()
    fun observeRecent(): Flow<List<BackupJobEntity>> = jobs.observeRecent()

    fun destinationUri(): Uri? = preferences.getString(KEY_DESTINATION, null)?.let(Uri::parse)

    fun destinationName(): String {
        val uri = destinationUri() ?: return "Belum dipilih"
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameColumn >= 0) cursor.getString(nameColumn) else uri.lastPathSegment
            } ?: uri.lastPathSegment ?: "Workbook tersimpan"
        }.getOrNull() ?: "Akses workbook perlu dipilih ulang"
    }

    fun setDestination(actor: AuthenticatedUser, uri: Uri) {
        requireManager(actor)
        val previousUri = destinationUri()
        require(uri.scheme == "content" && !uri.authority.isNullOrBlank()) {
            "Pilih dokumen workbook melalui penyimpanan Android (SAF)."
        }
        context.contentResolver.takePersistableUriPermission(
            uri,
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        val persisted = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isWritePermission
        }
        require(persisted) {
            "Izin tulis permanen untuk workbook tidak tersedia. Pilih lokasi penyimpanan lain."
        }
        preferences.edit().putString(KEY_DESTINATION, uri.toString()).apply()
        if (previousUri != null && previousUri != uri) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    previousUri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
        }
        scheduleWorker()
    }

    suspend fun enqueueAfterMutation(eventType: String, sourceId: Long) {
        val uri = destinationUri()
        val now = System.currentTimeMillis()
        val id = "${eventType.lowercase()}-${sourceId}-${UUID.randomUUID()}"
        val job = BackupJobEntity(
            stableJobId = id,
            destinationUri = uri?.toString().orEmpty(),
            status = if (uri == null) "WAITING_DESTINATION" else "PENDING",
            attemptCount = 0,
            lastError = if (uri == null) "Pilih workbook Excel tujuan pada menu Backup." else "",
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        jobs.enqueue(job)
        if (uri != null && !database.inTransaction()) {
            scheduleWorker()
            if (!process(job, uri)) scheduleWorker()
            retryPending()
        }
    }

    suspend fun retryPending(scheduleOnFailure: Boolean = true): Boolean {
        val destination = destinationUri()
        var success = true
        jobs.observePending().first().forEach { job ->
            val uri = destination ?: job.destinationUri.takeIf(String::isNotBlank)?.let(Uri::parse)
            if (uri != null && !process(job, uri)) success = false
        }
        if (!success && scheduleOnFailure) scheduleWorker()
        return success
    }

    suspend fun exportNow(actor: AuthenticatedUser) {
        requireManager(actor)
        val uri = destinationUri()
            ?: throw IllegalStateException("Pilih dokumen workbook Excel terlebih dahulu.")
        val now = System.currentTimeMillis()
        val job = BackupJobEntity(
            stableJobId = "manual-${UUID.randomUUID()}",
            destinationUri = uri.toString(),
            status = "PENDING",
            attemptCount = 0,
            lastError = "",
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        jobs.enqueue(job)
        val exported = process(job, uri)
        if (!exported) scheduleWorker()
        val latest = jobs.getById(job.stableJobId)
        check(latest?.status == "COMPLETED") {
            latest?.lastError ?: "Ekspor workbook belum berhasil."
        }
    }

    private suspend fun process(job: BackupJobEntity, uri: Uri): Boolean = exportMutex.withLock {
        val latest = jobs.getById(job.stableJobId) ?: return@withLock false
        if (latest.status == "COMPLETED") return@withLock true
        try {
            writer.write(uri)
            val completedAt = System.currentTimeMillis()
            jobs.updateStatus(job.stableJobId, "COMPLETED", "", completedAt, completedAt) == 1
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            val failedAt = System.currentTimeMillis()
            jobs.updateStatus(
                job.stableJobId,
                "RETRY",
                (error.message ?: error.javaClass.simpleName).take(500),
                failedAt,
                null
            ) == 1
        }
    }

    private fun requireManager(actor: AuthenticatedUser) {
        require(isCurrentSession(actor) && actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)) {
            "Hanya sesi Admin/Creator aktif yang dapat mengatur atau menjalankan backup."
        }
    }

    private fun scheduleWorker() {
        val request = OneTimeWorkRequestBuilder<BackupExportWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }

    companion object {
        private const val KEY_DESTINATION = "workbook_uri"
        private const val WORK_NAME = "luckypet-local-workbook-backup"
        private val exportMutex = Mutex()
    }
}
