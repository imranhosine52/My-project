package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.UnifiedAdManager
import com.example.data.local.AppDatabase
import com.example.data.model.LocalVideoItem
import com.example.data.remote.ApiClient
import com.example.data.repository.PlayDramaFlixRepository
import com.example.ui.PlayDramaFlixBottomNav
import com.example.ui.components.AuthBottomSheetDialog
import com.example.ui.components.GlobalFloatingAudioWidget
import com.example.ui.components.SocialBarAdOverlay
import com.example.ui.components.UpdateDialog
import com.example.ui.screens.*
import com.example.ui.screens.chat.CommunityChatScreen
import com.example.ui.screens.chat.components.FloatingCommunityChatWidget
import com.example.ui.screens.localplayer.LocalGalleryScreen
import com.example.ui.screens.localplayer.audio.LocalAudioPlayerScreen
import com.example.ui.screens.player.PlayerScreen
import com.example.ui.screens.shorts.ShortsPlayerScreen
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.DramaFlixTheme
import com.example.ui.viewmodel.*
import com.example.util.AppAnalyticsTracker
import com.example.util.LocalAudioPlayerManager
import com.example.util.LocalMediaScanner
import com.example.util.WelcomeNotificationHelper
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

// 🎯 গ্লোবাল ন্যাভিগেশন ও ক্যাটেগরি মেমোরি হেল্পার
object HomeNavHelper {
    var activeCategory: String = "Home"
    var activeSubTab: String? = null
}

object ShortTvNavHelper {
    var activeSubTab: String?
        get() = HomeNavHelper.activeSubTab
        set(value) { HomeNavHelper.activeSubTab = value }
}

sealed class Screen {
    data class Home(val category: String = "Home") : Screen()
    data class Player(val slug: String) : Screen()
    data class ShortsPlayer(
        val slug: String,
        val sourceSubTab: String? = null
    ) : Screen()
    object Search : Screen()
    object Vip : Screen()
    object Watchlist : Screen()
    object Profile : Screen()
    object LocalGallery : Screen()
    data class LocalPlayer(val videoItem: LocalVideoItem) : Screen()
    data class LocalAudioPlayer(
        val audioItem: LocalVideoItem,
        val playlist: List<LocalVideoItem> = emptyList()
    ) : Screen()
    object Downloads : Screen()
    object CommunityChat : Screen()
    data class SeriesHub(val initialTabIndex: Int = 0) : Screen()
    data class ChannelProfile(val channelSlugOrId: String) : Screen()
    data class NotFound(val message: String? = null) : Screen()
}

// 🎯 ব্যাকস্ট্যাকে অরিজিনাল ট্যাব ও ক্যাটাগরি মেমোরি রাখার ডেটা মডেল
data class NavHistoryItem(
    val screen: Screen,
    val tab: BottomNavTab,
    val category: String = HomeNavHelper.activeCategory
)

class MainActivity : ComponentActivity() {

    private val viewModel: DramaFlixViewModel by viewModels {
        val database = AppDatabase.getInstance(applicationContext)
        val apiService = ApiClient.apiService
        val repository = PlayDramaFlixRepository(applicationContext, apiService, database)
        DramaFlixViewModelFactory(repository)
    }

    private val pendingNotificationSlug = mutableStateOf<String?>(null)
    private val pendingNotificationIsShorts = mutableStateOf(false)
    private val pendingExternalMediaItem = mutableStateOf<LocalVideoItem?>(null)
    private val pendingOpenCommunityChat = mutableStateOf(false)
    private val pendingOpenVipScreen = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        window.setBackgroundDrawableResource(android.R.color.black)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        try {
            FirebaseMessaging.getInstance().subscribeToTopic("all_users")
            FirebaseMessaging.getInstance().subscribeToTopic("all")
        } catch (_: Exception) {}

        // 🎵 গ্লোবাল অডিও ইঞ্জিন ও মিডিয়া নোটিফিকেশন ইনিশিয়ালাইজ
        LocalAudioPlayerManager.init(applicationContext)

        val initialConfig = viewModel.repository.getCachedAdsConfig()
        val isVip = viewModel.repository.isUserVip()
        UnifiedAdManager.init(this, initialConfig = initialConfig, isVip = isVip)

        handleIncomingIntents(intent)

        viewModel.loadHomeContent(forceRefresh = false)
        viewModel.refreshVipStatusAndProfile()

