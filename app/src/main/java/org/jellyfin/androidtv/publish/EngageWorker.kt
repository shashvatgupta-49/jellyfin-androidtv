package org.jellyfin.androidtv.publish

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.android.engage.service.AppEngagePublishStatusCode
import com.google.android.engage.service.AppEngagePublishClient
import com.google.android.engage.service.PublishStatusRequest
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.data.repository.ItemRepository
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.itemsApi
import org.jellyfin.sdk.api.client.extensions.tvShowsApi
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.MediaType
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.request.GetSimilarItemsRequest
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import timber.log.Timber

class EngageWorker(context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams), KoinComponent {

    private val api by inject<ApiClient>()
    private val client = AppEngagePublishClient(context)
    private val clusterRequestFactory = ClusterRequestFactory(api)

    override suspend fun doWork(): Result {
        if (runAttemptCount > Constants.MAX_PUBLISHING_ATTEMPTS) {
            return Result.failure()
        }

        try {
            if (!client.isServiceAvailable().await()) {
                return Result.failure()
            }
        } catch (e: Exception) {
            return Result.failure()
        }

        val publishType = inputData.getString("PUBLISH_TYPE")
        return when (publishType) {
            Constants.PUBLISH_TYPE_CONTINUATION -> publishContinuation()
            Constants.PUBLISH_TYPE_RECOMMENDATIONS -> publishRecommendations()
            else -> Result.failure()
        }
    }

    private suspend fun publishContinuation(): Result = withContext(Dispatchers.IO) {
        try {
            val resume = async {
                api.itemsApi.getResumeItems(
                    fields = ItemRepository.itemFields,
                    imageTypeLimit = 1,
                    limit = 5,
                    mediaTypes = listOf(MediaType.VIDEO),
                    includeItemTypes = listOf(BaseItemKind.EPISODE, BaseItemKind.MOVIE),
                    excludeActiveSessions = true,
                ).content.items
            }

            val nextUp = async {
                api.tvShowsApi.getNextUp(
                    imageTypeLimit = 1,
                    limit = 5,
                    enableResumable = false,
                    fields = ItemRepository.itemFields,
                ).content.items
            }

            val items = (resume.await() + nextUp.await()).take(10)
            val request = clusterRequestFactory.constructContinuationClusterRequest(items)
            val task = client.publishContinuationCluster(request)
            publishAndProvideResult(task, AppEngagePublishStatusCode.PUBLISHED)
        } catch (e: Exception) {
            Timber.e(e, "Failed to publish continuation cluster")
            Result.retry()
        }
    }

    private suspend fun publishRecommendations(): Result = withContext(Dispatchers.IO) {
        try {
            // Get last played movie to find similar ones
            val lastPlayed = api.itemsApi.getItems(
                includeItemTypes = setOf(BaseItemKind.MOVIE),
                sortOrder = setOf(SortOrder.DESCENDING),
                sortBy = setOf(ItemSortBy.DATE_PLAYED),
                limit = 1,
                recursive = true,
            ).content.items.firstOrNull()

            if (lastPlayed == null) return@withContext Result.success()

            val similar = api.itemsApi.getSimilarItems(
                GetSimilarItemsRequest(
                    itemId = lastPlayed.id,
                    fields = ItemRepository.itemFields,
                    limit = 10,
                )
            ).content.items

            val clusterTitle = applicationContext.getString(R.string.because_you_watched, lastPlayed.name)
            val request = clusterRequestFactory.constructRecommendationClustersRequest(clusterTitle, similar)
            val task = client.publishRecommendationClusters(request)
            publishAndProvideResult(task, AppEngagePublishStatusCode.PUBLISHED)
        } catch (e: Exception) {
            Timber.e(e, "Failed to publish recommendations cluster")
            Result.retry()
        }
    }

    private suspend fun publishAndProvideResult(
        publishTask: Task<Void>,
        publishStatusCode: Int
    ): Result {
        setPublishStatusCode(publishStatusCode)
        return try {
            publishTask.await()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun setPublishStatusCode(statusCode: Int) {
        client.updatePublishStatus(
            PublishStatusRequest.Builder().setStatusCode(statusCode).build()
        )
    }
}
