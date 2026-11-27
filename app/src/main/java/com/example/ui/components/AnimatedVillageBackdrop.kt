package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.ToolTab

@Composable
fun AnimatedVillageBackdrop(
    selectedTab: ToolTab,
    peekBackground: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val infiniteTransition = rememberInfiniteTransition(label = "village_ambient")

    val ambientScale by infiniteTransition.animateFloat(
        initialValue = 1.07f,
        targetValue = 1.13f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_scale"
    )

    val ambientDriftY by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_drift_y"
    )

    val tabParallaxX by animateFloatAsState(
        targetValue = when (selectedTab) {
            ToolTab.PDF_TO_JPEG -> 18f
            ToolTab.JPEG_TO_PDF -> 6f
            ToolTab.COMPRESS -> -6f
            ToolTab.ORGANIZE -> -18f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "tab_parallax_x"
    )

    val scrimAlpha by animateFloatAsState(
        targetValue = if (peekBackground) 0.08f else if (isDark) 0.78f else 0.56f,
        animationSpec = tween(durationMillis = 320),
        label = "scrim_alpha"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.bg_village_illustration),
            contentDescription = stringResource(id = R.string.bg_illustration_desc),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = ambientScale
                    scaleY = ambientScale
                    translationX = tabParallaxX
                    translationY = ambientDriftY
                }
        )

        val topColor = if (isDark) {
            Color(0xFF1A1410).copy(alpha = scrimAlpha)
        } else {
            Color(0xFFFFFBF4).copy(alpha = scrimAlpha * 0.85f)
        }
        val midColor = if (isDark) {
            Color(0xFF1E1713).copy(alpha = scrimAlpha * 0.96f)
        } else {
            Color(0xFFFBF3E6).copy(alpha = scrimAlpha)
        }
        val bottomColor = if (isDark) {
            Color(0xFF15100D).copy(alpha = (scrimAlpha + 0.08f).coerceAtMost(0.92f))
        } else {
            Color(0xFFF7EBDC).copy(alpha = (scrimAlpha + 0.12f).coerceAtMost(0.84f))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(topColor, midColor, bottomColor)
                    )
                )
        )
    }
}
