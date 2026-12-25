package com.stone.tiktoksave.download

import android.content.Context
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.Flow
import java.util.UUID

object DownloadKeys {
    const val URL = "url"
    const val OPTION = "option"
    const val PROGRESS = "progress"
    const val STAGE = "stage"
    const val FILE_URI = "file_uri"
    const val MIME = "mime"
    const val LABEL = "label"
    const val ERROR = "error"

    /** Set in the output when a background share found a multi-photo post and asked the user to open the app. */
    const val NEEDS_APP = "needs_app"

    const val STAGE_EXTRACT = "extract"
    const val STAGE_DOWNLOAD = "download"
}

/**
  * One download = (source link, export option id). The worker extracts again right when downloading,
  * so the CDN link is always fresh and never expires while waiting.
 */
object DownloadScheduler {

    fun enqueue(context: Context, sourceUrl: String, optionId: String): UUID {
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(workDataOf(DownloadKeys.URL to sourceUrl, DownloadKeys.OPTION to optionId))
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        WorkManager.getInstance(context).enqueue(request)
        return request.id
    }

    fun cancel(context: Context, id: UUID) {
        WorkManager.getInstance(context).cancelWorkById(id)
    }

    fun observe(context: Context, id: UUID): Flow<WorkInfo?> =
        WorkManager.getInstance(context).getWorkInfoByIdFlow(id)
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
