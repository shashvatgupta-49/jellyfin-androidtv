package org.jellyfin.androidtv.publish

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

object EngagePublisher {

    fun publishPeriodically(context: Context) {
        val continuationWork = PeriodicWorkRequestBuilder<EngageWorker>(24, TimeUnit.HOURS)
            .setInputData(workDataOf("PUBLISH_TYPE" to Constants.PUBLISH_TYPE_CONTINUATION))
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "EngageContinuationPeriodic",
            ExistingPeriodicWorkPolicy.KEEP,
            continuationWork
        )

        val recommendationsWork = PeriodicWorkRequestBuilder<EngageWorker>(24, TimeUnit.HOURS)
            .setInputData(workDataOf("PUBLISH_TYPE" to Constants.PUBLISH_TYPE_RECOMMENDATIONS))
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "EngageRecommendationsPeriodic",
            ExistingPeriodicWorkPolicy.KEEP,
            recommendationsWork
        )
    }

    fun publishContinuationOneTime(context: Context) {
        val work = OneTimeWorkRequestBuilder<EngageWorker>()
            .setInputData(workDataOf("PUBLISH_TYPE" to Constants.PUBLISH_TYPE_CONTINUATION))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "EngageContinuationOneTime",
            ExistingWorkPolicy.REPLACE,
            work
        )
    }

    fun publishRecommendationsOneTime(context: Context) {
        val work = OneTimeWorkRequestBuilder<EngageWorker>()
            .setInputData(workDataOf("PUBLISH_TYPE" to Constants.PUBLISH_TYPE_RECOMMENDATIONS))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "EngageRecommendationsOneTime",
            ExistingWorkPolicy.REPLACE,
            work
        )
    }
}
