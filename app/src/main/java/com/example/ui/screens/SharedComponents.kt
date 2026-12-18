package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ConnectivityState
import com.example.core.NetworkStatus
import com.example.data.IslamicStaticCatalog
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBannerBg
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sin

private val asyncDrawableBitmapCache = LruCache<Long, ImageBitmap>(18)

private fun asyncDrawableCacheKey(@DrawableRes resId: Int, targetMaxDimPx: Int): Long =
    (resId.toLong() shl 32) or (targetMaxDimPx.toLong() and 0xFFFF_FFFFL)

private sealed interface AsyncBitmapState {
    data object Loading : AsyncBitmapState
    data class Loaded(val bitmap: ImageBitmap) : AsyncBitmapState
    data object FallbackToPainter : AsyncBitmapState
}

private fun decodeSampledDrawableBitmap(
    context: Context,
    @DrawableRes drawableRes: Int,
    reqMaxDimPx: Int
): ImageBitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, drawableRes, bounds)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var inSampleSize = 1
        val safeReq = reqMaxDimPx.coerceAtLeast(256)
        while ((rawW / inSampleSize) > safeReq * 2 || (rawH / inSampleSize) > safeReq * 2) {
            inSampleSize *= 2
        }
        val preferredConfig = if (bounds.outMimeType?.contains("png", ignoreCase = true) == true) {
            Bitmap.Config.ARGB_8888
        } else {
            Bitmap.Config.RGB_565
        }
        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            this.inPreferredConfig = preferredConfig
        }
        BitmapFactory.decodeResource(context.resources, drawableRes, decodeOpts)?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

@Composable
fun AsyncDrawableImage(
    @DrawableRes drawableRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    targetMaxDimPx: Int = 900,
    alignment: Alignment = Alignment.Center,
    alpha: Float = 1f
) {
    val context = LocalContext.current
    val key = asyncDrawableCacheKey(drawableRes, targetMaxDimPx)
    val cachedBitmap = remember(key) { asyncDrawableBitmapCache.get(key) }
    val state by produceState<AsyncBitmapState>(
        initialValue = if (cachedBitmap != null) AsyncBitmapState.Loaded(cachedBitmap) else AsyncBitmapState.Loading,
        key1 = key
    ) {
        if (cachedBitmap != null) {
            value = AsyncBitmapState.Loaded(cachedBitmap)
            return@produceState
        }
        val decoded = withContext(Dispatchers.IO) {
            decodeSampledDrawableBitmap(context, drawableRes, targetMaxDimPx)
        }
        if (decoded != null) {
            asyncDrawableBitmapCache.put(key, decoded)
            value = AsyncBitmapState.Loaded(decoded)
        } else {
            value = AsyncBitmapState.FallbackToPainter
        }
    }

    when (val current = state) {
        is AsyncBitmapState.Loaded -> {
            Image(
                bitmap = current.bitmap,
                contentDescription = contentDescription,
                contentScale = contentScale,
                alignment = alignment,
                alpha = alpha,
                modifier = modifier
            )
        }
        AsyncBitmapState.Loading -> {
            Box(modifier = modifier.background(EmeraldDeep.copy(alpha = 0.25f)))
        }
        AsyncBitmapState.FallbackToPainter -> {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                contentScale = contentScale,
                alignment = alignment,
                alpha = alpha,
                modifier = modifier
            )
        }
    }
}

@Composable
fun NatureBackdrop(
    @DrawableRes drawableRes: Int,
    modifier: Modifier = Modifier
) {
    AsyncDrawableImage(
        drawableRes = drawableRes,
        contentDescription = "خلفية تعبّر عن أجواء القسم",
        contentScale = ContentScale.Crop,
        targetMaxDimPx = 1080,
        modifier = modifier.fillMaxSize()
    )
}

/**
 * Unified Royal Islamic Emerald & Luminous Gold Lattice Backdrop matching all 12 screens.
 */
