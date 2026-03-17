package org.jellyfin.androidtv.integration.engage

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.android.engage.service.AppEngageException
import com.google.android.engage.service.AppEngagePublishClient
import com.google.android.engage.service.AppEngagePublishStatusCode
import com.google.android.engage.service.PublishStatusRequest
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import org.jellyfin.androidtv.auth.repository.UserRepository
import org.jellyfin.androidtv.data.repository.ItemRepository
import org.jellyfin.androidtv.data.repository.UserViewsRepository
import org.jellyfin.androidtv.integration.engage.Constants.PUBLISH_TYPE
import org.jellyfin.androidtv.integration.engage.Constants.PUBLISH_TYPE_CONTINUATION
import org.jellyfin.androidtv.integration.engage.Constants.PUBLISH_TYPE_RECOMMENDATIONS
import org.jellyfin.androidtv.integration.engage.Constants.TAG
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.itemsApi
import org.jellyfin.sdk.api.client.extensions.tvShowsApi
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemFilter
import org.jellyfin.sdk.model.api.ItemSortStrategy
import org.jellyfin.sdk.model.api.SortOrder
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class EngageWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams), KoinComponent {
    private val api by inject<ApiClient>()
    private val userRepository by inject<UserRepository>()
    private val userViewsRepository by inject<UserViewsRepository>()
    private val client = AppEngagePublishClient(context)
    private val clusterRequestFactory = ClusterRequestFactory(context, api)

    override suspend fun doWork(): Result {
        val publishType = inputData.getString(PUBLISH_TYPE)
        return try {
            when (publishType) {
                PUBLISH_TYPE_RECOMMENDATIONS -> publishRecommendations()
                PUBLISH_TYPE_CONTINUATION -> publishContinuation()
                else -> Result.failure()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in EngageWorker", e)
            Result.retry()
        }
    }

    private suspend fun publishRecommendations(): Result {
        val views = userViewsRepository.views.first()
        if (views.isEmpty()) return Result.success()

        val recentlyAddedResponse = api.itemsApi.getItems(
            userId = userRepository.currentUser.filterNotNull().first().id,
            sortBy = listOf(ItemSortStrategy.DATE_CREATED),
            sortOrder = listOf(SortOrder.DESCENDING),
            includeItemTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.EPISODE),
            limit = 25,
            recursive = true,
            fields = ItemRepository.itemFields,
            enableImages = true
        )
        val recentlyAdded = recentlyAddedResponse.content.items

        val publishTask = client.publishRecommendationClusters(
            clusterRequestFactory.constructRecommendationClustersRequest(recentlyAdded)
        )
        return publishAndProvideResult(publishTask, AppEngagePublishStatusCode.PUBLISHED)
    }

    private suspend fun publishContinuation(): Result {
        val user = userRepository.currentUser.filterNotNull().first()

        val resumeResponse = api.itemsApi.getResumeItems(
            userId = user.id,
            limit = 5,
            fields = ItemRepository.itemFields,
            enableImages = true
        )
        val resumeItems = resumeResponse.content.items

        val nextUpResponse = api.tvShowsApi.getNextUp(
            userId = user.id,
            limit = 5,
            fields = ItemRepository.itemFields,
            enableImages = true
        )
        val nextUpItems = nextUpResponse.content.items

        val publishTask = client.publishContinuationCluster(
            clusterRequestFactory.constructContinuationClusterRequest(resumeItems, nextUpItems)
        )
        return publishAndProvideResult(publishTask, AppEngagePublishStatusCode.PUBLISHED)
    }

    private suspend fun publishAndProvideResult(
        publishTask: Task<Void>,
        publishStatusCode: Int
    ): Result {
        return try {
            Tasks.await(publishTask)
            setPublishStatusCode(publishStatusCode)
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Publishing failed", e)
            if (e is AppEngageException && isErrorRecoverable(e)) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }

    private fun setPublishStatusCode(statusCode: Int) {
        client.updatePublishStatus(PublishStatusRequest.Builder().setStatusCode(statusCode).build())
    }

    private fun isErrorRecoverable(exception: AppEngageException): Boolean {
        return exception.errorCode == 2 || exception.errorCode == 5 || exception.errorCode == 6
    }
}
