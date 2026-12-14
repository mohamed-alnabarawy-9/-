package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.SoundEngine
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class PortraitQuranTheme(
    val topColor: Color,
    val midColor: Color,
    val bottomColor: Color,
    val auraColor: Color,
    val textColor: Color,
    val particleColor: Color,
    val accentColor: Color
)

private val PORTRAIT_QURAN_THEMES = listOf(
    PortraitQuranTheme(
        topColor = Color(0xFF041D15),
        midColor = Color(0xFF0A3224),
        bottomColor = Color(0xFF02110C),
        auraColor = Color(0xFFD4AF37),
        textColor = Color(0xFFFFFBF0),
        particleColor = Color(0xFFE8CA6A),
        accentColor = Color(0xFFD4AF37)
    ),
    PortraitQuranTheme(
        topColor = Color(0xFF081428),
        midColor = Color(0xFF102849),
        bottomColor = Color(0xFF040B18),
        auraColor = Color(0xFF7FB3FF),
        textColor = Color(0xFFF6F8FC),
        particleColor = Color(0xFFD8E6FF),
        accentColor = Color(0xFF93C5FD)
    ),
    PortraitQuranTheme(
        topColor = Color(0xFF1A1024),
        midColor = Color(0xFF2D1B3D),
        bottomColor = Color(0xFF0E0815),
        auraColor = Color(0xFFE5B869),
        textColor = Color(0xFFFFF8ED),
        particleColor = Color(0xFFF3D59B),
        accentColor = Color(0xFFE5B869)
    ),
    PortraitQuranTheme(
        topColor = Color(0xFF1F160D),
        midColor = Color(0xFF362616),
        bottomColor = Color(0xFF100B06),
        auraColor = Color(0xFFF0C36D),
        textColor = Color(0xFFFFFAEE),
        particleColor = Color(0xFFF7D996),
        accentColor = Color(0xFFF0C36D)
    ),
    PortraitQuranTheme(
        topColor = Color(0xFF0B1F1D),
        midColor = Color(0xFF153835),
        bottomColor = Color(0xFF061312),
        auraColor = Color(0xFF7AD3C0),
        textColor = Color(0xFFF5FFFC),
        particleColor = Color(0xFFB3EDE0),
        accentColor = Color(0xFF8CE2CF)
    ),
    PortraitQuranTheme(
        topColor = Color(0xFF0D0F12),
        midColor = Color(0xFF1A1F24),
        bottomColor = Color(0xFF050608),
        auraColor = Color(0xFFD9B65B),
        textColor = Color(0xFFFAF6EB),
        particleColor = Color(0xFFE7CE87),
        accentColor = Color(0xFFD9B65B)
    )
)

/**
 * Full-screen 9:16 Vertical Portrait immersive Quran playback overlay.
 *
 * Strictly enforces:
 * - Vertical portrait presentation (no landscape rotation gate).
 * - ZERO Surah names, Surah numbers, ayah number badges, titles, or reciter pills.
 * - Randomly selected high-contrast harmonious color palette per session.
 * - Synchronized crisp Arabic verse text + subtle particle/aura motion.
 * - ONE prominent solid bright RED close button ('X') at the top with no text/labels/extras inside.
 */
