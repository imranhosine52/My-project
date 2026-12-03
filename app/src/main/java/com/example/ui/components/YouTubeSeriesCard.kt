@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.ContentItemDto
import com.example.ui.LanguageDubBadge
import com.example.ui.animations.RevealType
import com.example.ui.animations.aosReveal
import com.example.util.RecommendationEngine
import java.util.Locale

private val DarkCardBackground = Color(0xFF10131A)
private val BorderSubtle = Color(0xFF1C2230)
private val TextWhite = Color(0xFFF1F5F9)
private val TextMutedSlate = Color(0xFF8E95A5)
private val RedHeart = Color(0xFFFF2A4B)
private val GreenActive = Color(0xFF00E676)
private val CyanText = Color(0xFF00E5FF)

/**
 * 🎬 YouTube Mobile Style Feed Card
 * - 16:9 Thumbnail with live auto-preview when active
 * - Video title below thumbnail
 * - Left: Channel avatar, @handle, ▷ views, relative date
 * - Right: Like, Comment, Save, Share buttons
 */
@Composable
fun YouTubeSeriesCard(
    drama: ContentItemDto,
    index: Int = 0,
    isLivePreviewActive: Boolean = false,
    previewVideoUrl: String? = null,
    isLiked: Boolean = false,
    likesCount: Long = 0L,
    isSaved: Boolean = false,
    commentsCount: Int = 0,
    onClick: () -> Unit,
    onChannelClick: (channelSlug: String) -> Unit,
    onLikeClick: () -> Unit = {},
    onCommentClick: () -> Unit = {},
    onSaveClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isLikedOptimistic by remember(isLiked) { mutableStateOf(isLiked) }
    var likesCountOptimistic by remember(likesCount) { mutableLongStateOf(likesCount) }
    var isSavedOptimistic by remember(isSaved) { mutableStateOf(isSaved) }

    // 📺 লাইভ ইন-ফিড ভিডিও প্লেয়ার (মিউটেড, অটো-লুপ)
    var isPreviewReady by remember { mutableStateOf(false) }
    val previewPlayer = remember(previewVideoUrl, isLivePreviewActive) {
        if (isLivePreviewActive && !previewVideoUrl.isNullOrBlank()) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.parse(previewVideoUrl)))
                repeatMode = Player.REPEAT_MODE_ALL
                volume = 0f
                prepare()
                playWhenReady = true
            }
        } else null
    }

    DisposableEffect(previewPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) isPreviewReady = true
            }
        }
        previewPlayer?.addListener(listener)
        onDispose {
            previewPlayer?.removeListener(listener)
            previewPlayer?.release()
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .aosReveal(
                revealType = RevealType.FADE_UP,
                index = index,
                delayStepMs = 35
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                RecommendationEngine.markContentSeen(context, drama.slug)
                RecommendationEngine.recordAffinityAction(context, drama.categories, 2)
                onClick()
            },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(0.6.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // =============================================================
            // ১. ১৬:৯ থাম্বনেইল / লাইভ প্রিভিউ ফ্রেম
            // =============================================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color(0xFF0A0D14))
            ) {
                if (previewPlayer != null) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = previewPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // থাম্বনেইল পোস্টার ইমেজ
                if (previewPlayer == null || !isPreviewReady) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(drama.bannerUrl?.takeIf { it.isNotBlank() } ?: drama.posterUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = drama.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // ডাবিং ব্যাজ (টপ-রাইট)
                LanguageDubBadge(
                    dubText = drama.dubBadge,
                    modifier = Modifier.align(Alignment.TopEnd)
                )

                // ডিউরেশন ব্যাজ (বটম-রাইট: যেমন 24:10 বা 8:28)
                val durationDisplay = remember(drama.totalEpisodes) {
                    if (drama.totalEpisodes > 1) "${drama.totalEpisodes} Ep" else "24:10"
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = durationDisplay,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // =============================================================
            // ২. টাইটেল (২ লাইনে পরিষ্কার টেক্সট)
            // =============================================================
            Text(
                text = drama.displayName,
                color = TextWhite,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 19.5.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // =============================================================
            // ৩. স্ক্রিনশটের হুবহু বটম রো: বাঁয়ে চ্যানেল ও ভিউজ, ডানে লাইক/কমেন্ট/সেভ/শেয়ার
            // =============================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 👈 বাম পাশ: গোল চ্যানেল লোগো + @হ্যান্ডেল + ▷ ভিউজ ও আপলোড সময়
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onChannelClick(drama.channelSlug) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E2838))
                            .border(1.dp, Color(0xFF28344A), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(drama.effectiveChannelLogo)
                                .crossfade(true)
                                .build(),
                            contentDescription = drama.channelName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "@" + drama.channelSlug.replace("-", "").take(14),
                            color = TextWhite.copy(alpha = 0.90f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "▷ " + drama.formattedViewsCount,
                                color = TextMutedSlate,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = "•",
                                color = TextMutedSlate.copy(alpha = 0.6f),
                                fontSize = 10.sp
                            )
                            Text(
                                text = drama.uploadDateDisplay,
                                color = TextMutedSlate,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }

                // 👉 ডান পাশ: লাইক, কমেন্ট, সেভ ও শেয়ার বাটন রো (স্ক্রিনশটের মতো)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 👍 Like
                    Icon(
                        imageVector = if (isLikedOptimistic) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLikedOptimistic) RedHeart else TextWhite.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(20.dp)
                            .clickable {
                                isLikedOptimistic = !isLikedOptimistic
                                if (isLikedOptimistic) likesCountOptimistic++ else likesCountOptimistic = maxOf(0, likesCountOptimistic - 1)
                                RecommendationEngine.recordAffinityAction(context, drama.categories, 4)
                                onLikeClick()
                            }
                    )

                    // 💬 Comment
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = TextWhite.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(19.dp)
                            .clickable { onCommentClick() }
                    )

                    // 🔖 Bookmark / Save
                    Icon(
                        imageVector = if (isSavedOptimistic) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save to Watchlist",
                        tint = if (isSavedOptimistic) GreenActive else TextWhite.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(20.dp)
                            .clickable {
                                isSavedOptimistic = !isSavedOptimistic
                                RecommendationEngine.recordAffinityAction(context, drama.categories, 3)
                                onSaveClick()
                            }
                    )

                    // ↗️ Share (৩-ডটের জায়গায় ডিরেক্ট শেয়ার অপশন)
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share",
                        tint = TextWhite.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(20.dp)
                            .clickable {
                                val shareUrl = "https://playdramaflix.com/watch/${drama.slug}"
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Watch ${drama.displayName} on PlayDramaFlix: $shareUrl")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Video"))
                                onShareClick()
                            }
                    )
                }
            }
        }
    }
}
