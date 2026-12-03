package com.example.ui.animations

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class RevealType {
    FADE_UP,
    FADE_DOWN,
    FADE_LEFT,
    FADE_RIGHT,
    ZOOM_IN,
    ZOOM_OUT,
    FLIP_UP,
    BLUR_REVEAL
}

/**
 * 🎬 Native Compose AOS Motion Modifier
 * Staggered delay, 60fps GPU layer, zero recomposition overhead
 */
fun Modifier.aosReveal(
    revealType: RevealType = RevealType.FADE_UP,
    index: Int = 0,
    delayStepMs: Int = 45,
    baseDurationMs: Int = 420
): Modifier = composed {
    var isTriggered by remember { mutableStateOf(false) }
    val totalDelay = remember(index) { (index % 10) * delayStepMs }

    LaunchedEffect(Unit) {
        if (totalDelay > 0) delay(totalDelay.toLong())
        isTriggered = true
    }

    val animProgress by animateFloatAsState(
        targetValue = if (isTriggered) 1f else 0f,
        animationSpec = tween(
            durationMillis = baseDurationMs,
            easing = FastOutSlowInEasing
        ),
        label = "aos_progress"
    )

    this.graphicsLayer {
        alpha = animProgress.coerceIn(0f, 1f)

        when (revealType) {
            RevealType.FADE_UP -> {
                translationY = (1f - animProgress) * 48.dp.toPx()
            }
            RevealType.FADE_DOWN -> {
                translationY = -(1f - animProgress) * 48.dp.toPx()
            }
            RevealType.FADE_LEFT -> {
                translationX = (1f - animProgress) * 48.dp.toPx()
            }
            RevealType.FADE_RIGHT -> {
                translationX = -(1f - animProgress) * 48.dp.toPx()
            }
            RevealType.ZOOM_IN -> {
                val sc = 0.82f + (0.18f * animProgress)
                scaleX = sc
                scaleY = sc
            }
            RevealType.ZOOM_OUT -> {
                val sc = 1.15f - (0.15f * animProgress)
                scaleX = sc
                scaleY = sc
            }
            RevealType.FLIP_UP -> {
                rotationX = (1f - animProgress) * 35f
                translationY = (1f - animProgress) * 32.dp.toPx()
            }
            RevealType.BLUR_REVEAL -> {
                val sc = 0.94f + (0.06f * animProgress)
                scaleX = sc
                scaleY = sc
            }
        }
    }
}

/**
 * ✨ Shimmer Skeleton Loading Effect
 */
@Composable
fun rememberShimmerBrush(
    shimmerColors: List<Color> = listOf(
        Color(0xFF141926),
        Color(0xFF222B3E),
        Color(0xFF141926)
    )
): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer_transition")
    val translateAnim by transition.animateFloat(
        initialValue = -500f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim - 250f, translateAnim - 250f),
        end = Offset(translateAnim, translateAnim)
    )
}


fun Modifier.bounceClick(onClick: () -> Unit): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bounce_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

@Composable
fun YouTubeCardSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF10141F))
            .padding(bottom = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9.5f)
                .background(brush)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(brush)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.50f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(brush)
                )
            }
        }
    }
}

@Composable
fun HomeFeedSkeletonLoader(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 84.dp, start = 12.dp, end = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(brush)
        )
        YouTubeCardSkeleton()
        YouTubeCardSkeleton()
    }
}

@Composable
fun ChannelProfileSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .background(brush)
        )
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(brush)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .width(160.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .width(210.dp)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(brush)
                )
            }
        }
        YouTubeCardSkeleton(modifier = Modifier.padding(horizontal = 12.dp))
        YouTubeCardSkeleton(modifier = Modifier.padding(horizontal = 12.dp))
    }
}