@Composable
fun EmeraldIslamicBackdrop(
    modifier: Modifier = Modifier,
    @DrawableRes overlayImageRes: Int? = null,
    overlayAlpha: Float = 0.24f,
    showSunbeams: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EmeraldDeep, EmeraldVelvet, EmeraldSurface, EmeraldDeep)
                )
            )
    ) {
        if (overlayImageRes != null) {
            AsyncDrawableImage(
                drawableRes = overlayImageRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                targetMaxDimPx = 960,
                alpha = overlayAlpha,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                EmeraldDeep.copy(alpha = 0.85f),
                                EmeraldVelvet.copy(alpha = 0.42f),
                                EmeraldDeep.copy(alpha = 0.90f)
                            )
                        )
                    )
            )
        }

        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val step = 64.dp.toPx()
                    val cols = (size.width / step).toInt() + 2
                    val rows = (size.height / step).toInt() + 2
                    val radius = step * 0.34f
                    val diag = radius * 1.4142135f
                    val latticeColor = RoyalGold.copy(alpha = 0.065f)
                    val latticeStroke = Stroke(width = 0.9.dp.toPx())

                    val latticePath = Path().apply {
                        for (r in 0..rows) {
                            for (c in 0..cols) {
                                val cx = c * step
                                val cy = r * step
                                // Axis-aligned square
                                moveTo(cx - radius, cy - radius)
                                lineTo(cx + radius, cy - radius)
                                lineTo(cx + radius, cy + radius)
                                lineTo(cx - radius, cy + radius)
                                close()
                                // 45-degree rotated diamond
                                moveTo(cx, cy - diag)
                                lineTo(cx + diag, cy)
                                lineTo(cx, cy + diag)
                                lineTo(cx - diag, cy)
                                close()
                            }
                        }
                    }

                    val inset = 14.dp.toPx()
                    val span = 34.dp.toPx()
                    val dotOffset = 10.dp.toPx()
                    val dotRadius = 3.dp.toPx()
                    val leftDot = Offset(inset + dotOffset, inset + dotOffset)
                    val rightDot = Offset(size.width - inset - dotOffset, inset + dotOffset)
                    val flourishColor = RoyalGold.copy(alpha = 0.45f)
                    val flourishDotColor = BrightGold.copy(alpha = 0.55f)
                    val flourishStroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    val flourishPath = Path().apply {
                        // Top-left flourish
                        moveTo(inset, inset + span)
                        lineTo(inset, inset)
                        lineTo(inset + span, inset)
                        // Top-right flourish
                        val rx = size.width - inset
                        moveTo(rx, inset + span)
                        lineTo(rx, inset)
                        lineTo(rx - span, inset)
                    }

                    val sunbeamBrush = if (showSunbeams) {
                        Brush.radialGradient(
                            colors = listOf(
                                GoldHighlight.copy(alpha = 0.22f),
                                RoyalGold.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.height * 0.6f
                        )
                    } else null

                    onDrawBehind {
                        drawPath(path = latticePath, color = latticeColor, style = latticeStroke)
                        if (sunbeamBrush != null) {
                            drawRect(brush = sunbeamBrush)
                        }
                        drawPath(path = flourishPath, color = flourishColor, style = flourishStroke)
                        drawCircle(color = flourishDotColor, radius = dotRadius, center = leftDot)
                        drawCircle(color = flourishDotColor, radius = dotRadius, center = rightDot)
                    }
                }
        )
    }
}

@Composable
fun DistinctSectionTopBar(
    title: String,
    subtitle: String,
    accentColor: Color = BrightGold,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: @Composable () -> Unit = { Spacer(modifier = Modifier.size(48.dp)) }
) {
    Surface(
        color = EmeraldDeep.copy(alpha = 0.94f),
        border = BorderStroke(1.3.dp, RoyalGold.copy(alpha = 0.8f)),
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 6.dp.toPx()
                drawRoundRect(
                    color = RoyalGold.copy(alpha = 0.25f),
                    topLeft = Offset(inset, 2.dp.toPx()),
                    size = Size(size.width - inset * 2f, size.height - 8.dp.toPx()),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(EmeraldCardElevated)
                            .border(1.1.dp, RoyalGold.copy(alpha = 0.85f), CircleShape)
                            .testTag("section_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = BrightGold
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            EightPointStarBadge(size = 18.dp, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = AmiriFontFamily,
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            EightPointStarBadge(size = 18.dp, tint = RoyalGold)
                        }
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = SoftChampagne,
                                    fontSize = 11.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        trailingContent()
                    }
                }
            }
        }
    }
}

@Composable
fun EightPointStarBadge(
    size: Dp = 20.dp,
    tint: Color = BrightGold,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val side = this.size.minDimension * 0.62f
        val tl = Offset((this.size.width - side) / 2f, (this.size.height - side) / 2f)
        drawRect(
            color = tint,
            topLeft = tl,
            size = Size(side, side),
            style = Stroke(width = 1.4.dp.toPx())
        )
        rotate(45f, pivot = center) {
            drawRect(
                color = tint,
                topLeft = tl,
                size = Size(side, side),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
        drawCircle(color = tint, radius = this.size.minDimension * 0.11f, center = center)
    }
}

@Composable
fun AtmosphericCornerAccent(
    accentColor: Color = BrightGold,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxWidth().height(18.dp)) {
        val midX = size.width / 2f
        val y = size.height / 2f
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, accentColor.copy(alpha = 0.85f), Color.Transparent)
            ),
            start = Offset(20f, y),
            end = Offset(size.width - 20f, y),
            strokeWidth = 2f,
            cap = StrokeCap.Round
        )
        val diamond = Path().apply {
            moveTo(midX, y - 6.dp.toPx())
            lineTo(midX + 8.dp.toPx(), y)
            lineTo(midX, y + 6.dp.toPx())
            lineTo(midX - 8.dp.toPx(), y)
            close()
        }
        drawPath(diamond, color = accentColor)
        drawPath(diamond, color = EmeraldDeep, style = Stroke(width = 1.2f))
    }
}

@Composable
fun IllustrativeConceptBanner(
    @DrawableRes drawableRes: Int,
    title: String,
    subtitle: String,
    accentColor: Color = BrightGold,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = EmeraldBannerBg.copy(alpha = 0.94f),
        border = BorderStroke(1.3.dp, RoyalGold.copy(alpha = 0.78f)),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AsyncDrawableImage(
                drawableRes = drawableRes,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                targetMaxDimPx = 640,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = SoftChampagne,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                )
            }
        }
    }
}

