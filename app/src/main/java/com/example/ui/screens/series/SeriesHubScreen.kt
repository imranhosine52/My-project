@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.example.ui.screens.series

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.categories.AnimeSeriesCategoryScreen
import com.example.ui.screens.categories.DramaSeriesCategoryScreen
import com.example.ui.screens.categories.MoviesCategoryScreen
import com.example.ui.screens.categories.ShortsDramaCategoryScreen
import com.example.ui.viewmodel.DramaFlixViewModel
import kotlinx.coroutines.launch

private val DarkBackground = Color(0xFF090A0F)
private val CyanAccent = Color(0xFF00E5FF)
private val TextSecondary = Color(0xFF8E95A5)

@Composable
fun SeriesHubScreen(
    viewModel: DramaFlixViewModel,
    onNavigateToPlayer: (String) -> Unit,
    initialTabIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    // 🎯 ওপরে ৪টি মূল ট্যাব
    val tabs = remember {
        listOf("TV / Series", "Anime", "Short Series", "Movies")
    }

    val safeInitialTab = initialTabIndex.coerceIn(0, tabs.size - 1)
    val pagerState = rememberPagerState(initialPage = safeInitialTab, pageCount = { tabs.size })

    LaunchedEffect(safeInitialTab) {
        if (pagerState.currentPage != safeInitialTab) {
            pagerState.scrollToPage(safeInitialTab)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 🔝 টপ ট্যাব বার
            Surface(
                color = Color(0xF2090A0F),
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { index, tabTitle ->
                            val isSelected = (pagerState.currentPage == index)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(index)
                                        }
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = tabTitle,
                                    color = if (isSelected) Color.White else TextSecondary,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .height(2.5.dp)
                                        .clip(RoundedCornerShape(1.5.dp))
                                        .background(if (isSelected) CyanAccent else Color.Transparent)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0xFF1E2638), thickness = 0.8.dp)
                }
            }

            // ↔️ সোয়াইপযোগ্য পেজার (প্রতিটি ক্যাটাগরির ভেতরে তাদের ডেডিকেটেড ফিল্টার বার রয়েছে)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> DramaSeriesCategoryScreen(
                        items = homeState.dramaSeriesContent.ifEmpty { homeState.popularDramas },
                        statusBarTop = 0.dp,
                        onNavigateToPlayer = onNavigateToPlayer
                    )
                    1 -> AnimeSeriesCategoryScreen(
                        items = homeState.animeContent,
                        statusBarTop = 0.dp,
                        onNavigateToPlayer = onNavigateToPlayer
                    )
                    2 -> ShortsDramaCategoryScreen(
                        items = homeState.shortsContent,
                        statusBarTop = 0.dp,
                        onNavigateToPlayer = onNavigateToPlayer
                    )
                    3 -> MoviesCategoryScreen(
                        items = homeState.movieContent,
                        statusBarTop = 0.dp,
                        onNavigateToPlayer = onNavigateToPlayer
                    )
                }
            }
        }
    }
}
