package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.Locale

@JsonClass(generateAdapter = true)
data class ChannelLinkDto(
    @Json(name = "title") val title: String = "",
    @Json(name = "url") val url: String = "",
    @Json(name = "icon") val icon: String? = "web"
)

@JsonClass(generateAdapter = true)
data class ChannelDto(
    @Json(name = "id") val id: Int = 1,
    @Json(name = "name") val name: String = "PlayDramaFlix Official",
    @Json(name = "handle") val handle: String = "@playdramaflix",
    @Json(name = "slug") val slug: String = "playdramaflix-official",
    @Json(name = "logo_url") val logoUrl: String? = null,
    @Json(name = "banner_url") val bannerUrl: String? = null,
    @Json(name = "banner_video_url") val bannerVideoUrl: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "country") val country: String? = "Bangladesh",
    @Json(name = "website_url") val websiteUrl: String? = "https://playdramaflix.com",
    @Json(name = "links") val links: List<ChannelLinkDto> = emptyList(),
    @Json(name = "subscribers_count") val subscribersCount: Int = 0,
    @Json(name = "total_views") val totalViews: Long = 0L,
    @Json(name = "series_count") val seriesCount: Int = 0,
    @Json(name = "is_verified") val isVerified: Boolean = true,
    @Json(name = "is_subscribed") val isSubscribed: Boolean = false,
    @Json(name = "joined_date") val joinedDate: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
) {
    val displayHandle: String get() = if (handle.startsWith("@")) handle else "@$handle"
    val formattedSubscribers: String get() = formatMetricCount(subscribersCount.toLong())
    val formattedViews: String get() = formatMetricCount(totalViews)
    val exactTotalViewsFormatted: String get() = String.format(Locale.US, "%,d", totalViews)
    val formattedJoinedDate: String get() = joinedDate?.takeIf { it.isNotBlank() } ?: createdAt?.take(10) ?: "Recently"

    val effectiveBannerVideoUrl: String?
        get() = bannerVideoUrl?.takeIf { it.isNotBlank() }
            ?: bannerUrl?.takeIf { it.endsWith(".mp4", true) || it.endsWith(".webm", true) }

    val effectiveBannerImageUrl: String?
        get() = bannerUrl?.takeIf { it.isNotBlank() && !it.endsWith(".mp4", true) && !it.endsWith(".webm", true) }

    companion object {
        fun formatMetricCount(count: Long): String {
            return when {
                count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
                count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
                else -> count.toString()
            }
        }
    }
}

@JsonClass(generateAdapter = true)
data class ChannelProfileResponse(
    @Json(name = "success") val success: Boolean = true,
    @Json(name = "status") val status: Int? = 200,
    @Json(name = "message") val message: String? = null,
    @Json(name = "channel") val channel: ChannelDto? = null,
    @Json(name = "latest_uploads") val latestUploads: List<ContentItemDto> = emptyList(),
    @Json(name = "uploaded_series") val uploadedSeries: List<ContentItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChannelListResponse(
    @Json(name = "success") val success: Boolean = true,
    @Json(name = "status") val status: Int? = 200,
    @Json(name = "total") val total: Int = 0,
    @Json(name = "channels") val channels: List<ChannelDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChannelSubscribeRequest(
    @Json(name = "channel_id") val channelId: Int
)

@JsonClass(generateAdapter = true)
data class ChannelSubscribeResponse(
    @Json(name = "success") val success: Boolean = true,
    @Json(name = "status") val status: Int? = 200,
    @Json(name = "channel_id") val channelId: Int = 0,
    @Json(name = "is_subscribed") val isSubscribed: Boolean = false,
    @Json(name = "subscribers_count") val subscribersCount: Int = 0,
    @Json(name = "message") val message: String? = null
)
