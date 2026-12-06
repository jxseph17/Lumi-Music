package com.lumi.music.downloads

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lumi.music.LumiApplication

class LumiDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val trackId = inputData.getString(DownloadScheduler.KEY_TRACK_ID) ?: return Result.failure()
        val service = DownloadService(applicationContext)
        val result = service.download(trackId)
        return if (result.isSuccess) {
            Result.success()
        } else {
            val container = (applicationContext as LumiApplication).container
            val state = container.dao.downloadById(trackId)?.state
            if (state == "FAILED") Result.failure() else Result.retry()
        }
    }
}
