@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.ui.screens.player.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.ChannelDto
import com.example.data.model.ContentItemDto
import com.example.ui.animations.RevealType
import com.example.ui.animations.aosReveal
import com.example.ui.theme.GoldVip
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

data class ReactionMeta(
    val key: String,
    val emoji: String
)

val quickReactionsList = listOf(
    ReactionMeta("heart", "❤️"),
    ReactionMeta("like", "👍"),
    ReactionMeta("dislike", "👎"),
    ReactionMeta("fire", "🔥"),
    ReactionMeta("love_face", "🥰"),
    ReactionMeta("clap", "👏"),
    ReactionMeta("laugh", "😁"),
    ReactionMeta("star_eyes", "🤩"),
    ReactionMeta("party", "🎉"),
    ReactionMeta("hundred", "💯")
)

val fullPickerReactionsList = listOf(
    ReactionMeta("heart", "❤️"), ReactionMeta("like", "👍"), ReactionMeta("dislike", "👎"),
    ReactionMeta("fire", "🔥"), ReactionMeta("love_face", "🥰"), ReactionMeta("clap", "👏"),
    ReactionMeta("laugh", "😁"), ReactionMeta("thinking", "🤔"), ReactionMeta("mind_blown", "🤯"),
    ReactionMeta("scream", "😱"), ReactionMeta("swearing", "🤬"), ReactionMeta("cry_sad", "😢"),
    ReactionMeta("party", "🎉"), ReactionMeta("star_eyes", "🤩"), ReactionMeta("vomit", "🤮"),
    ReactionMeta("poop", "💩"), ReactionMeta("pray", "🙏"), ReactionMeta("ok_hand", "👌"),
    ReactionMeta("dove", "🕊️"), ReactionMeta("clown", "🤡"), ReactionMeta("yawn", "🥱"),
    ReactionMeta("smirk", "😏"), ReactionMeta("heart_eyes", "😍"), ReactionMeta("whale", "🐳"),
    ReactionMeta("heart_fire", "❤️‍🔥"), ReactionMeta("moon", "🌚"), ReactionMeta("hotdog", "🌭"),
    ReactionMeta("hundred", "💯"), ReactionMeta("rofl", "🤣"), ReactionMeta("lightning", "⚡"),
    ReactionMeta("banana", "🍌"), ReactionMeta("trophy", "🏆"), ReactionMeta("broken_heart", "💔"),
    ReactionMeta("raised_eyebrow", "🤨"), ReactionMeta("neutral", "😐"), ReactionMeta("strawberry", "🍓"),
    ReactionMeta("champagne", "🍾"), ReactionMeta("kiss", "💋"), ReactionMeta("middle_finger", "🖕"),
    ReactionMeta("devil", "😈"), ReactionMeta("sleepy", "😴"), ReactionMeta("cry", "😭"),
    ReactionMeta("nerd", "🤓"), ReactionMeta("ghost", "👻"), ReactionMeta("developer", "👩‍💻"),
    ReactionMeta("eyes", "👀"), ReactionMeta("pumpkin", "🎃"), ReactionMeta("see_no_evil", "🙈"),
    ReactionMeta("angel", "😇"), ReactionMeta("fearful", "😨"), ReactionMeta("handshake", "🤝"),
    ReactionMeta("writing", "✍️"), ReactionMeta("hug", "🤗"), ReactionMeta("salute", "🫡"),
    ReactionMeta("santa", "🎅"), ReactionMeta("tree", "🎄"), ReactionMeta("snowman", "☃️"),
    ReactionMeta("nails", "💅"), ReactionMeta("zany", "🤪"), ReactionMeta("moyai", "🗿"),
    ReactionMeta("cool", "🆒"), ReactionMeta("cupid", "💘"), ReactionMeta("hear_no_evil", "🙉"),
    ReactionMeta("unicorn", "🦄")
)