@Composable
fun ImmersiveVerticalQuranOverlay(
    currentArabicText: String,
    progress: Float,
    isPlaying: Boolean,
    onStartPlayback: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = remember { PORTRAIT_QURAN_THEMES.random() }
    val curtainAlpha = remember { Animatable(0.9f) }

    LaunchedEffect(Unit) {
        onStartPlayback()
        curtainAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
        )
    }

    var fallbackProgress by remember(currentArabicText, isPlaying) { mutableFloatStateOf(0f) }
    LaunchedEffect(currentArabicText, isPlaying, progress) {
        if (!isPlaying) {
            fallbackProgress = 0f
            return@LaunchedEffect
        }
        if (progress > 0.01f) return@LaunchedEffect
        val wordCount = currentArabicText.trim().split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(1)
        val estMs = (wordCount * 560L).coerceIn(3200L, 18000L)
        val steps = 80
        for (i in 1..steps) {
            if (!isPlaying || progress > 0.02f) break
            delay(estMs / steps)
            fallbackProgress = (i.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
        }
    }

    val effectiveProgress = if (progress > 0.005f) progress.coerceIn(0f, 1f) else fallbackProgress

    val infiniteTransition = rememberInfiniteTransition(label = "portraitQuranAmbient")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val words = remember(currentArabicText) {
        currentArabicText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    val visibleCount = SoundEngine.computeVisibleWordCount(
        totalWords = words.size,
        progress = effectiveProgress,
        wordByWordMode = true
    )
    val visibleVerseSegment = remember(words, visibleCount) {
        words.take(visibleCount).joinToString(" ")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler { onDismiss() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bottomColor),
            contentAlignment = Alignment.Center
        ) {
            // Vertical 9:16 Portrait Stage container (fills handheld portrait edge-to-edge; centers cleanly on tablets)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(9f / 16f, matchHeightConstraintsFirst = true)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.topColor, palette.midColor, palette.bottomColor)
                        )
                    )
            ) {
                // Subtle ambient radial aura & drifting motes
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.auraColor.copy(alpha = if (isPlaying) 0.16f else 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.48f),
                            radius = (w.coerceAtMost(h) * 0.56f) * pulseScale
                        ),
                        radius = (w.coerceAtMost(h) * 0.56f) * pulseScale,
                        center = Offset(w * 0.5f, h * 0.48f)
                    )

                    for (i in 0 until 20) {
                        val seed = i * 1.43f
                        val xFrac = (0.10f + 0.80f * ((sin(seed * 2.1f) + 1f) * 0.5f)) +
                            0.025f * sin(driftPhase + seed)
                        val yFrac = ((i * 0.055f + (driftPhase / (2f * PI.toFloat())) * 0.35f) % 1f)
                        val px = (xFrac.coerceIn(0.04f, 0.96f)) * w
                        val py = (1f - yFrac) * h
                        val r = (1.6f + (i % 3) * 1.1f).dp.toPx()
                        val alpha = (0.14f + 0.24f * absCos(driftPhase + seed)).coerceIn(0.08f, 0.40f)
                        drawCircle(
                            color = palette.particleColor.copy(alpha = alpha),
                            radius = r,
                            center = Offset(px, py)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Bar: ONLY ONE solid bright RED circular close button ('X') with NO text or extra items
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFE53935),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .clickable { onDismiss() }
                                .testTag("vertical_quran_close_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    // Centerpiece: ONLY synced Quranic text (zero Surah names, ayah numbers, or titles)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            AnimatedContent(
                                targetState = currentArabicText,
                                transitionSpec = {
                                    fadeIn(tween(380)) togetherWith fadeOut(tween(240))
                                },
                                label = "portraitVerseCrossfade"
                            ) { _ ->
                                val fontSp = when {
                                    currentArabicText.length > 210 -> 24.sp
                                    currentArabicText.length > 130 -> 28.sp
                                    else -> 33.sp
                                }
                                Text(
                                    text = visibleVerseSegment,
                                    style = TextStyle(
                                        fontFamily = AmiriFontFamily,
                                        color = palette.textColor,
                                        fontSize = fontSp,
                                        lineHeight = (fontSp.value * 1.65f).sp,
                                        fontWeight = FontWeight.Bold,
                                        shadow = Shadow(
                                            color = Color.Black.copy(alpha = 0.68f),
                                            offset = Offset(0f, 3f),
                                            blurRadius = 10f
                                        )
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp)
                                        .testTag("vertical_quran_verse_text")
                                )
                            }
                        }
                    }

                    // Minimal Bottom Icon-Only Playback Transport (zero labels/metadata)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LinearProgressIndicator(
                            progress = { effectiveProgress },
                            color = palette.accentColor,
                            trackColor = palette.textColor.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth(0.74f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onPrevious,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(palette.textColor.copy(alpha = 0.10f))
                                    .testTag("vertical_quran_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = palette.textColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            IconButton(
                                onClick = onTogglePlay,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(palette.accentColor)
                                    .testTag("vertical_quran_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color(0xFF0A1410),
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            IconButton(
                                onClick = onNext,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(palette.textColor.copy(alpha = 0.10f))
                                    .testTag("vertical_quran_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = "Next",
                                    tint = palette.textColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (curtainAlpha.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = curtainAlpha.value.coerceIn(0f, 1f)))
                )
            }
        }
    }
}

private fun absCos(x: Float): Float {
    val c = cos(x)
    return if (c < 0f) -c else c
}
