@file:OptIn(
    androidx.media3.common.util.UnstableApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.example.ui.screens.channel

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ads.UnifiedAdManager
import com.example.data.model.ChannelDto
import com.example.data.model.ChannelLinkDto
import com.example.data.model.ContentItemDto
import com.example.ui.animations.ChannelProfileSkeleton
import com.example.ui.animations.RevealType
import com.example.ui.animations.aosReveal
import com.example.ui.components.DynamicAmbientBackground
import com.example.ui.components.YouTubeSeriesCard
import com.example.ui.viewmodel.DramaFlixViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DeepDarkBase = Color(0xFF080A0F)
private val TealAccent = Color(0xFF00C9A7)
private val LinkBlue = Color(0xFF3EA6FF)
private val TextSecondary = Color(0xFF94A3B8)

@Composable
fun ChannelProfileScreen(
    channelSlugOrId: String,
    viewModel: DramaFlixViewModel,
    onBackClick: () -> Unit,
    onSeriesClick: (slug: String) -> Unit,
    onRequireLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var channelData by remember { mutableStateOf<ChannelDto?>(null) }
    var latestUploads by remember { mutableStateOf<List<ContentItemDto>>(emptyList()) }
    var uploadedSeries by remember { mutableStateOf<List<ContentItemDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showAboutFullPage by remember { mutableStateOf(false) }

    val authState by viewModel.authUiState.collectAsState()
    val subscribedChannels by viewModel.subscribedChannels.collectAsState()
    val channelSubCounts by viewModel.channelSubCounts.collectAsState()
    val isUserLoggedIn = authState.isLoggedIn

    // মেইন ক্যাটাগরি: Latest, Series, Anime, Movies
    val mainCategories = listOf("Latest", "Series", "Anime", "Movies")
    var selectedMainCategory by remember { mutableIntStateOf(0) }
    var selectedSubCategory by remember { mutableStateOf("All") }

    BackHandler(enabled = showAboutFullPage) {
        showAboutFullPage = false
    }

    fun fetchChannelProfile() {
        isLoading = true
        errorMessage = null
        coroutineScope.launch {
            try {
                val userId = authState.userProfile?.id?.filter { it.isDigit() }
                val response = withContext(Dispatchers.IO) {
                    com.example.data.remote.ApiClient.apiService.getChannelProfile(channelSlugOrId, userId)
                }
                if (response.isSuccessful && response.body()?.channel != null) {
                    val body = response.body()!!
                    channelData = body.channel
                    latestUploads = body.latestUploads
                    uploadedSeries = body.uploadedSeries
                    body.channel?.let {
                        viewModel.syncChannelSubscriptionState(it.id, it.isSubscribed, it.subscribersCount)
                    }
                } else {
                    errorMessage = "Channel not found or temporarily unavailable."
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Failed to load channel"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(channelSlugOrId) {
        fetchChannelProfile()
    }

    fun handleSubscribeToggle() {
        if (!isUserLoggedIn) {
            onRequireLogin()
            return
        }
        val ch = channelData ?: return
        val fallbackCount = channelSubCounts[ch.id] ?: ch.subscribersCount
        viewModel.toggleChannelSubscribe(ch.id, fallbackCount) { _, msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val isSubscribed = channelData?.let { subscribedChannels[it.id] ?: it.isSubscribed } ?: false
    val subscribersCount = channelData?.let { channelSubCounts[it.id] ?: it.subscribersCount } ?: 0

    // মেইন ক্যাটাগরি অনুযায়ী কনটেন্ট ফিল্টার
    val mainFilteredList = remember(selectedMainCategory, latestUploads, uploadedSeries) {
        val sourceList = if (selectedMainCategory == 0) latestUploads.ifEmpty { uploadedSeries } else uploadedSeries.ifEmpty { latestUploads }
        when (selectedMainCategory) {
            1 -> sourceList.filter {
                it.isDramaSeries || it.isShorts || it.type.equals("series", true) || it.type.equals("shorts", true) ||
                        it.categories.any { cat -> cat.contains("series", true) || cat.contains("drama", true) }
            }
            2 -> sourceList.filter {
                it.isAnime || it.type.equals("anime", true) || it.categories.any { cat -> cat.contains("anime", true) }
            }
            3 -> sourceList.filter {
                it.isMovie || it.type.equals("movie", true) || it.categories.any { cat -> cat.contains("movie", true) }
            }
            else -> sourceList
        }
    }

    // সাব-ক্যাটাগরি ফিল্টার চিপস (ডাইনামিক + স্ট্যান্ডার্ড সাব-ক্যাটাগরি)
    val availableSubCategories = remember(mainFilteredList) {
        val candidates = listOf(
            "Shorts Drama", "Korean Drama", "Chinese Drama", "Bangla Dub", "Hindi Dub", "Music", "Adult"
        )
        val present = candidates.filter { sub ->
            mainFilteredList.any { item ->
                when (sub) {
                    "Shorts Drama" -> item.isShorts || item.categories.any { c -> c.contains("short", true) }
                    "Korean Drama" -> item.country.contains("Korea", true) || item.categories.any { c -> c.contains("korea", true) }
                    "Chinese Drama" -> item.country.contains("China", true) || item.categories.any { c -> c.contains("china", true) || c.contains("chinese", true) }
                    "Bangla Dub" -> item.isBanglaDub
                    "Hindi Dub" -> item.isHindiDub
                    "Music" -> item.type.equals("music", true) || item.categories.any { c -> c.contains("music", true) }
                    "Adult" -> item.type.equals("adult", true) || item.categories.any { c -> c.contains("adult", true) || c.contains("18+", true) }
                    else -> false
                }
            }
        }
        listOf("All") + present
    }

    LaunchedEffect(selectedMainCategory, availableSubCategories) {
        if (selectedSubCategory !in availableSubCategories) {
            selectedSubCategory = "All"
        }
    }

    val finalDisplayList = remember(mainFilteredList, selectedSubCategory) {
        if (selectedSubCategory == "All") mainFilteredList
        else mainFilteredList.filter { item ->
            when (selectedSubCategory) {
                "Shorts Drama" -> item.isShorts || item.categories.any { c -> c.contains("short", true) }
                "Korean Drama" -> item.country.contains("Korea", true) || item.categories.any { c -> c.contains("korea", true) }
                "Chinese Drama" -> item.country.contains("China", true) || item.categories.any { c -> c.contains("china", true) || c.contains("chinese", true) }
                "Bangla Dub" -> item.isBanglaDub
                "Hindi Dub" -> item.isHindiDub
                "Music" -> item.type.equals("music", true) || item.categories.any { c -> c.contains("music", true) }
                "Adult" -> item.type.equals("adult", true) || item.categories.any { c -> c.contains("adult", true) || c.contains("18+", true) }
                else -> true
            }
        }
    }

    DynamicAmbientBackground(
        imageUrl = channelData?.effectiveBannerImageUrl ?: channelData?.logoUrl,
        fallbackColor = DeepDarkBase
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    ChannelProfileSkeleton(modifier = Modifier.fillMaxSize())
                }
            } else if (channelData == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = errorMessage ?: "Channel not found",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val channel = channelData!!
                val listState = rememberLazyListState()
                val scrollOffset = if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 450f
                val isScrolledPastBanner = scrollOffset > 140f

                val topBarBgColor by animateColorAsState(
                    targetValue = if (isScrolledPastBanner) Color(0xEB080A0F) else Color.Transparent,
                    animationSpec = tween(220),
                    label = "topbar_bg"
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    // =============================================================
                    // 🎬 ১. Edge-to-Edge Banner (স্ট্যাটাস বারের নিচ থেকে + ভিডিও সাপোর্ট + লাইন-ফ্রি গ্লো)
                    // =============================================================
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(225.dp)
                                .graphicsLayer {
                                    translationY = scrollOffset * 0.42f
                                }
                        ) {
                            val videoBanner = channel.effectiveBannerVideoUrl
                            val imageBanner = channel.effectiveBannerImageUrl

                            if (!videoBanner.isNullOrBlank()) {
                                ChannelAnimatedVideoBanner(
                                    videoUrl = videoBanner,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (!imageBanner.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(imageBanner)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Channel Banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                // ব্যানার না থাকলে সূক্ষ্ম অ্যাম্বিয়েন্ট গ্লো গ্রেডিয়েন্ট
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    TealAccent.copy(alpha = 0.24f),
                                                    Color(0xFF101828),
                                                    DeepDarkBase
                                                )
                                            )
                                        )
                                )
                            }

                            // উপরের অংশের হালকা শ্যাডো (যাতে স্ট্যাটাস বারের আইকন স্পষ্ট থাকে)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(82.dp)
                                    .align(Alignment.TopCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.55f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )

                            // 🌟 নিচের সংযোগস্থলে কোনো কাটা লাইন ছাড়াই সফট গ্লো ও ফেদারিং ব্লেন্ড
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                DeepDarkBase.copy(alpha = 0.42f),
                                                DeepDarkBase.copy(alpha = 0.85f),
                                                DeepDarkBase
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    // =============================================================
                    // 👤 ২. Channel Info + Bio Preview (...more) + Subscribe Button
                    // =============================================================
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = (-20).dp)
                                .padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .aosReveal(RevealType.ZOOM_IN, index = 0)
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF151C2C))
                                        .border(1.8.dp, TealAccent.copy(alpha = 0.85f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(channel.logoUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = channel.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aosReveal(RevealType.FADE_RIGHT, index = 1)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = channel.name,
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (channel.isVerified) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Verified",
                                                tint = TealAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "${channel.displayHandle} • ${ChannelDto.formatMetricCount(subscribersCount.toLong())} subscribers",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )

                                    Text(
                                        text = "${channel.seriesCount} series • ${channel.formattedViews} views",
                                        color = TextSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }

                            // 📝 YouTube-Style Bio Preview (ক্লিক করলে About পেজ ওপেন হবে)
                            val bioPreviewText = channel.description?.takeIf { it.isNotBlank() }
                                ?: "Official PlayDramaFlix channel. Tap to view full description, links & info."

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showAboutFullPage = true }
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = bioPreviewText,
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 16.5.sp,
                                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                                )
                                Text(
                                    text = "...more",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // 🔔 Subscribe Button
                            Button(
                                onClick = { handleSubscribeToggle() },
                                shape = RoundedCornerShape(22.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSubscribed) Color(0xFF1F2737) else Color.White,
                                    contentColor = if (isSubscribed) Color.White else Color.Black
                                ),
                                border = if (isSubscribed) BorderStroke(0.8.dp, Color(0xFF334155)) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSubscribed) Icons.Default.NotificationsActive else Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (isSubscribed) TealAccent else Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isSubscribed) "Subscribed ✓" else "Subscribe",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // =============================================================
                    // 📑 ৩. মেইন ক্যাটাগরি ট্যাব (Latest | Series | Anime | Movies) ও সাব-ক্যাটাগরি
                    // =============================================================
                    item {
                        Column(modifier = Modifier.fillMaxWidth().offset(y = (-8).dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                mainCategories.forEachIndexed { idx, tabTitle ->
                                    val isSelected = (selectedMainCategory == idx)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clickable { selectedMainCategory = idx }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = tabTitle,
                                            color = if (isSelected) Color.White else TextSecondary,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(26.dp)
                                                .height(2.5.dp)
                                                .clip(RoundedCornerShape(1.5.dp))
                                                .background(if (isSelected) TealAccent else Color.Transparent)
                                        )
                                    }
                                }

                                // About / Bio Tab
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clickable { showAboutFullPage = true }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "About",
                                        color = TextSecondary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Box(modifier = Modifier.width(26.dp).height(2.5.dp))
                                }
                            }

                            HorizontalDivider(color = Color(0xFF1C2333), thickness = 0.8.dp)

                            // সাব-ক্যাটাগরি চিপস (যদি একাধিক সাব-ক্যাটাগরি থাকে)
                            if (availableSubCategories.size > 1) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(availableSubCategories) { sub ->
                                        val isSubSelected = (selectedSubCategory == sub)
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSubSelected) Color.White else Color(0xFF171D2B),
                                            border = BorderStroke(
                                                0.6.dp,
                                                if (isSubSelected) Color.White else Color(0xFF28334A)
                                            ),
                                            modifier = Modifier.clickable { selectedSubCategory = sub }
                                        ) {
                                            Text(
                                                text = sub,
                                                color = if (isSubSelected) Color.Black else Color(0xFFCBD5E1),
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isSubSelected) FontWeight.Bold else FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }

                    // =============================================================
                    // 🎬 ৪. চ্যানেলের ইউটিউব স্টাইল সিরিজ ফিড
                    // =============================================================
                    if (finalDisplayList.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No titles in this category yet.",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        itemsIndexed(finalDisplayList, key = { _, item -> "ch_${selectedMainCategory}_${selectedSubCategory}_${item.slug}" }) { index, series ->
                            YouTubeSeriesCard(
                                drama = series,
                                index = index,
                                onClick = { onSeriesClick(series.slug) },
                                onChannelClick = { },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // =============================================================
                // 🔝 ৫. ফ্লোটিং ট্রান্সপারেন্ট টপ বার (স্ট্যাটাস বারের নিচে, ব্যানারের ওপরে ভাসমান)
                // =============================================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(topBarBgColor)
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = if (isScrolledPastBanner) 0f else 0.42f))
                                .clickable { onBackClick() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(
                            visible = isScrolledPastBanner,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(180))
                        ) {
                            Text(
                                text = channel.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = if (isScrolledPastBanner) 0f else 0.42f))
                            .clickable { showAboutFullPage = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "About Channel",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // =============================================================
                // 📄 ৬. YouTube-Style Full About / Description / Links / More Info Page
                // =============================================================
                AnimatedVisibility(
                    visible = showAboutFullPage,
                    enter = slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                    ) + fadeIn(tween(200)),
                    exit = slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    ) + fadeOut(tween(180))
                ) {
                    ChannelAboutFullPage(
                        channel = channel,
                        onBackClick = { showAboutFullPage = false }
                    )
                }
            }
        }
    }
}

