package org.jellyfin.androidtv.integration.engage

import android.content.Context
import com.google.android.engage.common.datamodel.ContinuationCluster
import com.google.android.engage.common.datamodel.RecommendationCluster
import com.google.android.engage.common.datamodel.RecommendationClusterType
import com.google.android.engage.service.PublishContinuationClusterRequest
import com.google.android.engage.service.PublishRecommendationClustersRequest
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind

class ClusterRequestFactory(private val context: Context, private val api: ApiClient) {

    fun constructContinuationClusterRequest(resumeItems: List<BaseItemDto>, nextUpItems: List<BaseItemDto>): PublishContinuationClusterRequest {
        val continuationCluster = ContinuationCluster.Builder()

        // Add resume items first
        for (item in resumeItems.take(5)) {
            when (item.type) {
                BaseItemKind.MOVIE -> continuationCluster.addEntity(ItemToEntityConverter.convertToMovieEntity(context, api, item))
                BaseItemKind.EPISODE -> continuationCluster.addEntity(ItemToEntityConverter.convertToTvEpisodeEntity(context, api, item))
                else -> Unit
            }
        }

        // Add next up items
        for (item in nextUpItems.take(5)) {
            continuationCluster.addEntity(ItemToEntityConverter.convertToTvEpisodeEntity(context, api, item))
        }

        return PublishContinuationClusterRequest.Builder()
            .setContinuationCluster(continuationCluster.build())
            .build()
    }

    fun constructRecommendationClustersRequest(recentlyAdded: List<BaseItemDto>): PublishRecommendationClustersRequest {
        val recommendationCluster = RecommendationCluster.Builder()
            .setTitle("Recently Added")
            .setRecommendationClusterType(RecommendationClusterType.TYPE_PROVIDER_ROW)

        for (item in recentlyAdded.take(25)) {
            when (item.type) {
                BaseItemKind.MOVIE -> recommendationCluster.addEntity(ItemToEntityConverter.convertToMovieEntity(context, api, item))
                BaseItemKind.SERIES -> {
                    // TV Show recommendation might need its own entity if supported in recommendations
                }
                BaseItemKind.EPISODE -> recommendationCluster.addEntity(ItemToEntityConverter.convertToTvEpisodeEntity(context, api, item))
                else -> Unit
            }
        }

        return PublishRecommendationClustersRequest.Builder()
            .addRecommendationCluster(recommendationCluster.build())
            .build()
    }
}
