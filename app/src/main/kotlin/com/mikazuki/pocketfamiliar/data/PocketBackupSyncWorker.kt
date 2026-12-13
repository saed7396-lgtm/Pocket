package com.mikazuki.pocketfamiliar.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import java.util.concurrent.TimeUnit

/**
 * Automatic, user-enabled cloud-provider backup. The user chooses a destination
 * file with SAF; the worker rewrites that file when connected, at WorkManager's
 * minimum periodic interval. Provider access remains governed by the URI grant.
 */
class PocketBackupSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) return Result.success()
        val treeUriText = prefs.getString(KEY_URI, null) ?: return Result.failure()
        prefs.edit()
            .putLong(KEY_LAST_ATTEMPT_AT, System.currentTimeMillis())
            .putString(KEY_LAST_ERROR, null)
            .apply()

        return runCatching {
            val tree = DocumentFile.fromTreeUri(applicationContext, Uri.parse(treeUriText))
                ?: error("The selected cloud folder is no longer accessible.")
            val file = tree.findFile(BACKUP_FILE_NAME)
                ?: tree.createFile("application/json", BACKUP_FILE_NAME)
                ?: error("The cloud provider could not create the backup file.")
            val json = PocketBackupRepository(applicationContext).createBackup()
            val output = applicationContext.contentResolver.openOutputStream(file.uri, "wt")
                ?: error("Backup provider could not open the destination file.")
            output.bufferedWriter().use { it.write(json) }
        }.fold(
            {
                prefs.edit()
                    .putLong(KEY_LAST_SUCCESS_AT, System.currentTimeMillis())
                    .putString(KEY_LAST_ERROR, null)
                    .putString(KEY_LAST_STATUS, "success")
                    .apply()
                Result.success()
            },
            { error ->
                prefs.edit()
                    .putString(KEY_LAST_ERROR, error.message ?: error.javaClass.simpleName)
                    .putString(KEY_LAST_STATUS, "failed")
                    .apply()
                if (runAttemptCount < 5) Result.retry() else Result.failure()
            },
        )
    }

    companion object {
        const val PREFS = "backup_sync"
        const val KEY_ENABLED = "enabled"
        const val KEY_URI = "destination_uri"
        const val KEY_LAST_STATUS = "last_status"
        const val KEY_LAST_ERROR = "last_error"
        const val KEY_LAST_ATTEMPT_AT = "last_attempt_at"
        const val KEY_LAST_SUCCESS_AT = "last_success_at"
        private const val PERIODIC_NAME = "pocket_familiar_cloud_backup"
        private const val IMMEDIATE_NAME = "pocket_familiar_cloud_backup_now"
        private const val BACKUP_FILE_NAME = "pocket-familiar-auto-sync.json"

        fun enable(context: Context, treeUri: Uri) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_ENABLED, true)
                .putString(KEY_URI, treeUri.toString())
                .apply()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val periodic = PeriodicWorkRequestBuilder<PocketBackupSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                periodic,
            )
            val immediate = OneTimeWorkRequestBuilder<PocketBackupSyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_NAME,
                ExistingWorkPolicy.REPLACE,
                immediate,
            )
        }

        fun disable(context: Context) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_ENABLED, false)
                .remove(KEY_URI)
                .apply()
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_NAME)
            WorkManager.getInstance(context).cancelUniqueWork(IMMEDIATE_NAME)
        }
    }
}