/**
 * 🎥 TikTok-Style Muted Looping Video Banner Player
 */
@Composable
private fun ChannelAnimatedVideoBanner(
    videoUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val exoPlayer = remember(videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(videoUrl)))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        },
        modifier = modifier
    )
}

/**
 * 📄 YouTube-Style Full Channel About / Description / Links / More Info Screen
 */
@Composable
private fun ChannelAboutFullPage(
    channel: ChannelDto,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current

    fun openExternalLink(url: String) {
        val target = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val opened = UnifiedAdManager.openChromeCustomTab(context, target)
        if (!opened) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {}
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 🔝 Top Header: ← Channel Name
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = channel.name,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // ১. Description Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Description",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = channel.description?.takeIf { it.isNotBlank() }
                        ?: "Welcome to ${channel.name}! Stream Korean, Chinese, Bangla & Hindi dubbed dramas, anime and movies in HD.",
                    color = Color(0xFFE2E8F0),
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp
                )
            }

            // ২. Links Section
            if (channel.links.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Links",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    channel.links.forEach { linkItem ->
                        ChannelLinkRow(
                            link = linkItem,
                            onClick = { openExternalLink(linkItem.url) }
                        )
                    }
                }
            }

            // ৩. More info Section
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "More info",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                val websiteDisplay = channel.websiteUrl?.takeIf { it.isNotBlank() } ?: "https://playdramaflix.com"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openExternalLink(websiteDisplay) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = "Website",
                        tint = Color(0xFFE2E8F0),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = websiteDisplay.removePrefix("https://").removePrefix("http://"),
                        color = LinkBlue,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = "Country",
                        tint = Color(0xFFE2E8F0),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = channel.country?.takeIf { it.isNotBlank() } ?: "Bangladesh",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.5.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Joined",
                        tint = Color(0xFFE2E8F0),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Joined ${channel.formattedJoinedDate}",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.5.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = "Views",
                        tint = Color(0xFFE2E8F0),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${channel.exactTotalViewsFormatted} views",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ChannelLinkRow(
    link: ChannelLinkDto,
    onClick: () -> Unit
) {
    val iconKey = (link.icon ?: "").lowercase()
    val urlLower = link.url.lowercase()

    val (iconVector, iconTint) = when {
        iconKey.contains("youtube") || urlLower.contains("youtube.com") || urlLower.contains("youtu.be") ->
            Pair(Icons.Default.PlayCircleFilled, Color(0xFFFF0000))
        iconKey.contains("facebook") || urlLower.contains("facebook.com") || urlLower.contains("fb.com") ->
            Pair(Icons.Default.Facebook, Color(0xFF1877F2))
        iconKey.contains("telegram") || urlLower.contains("t.me") || urlLower.contains("telegram") ->
            Pair(Icons.AutoMirrored.Filled.Send, Color(0xFF2AABEE))
        else ->
            Pair(Icons.Default.Language, Color(0xFFE2E8F0))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = iconVector,
            contentDescription = link.title,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = link.title.ifBlank { "Link" },
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = link.url.removePrefix("https://").removePrefix("http://"),
                color = LinkBlue,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
