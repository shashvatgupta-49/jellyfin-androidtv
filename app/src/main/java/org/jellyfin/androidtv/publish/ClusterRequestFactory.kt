package org.jellyfin.androidtv.publish

import android.content.Context
import com.google.android.engage.service.PublishContinuationClusterRequest
import com.google.android.engage.service.PublishRecommendationClustersRequest
import com.google.android.engage.video.datamodel.ContinuationCluster
import com.google.android.engage.video.datamodel.RecommendationCluster
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind

class ClusterRequestFactory(private val api: ApiClient) {

    fun constructContinuationClusterRequest(items: List<BaseItemDto>): PublishContinuationClusterRequest {
        val continuationCluster = ContinuationCluster.Builder()
        for (item in items) {
            when (item.type) {
                BaseItemKind.MOVIE -> continuationCluster.addEntity(ItemToEntityConverter.convertToMovie(item, api))
                BaseItemKind.EPISODE -> continuationCluster.addEntity(ItemToEntityConverter.convertToEpisode(item, api))
                else -> {} // Continuation cluster for TV only supports Movie, Episode, LiveStream, VideoClip
            }
        }
        return PublishContinuationClusterRequest.Builder()
            .setContinuationCluster(continuationCluster.build())
            .build()
    }

    fun constructRecommendationClustersRequest(
        clusterTitle: String,
        items: List<BaseItemDto>
    ): PublishRecommendationClustersRequest {
        val recommendationCluster = RecommendationCluster.Builder()
            .setTitle(clusterTitle)

        for (item in items) {
            when (item.type) {
                BaseItemKind.MOVIE -> recommendationCluster.addEntity(ItemToEntityConverter.convertToMovie(item, api))
                BaseItemKind.EPISODE -> recommendationCluster.addEntity(ItemToEntityConverter.convertToEpisode(item, api))
                BaseItemKind.SERIES -> recommendationCluster.addEntity(ItemToEntityConverter.convertToTvShow(item, api))
                else -> {}
            }
        }

        return PublishRecommendationClustersRequest.Builder()
            .addRecommendationCluster(recommendationCluster.build())
            .build()
    }
}
