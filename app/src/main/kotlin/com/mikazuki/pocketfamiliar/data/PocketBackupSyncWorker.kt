package com.mikazuki.pocketfamiliar.data

import android.content.Context
import android.net.Uri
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
        val uriText = prefs.getString(KEY_URI, null) ?: return Result.failure()
        return runCatching {
            val json = PocketBackupRepository(applicationContext).createBackup()
            applicationContext.contentResolver.openOutputStream(Uri.parse(uriText), "wt")
                ?.bufferedWriter()
                ?.use { it.write(json) }
                ?: error("Backup provider could not open the destination file.")
        }.fold({ Result.success() }, { error ->
            if (runAttemptCount < 5) Result.retry() else Result.failure()
        })
    }

    companion object {
        const val PREFS = "backup_sync"
        const val KEY_ENABLED = "enabled"
        const val KEY_URI = "destination_uri"
        private const val PERIODIC_NAME = "pocket_familiar_cloud_backup"
        private const val IMMEDIATE_NAME = "pocket_familiar_cloud_backup_now"

        fun enable(context: Context, uri: Uri) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_ENABLED, true)
                .putString(KEY_URI, uri.toString())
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