/**
 * Ornate notched Emerald & Gold tile matching the Home Dashboard reference design.
 * Displays section title + gold line icon + clear Arabic subtitle directly inside the tile.
 */
@Composable
fun Royal3DSectionTile(
    title: String,
    description: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "tileScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(8.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(EmeraldCardElevated, EmeraldVelvet, EmeraldDeep)
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(listOf(BrightGold, DeepBronzeGold)),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = BrightGold),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .testTag(testTag)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val inset = 5.dp.toPx()
            drawRoundRect(
                color = RoyalGold.copy(alpha = 0.42f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx()),
                style = Stroke(width = 0.8.dp.toPx())
            )
            // Corner diamonds
            val d = 4.dp.toPx()
            listOf(
                Offset(inset + d, inset + d),
                Offset(size.width - inset - d, inset + d),
                Offset(inset + d, size.height - inset - d),
                Offset(size.width - inset - d, size.height - inset - d)
            ).forEach { pt ->
                drawCircle(color = BrightGold.copy(alpha = 0.55f), radius = 2.dp.toPx(), center = pt)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = AmiriFontFamily,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = BrightGold,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = SoftChampagne,
                    fontSize = 11.5.sp,
                    lineHeight = 16.5.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun Royal3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    goldPrimary: Boolean = true,
    testTag: String = "royal_button"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "btnOffset"
    )

    Box(
        modifier = modifier
            .height(52.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .align(Alignment.BottomCenter)
                .shadow(8.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(if (goldPrimary) DeepBronzeGold else RoyalGold.copy(alpha = 0.5f))
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .offset(y = pressOffset)
                .clip(RoundedCornerShape(50))
                .background(
                    if (goldPrimary) {
                        Brush.horizontalGradient(listOf(DeepBronzeGold, BrightGold, GoldHighlight, RoyalGold))
                    } else {
                        Brush.verticalGradient(listOf(EmeraldCardElevated, EmeraldDeep))
                    }
                )
                .border(
                    1.3.dp,
                    if (goldPrimary) GoldHighlight else RoyalGold,
                    RoundedCornerShape(50)
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(
                        color = if (goldPrimary) EmeraldDarkText else BrightGold
                    ),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
                .testTag(testTag)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (goldPrimary) EmeraldDarkText else BrightGold,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (goldPrimary) EmeraldDarkText else BrightGold,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Ornate Royal Emerald & Double Gold Frame Card matching the Dua, Daily Info, Growth, and Concept designs.
 */
@Composable
fun RoyalCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    borderColor: Color = RoyalGold.copy(alpha = 0.85f),
    containerColor: Color = EmeraldVelvet.copy(alpha = 0.94f),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.3.dp, borderColor),
        shadowElevation = 8.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 5.dp.toPx()
                drawRoundRect(
                    color = borderColor.copy(alpha = 0.34f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(15.dp.toPx(), 15.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Ornate Warm Cream / Mint-Cream Parchment Card with Gold Double Frame & Filigree Corners
 * matching Recitation, Hadith, and Sheikh Q&A designs.
 */
@Composable
fun OrnateParchmentCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = CreamParchment,
    borderColor: Color = RoyalGold,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = backgroundColor,
        border = BorderStroke(1.8.dp, borderColor),
        shadowElevation = 10.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 7.dp.toPx()
                drawRoundRect(
                    color = DeepBronzeGold.copy(alpha = 0.45f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Respectful bottom bar matching the Dua screen reference image, honoring WindowInsets.navigationBars.
 */
@Composable
fun EmeraldSectionBottomBar(
    onHome: () -> Unit,
    onSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = EmeraldDeep.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onHome, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Home, contentDescription = "الرئيسية", tint = BrightGold, modifier = Modifier.size(26.dp))
            }
            if (onSettings != null) {
                IconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Settings, contentDescription = "الإعدادات", tint = RoyalGold, modifier = Modifier.size(25.dp))
                }
            }
        }
    }
}

@Composable
fun FixedDuaFooterCard(modifier: Modifier = Modifier) {
    RoyalCard(
        modifier = modifier,
        borderColor = RoyalGold,
        containerColor = EmeraldBannerBg.copy(alpha = 0.95f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = BrightGold,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "دعاء لأمواتنا وأموات المسلمين ولصاحب التطبيق",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = BrightGold,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = IslamicStaticCatalog.FIXED_APP_DUA,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = IvoryText,
                lineHeight = 23.sp
            )
        )
    }
}

@Composable
fun ZoomableIllustrationCard(
    @DrawableRes drawableRes: Int,
    title: String,
    caption: String,
    accentColor: Color = BrightGold,
    modifier: Modifier = Modifier
) {
    var showZoomDialog by remember { mutableStateOf(false) }

    RoyalCard(
        modifier = modifier,
        borderColor = accentColor.copy(alpha = 0.85f),
        containerColor = EmeraldBannerBg.copy(alpha = 0.94f),
        contentPadding = PaddingValues(12.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 560.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IllustrationThumbnailBox(
                        drawableRes = drawableRes,
                        title = title,
                        accentColor = accentColor,
                        onClick = { showZoomDialog = true },
                        modifier = Modifier
                            .weight(0.95f)
                            .height(176.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1.25f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = AmiriFontFamily,
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        )
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = SoftChampagne,
                                fontSize = 13.5.sp,
                                lineHeight = 21.sp
                            )
                        )
                        Text(
                            text = "اضغط على الصورة للتكبير والتأمل",
                            color = BrightGold.copy(alpha = 0.85f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IllustrationThumbnailBox(
                        drawableRes = drawableRes,
                        title = title,
                        accentColor = accentColor,
                        onClick = { showZoomDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = AmiriFontFamily,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    )
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = SoftChampagne,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    )
                }
            }
        }
    }

    if (showZoomDialog) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offsetX by remember { mutableFloatStateOf(0f) }
        var offsetY by remember { mutableFloatStateOf(0f) }

        Dialog(
            onDismissRequest = { showZoomDialog = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                AsyncDrawableImage(
                    drawableRes = drawableRes,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    targetMaxDimPx = 1280,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                if (nextScale > 1f) {
                                    offsetX = (offsetX + pan.x).coerceIn(-600f, 600f)
                                    offsetY = (offsetY + pan.y).coerceIn(-600f, 600f)
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        }
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldDeep.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "$title • اسحب بإصبعين للتكبير والتصغير",
                        color = SoftChampagne,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                IconButton(
                    onClick = { showZoomDialog = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EmeraldDeep.copy(alpha = 0.9f))
                        .border(1.2.dp, BrightGold, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "إغلاق التكبير",
                        tint = BrightGold
                    )
                }
            }
        }
    }
}

