package org.jellyfin.androidtv.integration.engage

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import org.jellyfin.androidtv.integration.engage.Constants.PUBLISH_TYPE
import org.jellyfin.androidtv.integration.engage.Constants.PUBLISH_TYPE_CONTINUATION
import org.jellyfin.androidtv.integration.engage.Constants.PUBLISH_TYPE_RECOMMENDATIONS
import java.util.concurrent.TimeUnit

object EngagePublisher {
    private const val PERIODIC_WORK_NAME = "EngagePeriodicPublish"
    private const val ONE_TIME_WORK_NAME = "EngageOneTimePublish"

    fun publishPeriodically(context: Context) {
        val workRequest = PeriodicWorkRequestBuilder<EngageWorker>(24, TimeUnit.HOURS)
            .setInputData(workDataOf(PUBLISH_TYPE to PUBLISH_TYPE_RECOMMENDATIONS))
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    fun publishContinuation(context: Context) {
        val workRequest = OneTimeWorkRequestBuilder<EngageWorker>()
            .setInputData(workDataOf(PUBLISH_TYPE to PUBLISH_TYPE_CONTINUATION))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "$ONE_TIME_WORK_NAME-Continuation",
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }

    fun publishRecommendations(context: Context) {
        val workRequest = OneTimeWorkRequestBuilder<EngageWorker>()
            .setInputData(workDataOf(PUBLISH_TYPE to PUBLISH_TYPE_RECOMMENDATIONS))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "$ONE_TIME_WORK_NAME-Recommendations",
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }
}
