package com.example.ui.screens.categories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ads.StartAppBanner
import com.example.data.model.ContentItemDto
import com.example.ui.HotSpotlightHeroCard
import com.example.ui.LanguageDubBadge
import com.example.ui.components.YouTubeSeriesCard
import com.example.ui.viewmodel.HomeUiState
import com.example.util.RecommendationEngine

@Composable
fun MainHomeFeedTab(
    homeState: HomeUiState,
    isVip: Boolean,
    statusBarTop: Dp,
    onNavigateToPlayer: (String) -> Unit,
    onNavigateToVip: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onSelectCategoryTab: (Int) -> Unit,
    onNavigateToShorts: () -> Unit = { onSelectCategoryTab(1) },
    onNavigateToChannel: (String) -> Unit = {},
    onOpenCommentsModal: ((String) -> Unit)? = null,
    onToggleWatchlistSlug: ((String) -> Unit)? = null,
    onScrollDirectionChanged: (isScrollingDown: Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()

    // 🎯 স্ক্রোল ডাউন করলে বটম বার হাইড করার ডিরেকশন ট্র্যাকার
    var previousIndex by remember { mutableIntStateOf(0) }
    var previousOffset by remember { mutableIntStateOf(0) }

    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        val curIndex = listState.firstVisibleItemIndex
        val curOffset = listState.firstVisibleItemScrollOffset
        if (curIndex > previousIndex || (curIndex == previousIndex && curOffset > previousOffset + 15)) {
            onScrollDirectionChanged(true) // Scrolling Down -> Hide Bottom Nav
        } else if (curIndex < previousIndex || (curIndex == previousIndex && curOffset < previousOffset - 15)) {
            onScrollDirectionChanged(false) // Scrolling Up -> Show Bottom Nav
        }
        previousIndex = curIndex
        previousOffset = curOffset
    }

    // 🧠 AI রেকমেন্ডেশন ইঞ্জিন দিয়ে পছন্দের কনটেন্ট ফিল্টার করা (Seen items deduplicated)
    val rankedForYouList = remember(homeState.popularDramas, homeState.recentlyAdded) {
        val pool = (homeState.popularDramas + homeState.recentlyAdded).distinctBy { it.slug }
        RecommendationEngine.rankForYouFeed(context, pool, excludeSeen = false)
    }

    // শর্টস / টিকটক স্টাইল ভার্টিক্যাল কার্ডের সংগ্রহ
    val verticalShortsList = remember(homeState.shortsContent, homeState.popularDramas) {
        (homeState.shortsContent + homeState.popularDramas.filter { it.isShorts }).distinctBy { it.slug }.take(10)
    }

    // ইন-ফিড লাইভ প্রিভিউ সক্রিয় করার জন্য বর্তমানে দৃশ্যমান কার্ড
    val activePreviewIndex by remember {
        derivedStateOf {
            if (!listState.isScrollInProgress) listState.firstVisibleItemIndex else -1
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = statusBarTop + 80.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Spotlight Hero
        if (homeState.spotlightDramas.isNotEmpty()) {
            item {
                HotSpotlightHeroCard(
                    spotlightDramas = homeState.spotlightDramas,
                    onWatchClick = { drama -> onNavigateToPlayer(drama.slug) },
                    onDetailsClick = { drama -> onNavigateToPlayer(drama.slug) },
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
        }

        // ফিডের প্রথম ২টি বড় কার্ড
        itemsIndexed(rankedForYouList.take(2), key = { _, item -> "feed_top_${item.slug}" }) { index, drama ->
            val isFocusedForPreview = (activePreviewIndex == index + 1)
            YouTubeSeriesCard(
                drama = drama,
                index = index,
                isLivePreviewActive = isFocusedForPreview,
                previewVideoUrl = null,
                onClick = { onNavigateToPlayer(drama.slug) },
                onChannelClick = { onNavigateToChannel(it) },
                onCommentClick = { onOpenCommentsModal?.invoke(drama.slug) ?: onNavigateToPlayer(drama.slug) },
                onSaveClick = { onToggleWatchlistSlug?.invoke(drama.slug) },
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }

        // =============================================================
        // 📱 স্ক্রিনশটের হুবহু: ফিডের মাঝখানে খাড়া টিকটক স্টাইলের শর্ট ড্রামা শেলফ
        // =============================================================
        if (verticalShortsList.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(15.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(Color(0xFF00E676))
                            )
                            Text(
                                text = "Short Dramas",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "More Short Dramas",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onNavigateToShorts() }
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(verticalShortsList, key = { "shelf_short_${it.slug}" }) { shortItem ->
                            TikTokStyleVerticalCard(
                                drama = shortItem,
                                onClick = { onNavigateToPlayer(shortItem.slug) }
                            )
                        }
                    }
                }
            }
        }

        // ফিডের বাকি বড় কার্ডগুলো
        itemsIndexed(rankedForYouList.drop(2), key = { _, item -> "feed_rest_${item.slug}" }) { index, drama ->
            val isFocusedForPreview = (activePreviewIndex == index + 3)
            YouTubeSeriesCard(
                drama = drama,
                index = index + 2,
                isLivePreviewActive = isFocusedForPreview,
                previewVideoUrl = null,
                onClick = { onNavigateToPlayer(drama.slug) },
                onChannelClick = { onNavigateToChannel(it) },
                onCommentClick = { onOpenCommentsModal?.invoke(drama.slug) ?: onNavigateToPlayer(drama.slug) },
                onSaveClick = { onToggleWatchlistSlug?.invoke(drama.slug) },
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }

        // StartApp Banner
        item {
            StartAppBanner(
                isVip = isVip,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * 📱 স্ক্রিনশটের হুবহু ৯:১৬ বা ৩:৪ রেশিওর খাড়া কার্ড (যেমন স্ক্রিনশটের Anime শেলফ)
 */
@Composable
fun TikTokStyleVerticalCard(
    drama: ContentItemDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .width(132.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(0.6.dp, Color(0xFF222B3D), RoundedCornerShape(10.dp))
                .background(Color(0xFF141824))
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(drama.posterUrl ?: drama.bannerUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = drama.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // নিচের ডার্ক শ্যাডো
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.75f))
                        )
                    )
            )

            LanguageDubBadge(
                dubText = drama.dubBadge,
                modifier = Modifier.align(Alignment.TopEnd)
            )

            // বটম-রাইট Full / Ep ব্যাজ (স্ক্রিনশটের মতো)
            Surface(
                shape = RoundedCornerShape(3.dp),
                color = Color.Black.copy(alpha = 0.75f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
            ) {
                Text(
                    text = if (drama.totalEpisodes > 0) "${drama.totalEpisodes} Ep" else "Full",
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = drama.displayName,
            color = Color(0xFFE2E8F0),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp
        )
    }
}
