package com.example.ui.components

import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 🎨 Subtle Cinematic Ambient Blurred Background
 * Deep cinema dark base (#080A0F) + very subtle soft blur + flicker-free Palette glow
 */
@Composable
fun DynamicAmbientBackground(
    imageUrl: String?,
    fallbackColor: Color = Color(0xFF080A0F),
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val baseDark = Color(0xFF080A0F)
    var accentGlowColor by remember { mutableStateOf(Color(0xFF00C9A7).copy(alpha = 0.14f)) }
    var topTintColor by remember { mutableStateOf(fallbackColor) }

    LaunchedEffect(imageUrl) {
        if (!imageUrl.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                try {
                    val loader = ImageLoader(context)
                    val req = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .allowHardware(false)
                        .size(120, 120)
                        .build()
                    val result = loader.execute(req)
                    if (result is SuccessResult) {
                        val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                        if (bitmap != null && !bitmap.isRecycled) {
                            val palette = Palette.from(bitmap).generate()
                            val vibRgb = palette.getVibrantColor(
                                palette.getMutedColor(0xFF00C9A7.toInt())
                            )
                            val darkRgb = palette.getDarkMutedColor(0xFF0D131F.toInt())
                            withContext(Dispatchers.Main) {
                                accentGlowColor = Color(vibRgb).copy(alpha = 0.15f)
                                topTintColor = Color(darkRgb).copy(alpha = 0.45f)
                            }
                        }
                    }
                } catch (_: Exception) {}
            }
        } else {
            accentGlowColor = Color(0xFF00C9A7).copy(alpha = 0.10f)
            topTintColor = baseDark
        }
    }

    val animTopTint by animateColorAsState(
        targetValue = topTintColor,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "ambient_top"
    )
    val animGlow by animateColorAsState(
        targetValue = accentGlowColor,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "ambient_glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseDark)
    ) {
        // হালকা ডাউনস্কেলড ব্লার লেয়ার (একদম বেশি নয়)
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(96, 96)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.14f)
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(38.dp)
                        } else {
                            Modifier
                        }
                    )
            )
        }

        // ডার্ক স্ক্রিম + সফট গ্রেডিয়েন্ট যেন সব টেক্সট স্পষ্ট থাকে
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            animTopTint.copy(alpha = 0.40f),
                            baseDark.copy(alpha = 0.88f),
                            baseDark
                        )
                    )
                )
        )

        // সূক্ষ্ম অ্যাম্বিয়েন্ট গ্লো
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(animGlow, Color.Transparent),
                    center = Offset(size.width * 0.80f, size.height * 0.14f),
                    radius = size.width * 0.65f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(animGlow.copy(alpha = animGlow.alpha * 0.55f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.36f),
                    radius = size.width * 0.50f
                )
            )
        }

        content()
    }
}