@Composable
private fun IllustrationThumbnailBox(
    @DrawableRes drawableRes: Int,
    title: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncDrawableImage(
            drawableRes = drawableRes,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            targetMaxDimPx = 640,
            modifier = Modifier.fillMaxSize()
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = EmeraldDeep.copy(alpha = 0.82f),
            border = BorderStroke(0.9.dp, accentColor.copy(alpha = 0.8f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
        ) {
            Text(
                text = "تكبير 🔍",
                color = BrightGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

data class ArabicReadingSection(
    val heading: String,
    val bodyLines: List<String>,
    val isEvidence: Boolean = false,
    val isPractical: Boolean = false
)

fun parseArabicReadingSections(rawText: String): List<ArabicReadingSection> {
    val normalized = rawText
        .replace(Regex("[*_#`]"), "")
        .replace("\r\n", "\n")
        .trim()
    if (normalized.isEmpty()) return emptyList()

    val knownPrefixes = listOf(
        "📌 الخلاصة:", "الخلاصة:", "ملخص الإجابة:", "الملخص:",
        "📖 الدليل الشرعي:", "الدليل الشرعي:", "الدليل:", "الأدلة:",
        "💡 مثال عملي:", "مثال عملي:", "مثال:",
        "✅ الخطوات العملية:", "الخطوات العملية:", "خطوات عملية:",
        "❓ للتوضيح أكثر:", "للتوضيح أكثر:"
    )

    val rawLines = normalized.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val sections = mutableListOf<ArabicReadingSection>()
    var currentHeading = ""
    val currentBody = mutableListOf<String>()

    fun flushCurrent() {
        if (currentHeading.isNotEmpty() || currentBody.isNotEmpty()) {
            val h = currentHeading
            val isEv = "الدليل" in h || "الأدلة" in h || currentBody.any { "﴿" in it || "«" in it }
            val isPr = "مثال" in h || "الخطوات" in h || "عمل" in h
            sections.add(
                ArabicReadingSection(
                    heading = h,
                    bodyLines = currentBody.toList(),
                    isEvidence = isEv,
                    isPractical = isPr
                )
            )
            currentHeading = ""
            currentBody.clear()
        }
    }

    for (line in rawLines) {
        val matchedPrefix = knownPrefixes.firstOrNull { line.startsWith(it) }
        if (matchedPrefix != null) {
            flushCurrent()
            currentHeading = matchedPrefix.removeSuffix(":").trim()
            val remainder = line.removePrefix(matchedPrefix).trim()
            if (remainder.isNotEmpty()) currentBody.add(remainder)
        } else if (line.endsWith(":") && line.length in 4..46 && !line.contains("﴿")) {
            flushCurrent()
            currentHeading = line.removeSuffix(":").trim()
        } else {
            val idxColon = line.indexOf(':')
            if (idxColon in 3..34 && !line.startsWith("•") && !line.startsWith("-") &&
                knownPrefixes.any { it.startsWith(line.substring(0, idxColon)) }
            ) {
                flushCurrent()
                currentHeading = line.substring(0, idxColon).trim()
                val tail = line.substring(idxColon + 1).trim()
                if (tail.isNotEmpty()) currentBody.add(tail)
            } else {
                currentBody.add(line)
            }
        }
    }
    flushCurrent()

    // If AI returned one long unsplit paragraph, split cleanly into 2-sentence readable chunks
    if (sections.size == 1 && sections.first().bodyLines.size == 1 && sections.first().bodyLines.first().length > 260) {
        val single = sections.first()
        val sentences = single.bodyLines.first()
            .split(Regex("(?<=[.؟!])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (sentences.size > 2) {
            val grouped = sentences.chunked(2).map { it.joinToString(" ") }
            return listOf(single.copy(bodyLines = grouped))
        }
    }
    return sections
}

@Composable
fun ConnectivityNoticeBanner(
    networkStatus: NetworkStatus,
    onRetryCheck: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (networkStatus.isConnected) return
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldCardElevated.copy(alpha = 0.96f),
        border = BorderStroke(1.2.dp, BrightGold),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WifiOff,
                contentDescription = null,
                tint = BrightGold,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "أنت الآن دون اتصال بالإنترنت — المصحف الكامل (١١٤ سورة) والمواقيت والأذكار والأحاديث ودروس الصلاة متاحة بالكامل.",
                color = SoftChampagne,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f)
            )
            if (onRetryCheck != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoyalGold,
                    border = BorderStroke(1.dp, BrightGold),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { onRetryCheck() }
                        .testTag("connectivity_retry_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "فحص الاتصال",
                            color = EmeraldDarkText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StructuredArabicReadingView(
    fullText: String,
    textColor: Color = IvoryText,
    accentColor: Color = BrightGold,
    collapsibleThresholdChars: Int = 560,
    modifier: Modifier = Modifier
) {
    val sections = remember(fullText) { parseArabicReadingSections(fullText) }
    val isDarkCardText = textColor != IvoryText && textColor != SoftChampagne
    var expandedAll by remember(fullText) { mutableStateOf(false) }

    val needsDisclosure = fullText.length > collapsibleThresholdChars && sections.size > 2
    val visibleSections = if (needsDisclosure && !expandedAll) sections.take(2) else sections

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        visibleSections.forEach { sec ->
            val containerBg = when {
                isDarkCardText && sec.isEvidence -> RoyalGold.copy(alpha = 0.14f)
                isDarkCardText -> Color.Transparent
                sec.isEvidence -> EmeraldDeep.copy(alpha = 0.76f)
                sec.isPractical -> EmeraldVelvet.copy(alpha = 0.85f)
                else -> EmeraldCardElevated.copy(alpha = 0.65f)
            }
            val borderStroke = when {
                sec.isEvidence -> BorderStroke(1.dp, BrightGold.copy(alpha = 0.65f))
                sec.isPractical -> BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.55f))
                isDarkCardText -> null
                else -> BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.45f))
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = containerBg,
                border = borderStroke,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(if (isDarkCardText && !sec.isEvidence) 4.dp else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (sec.heading.isNotBlank()) {
                        Text(
                            text = sec.heading,
                            color = if (isDarkCardText) EmeraldDarkText else if (sec.isPractical) EmeraldBright else accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    sec.bodyLines.forEach { line ->
                        val hasSacredQuote = "﴿" in line || "«" in line
                        Text(
                            text = line,
                            fontFamily = if (hasSacredQuote) AmiriFontFamily else null,
                            color = textColor,
                            fontSize = if (hasSacredQuote) 17.sp else 15.5.sp,
                            lineHeight = if (hasSacredQuote) 29.sp else 25.5.sp
                        )
                    }
                }
            }
        }

        if (needsDisclosure) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isDarkCardText) EmeraldDeep else EmeraldCardElevated,
                border = BorderStroke(1.dp, RoyalGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedAll = !expandedAll }
                    .testTag("reading_disclosure_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (expandedAll) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (expandedAll) {
                            "طيّ التفاصيل الإضافية"
                        } else {
                            "عرض بقية الشرح والأمثلة والخطوات (${sections.size - 2})"
                        },
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

private data class SegmentSlice(
    val text: String,
    val startOffset: Int,
    val endOffset: Int
)

@Composable
private fun VoiceEqualizerBars(
    isActive: Boolean,
    barColor: Color = BrightGold,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "ttsEq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "eqPhase"
    )
    Canvas(modifier = modifier.size(width = 44.dp, height = 22.dp)) {
        val count = 7
        val step = size.width / count
        for (i in 0 until count) {
            val amp = if (isActive) {
                0.28f + 0.68f * abs(sin(phase + i * 0.85)).toFloat()
            } else {
                0.24f
            }
            val barH = size.height * amp
            val top = (size.height - barH) / 2f
            drawLine(
                color = if (isActive) barColor else barColor.copy(alpha = 0.45f),
                start = Offset(i * step + step * 0.5f, top),
                end = Offset(i * step + step * 0.5f, top + barH),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioPresentationStage(
    fullText: String,
    soundEngine: com.example.data.SoundEngine,
    onStartOrReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSpeaking by soundEngine.isSpeaking.collectAsStateWithLifecycle()
    val isSpeechPaused by soundEngine.isSpeechPaused.collectAsStateWithLifecycle()
    val spokenText by soundEngine.spokenText.collectAsStateWithLifecycle()
    val spokenRange by soundEngine.spokenRange.collectAsStateWithLifecycle()
    val speechRate by soundEngine.speechRate.collectAsStateWithLifecycle()
    val voiceMode by soundEngine.voiceGenderMode.collectAsStateWithLifecycle()
    val voiceReport by soundEngine.voiceAvailability.collectAsStateWithLifecycle()

    val cleanTarget = remember(fullText) {
        fullText.replace(Regex("[*_#`]"), " ").replace(Regex("\\s+"), " ").trim()
    }

    val segments = remember(cleanTarget) {
        val parts = com.example.data.SoundEngine.splitIntoPresentationSegments(cleanTarget)
        val built = mutableListOf<SegmentSlice>()
        var cursor = 0
        for (seg in parts) {
            val idx = cleanTarget.indexOf(seg, startIndex = cursor).takeIf { it >= 0 } ?: cursor
            val end = (idx + seg.length).coerceAtMost(cleanTarget.length)
            built.add(SegmentSlice(seg, idx, end))
            cursor = end
        }
        if (built.isEmpty() && cleanTarget.isNotEmpty()) {
            built.add(SegmentSlice(cleanTarget, 0, cleanTarget.length))
        }
        built
    }

    val isThisTextActive = (isSpeaking || isSpeechPaused) && spokenText == cleanTarget && cleanTarget.isNotEmpty()
    val activeIdx = remember(segments, spokenRange, isThisTextActive) {
        val r = if (isThisTextActive) spokenRange else null
        if (r == null) 0
        else segments.indexOfFirst { r.first >= it.startOffset && r.first < it.endOffset }
            .takeIf { it >= 0 }
            ?: segments.indexOfLast { r.first >= it.startOffset }.coerceAtLeast(0)
    }
    val currentSeg = segments.getOrNull(activeIdx)
    var showFullTranscript by remember(cleanTarget) { mutableStateOf(false) }

    val highlightedSegment = remember(currentSeg, spokenRange, isThisTextActive) {
        if (currentSeg == null) buildAnnotatedString { }
        else buildAnnotatedString {
            append(currentSeg.text)
            val r = if (isThisTextActive) spokenRange else null
            if (r != null && !r.isEmpty()) {
                val localStart = (r.first - currentSeg.startOffset).coerceIn(0, currentSeg.text.length)
                val localEnd = ((r.last + 1) - currentSeg.startOffset).coerceIn(localStart, currentSeg.text.length)
                if (localEnd > localStart) {
                    addStyle(
                        style = SpanStyle(
                            background = RoyalGold.copy(alpha = 0.36f),
                            color = GoldHighlight,
                            fontWeight = FontWeight.Bold
                        ),
                        start = localStart,
                        end = localEnd
                    )
                }
            }
        }
    }

    RoyalCard(
        modifier = modifier,
        borderColor = BrightGold,
        containerColor = EmeraldDeep.copy(alpha = 0.96f),
        contentPadding = PaddingValues(14.dp)
    ) {
        // Stage Header: animated equalizer + honest voice label
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceEqualizerBars(isActive = isThisTextActive && isSpeaking)
                Column {
                    Text(
                        text = when {
                            isThisTextActive && isSpeaking -> "عرض صوتي نشط"
                            isThisTextActive && isSpeechPaused -> "متوقف مؤقتاً"
                            else -> "جاهز للاستماع"
                        },
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = buildString {
                            append(voiceMode.labelAr)
                            if (voiceReport.isUsingPitchAdjustmentFallback) append(" (تعديل طبقة)")
                        },
                        color = SoftChampagne,
                        fontSize = 11.sp
                    )
                }
            }

            if (segments.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldCardElevated,
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = "شريحة ${activeIdx + 1} / ${segments.size}",
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Focal Stage Card displaying the current spoken slide cleanly
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = EmeraldVelvet.copy(alpha = 0.95f),
            border = BorderStroke(1.3.dp, RoyalGold.copy(alpha = 0.85f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = highlightedSegment,
                fontFamily = AmiriFontFamily,
                color = IvoryText,
                fontSize = 18.sp,
                lineHeight = 31.sp,
                textAlign = TextAlign.Start,
                modifier = Modifier.padding(14.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Playback & Segment Navigation Controls (min 48dp touch targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    val prev = segments.getOrNull((activeIdx - 1).coerceAtLeast(0))
                    if (prev != null) soundEngine.speakArabicFromOffset(cleanTarget, prev.startOffset)
                },
                enabled = activeIdx > 0 && segments.size > 1,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(EmeraldCardElevated)
                    .border(1.dp, RoyalGold.copy(alpha = 0.8f), CircleShape)
                    .testTag("listen_prev_segment")
            ) {
                Icon(Icons.Filled.SkipNext, contentDescription = "الشريحة السابقة", tint = BrightGold)
            }

            Royal3DButton(
                text = when {
                    isThisTextActive && isSpeaking -> "إيقاف مؤقت"
                    isThisTextActive && isSpeechPaused -> "استئناف"
                    else -> "تشغيل العرض"
                },
                icon = when {
                    isThisTextActive && isSpeaking -> Icons.Filled.Pause
                    isThisTextActive && isSpeechPaused -> Icons.Filled.PlayArrow
                    else -> Icons.Filled.Replay
                },
                goldPrimary = true,
                testTag = "listen_play_pause_button",
                onClick = {
                    when {
                        isThisTextActive && isSpeaking -> soundEngine.pauseSpeaking()
                        isThisTextActive && isSpeechPaused -> soundEngine.resumeSpeaking()
                        else -> onStartOrReplay()
                    }
                },
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = {
                    val next = segments.getOrNull((activeIdx + 1).coerceAtMost(segments.lastIndex))
                    if (next != null) soundEngine.speakArabicFromOffset(cleanTarget, next.startOffset)
                },
                enabled = activeIdx < segments.lastIndex && segments.size > 1,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(EmeraldCardElevated)
                    .border(1.dp, RoyalGold.copy(alpha = 0.8f), CircleShape)
                    .testTag("listen_next_segment")
            ) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "الشريحة التالية", tint = BrightGold)
            }

            if (isThisTextActive) {
                IconButton(
                    onClick = { soundEngine.stopSpeaking() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4A191D))
                        .border(1.dp, BrightGold.copy(alpha = 0.6f), CircleShape)
                        .testTag("listen_stop_button")
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = "إيقاف القراءة", tint = IvoryText)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Speed & Full-Script Disclosure Chips
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(0.8f to "بطيء 0.8x", 0.95f to "طبيعي 1x", 1.2f to "سريع 1.2x").forEach { (rate, label) ->
                val active = kotlin.math.abs(speechRate - rate) < 0.08f
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) RoyalGold else EmeraldCardElevated,
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { soundEngine.setSpeechRate(rate) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = label,
                            color = if (active) EmeraldDarkText else SoftChampagne,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (segments.size > 1) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldCardElevated,
                    border = BorderStroke(1.dp, DeepBronzeGold),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { showFullTranscript = !showFullTranscript }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = if (showFullTranscript) "إخفاء الشرائح" else "كل الشرائح (${segments.size})",
                            color = BrightGold,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (showFullTranscript && segments.size > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                segments.forEachIndexed { idx, seg ->
                    val current = idx == activeIdx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (current) RoyalGold.copy(alpha = 0.2f) else EmeraldCardElevated.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (current) BrightGold else DeepBronzeGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { soundEngine.speakArabicFromOffset(cleanTarget, seg.startOffset) }
                    ) {
                        Text(
                            text = "${idx + 1}. ${seg.text}",
                            color = if (current) BrightGold else SoftChampagne,
                            fontSize = 13.sp,
                            lineHeight = 21.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SynchronizedSpeechCard(
    title: String,
    textToSpeak: String,
    soundEngine: com.example.data.SoundEngine,
    gender: com.example.model.UserGender = com.example.model.UserGender.MALE,
    modifier: Modifier = Modifier
) {
    val spokenText by soundEngine.spokenText.collectAsStateWithLifecycle()
    val spokenRange by soundEngine.spokenRange.collectAsStateWithLifecycle()
    val isSpeaking by soundEngine.isSpeaking.collectAsStateWithLifecycle()
    val isSpeechPaused by soundEngine.isSpeechPaused.collectAsStateWithLifecycle()
    val speechRate by soundEngine.speechRate.collectAsStateWithLifecycle()
    val voices by soundEngine.availableArabicVoices.collectAsStateWithLifecycle()
    val selectedVoice by soundEngine.selectedVoiceName.collectAsStateWithLifecycle()
    val voiceMode by soundEngine.voiceGenderMode.collectAsStateWithLifecycle()

    val cleanTarget = remember(textToSpeak) {
        textToSpeak.replace(Regex("[*_#`]"), " ").replace(Regex("\\s+"), " ").trim()
    }
    val isThisTextActive = (isSpeaking || isSpeechPaused) && spokenText == cleanTarget && cleanTarget.isNotEmpty()

    val annotated = remember(cleanTarget, spokenRange, isThisTextActive) {
        buildAnnotatedString {
            append(cleanTarget)
            val range = if (isThisTextActive) spokenRange else null
            if (range != null && !range.isEmpty() && range.first >= 0 && range.last < cleanTarget.length) {
                addStyle(
                    style = SpanStyle(
                        background = RoyalGold.copy(alpha = 0.34f),
                        color = GoldHighlight,
                        fontWeight = FontWeight.Bold
                    ),
                    start = range.first,
                    end = (range.last + 1).coerceAtMost(cleanTarget.length)
                )
            }
        }
    }

    RoyalCard(
        modifier = modifier,
        borderColor = BrightGold.copy(alpha = 0.85f),
        containerColor = EmeraldCardElevated.copy(alpha = 0.94f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = BrightGold,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VoiceEqualizerBars(isActive = isThisTextActive && isSpeaking)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldDeep,
                    border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = voiceMode.labelAr,
                        color = SoftChampagne,
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = annotated,
            color = IvoryText,
            fontSize = 15.sp,
            lineHeight = 25.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Royal3DButton(
                text = when {
                    isThisTextActive && isSpeaking -> "إيقاف مؤقت"
                    isThisTextActive && isSpeechPaused -> "استئناف"
                    else -> "تشغيل الصوت"
                },
                goldPrimary = true,
                onClick = {
                    when {
                        isThisTextActive && isSpeaking -> soundEngine.pauseSpeaking()
                        isThisTextActive && isSpeechPaused -> soundEngine.resumeSpeaking()
                        else -> soundEngine.speakArabic(cleanTarget, gender)
                    }
                },
                modifier = Modifier.weight(1f)
            )
            if (isThisTextActive) {
                Royal3DButton(
                    text = "إيقاف",
                    goldPrimary = false,
                    onClick = { soundEngine.stopSpeaking() },
                    modifier = Modifier.weight(0.55f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(0.8f to "بطيء 0.8x", 0.95f to "طبيعي 1x", 1.2f to "سريع 1.2x").forEach { (rate, label) ->
                val active = kotlin.math.abs(speechRate - rate) < 0.08f
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) RoyalGold else EmeraldDeep,
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { soundEngine.setSpeechRate(rate) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = label,
                            color = if (active) EmeraldDarkText else SoftChampagne,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (voices.size > 1) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                voices.take(3).forEachIndexed { idx, voiceName ->
                    val chosen = selectedVoice == voiceName
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (chosen) RoyalGold.copy(alpha = 0.25f) else EmeraldDeep,
                        border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold),
                        modifier = Modifier.clickable { soundEngine.selectArabicVoice(voiceName) }
                    ) {
                        Text(
                            text = "نبرة عربية ${idx + 1}",
                            color = if (chosen) BrightGold else SoftChampagne,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun rememberVoiceInputLauncher(
    onResult: (String) -> Unit,
    onUnavailable: (String) -> Unit
): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                onResult(spoken)
            }
        }
    }

    return remember(launcher) {
        {
            val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
                putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "تحدث الآن بالعربية")
            }
            try {
                launcher.launch(intent)
            } catch (_: android.content.ActivityNotFoundException) {
                onUnavailable("التعرف الصوتي غير متوفر على هذا الجهاز، يمكنك الكتابة مباشرة.")
            } catch (_: Exception) {
                onUnavailable("تعذر فتح الميكروفون الصوتي على هذا الجهاز، يمكنك الكتابة مباشرة.")
            }
        }
    }
}

/**
 * Single pre-response choice between «قراءة» (calm structured text, zero audio)
 * and «استماع» (presentation-style synced listening stage).
 */
@Composable
fun AiDeliveryModeSelector(
    selectedMode: com.example.model.AiDeliveryMode,
    onSelectMode: (com.example.model.AiDeliveryMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(EmeraldDeep.copy(alpha = 0.88f))
            .border(1.dp, RoyalGold.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        com.example.model.AiDeliveryMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val isListen = mode == com.example.model.AiDeliveryMode.LISTEN
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) RoyalGold else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clickable { onSelectMode(mode) }
                    .testTag("ai_mode_${mode.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isListen) Icons.Filled.RecordVoiceOver else Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = if (selected) EmeraldDarkText else BrightGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = if (isListen) "استماع" else "قراءة",
                            color = if (selected) EmeraldDarkText else SoftChampagne,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (isListen) "عرض صوتي تفاعلي" else "نص منسّق هادئ",
                            color = if (selected) EmeraldDarkText.copy(alpha = 0.82f) else MutedSandText,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Renders AI output according to the active AiDeliveryMode:
 * - READ («قراءة»): shows structured sections with calm formatting and keeps audio completely silent.
 * - LISTEN («استماع»): starts TTS once per responseKey and displays AudioPresentationStage with active slide spotlight & navigation.
 */
@Composable
fun AiAdaptiveResponseView(
    responseKey: String,
    fullText: String,
    mode: com.example.model.AiDeliveryMode,
    soundEngine: com.example.data.SoundEngine,
    gender: com.example.model.UserGender = com.example.model.UserGender.MALE,
    textColor: Color = IvoryText,
    modifier: Modifier = Modifier
) {
    val isSpeaking by soundEngine.isSpeaking.collectAsStateWithLifecycle()
    val isSpeechPaused by soundEngine.isSpeechPaused.collectAsStateWithLifecycle()

    var startedKey by remember { mutableStateOf("") }

    val cleanTarget = remember(fullText) {
        fullText.replace(Regex("[*_#`]"), " ").replace(Regex("\\s+"), " ").trim()
    }

    androidx.compose.runtime.LaunchedEffect(mode, responseKey, cleanTarget) {
        if (mode == com.example.model.AiDeliveryMode.READ) {
            if (isSpeaking || isSpeechPaused) {
                soundEngine.stopSpeaking()
            }
            startedKey = ""
        } else if (cleanTarget.isNotBlank() && startedKey != "$responseKey:$cleanTarget") {
            startedKey = "$responseKey:$cleanTarget"
            soundEngine.speakArabic(cleanTarget, gender)
        }
    }

    if (mode == com.example.model.AiDeliveryMode.READ) {
        StructuredArabicReadingView(
            fullText = fullText,
            textColor = textColor,
            modifier = modifier
        )
    } else if (cleanTarget.isNotBlank()) {
        AudioPresentationStage(
            fullText = fullText,
            soundEngine = soundEngine,
            onStartOrReplay = {
                startedKey = "$responseKey:$cleanTarget"
                soundEngine.speakArabic(cleanTarget, gender)
            },
            modifier = modifier
        )
    }
}


