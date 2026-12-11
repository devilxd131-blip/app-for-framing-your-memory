package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.WarmBrassGold
import com.example.util.FormatUtils
import com.example.util.PhotoUtils

/**
 * Interactive 3D / 2D photo frame preview supporting moulding border thickness
 * (0.5 in to 2 in), carved/printed moulding designs, MDF/Particle backing context,
 * and Resin / Matte / Glossy / Sparkle lamination surface finishes.
 */
@Composable
fun Interactive3DFramePreview(
    frameColorHex: String,
    matColorHex: String,
    matPaddingDp: Int,
    aspectWidth: Float,
    aspectHeight: Float,
    photoUri: String?,
    materialName: String,
    sizeLabel: String,
    modifier: Modifier = Modifier,
    is3DView: Boolean = true,
    frameBorderDp: Int = 14,
    thicknessLabel: String = "1 in",
    frameDesign: String = "Classic Grain",
    boardType: String = "MDF Board",
    laminationType: String = "Matte Lamination"
) {
    val frameColor = remember(frameColorHex) { FormatUtils.parseColorHex(frameColorHex) }
    val matColor = remember(matColorHex) { FormatUtils.parseColorHex(matColorHex, Color(0xFFF5F2EA)) }
    val density = LocalDensity.current.density

    var hasInteracted by remember { mutableStateOf(false) }
    var targetRotY by remember { mutableFloatStateOf(0f) }
    var targetRotX by remember { mutableFloatStateOf(0f) }

    androidx.compose.runtime.LaunchedEffect(is3DView) {
        if (is3DView) {
            hasInteracted = false
            targetRotY = 0f
            targetRotX = 0f
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "idle_sway")
    val idleSwayY by infiniteTransition.animateFloat(
        initialValue = -11f,
        targetValue = 11f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway_y"
    )
    val sparklePulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle_pulse"
    )

    val animatedRotY by animateFloatAsState(
        targetValue = when {
            !is3DView -> 0f
            hasInteracted -> targetRotY
            else -> idleSwayY
        },
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.72f),
        label = "rot_y"
    )
    val animatedRotX by animateFloatAsState(
        targetValue = when {
            !is3DView -> 0f
            hasInteracted -> targetRotX
            else -> 4f
        },
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.72f),
        label = "rot_x"
    )

    val safeAspect = (aspectWidth / aspectHeight).coerceIn(0.45f, 1.6f)
    val borderThickness = frameBorderDp.coerceIn(6, 28).dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFEDF1EF), Color(0xFFD5DEDB))
                ),
                shape = MaterialTheme.shapes.large
            )
            .pointerInput(is3DView) {
                if (is3DView) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        hasInteracted = true
                        targetRotY = (targetRotY + dragAmount.x * 0.25f).coerceIn(-40f, 40f)
                        targetRotX = (targetRotX - dragAmount.y * 0.25f).coerceIn(-28f, 28f)
                    }
                }
            }
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 42.dp),
        contentAlignment = Alignment.Center
    ) {
        // 3D / 2D tilted frame body
        Box(
            modifier = Modifier
                .fillMaxHeight(0.95f)
                .aspectRatio(safeAspect, matchHeightConstraintsFirst = true)
                .graphicsLayer {
                    rotationY = animatedRotY
                    rotationX = animatedRotX
                    cameraDistance = 14f * density
                }
                .shadow(
                    elevation = if (is3DView) 24.dp else 10.dp,
                    shape = RoundedCornerShape(4.dp),
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.5f)
                )
                // Outer frame moulding with beveled gradient
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            frameColor.copy(alpha = 0.94f),
                            frameColor,
                            Color(
                                red = (frameColor.red * 0.68f).coerceIn(0f, 1f),
                                green = (frameColor.green * 0.68f).coerceIn(0f, 1f),
                                blue = (frameColor.blue * 0.68f).coerceIn(0f, 1f),
                                alpha = 1f
                            )
                        )
                    ),
                    shape = RoundedCornerShape(4.dp)
                )
                .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(4.dp))
        ) {
            // Frame Print & Design Canvas Overlay on Moulding
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rim = borderThickness.toPx()
                when {
                    frameDesign.contains("Fluted", ignoreCase = true) -> {
                        val grooveColor = Color.Black.copy(alpha = 0.22f)
                        val hiColor = Color.White.copy(alpha = 0.14f)
                        listOf(0.28f, 0.55f, 0.8f).forEach { frac ->
                            val inset = rim * frac
                            drawRect(
                                color = grooveColor,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2, size.height - inset * 2),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                            drawRect(
                                color = hiColor,
                                topLeft = Offset(inset + 1.5f, inset + 1.5f),
                                size = Size(size.width - (inset + 1.5f) * 2, size.height - (inset + 1.5f) * 2),
                                style = Stroke(width = 0.8.dp.toPx())
                            )
                        }
                    }
                    frameDesign.contains("Carved", ignoreCase = true) -> {
                        val ornament = WarmBrassGold.copy(alpha = 0.65f)
                        drawRect(
                            color = ornament,
                            topLeft = Offset(rim * 0.35f, rim * 0.35f),
                            size = Size(size.width - rim * 0.7f, size.height - rim * 0.7f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                        val c = rim * 0.85f
                        listOf(
                            Offset(c, c),
                            Offset(size.width - c, c),
                            Offset(c, size.height - c),
                            Offset(size.width - c, size.height - c)
                        ).forEach { pt ->
                            drawCircle(color = ornament, radius = (rim * 0.22f).coerceAtLeast(3f), center = pt)
                        }
                    }
                    frameDesign.contains("Gold Foil", ignoreCase = true) -> {
                        drawRect(
                            color = WarmBrassGold,
                            topLeft = Offset(rim - 2.dp.toPx(), rim - 2.dp.toPx()),
                            size = Size(size.width - (rim - 2.dp.toPx()) * 2, size.height - (rim - 2.dp.toPx()) * 2),
                            style = Stroke(width = 2.6.dp.toPx())
                        )
                    }
                    frameDesign.contains("Floral", ignoreCase = true) -> {
                        val floral = Color(0xFFF3E2BA).copy(alpha = 0.65f)
                        val step = 18.dp.toPx()
                        var x = rim * 0.5f
                        while (x < size.width - rim * 0.5f) {
                            drawCircle(floral, radius = 1.8.dp.toPx(), center = Offset(x, rim * 0.48f))
                            drawCircle(floral, radius = 1.8.dp.toPx(), center = Offset(x, size.height - rim * 0.48f))
                            x += step
                        }
                        var y = rim * 0.5f
                        while (y < size.height - rim * 0.5f) {
                            drawCircle(floral, radius = 1.8.dp.toPx(), center = Offset(rim * 0.48f, y))
                            drawCircle(floral, radius = 1.8.dp.toPx(), center = Offset(size.width - rim * 0.48f, y))
                            y += step
                        }
                    }
                    frameDesign.contains("Classic", ignoreCase = true) -> {
                        val grain = Color.Black.copy(alpha = 0.14f)
                        for (i in 1..4) {
                            val yTop = rim * (i / 5f)
                            drawLine(grain, Offset(0f, yTop), Offset(size.width, yTop), strokeWidth = 1f)
                            drawLine(grain, Offset(0f, size.height - yTop), Offset(size.width, size.height - yTop), strokeWidth = 1f)
                        }
                    }
                }
            }

            // Inner mat & photo window inside moulding thickness
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(borderThickness)
                    .background(matColor)
                    .border(1.dp, Color.Black.copy(alpha = 0.18f))
                    .padding(matPaddingDp.dp)
            ) {
                // Inner photo window
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFC9D3D0))
                        .border(0.75.dp, Color.Black.copy(alpha = 0.18f))
                ) {
                    if (!photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Customer photo preview inside frame",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = Color(0xFF536368),
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Tap below to upload\nyour memory",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF455459),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }

                    // Lamination Surface Finish Overlay
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        when {
                            laminationType.contains("Resin", ignoreCase = true) -> {
                                // Thick clear epoxy glaze + liquid specular shine
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.24f),
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.12f)
                                        )
                                    )
                                )
                                drawRect(
                                    color = Color.White.copy(alpha = 0.45f),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                            laminationType.contains("Matte", ignoreCase = true) -> {
                                // Velvety anti-glare diffused satin veil
                                drawRect(color = Color(0xFFF6F4EE).copy(alpha = 0.08f))
                            }
                            laminationType.contains("Sparkle", ignoreCase = true) -> {
                                val stars = listOf(
                                    0.18f to 0.22f,
                                    0.72f to 0.16f,
                                    0.44f to 0.48f,
                                    0.82f to 0.62f,
                                    0.26f to 0.78f,
                                    0.64f to 0.84f,
                                    0.35f to 0.30f,
                                    0.58f to 0.36f
                                )
                                stars.forEachIndexed { idx, (fx, fy) ->
                                    val cx = size.width * fx
                                    val cy = size.height * fy
                                    val r = if (idx % 2 == 0) 4.dp.toPx() else 2.6.dp.toPx()
                                    val alpha = if (idx % 2 == 0) sparklePulse else 1.2f - sparklePulse * 0.5f
                                    drawCircle(
                                        color = Color.White.copy(alpha = alpha.coerceIn(0.3f, 0.95f)),
                                        radius = r * 0.45f,
                                        center = Offset(cx, cy)
                                    )
                                    drawLine(
                                        color = Color(0xFFFFF4C2).copy(alpha = alpha.coerceIn(0.3f, 0.95f)),
                                        start = Offset(cx - r, cy),
                                        end = Offset(cx + r, cy),
                                        strokeWidth = 1.2.dp.toPx()
                                    )
                                    drawLine(
                                        color = Color(0xFFFFF4C2).copy(alpha = alpha.coerceIn(0.3f, 0.95f)),
                                        start = Offset(cx, cy - r),
                                        end = Offset(cx, cy + r),
                                        strokeWidth = 1.2.dp.toPx()
                                    )
                                }
                            }
                            else -> {
                                // Glossy Lamination diagonal high-clarity reflection
                                val sheen = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(size.width * 0.68f, 0f)
                                    lineTo(0f, size.height * 0.58f)
                                    close()
                                }
                                drawPath(
                                    path = sheen,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.28f),
                                            Color.White.copy(alpha = 0.0f)
                                        ),
                                        start = Offset.Zero,
                                        end = Offset(size.width * 0.52f, size.height * 0.52f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Spec pill overlay
        Surface(
            color = Color(0xFF0D1017).copy(alpha = 0.82f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(top = 8.dp)
        ) {
            val shortBoard = boardType.removeSuffix(" Board")
            val shortLam = laminationType.removeSuffix(" Lamination")
            Text(
                text = "$sizeLabel · $thicknessLabel · $materialName · $shortBoard · $shortLam",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun FrameCatalogArtwork(
    colorHex: String,
    sizeLabel: String,
    imageUrl: String?,
    modifier: Modifier = Modifier
) {
    if (!imageUrl.isNullOrBlank()) {
        AsyncImage(
            model = imageUrl,
            contentDescription = "Frame product preview",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
    } else {
        val frameColor = remember(colorHex) { FormatUtils.parseColorHex(colorHex) }
        val (w, h) = remember(sizeLabel) { FormatUtils.parseAspectRatio(sizeLabel) }
        val aspect = (w / h).coerceIn(0.6f, 1.3f)

        Box(
            modifier = modifier
                .clip(MaterialTheme.shapes.small)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFECEFED), Color(0xFFDDE3E1))
                    )
                )
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                    .shadow(8.dp, RoundedCornerShape(3.dp))
                    .background(frameColor, RoundedCornerShape(3.dp))
                    .border(0.75.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
                    .padding(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF6F3EB))
                        .padding(7.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(color = Color(0xFFE9E2D0))
                        drawCircle(
                            color = Color(0xFFF5B335),
                            radius = size.minDimension * 0.16f,
                            center = Offset(size.width * 0.68f, size.height * 0.28f)
                        )
                        val hillBack = Path().apply {
                            moveTo(0f, size.height)
                            lineTo(0f, size.height * 0.66f)
                            lineTo(size.width * 0.38f, size.height * 0.42f)
                            lineTo(size.width * 0.72f, size.height * 0.62f)
                            lineTo(size.width, size.height * 0.48f)
                            lineTo(size.width, size.height)
                            close()
                        }
                        drawPath(hillBack, color = Color(0xFF1B6FA8).copy(alpha = 0.78f))
                        val hillFront = Path().apply {
                            moveTo(0f, size.height)
                            lineTo(0f, size.height * 0.78f)
                            lineTo(size.width * 0.55f, size.height * 0.58f)
                            lineTo(size.width, size.height * 0.76f)
                            lineTo(size.width, size.height)
                            close()
                        }
                        drawPath(hillFront, color = Color(0xFF163D5C))
                    }
                }
            }
        }
    }
}

@Composable
fun FramedBase64Thumbnail(
    base64: String,
    frameColorHex: String,
    modifier: Modifier = Modifier
) {
    val frameColor = remember(frameColorHex) { FormatUtils.parseColorHex(frameColorHex) }
    val bitmap: Bitmap? = remember(base64) { PhotoUtils.decodeBase64Bitmap(base64) }

    Box(
        modifier = modifier
            .background(frameColor, RoundedCornerShape(6.dp))
            .padding(4.dp)
            .background(Color(0xFFF5F2EA), RoundedCornerShape(2.dp))
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Customer framed photo thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFD5DBDA))
            )
        }
    }
}
