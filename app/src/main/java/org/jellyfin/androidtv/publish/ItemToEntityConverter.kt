package org.jellyfin.androidtv.publish

import android.content.Context
import android.net.Uri
import com.google.android.engage.common.datamodel.Image
import com.google.android.engage.common.datamodel.PlatformSpecificUri
import com.google.android.engage.common.datamodel.PlatformType
import com.google.android.engage.video.datamodel.MovieEntity
import com.google.android.engage.video.datamodel.TvEpisodeEntity
import com.google.android.engage.video.datamodel.TvShowEntity
import org.jellyfin.androidtv.util.apiclient.getUrl
import org.jellyfin.androidtv.util.apiclient.itemImages
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.extensions.ticks
import kotlin.time.Duration

object ItemToEntityConverter {

    fun convertToMovie(item: BaseItemDto, api: ApiClient): MovieEntity {
        val builder = MovieEntity.Builder()
            .setEntityId(item.id.toString())
            .setName(item.name ?: "")
            .setPlayBackUri(getItemUri(item))
            .setAvailability(1) // Assuming available
            .addPlatformSpecificPlaybackUri(getPlatformSpecificUri(item))

        item.overview?.let { builder.setDescription(it) }
        item.runTimeTicks?.ticks?.let { builder.setDurationMillis(it.inWholeMilliseconds) }

        val imageUrl = item.itemImages[ImageType.PRIMARY]?.getUrl(api)
        if (imageUrl != null) {
            builder.addPosterImage(Image.Builder().setImageUri(Uri.parse(imageUrl)).build())
        }

        item.userData?.playbackPositionTicks?.ticks?.let {
            builder.setLastPlayBackPositionTimeMillis(it.inWholeMilliseconds)
        }

        return builder.build()
    }

    fun convertToEpisode(item: BaseItemDto, api: ApiClient): TvEpisodeEntity {
        val builder = TvEpisodeEntity.Builder()
            .setEntityId(item.id.toString())
            .setName(item.name ?: "")
            .setPlayBackUri(getItemUri(item))
            .setAvailability(1)
            .addPlatformSpecificPlaybackUri(getPlatformSpecificUri(item))
            .setEpisodeNumber(item.indexNumber ?: 0)
            .setAirDateEpochMillis(item.premiereDate?.toEpochSecond()?.times(1000) ?: 0L)

        item.overview?.let { builder.setDescription(it) }
        item.runTimeTicks?.ticks?.let { builder.setDurationMillis(it.inWholeMilliseconds) }
        item.seriesName?.let { builder.setShowTitle(it) }

        val imageUrl = item.itemImages[ImageType.PRIMARY]?.getUrl(api)
        if (imageUrl != null) {
            builder.addPosterImage(Image.Builder().setImageUri(Uri.parse(imageUrl)).build())
        }

        item.userData?.playbackPositionTicks?.ticks?.let {
            builder.setLastPlayBackPositionTimeMillis(it.inWholeMilliseconds)
        }

        return builder.build()
    }

    fun convertToTvShow(item: BaseItemDto, api: ApiClient): TvShowEntity {
        val builder = TvShowEntity.Builder()
            .setEntityId(item.id.toString())
            .setName(item.name ?: "")
            .setInfoPageUri(getItemUri(item))
            .setAvailability(1)
            .setSeasonCount(item.childCount ?: 0)

        item.overview?.let { builder.setDescription(it) }

        val imageUrl = item.itemImages[ImageType.PRIMARY]?.getUrl(api)
        if (imageUrl != null) {
            builder.addPosterImage(Image.Builder().setImageUri(Uri.parse(imageUrl)).build())
        }

        return builder.build()
    }

    private fun getItemUri(item: BaseItemDto): Uri {
        return Uri.parse("jellyfin://item/${item.id}")
    }

    private fun getPlatformSpecificUri(item: BaseItemDto): PlatformSpecificUri {
        return PlatformSpecificUri.Builder()
            .setPlatformType(PlatformType.TYPE_ANDROID_TV)
            .setActionUri(getItemUri(item))
            .build()
    }
}