        setContent {
            var showSplash by remember { mutableStateOf(true) }

            DramaFlixTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    MainAppContent(
                        activity = this@MainActivity,
                        viewModel = viewModel,
                        pendingNotificationSlug = pendingNotificationSlug.value,
                        pendingNotificationIsShorts = pendingNotificationIsShorts.value,
                        pendingExternalMediaItem = pendingExternalMediaItem.value,
                        pendingOpenCommunityChat = pendingOpenCommunityChat.value,
                        pendingOpenVipScreen = pendingOpenVipScreen.value,
                        onFinish = { finish() }
                    )

                    if (showSplash) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {}
                        ) {
                            VideoSplashScreen(
                                onVideoFinished = { showSplash = false }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        try {
            val savedUserId = viewModel.repository.getSavedUserId().filter { it.isDigit() }.toIntOrNull()
            AppAnalyticsTracker.init(applicationContext, savedUserId)
        } catch (_: Exception) {}
    }

    override fun onStop() {
        super.onStop()
        try {
            AppAnalyticsTracker.sendOfflineSignal(applicationContext)
        } catch (_: Exception) {}
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntents(intent)
    }

    private fun extractCleanSlug(input: String?): String? {
        if (input.isNullOrBlank()) return null
        var str = input.trim()

        if (str.startsWith("{") && str.endsWith("}")) {
            try {
                val json = JSONObject(str)
                str = json.optString("slug").takeIf { it.isNotBlank() }
                    ?: json.optString("content_slug").takeIf { it.isNotBlank() }
                    ?: json.optString("post_slug").takeIf { it.isNotBlank() }
                    ?: json.optString("target_slug").takeIf { it.isNotBlank() }
                    ?: json.optString("url").takeIf { it.isNotBlank() }
                    ?: json.optString("link").takeIf { it.isNotBlank() }
                    ?: str
            } catch (_: Exception) {}
        }

        if (str.startsWith("http://", ignoreCase = true) ||
            str.startsWith("https://", ignoreCase = true) ||
            str.startsWith("playdramaflix://", ignoreCase = true) ||
            str.startsWith("dramaflix://", ignoreCase = true)
        ) {
            val uri = runCatching { Uri.parse(str) }.getOrNull()
            val querySlug = uri?.getQueryParameter("slug") ?: uri?.getQueryParameter("id")
            if (!querySlug.isNullOrBlank()) {
                return querySlug.trim()
            }
            str = uri?.path ?: ""
        }

        str = str.trim('/')
            .removePrefix("watch/")
            .removePrefix("drama/")
            .removePrefix("series/")
            .removePrefix("content/")
            .removePrefix("shorts/")
            .removePrefix("video/")
            .removePrefix("movie/")
            .removePrefix("post/")
            .trim('/')

        if (str.contains(" ")) {
            str = str.replace(Regex("\\s+"), "-")
        }

        return str.takeIf {
            it.isNotBlank() &&
                    !it.contains("://") &&
                    !it.startsWith("topics/") &&
                    !it.equals("high", ignoreCase = true) &&
                    !it.equals("default", ignoreCase = true) &&
                    !it.equals("normal", ignoreCase = true) &&
                    !it.equals("home", ignoreCase = true) &&
                    !it.equals("index.php", ignoreCase = true) &&
                    !it.equals("index.html", ignoreCase = true)
        }
    }

    private fun handleIncomingIntents(intent: Intent?) {
        if (intent == null) return

        val extras = intent.extras
        val dataUri: Uri? = intent.data
        val dataUriString = dataUri?.toString() ?: ""
        val action = intent.action ?: ""

        val isChatReply = intent.getBooleanExtra("EXTRA_OPEN_COMMUNITY_CHAT", false) ||
                intent.getStringExtra("type") == "chat_reply" ||
                intent.getStringExtra("type") == "community_chat" ||
                intent.getStringExtra("click_action") == "OPEN_COMMUNITY_CHAT" ||
                action == "OPEN_COMMUNITY_CHAT" ||
                dataUriString.contains("community_chat", ignoreCase = true)

        if (isChatReply) {
            pendingOpenCommunityChat.value = true
            return
        }

        val isVipAction = intent.getBooleanExtra("EXTRA_OPEN_VIP", false) ||
                intent.getStringExtra("type") == "vip_promo" ||
                intent.getStringExtra("type") == "vip_status_update" ||
                intent.getStringExtra("click_action") == "OPEN_VIP_CHECKOUT" ||
                intent.getStringExtra("click_action") == "OPEN_VIP_PRICING" ||
                intent.getStringExtra("click_action") == "OPEN_VIP_RENEW" ||
                action == "OPEN_VIP_CHECKOUT" ||
                action == "OPEN_VIP_PRICING" ||
                action == "OPEN_VIP_RENEW" ||
                action == "OPEN_VIP_ACTIVE"

        if (isVipAction) {
            pendingOpenVipScreen.value = true
            return
        }

        val isCustomUpdate = intent.getBooleanExtra("EXTRA_OPEN_UPDATE_DIALOG", false) ||
                intent.getStringExtra("type") == "app_update" ||
                intent.getStringExtra("click_action") == "OPEN_APP_UPDATE" ||
                action == "OPEN_APP_UPDATE"

        if (isCustomUpdate) {
            viewModel.checkAppVersion(forceShow = true)
            return
        }

        var foundSlug: String? = null

        val isShortsFromExtra = intent.getBooleanExtra("IS_SHORTS", false) ||
                extras?.get("is_shorts")?.toString() == "1" ||
                extras?.get("is_shorts")?.toString() == "true" ||
                extras?.get("type")?.toString()?.equals("shorts", ignoreCase = true) == true ||
                extras?.get("content_type")?.toString()?.equals("shorts", ignoreCase = true) == true ||
                extras?.get("category")?.toString()?.contains("shorts", ignoreCase = true) == true

        pendingNotificationIsShorts.value = isShortsFromExtra

        if (extras != null) {
            val targetKeys = listOf(
                "slug", "content_slug", "post_slug", "target_slug",
                "drama_slug", "EXTRA_NOTIFICATION_SLUG", "id", "content_id", "drama_id"
            )
            for (key in targetKeys) {
                val value = extras.get(key)?.toString()
                val clean = extractCleanSlug(value)
                if (!clean.isNullOrBlank()) {
                    foundSlug = clean
                    break
                }
            }

            if (foundSlug.isNullOrBlank()) {
                val urlKeys = listOf("url", "link", "watch_url", "target_url")
                for (key in urlKeys) {
                    val value = extras.get(key)?.toString()
                    val clean = extractCleanSlug(value)
                    if (!clean.isNullOrBlank()) {
                        foundSlug = clean
                        break
                    }
                }
            }

            if (foundSlug.isNullOrBlank() && extras.containsKey("data")) {
                val dataString = extras.get("data")?.toString()
                foundSlug = extractCleanSlug(dataString)
            }

            if (foundSlug.isNullOrBlank() && extras.containsKey("title")) {
                val titleVal = extras.get("title")?.toString()
                if (!titleVal.isNullOrBlank()) {
                    foundSlug = titleVal.trim().lowercase().replace(Regex("[^a-zA-Z0-9\\s-]"), "").replace(Regex("\\s+"), "-")
                }
            }
        }

        if (foundSlug.isNullOrBlank() && dataUri != null) {
            val scheme = dataUri.scheme?.lowercase() ?: ""
            if (scheme == "playdramaflix" || scheme == "dramaflix") {
                foundSlug = extractCleanSlug(dataUri.path) ?: extractCleanSlug(dataUri.host)
            } else if (scheme == "http" || scheme == "https") {
                foundSlug = extractCleanSlug(dataUri.toString())
            }
        }

        if (!foundSlug.isNullOrBlank()) {
            viewModel.loadDramaDetails(foundSlug, applicationContext)
            pendingNotificationSlug.value = foundSlug
            return
        }

        // =========================================================================
        // 🎯 ডিরেক্ট মিডিয়া ফাইল (MP4, MKV, WebM, MP3) হ্যান্ডলার
        // =========================================================================
        if (action == Intent.ACTION_VIEW && dataUri != null) {
            val scheme = dataUri.scheme?.lowercase() ?: ""
            if (scheme == "http" || scheme == "https") {
                val urlString = dataUri.toString().lowercase()
                val isDirectMediaFile = urlString.endsWith(".mp4") ||
                        urlString.endsWith(".mkv") ||
                        urlString.endsWith(".webm") ||
                        urlString.endsWith(".mp3") ||
                        urlString.contains(".mp4?") ||
                        urlString.contains(".mkv?")

                if (!isDirectMediaFile) {
                    UnifiedAdManager.openChromeCustomTab(applicationContext, dataUri.toString())
                    return
                }
            }
        }

        if (action == Intent.ACTION_VIEW || action == Intent.ACTION_SEND) {
            val mediaUri: Uri? = if (action == Intent.ACTION_VIEW) {
                intent.data
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                } ?: intent.clipData?.getItemAt(0)?.uri
            }

            if (mediaUri != null) {
                val scheme = mediaUri.scheme?.lowercase() ?: ""
                val isSupportedScheme = scheme == "content" || scheme == "file" || scheme == "http" || scheme == "https"

                if (isSupportedScheme) {
                    var fileName = "External Media"
                    var fileSize = 0L
                    var mimeType: String = intent.type ?: "video/*"

                    if (scheme == "content") {
                        try {
                            val resolvedType = contentResolver.getType(mediaUri)
                            if (!resolvedType.isNullOrBlank()) {
                                mimeType = resolvedType
                            }
                            contentResolver.query(mediaUri, null, null, null, null)?.use { cursor ->
                                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                                if (cursor.moveToFirst()) {
                                    if (nameIdx != -1) fileName = cursor.getString(nameIdx) ?: fileName
                                    if (sizeIdx != -1) fileSize = cursor.getLong(sizeIdx)
                                }
                            }
                        } catch (_: Exception) {
                            fileName = mediaUri.lastPathSegment ?: "External Media"
                        }
                    } else {
                        fileName = mediaUri.lastPathSegment ?: "External Media"
                    }

                    val lowerName = fileName.lowercase()
                    if (lowerName.endsWith(".mkv") || mimeType.contains("matroska", ignoreCase = true)) {
                        mimeType = "video/x-matroska"
                    } else if (lowerName.endsWith(".mp4")) {
                        mimeType = "video/mp4"
                    } else if (lowerName.endsWith(".webm")) {
                        mimeType = "video/webm"
                    }

                    val item = LocalVideoItem(
                        id = mediaUri.hashCode().toLong(),
                        title = fileName.substringBeforeLast('.'),
                        displayName = fileName,
                        durationMs = 0L,
                        sizeBytes = fileSize,
                        path = mediaUri.path ?: mediaUri.toString(),
                        contentUriString = mediaUri.toString(),
                        folderName = if (scheme == "http" || scheme == "https") "Online Stream" else "External",
                        bucketId = "external_media",
                        dateAdded = System.currentTimeMillis() / 1000,
                        mimeType = mimeType
                    )

                    pendingExternalMediaItem.value = item
                }
            }
        }
    }
}

