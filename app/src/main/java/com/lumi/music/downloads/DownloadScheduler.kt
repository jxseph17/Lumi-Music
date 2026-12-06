package com.lumi.music.downloads

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

/** Hands download jobs to WorkManager so they survive app restarts and respect Wi-Fi rules. */
object DownloadScheduler {
    const val KEY_TRACK_ID = "trackId"

    fun enqueue(context: Context, trackId: String, wifiOnly: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true)
            .build()
        val request = OneTimeWorkRequestBuilder<LumiDownloadWorker>()
            .setInputData(workDataOf(KEY_TRACK_ID to trackId))
            .setConstraints(constraints)
            .addTag("lumi-download")
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("download-$trackId", ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context, trackId: String) {
        WorkManager.getInstance(context).cancelUniqueWork("download-$trackId")
    }
}
