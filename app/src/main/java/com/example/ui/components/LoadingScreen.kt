package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GalleryNight
import com.example.ui.theme.GalleryObsidian
import com.example.ui.theme.WarmBrassGold

@Composable
fun ClearLoadingScreen(
    statusMessage: String = "Preparing your Frame Studio...",
    subtitle: String = "Syncing frames, customizer finishes, coupons & wallet",
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "loading_pulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(GalleryNight, GalleryObsidian, Color(0xFF0A1220))
                )
            )
            .safeDrawingPadding()
            .padding(28.dp)
            .testTag("clear_loading_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.brand_logo_icon_1796965254207),
                contentDescription = stringResource(R.string.brand_full_title),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(168.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .alpha(glowAlpha)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.brand_full_title),
                style = MaterialTheme.typography.headlineLarge,
                color = WarmBrassGold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            CircularProgressIndicator(
                color = WarmBrassGold,
                trackColor = Color(0xFF233044),
                strokeWidth = 3.5.dp,
                modifier = Modifier.size(38.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = statusMessage,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF9FB0B5),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            LinearProgressIndicator(
                color = WarmBrassGold,
                trackColor = Color(0xFF1F2A3A),
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}