/**
 * 🌟 Compose Root Composable
 */
@Composable
private fun MainAppContent(
    activity: Activity,
    viewModel: DramaFlixViewModel,
    pendingNotificationSlug: String?,
    pendingNotificationIsShorts: Boolean,
    pendingExternalMediaItem: LocalVideoItem?,
    pendingOpenCommunityChat: Boolean,
    pendingOpenVipScreen: Boolean,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val authState by viewModel.authUiState.collectAsStateWithLifecycle()
    val isVip = authState.isVip

    var currentScreen by remember {
        mutableStateOf<Screen>(
            if (pendingOpenCommunityChat) Screen.CommunityChat
            else if (pendingOpenVipScreen) Screen.Vip
            else if (pendingExternalMediaItem != null) Screen.LocalPlayer(pendingExternalMediaItem)
            else if (!pendingNotificationSlug.isNullOrBlank()) {
                if (pendingNotificationIsShorts || pendingNotificationSlug.contains("shorts", ignoreCase = true)) {
                    Screen.ShortsPlayer(pendingNotificationSlug)
                } else {
                    Screen.Player(pendingNotificationSlug)
                }
            } else Screen.Home(category = HomeNavHelper.activeCategory)
        )
    }

    // 🎯 সুনির্দিষ্ট স্ক্রিন, ট্যাব এবং ক্যাটাগরি হিস্টোরি সংরক্ষণ
    val navigationBackStack = remember { mutableStateListOf<NavHistoryItem>() }

    val resolveTabForScreen: (Screen) -> BottomNavTab = { screen ->
        when (screen) {
            is Screen.Home -> BottomNavTab.HOME
            is Screen.SeriesHub -> BottomNavTab.SERIES
            is Screen.LocalGallery -> BottomNavTab.GALLERY
            is Screen.Downloads -> BottomNavTab.DOWNLOADS
            is Screen.Profile -> BottomNavTab.ME
            else -> BottomNavTab.HOME
        }
    }

    var selectedTab by remember {
        mutableStateOf(
            if (!pendingNotificationSlug.isNullOrBlank() && (pendingNotificationIsShorts || pendingNotificationSlug.contains("shorts", ignoreCase = true))) BottomNavTab.SERIES
            else BottomNavTab.HOME
        )
    }

    // =========================================================================
    // 🔙 নিখুঁত ব্যাক ন্যাভিগেশন: যে ট্যাব/ক্যাটাগরি থেকে এসেছিল ঠিক সেখানে ফেরত যাওয়া
    // =========================================================================
    val handleBackNavigation: () -> Unit = {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        if (navigationBackStack.isNotEmpty()) {
            val lastEntry = navigationBackStack.removeAt(navigationBackStack.lastIndex)
            HomeNavHelper.activeCategory = lastEntry.category
            selectedTab = lastEntry.tab
            currentScreen = lastEntry.screen
        } else if (currentScreen !is Screen.Home) {
            currentScreen = Screen.Home(category = HomeNavHelper.activeCategory)
            selectedTab = resolveTabForScreen(currentScreen)
        } else if (selectedTab != BottomNavTab.HOME) {
            selectedTab = BottomNavTab.HOME
            HomeNavHelper.activeCategory = "Home"
            currentScreen = Screen.Home(category = "Home")
        } else {
            onFinish()
        }
    }

    val navigateTo: (Screen, BottomNavTab?) -> Unit = { newScreen, tab ->
        if (currentScreen != newScreen) {
            if (newScreen is Screen.Vip || newScreen is Screen.Profile || newScreen is Screen.Home ||
                newScreen is Screen.NotFound || newScreen is Screen.Downloads || newScreen is Screen.LocalGallery ||
                newScreen is Screen.LocalAudioPlayer || newScreen is Screen.ChannelProfile) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }

            // আগের স্ক্রিন, সক্রিয় ট্যাব ও ক্যাটাগরি ব্যাকস্ট্যাকে রাখা
            navigationBackStack.add(
                NavHistoryItem(
                    screen = currentScreen,
                    tab = selectedTab,
                    category = HomeNavHelper.activeCategory
                )
            )

            if (tab != null) {
                selectedTab = tab
            } else if (newScreen !is Screen.Player) {
                selectedTab = resolveTabForScreen(newScreen)
            }

            val isExempted = newScreen is Screen.LocalPlayer || currentScreen is Screen.LocalPlayer ||
                    newScreen is Screen.LocalAudioPlayer || newScreen is Screen.ChannelProfile || currentScreen is Screen.LocalAudioPlayer ||
                    newScreen is Screen.Downloads || newScreen is Screen.LocalGallery

            if (isExempted) {
                currentScreen = newScreen
            } else {
                UnifiedAdManager.showPopunderIfEligible(context, isVip = isVip)
                UnifiedAdManager.showInterstitial(context, isVip = isVip) {
                    currentScreen = newScreen
                }
            }
        }
    }

    // =========================================================================
    // 🎬 সরাসরি ড্রামা ওপেনার (আগের ট্যাব ও ক্যাটাগরি ধ্বংস না করে সংরক্ষিত রাখা)
    // =========================================================================
    val openDramaDirect: (String, Boolean) -> Unit = { rawSlug, forceShorts ->
        val cleanSlug = rawSlug
            .substringBefore("###subTab=")
            .substringBefore("###category=")
            .trim()
        val sourceSubTab = if (rawSlug.contains("###subTab=")) rawSlug.substringAfter("###subTab=").substringBefore("###category=") else null

        if (sourceSubTab != null) {
            HomeNavHelper.activeSubTab = sourceSubTab
        }

        if (cleanSlug.isBlank() || cleanSlug.equals("404", ignoreCase = true) || cleanSlug.equals("not-found", ignoreCase = true)) {
            navigateTo(Screen.NotFound("ড্রামা বা কনটেন্টটি খুঁজে পাওয়া যায়নি!"), BottomNavTab.HOME)
        } else {
            val home = viewModel.homeUiState.value
            val allDramas = home.popularDramas + home.recentlyAdded + home.shortsContent +
                    home.trendingDramas + home.banglaDubbed + home.hindiDubbed + home.dramaSeriesContent
            val targetDrama = allDramas.find { it.slug == cleanSlug || it.id == cleanSlug }

            val isShorts = forceShorts || targetDrama?.isShorts == true || cleanSlug.contains("shorts", ignoreCase = true)
            if (isShorts) {
                navigateTo(Screen.ShortsPlayer(cleanSlug, sourceSubTab), BottomNavTab.SERIES)
            } else {
                // যে ট্যাবে ছিল সেই ট্যাব অক্ষুণ্ণ রেখে প্লেয়ার ওপেন হবে
                navigateTo(Screen.Player(cleanSlug), selectedTab)
            }
        }
    }

    val updateState by viewModel.updateUiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) WelcomeNotificationHelper.sendWelcomeNotification(context)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                WelcomeNotificationHelper.sendWelcomeNotification(context)
            }
        }
        viewModel.loadRemoteAdsConfig(context)
    }

    val numericUserId = remember(authState.userProfile) {
        authState.userProfile?.id?.filter { it.isDigit() }?.toIntOrNull()
    }

    LaunchedEffect(currentScreen) {
        when (val screen = currentScreen) {
            is Screen.Player -> {
                AppAnalyticsTracker.trackScreen(
                    context = context,
                    screenName = "Watching: ${screen.slug}",
                    userId = numericUserId,
                    postTitle = "",
                    postSlug = screen.slug
                )
            }
            is Screen.ShortsPlayer -> {
                AppAnalyticsTracker.trackScreen(
                    context = context,
                    screenName = "Watching Short: ${screen.slug}",
                    userId = numericUserId,
                    postTitle = "",
                    postSlug = screen.slug
                )
            }
            else -> {
                val screenLabel = when (screen) {
                    is Screen.Home -> "Home: ${screen.category}"
                    is Screen.Vip -> "VIP Pricing Screen"
                    is Screen.Watchlist -> "My Watchlist Screen"
                    is Screen.Profile -> "Profile Screen"
                    is Screen.Downloads -> "Downloads Screen"
                    is Screen.Search -> "Search Screen"
                    is Screen.CommunityChat -> "Community Live Chat"
                    is Screen.LocalGallery -> "Local Media Gallery"
                    is Screen.LocalPlayer -> "Playing Local: ${screen.videoItem.title}"
                    is Screen.LocalAudioPlayer -> "Playing Audio: ${screen.audioItem.title}"
                    is Screen.NotFound -> "404 Not Found Screen"
                    else -> null
                }
                if (screenLabel != null) {
                    AppAnalyticsTracker.trackScreen(context, screenLabel, numericUserId)
                }
            }
        }
    }

    BackHandler(enabled = navigationBackStack.isNotEmpty() || currentScreen !is Screen.Home || selectedTab != BottomNavTab.HOME) {
        handleBackNavigation()
    }

    var isBottomBarVisible by remember { mutableStateOf(true) }

    val shouldHideBottomNav = !isBottomBarVisible || currentScreen is Screen.Player ||
            currentScreen is Screen.ShortsPlayer ||
            currentScreen is Screen.LocalPlayer ||
            currentScreen is Screen.LocalAudioPlayer ||
            currentScreen is Screen.Search ||
            currentScreen is Screen.CommunityChat ||
            currentScreen is Screen.NotFound ||
            currentScreen is Screen.LocalGallery

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize().background(BackgroundDark),
            bottomBar = {
                AnimatedVisibility(
                    visible = !shouldHideBottomNav,
                    enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(220)) + fadeIn(tween(180)),
                    exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(220)) + fadeOut(tween(180))
                ) {
                    PlayDramaFlixBottomNav(
                        selectedTab = selectedTab,
                        onTabSelected = { tab ->
                            if (selectedTab != tab) {
                                when (tab) {
                                    BottomNavTab.HOME -> {
                                        HomeNavHelper.activeCategory = "Home"
                                        navigateTo(Screen.Home(category = "Home"), tab)
                                    }
                                    BottomNavTab.SERIES -> {
                                        navigateTo(Screen.SeriesHub(), tab)
                                    }
                                    BottomNavTab.GALLERY -> navigateTo(Screen.LocalGallery, tab)
                                    BottomNavTab.DOWNLOADS -> navigateTo(Screen.Downloads, tab)
                                    BottomNavTab.ME -> navigateTo(Screen.Profile, tab)
                                }
                            }
                        }
                    )
                }
            }
        ) { _ ->
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240))) togetherWith
                            (fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)))
                },
                label = "screen_transition"
            ) { targetScreen ->
                Box(modifier = Modifier.fillMaxSize()) {
                    when (targetScreen) {
                        is Screen.SeriesHub -> {
                            com.example.ui.screens.series.SeriesHubScreen(
                                viewModel = viewModel,
                                initialTabIndex = targetScreen.initialTabIndex,
                                onNavigateToPlayer = { slug -> openDramaDirect(slug, false) }
                            )
                        }
                        is Screen.Home -> {
                            HomeScreen(
                                viewModel = viewModel,
                                initialCategory = targetScreen.category,
                                onNavigateToPlayer = { slug -> openDramaDirect(slug, false) },
                                onNavigateToVip = { navigateTo(Screen.Vip, null) },
                                onNavigateToSearch = { navigateTo(Screen.Search, null) },
                                onNavigateToChannel = { chSlug -> navigateTo(Screen.ChannelProfile(chSlug), null) },
                                onNavigateToShorts = { navigateTo(Screen.SeriesHub(initialTabIndex = 2), BottomNavTab.SERIES) },
                                onScrollDirectionChanged = { isScrollingDown -> isBottomBarVisible = !isScrollingDown }
                            )
                        }
                        is Screen.ShortsPlayer -> {
                            ShortsPlayerScreen(
                                slug = targetScreen.slug,
                                viewModel = viewModel,
                                onBackClick = { handleBackNavigation() },
                                onNavigateToVip = { navigateTo(Screen.Vip, null) }
                            )
                        }
                        is Screen.Player -> {
                            PlayerScreen(
                                slug = targetScreen.slug,
                                viewModel = viewModel,
                                onBackClick = { handleBackNavigation() },
                                onNavigateToVip = { navigateTo(Screen.Vip, null) },
                                onRelatedDramaClick = { newSlug -> openDramaDirect(newSlug, false) },
                                onNavigateToDownloads = { navigateTo(Screen.Downloads, BottomNavTab.DOWNLOADS) },
                                onNavigateToChannel = { chSlug -> navigateTo(Screen.ChannelProfile(chSlug), null) }
                            )
                        }
                        is Screen.Search -> {
                            SearchScreen(
                                viewModel = viewModel,
                                onNavigateToPlayer = { slug -> openDramaDirect(slug, false) }
                            )
                        }
                        is Screen.Vip -> {
                            VipScreen(
                                viewModel = viewModel,
                                onNavigateBack = { handleBackNavigation() },
                                onNavigateToProfile = { navigateTo(Screen.Profile, BottomNavTab.ME) }
                            )
                        }
                        is Screen.Watchlist -> {
                            WatchlistScreen(
                                viewModel = viewModel,
                                onNavigateToPlayer = { slug -> openDramaDirect(slug, false) }
                            )
                        }
                        is Screen.Profile -> {
                            ProfileScreen(
                                viewModel = viewModel,
                                onNavigateToVip = { navigateTo(Screen.Vip, null) },
                                onNavigateToWatchlist = { navigateTo(Screen.Watchlist, null) },
                                onNavigateToLocalGallery = { navigateTo(Screen.LocalGallery, BottomNavTab.GALLERY) },
                                onNavigateToCommunityChat = { navigateTo(Screen.CommunityChat, null) }
                            )
                        }
                        is Screen.LocalGallery -> {
                            LocalGalleryScreen(
                                onBackClick = { handleBackNavigation() },
                                onVideoClick = { mediaItem ->
                                    val isAudio = mediaItem.mimeType?.startsWith("audio") == true ||
                                            mediaItem.path.endsWith(".mp3", true) ||
                                            mediaItem.path.endsWith(".m4a", true) ||
                                            mediaItem.path.endsWith(".wav", true) ||
                                            mediaItem.path.endsWith(".aac", true) ||
                                            mediaItem.path.endsWith(".opus", true)

                                    if (isAudio) {
                                        coroutineScope.launch {
                                            val allAudio = withContext(Dispatchers.IO) {
                                                LocalMediaScanner.getAllAudioTracks(context)
                                            }
                                            LocalAudioPlayerManager.playTrack(context, mediaItem, allAudio)
                                            navigateTo(Screen.LocalAudioPlayer(mediaItem, allAudio), null)
                                        }
                                    } else {
                                        navigateTo(Screen.LocalPlayer(mediaItem), null)
                                    }
                                },
                                onNavigateToHome = {
                                    HomeNavHelper.activeCategory = "Home"
                                    navigateTo(Screen.Home(category = "Home"), BottomNavTab.HOME)
                                },
                                onNavigateToShorts = {
                                    HomeNavHelper.activeSubTab = null
                                    navigateTo(Screen.SeriesHub(initialTabIndex = 2), BottomNavTab.SERIES)
                                },
                                onNavigateToDownloads = {
                                    navigateTo(Screen.Downloads, BottomNavTab.DOWNLOADS)
                                },
                                onNavigateToProfile = {
                                    navigateTo(Screen.Profile, BottomNavTab.ME)
                                }
                            )
                        }
                        is Screen.LocalPlayer -> {
                            LocalPlayerScreen(
                                videoItem = targetScreen.videoItem,
                                onBackClick = { handleBackNavigation() }
                            )
                        }
                        is Screen.LocalAudioPlayer -> {
                            LocalAudioPlayerScreen(
                                initialAudio = targetScreen.audioItem,
                                playlist = targetScreen.playlist.ifEmpty { LocalAudioPlayerManager.playlist.value },
                                onBackClick = { handleBackNavigation() }
                            )
                        }
                        is Screen.Downloads -> {
                            DownloadsScreen(
                                onBackClick = { handleBackNavigation() },
                                onPlayDownloadedVideo = { localVideoItem ->
                                    navigateTo(Screen.LocalPlayer(localVideoItem), null)
                                }
                            )
                        }
                        is Screen.ChannelProfile -> {
                            com.example.ui.screens.channel.ChannelProfileScreen(
                                channelSlugOrId = targetScreen.channelSlugOrId,
                                viewModel = viewModel,
                                onBackClick = { handleBackNavigation() },
                                onSeriesClick = { slug -> openDramaDirect(slug, false) },
                                onRequireLogin = { viewModel.showAuthDialog(true) }
                            )
                        }
                        is Screen.CommunityChat -> {
                            CommunityChatScreen(
                                viewModel = viewModel,
                                onBackClick = { handleBackNavigation() }
                            )
                        }
                        is Screen.NotFound -> {
                            NotFoundScreen(
                                onNavigateHome = {
                                    navigationBackStack.clear()
                                    currentScreen = Screen.Home()
                                    selectedTab = BottomNavTab.HOME
                                },
                                onNavigateSearch = {
                                    navigateTo(Screen.Search, null)
                                },
                                onBackClick = { handleBackNavigation() },
                                customMessage = targetScreen.message
                            )
                        }
                    }
                }
            }
        }

        val shouldHideFloatingAudio = currentScreen is Screen.LocalAudioPlayer ||
                currentScreen is Screen.LocalPlayer ||
                currentScreen is Screen.Player ||
                currentScreen is Screen.ShortsPlayer

        if (!shouldHideFloatingAudio) {
            GlobalFloatingAudioWidget(
                onOpenFullPlayer = { track ->
                    navigateTo(Screen.LocalAudioPlayer(track, LocalAudioPlayerManager.playlist.value), null)
                },
                hasBottomNav = !shouldHideBottomNav,
                modifier = Modifier.fillMaxSize()
            )
        }

        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        val shouldHideFloatingChat = (currentScreen is Screen.Player && isLandscape) ||
                currentScreen is Screen.ShortsPlayer ||
                currentScreen is Screen.CommunityChat ||
                currentScreen is Screen.LocalGallery ||
                currentScreen is Screen.LocalPlayer ||
                currentScreen is Screen.LocalAudioPlayer ||
                currentScreen is Screen.NotFound

        if (!shouldHideFloatingChat) {
            FloatingCommunityChatWidget(
                currentUserId = authState.userProfile?.id ?: "guest",
                currentUserName = authState.userProfile?.displayName ?: "User",
                currentUserEmail = authState.userProfile?.email,
                currentUserAvatar = authState.userProfile?.avatar,
                isVip = isVip,
                hasBottomNav = !shouldHideBottomNav,
                onOpenFullScreenChat = { navigateTo(Screen.CommunityChat, null) },
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }

        if (!shouldHideBottomNav && currentScreen !is Screen.Player && currentScreen !is Screen.LocalGallery) {
            SocialBarAdOverlay(
                isVip = isVip,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 50.dp)
            )
        }
    }

    if (authState.showAuthDialog) {
        AuthBottomSheetDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showAuthDialog(false) }
        )
    }

    if (updateState.showDialog && updateState.updateInfo != null) {
        UpdateDialog(
            updateInfo = updateState.updateInfo!!,
            onDismiss = { viewModel.dismissUpdateDialog() }
        )
    }
}
