package org.jellyfin.androidtv.integration.engage

import android.content.Context
import android.net.Uri
import com.google.android.engage.common.datamodel.ContentAvailability
import com.google.android.engage.common.datamodel.Image
import com.google.android.engage.common.datamodel.PlatformSpecificUri
import com.google.android.engage.common.datamodel.PlatformType
import com.google.android.engage.video.datamodel.MovieEntity
import com.google.android.engage.video.datamodel.TvEpisodeEntity
import com.google.android.engage.video.datamodel.WatchNextType
import org.jellyfin.androidtv.util.apiclient.getUrl
import org.jellyfin.androidtv.util.apiclient.itemImages
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType

object ItemToEntityConverter {

    fun convertToMovieEntity(context: Context, api: ApiClient, item: BaseItemDto): MovieEntity {
        val builder = MovieEntity.Builder()
            .setEntityId(item.id.toString())
            .setName(item.name ?: "")
            .setPlayBackUri(generatePlaybackUri(item))
            .setAvailability(ContentAvailability.AVAILABILITY_FREE_WITH_SUBSCRIPTION) // Assuming free for personal library
            .setDurationMillis(item.runTimeTicks?.let { it / 10000 } ?: 0L)
            .addContentRating("NR") // Defaulting to Not Rated if not available

        // Images
        item.itemImages[ImageType.PRIMARY]?.let { jellyfinImage ->
            builder.addPosterImage(
                Image.Builder()
                    .setImageUri(Uri.parse(jellyfinImage.getUrl(api)))
                    .build()
            )
        }

        // Deep links for TV
        builder.addPlatformSpecificPlaybackUri(
            PlatformSpecificUri.Builder()
                .setPlatformType(PlatformType.TYPE_ANDROID_TV)
                .setActionUri(generatePlaybackUri(item))
                .build()
        )

        // Continuation specific
        item.userData?.playbackPositionTicks?.let {
            builder.setLastPlayBackPositionTimeMillis(it / 10000)
            builder.setWatchNextType(WatchNextType.TYPE_CONTINUE)
        }

        return builder.build()
    }

    fun convertToTvEpisodeEntity(context: Context, api: ApiClient, item: BaseItemDto): TvEpisodeEntity {
        val builder = TvEpisodeEntity.Builder()
            .setEntityId(item.id.toString())
            .setName(item.name ?: "")
            .setPlayBackUri(generatePlaybackUri(item))
            .setAvailability(ContentAvailability.AVAILABILITY_FREE_WITH_SUBSCRIPTION)
            .setDurationMillis(item.runTimeTicks?.let { it / 10000 } ?: 0L)
            .setEpisodeNumber(item.indexNumber ?: 0)
            .setAirDateEpochMillis(0L) // Simplified
            .addContentRating("NR")

        // Images
        item.itemImages[ImageType.PRIMARY]?.let { jellyfinImage ->
            builder.addPosterImage(
                Image.Builder()
                    .setImageUri(Uri.parse(jellyfinImage.getUrl(api)))
                    .build()
            )
        }

        // Parent info
        item.seriesName?.let { builder.setShowTitle(it) }
        item.seasonName?.let { builder.setSeasonTitle(it) }

        // Deep links for TV
        builder.addPlatformSpecificPlaybackUri(
            PlatformSpecificUri.Builder()
                .setPlatformType(PlatformType.TYPE_ANDROID_TV)
                .setActionUri(generatePlaybackUri(item))
                .build()
        )

        // Continuation specific
        item.userData?.playbackPositionTicks?.let {
            builder.setLastPlayBackPositionTimeMillis(it / 10000)
            builder.setWatchNextType(WatchNextType.TYPE_CONTINUE)
        }

        return builder.build()
    }

    private fun generatePlaybackUri(item: BaseItemDto): Uri {
        // This should be the deep link URI handled by the app's intent filters
        return Uri.parse("jellyfin://item/${item.id}")
    }
}