fun getEmojiSymbolForKey(key: String): String {
    return fullPickerReactionsList.find { it.key.equals(key, ignoreCase = true) }?.emoji
        ?: when (key.lowercase()) {
            "heart" -> "❤️"
            "like" -> "👍"
            "dislike" -> "👎"
            "fire" -> "🔥"
            "love_face" -> "🥰"
            "clap" -> "👏"
            "laugh" -> "😁"
            "hundred" -> "💯"
            "star_eyes" -> "🤩"
            else -> key
        }
}

private val TelegramDarkMenuBg = Color(0xFF232D3B)
private val TelegramMenuBorder = Color(0xFF323F52)
private val TelegramMenuText = Color(0xFFE4ECF5)

@Composable
fun EpisodePrevNavButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tintColor = if (enabled) Color(0xFF9E9E9E) else Color(0xFF555555)

    Column(
        modifier = modifier
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(width = 22.dp, height = 18.dp)) {
            val strokeW = 1.9.dp.toPx()
            val w = size.width
            val h = size.height

            drawLine(
                color = tintColor,
                start = Offset(x = w * 0.16f, y = h * 0.12f),
                end = Offset(x = w * 0.16f, y = h * 0.88f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )

            val trianglePath = Path().apply {
                moveTo(w * 0.88f, h * 0.15f)
                lineTo(w * 0.36f, h * 0.50f)
                lineTo(w * 0.88f, h * 0.85f)
                close()
            }
            drawPath(
                path = trianglePath,
                color = tintColor,
                style = Stroke(
                    width = strokeW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = "Prev",
            color = tintColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun EpisodeNextNavButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tintColor = if (enabled) Color.White else Color(0xFF666666)

    Column(
        modifier = modifier
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(width = 22.dp, height = 18.dp)) {
            val strokeW = 1.9.dp.toPx()
            val w = size.width
            val h = size.height

            val trianglePath = Path().apply {
                moveTo(w * 0.12f, h * 0.15f)
                lineTo(w * 0.64f, h * 0.50f)
                lineTo(w * 0.12f, h * 0.85f)
                close()
            }
            drawPath(
                path = trianglePath,
                color = tintColor,
                style = Stroke(
                    width = strokeW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            drawLine(
                color = tintColor,
                start = Offset(x = w * 0.84f, y = h * 0.12f),
                end = Offset(x = w * 0.84f, y = h * 0.88f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = "Next",
            color = tintColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// =========================================================================
// 🎬 মূল হেডার সেকশন (২ নম্বর ছবির নিচে টানলে মাখনের মতো ফুলস্ক্রিন জেসচার সহ)
// =========================================================================

@Composable
fun PlayerHeaderSection(
    content: ContentItemDto,
    shortTitle: String,
    viewsCount: Long,
    likesCount: Long,
    isLiked: Boolean,
    isInWatchlist: Boolean,
    isDescriptionExpanded: Boolean,
    myReaction: String? = null,
    reactions: Map<String, Int> = emptyMap(),
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onToggleDescription: () -> Unit,
    onLikeClick: () -> Unit,
    onWatchlistClick: () -> Unit,
    onToggleReaction: (String) -> Unit = {},
    onReplyClick: () -> Unit = {},
    onForwardClick: () -> Unit = {},
    onSwipeDownFullscreen: () -> Unit = {},
    isChannelSubscribed: Boolean = false,
    channelSubscribersCount: Int = content.channelSubscribersCount,
    onChannelClick: (String) -> Unit = {},
    onSubscribeClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showContextMenu by remember { mutableStateOf(false) }
    var isShowingFullEmojiPickerInPopup by remember { mutableStateOf(false) }
    var isDismissingPopup by remember { mutableStateOf(false) }

    var isReactionProcessingLocked by remember { mutableStateOf(false) }

    val popupScale = remember { Animatable(0.35f) }
    val popupAlpha = remember { Animatable(0f) }

    fun dismissPopupSmoothly(onDone: () -> Unit = {}) {
        if (isDismissingPopup) return
        isDismissingPopup = true
        coroutineScope.launch {
            launch {
                popupScale.animateTo(
                    targetValue = 0.65f,
                    animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)
                )
            }
            launch {
                popupAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 130, easing = FastOutLinearInEasing)
                )
            }
            delay(155)
            showContextMenu = false
            isShowingFullEmojiPickerInPopup = false
            isDismissingPopup = false
            onDone()
        }
    }

    fun openPopupSmoothly() {
        if (showContextMenu && !isDismissingPopup) {
            dismissPopupSmoothly()
        } else {
            isDismissingPopup = false
            isShowingFullEmojiPickerInPopup = false
            showContextMenu = true
        }
    }

    LaunchedEffect(showContextMenu) {
        if (showContextMenu) {
            popupScale.snapTo(0.35f)
            popupAlpha.snapTo(0f)
            launch {
                popupAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 220, easing = LinearOutSlowInEasing)
                )
            }
            launch {
                popupScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.75f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    val activeOtherReactions = remember(reactions) {
        reactions.filter { it.key.lowercase() != "heart" && it.value > 0 }
    }

    var animatingReactionKey by remember { mutableStateOf<String?>(null) }
    val reactionAnimScale = remember { Animatable(1f) }

    fun triggerSingleReaction(key: String) {
        if (isReactionProcessingLocked) return
        isReactionProcessingLocked = true

        coroutineScope.launch {
            animatingReactionKey = key.lowercase()
            reactionAnimScale.snapTo(0.6f)
            reactionAnimScale.animateTo(
                targetValue = 1.35f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
            delay(120)
            reactionAnimScale.animateTo(1f, tween(130))
            animatingReactionKey = null
            delay(250)
            isReactionProcessingLocked = false
        }

        if (key.equals("heart", ignoreCase = true)) {
            onLikeClick()
        } else {
            onToggleReaction(key)
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // =========================================================================
        // 🚀 ২ নম্বর ছবির চিহ্নিত সম্পূর্ণ এরিয়া জুড়ে নিচে টান দিলে মাখনের মতো ফুলস্ক্রিন
        // =========================================================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp)
                .pointerInput(Unit) {
                    var totalDragDown = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDragDown = 0f },
                        onDragEnd = {
                            if (totalDragDown > 35f) {
                                onSwipeDownFullscreen()
                            }
                            totalDragDown = 0f
                        },
                        onDragCancel = { totalDragDown = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            if (dragAmount > 0 || totalDragDown > 0) {
                                totalDragDown += dragAmount
                                if (totalDragDown > 18f) {
                                    change.consume()
                                }
                            }
                        }
                    )
                }
        ) {
            // ১. টাইটেল ও ডানপাশের Prev/Next এরিয়া
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = shortTitle,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = content.releaseYear.ifBlank { "2026" },
                            color = Color(0xFF8E95A5),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text("•", color = Color(0xFF4C5466), fontSize = 11.sp)
                        Icon(Icons.Default.Star, contentDescription = null, tint = GoldVip, modifier = Modifier.size(12.dp))
                        Text(
                            text = if (content.rating > 0) String.format(Locale.US, "%.1f", content.rating) else "8.5",
                            color = GoldVip,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("•", color = Color(0xFF4C5466), fontSize = 11.sp)
                        Text(
                            text = if (isDescriptionExpanded) "less" else "...more",
                            color = TealAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onToggleDescription() }
                        )
                    }
                }

                // ডানপাশের Prev ও Next বাটন এবং প্রতিক্রিয়া এরিয়া
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EpisodePrevNavButton(
                            onClick = onPreviousClick
                        )

                        EpisodeNextNavButton(
                            onClick = onNextClick
                        )
                    }

                    Box(
                        modifier = Modifier
                            .widthIn(min = 180.dp)
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                openPopupSmoothly()
                            }
                            .padding(top = 2.dp, bottom = 2.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (activeOtherReactions.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    activeOtherReactions.toList().take(3).forEach { (key, count) ->
                                        val emojiChar = getEmojiSymbolForKey(key)
                                        val isThisEmojiAnimating = animatingReactionKey.equals(key, ignoreCase = true)
                                        val currentScale = if (isThisEmojiAnimating) reactionAnimScale.value else 1f

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.scale(currentScale)
                                        ) {
                                            Text(text = emojiChar, fontSize = 12.sp)
                                            Text(
                                                text = count.toString(),
                                                color = Color(0xFFCBD0DB),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            val isHeartAnimating = animatingReactionKey.equals("heart", ignoreCase = true)
                            val heartScale = if (isHeartAnimating) reactionAnimScale.value else 1f

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.scale(heartScale)
                            ) {
                                Icon(
                                    imageVector = if (isLiked || myReaction?.equals("heart", true) == true) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Like",
                                    tint = if (isLiked || myReaction?.equals("heart", true) == true) Color(0xFFFF2A4B) else Color(0xFFADB3C2),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = formatCount(likesCount),
                                    color = if (isLiked || myReaction?.equals("heart", true) == true) Color(0xFFFF2A4B) else Color(0xFFCBD0DB),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = "Views",
                                    tint = Color(0xFF8E95A5),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = formatCount(viewsCount),
                                    color = Color(0xFFCBD0DB),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // 📺 YouTube-Style Channel Strip (Logo, Name, Verified, Subscribers, Subscribe)
            // =========================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .aosReveal(RevealType.FADE_UP, index = 1),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onChannelClick(content.channelSlug) }
                        .padding(vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A2234))
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(content.effectiveChannelLogo)
                                .crossfade(true)
                                .build(),
                            contentDescription = content.channelName,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = content.channelName,
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (content.isChannelVerified) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Verified",
                                    tint = TealAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        Text(
                            text = "${ChannelDto.formatMetricCount(channelSubscribersCount.toLong())} subscribers • ${content.uploadDateDisplay}",
                            color = Color(0xFF8E95A5),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isChannelSubscribed) Color(0xFF222B3D) else Color.White,
                    border = if (isChannelSubscribed) BorderStroke(0.8.dp, Color(0xFF334155)) else null,
                    modifier = Modifier
                        .height(32.dp)
                        .clickable { onSubscribeClick() }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isChannelSubscribed) "Subscribed" else "Subscribe",
                            color = if (isChannelSubscribed) Color.White else Color.Black,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ডেসক্রিপশন ড্রপডাউন
            if (isDescriptionExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = content.description?.takeIf { it.isNotBlank() } ?: content.synopsis,
                        color = Color(0xFFCCD0DB),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        // =========================================================================
        // 🌟 টেলিগ্রাম স্টাইল রিয়্যাকশন পপআপ
        // =========================================================================
        if (showContextMenu) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(x = (-12).dp.value.toInt(), y = 64.dp.value.toInt()),
                onDismissRequest = { dismissPopupSmoothly() },
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true
                )
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = popupScale.value
                            scaleY = popupScale.value
                            alpha = popupAlpha.value
                            transformOrigin = TransformOrigin(pivotFractionX = 0.92f, pivotFractionY = 0.05f)
                        }
                ) {
                    AnimatedContent(
                        targetState = isShowingFullEmojiPickerInPopup,
                        transitionSpec = {
                            if (targetState) {
                                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it / 3 } + fadeOut(tween(150)))
                            } else {
                                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 3 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(150)))
                            }
                        },
                        label = "TelegramCardSwitch"
                    ) { isFullEmojiMode ->
                        if (!isFullEmojiMode) {
                            Column(
                                modifier = Modifier.width(260.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(26.dp),
                                    color = TelegramDarkMenuBg,
                                    border = BorderStroke(0.8.dp, TelegramMenuBorder),
                                    shadowElevation = 14.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            quickReactionsList.forEach { item ->
                                                Text(
                                                    text = item.emoji,
                                                    fontSize = 20.sp,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            triggerSingleReaction(item.key)
                                                            dismissPopupSmoothly()
                                                        }
                                                        .padding(3.dp)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF333E50))
                                                .clickable { isShowingFullEmojiPickerInPopup = true },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = "More Emojis",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Canvas(
                                    modifier = Modifier
                                        .size(18.dp, 8.dp)
                                        .padding(end = 24.dp)
                                ) {
                                    val path = Path().apply {
                                        moveTo(0f, 0f)
                                        lineTo(size.width, 0f)
                                        lineTo(size.width / 2f, size.height)
                                        close()
                                    }
                                    drawPath(path = path, color = TelegramDarkMenuBg)
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = TelegramDarkMenuBg,
                                    border = BorderStroke(0.8.dp, TelegramMenuBorder),
                                    shadowElevation = 18.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                        TelegramContextMenuItem(
                                            icon = Icons.AutoMirrored.Filled.Reply,
                                            label = "Reply",
                                            onClick = {
                                                dismissPopupSmoothly { onReplyClick() }
                                            }
                                        )

                                        HorizontalDivider(color = TelegramMenuBorder.copy(alpha = 0.5f), thickness = 0.6.dp)

                                        TelegramContextMenuItem(
                                            icon = Icons.Default.Link,
                                            label = "Copy Link",
                                            onClick = {
                                                dismissPopupSmoothly {
                                                    val shareUrl = "https://playdramaflix.com/watch/${content.slug}"
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    clipboard.setPrimaryClip(ClipData.newPlainText("Drama Link", shareUrl))
                                                    Toast.makeText(context, "Link copied to clipboard!", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        )

                                        HorizontalDivider(color = TelegramMenuBorder.copy(alpha = 0.5f), thickness = 0.6.dp)

                                        TelegramContextMenuItem(
                                            icon = if (isInWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            label = if (isInWatchlist) "Added to Favorite" else "Favorite",
                                            iconColor = if (isInWatchlist) Color(0xFFFFB300) else Color.White,
                                            onClick = {
                                                dismissPopupSmoothly {
                                                    onWatchlistClick()
                                                    Toast.makeText(
                                                        context,
                                                        if (isInWatchlist) "Removed from favorites" else "Added to favorites! ⭐",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        )

                                        HorizontalDivider(color = TelegramMenuBorder.copy(alpha = 0.5f), thickness = 0.6.dp)

                                        TelegramContextMenuItem(
                                            icon = Icons.AutoMirrored.Filled.Forward,
                                            label = "Forward",
                                            onClick = {
                                                dismissPopupSmoothly {
                                                    onForwardClick()
                                                    try {
                                                        val shareUrl = "https://playdramaflix.com/watch/${content.slug}"
                                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_TEXT, "Watch ${content.displayName} on PlayDramaFlix: $shareUrl")
                                                        }
                                                        context.startActivity(Intent.createChooser(shareIntent, "Forward Drama"))
                                                    } catch (_: Exception) {}
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = TelegramDarkMenuBg,
                                border = BorderStroke(0.8.dp, TelegramMenuBorder),
                                shadowElevation = 18.dp,
                                modifier = Modifier
                                    .width(280.dp)
                                    .wrapContentHeight()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF2C394B))
                                                    .clickable { isShowingFullEmojiPickerInPopup = false },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = "Back",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }

                                            Text(
                                                text = "Reactions",
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Close",
                                            tint = Color(0xFF8E95A5),
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .clickable { dismissPopupSmoothly() }
                                        )
                                    }

                                    HorizontalDivider(color = TelegramMenuBorder, thickness = 0.6.dp)

                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(8),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 240.dp)
                                    ) {
                                        items(fullPickerReactionsList) { item ->
                                            Box(
                                                modifier = Modifier
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        triggerSingleReaction(item.key)
                                                        dismissPopupSmoothly()
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(text = item.emoji, fontSize = 20.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelegramContextMenuItem(
    icon: ImageVector,
    label: String,
    iconColor: Color = Color.White,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = TelegramMenuText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun formatCount(count: Long): String {
    return when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
        count > 0 -> "$count"
        else -> "0"
    }
}
