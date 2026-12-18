package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.QuranPlaybackStatus
import com.example.data.SoundEngine
import com.example.model.ReciterInfo
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne

private val DeepNightTealTop = Color(0xFF021614)
private val DeepNightTealMid = Color(0xFF072D2B)
private val DeepNightTealHorizon = Color(0xFF0D443E)
private val DeepNightWater = Color(0xFF031A17)
private val WarmGoldLight = Color(0xFFFFEEAC)
private val RichAmberGold = Color(0xFFE7B64C)
private val CrimsonCloseRed = Color(0xFFE52424)

/**
 * Full-screen 9:16 Vertical Portrait immersive Quran listening experience.
 *
 * Visual & functional invariants:
 * - Strict vertical 9:16 portrait stage matching the Islamic archway, moonlit emerald sky,
 *   mosque reflection, lantern, and illuminated ornamental Mushaf on Rahle backdrop.
 * - Top-center isolated solid bright RED close button ('X') with white X icon only.
 * - Golden Basmala + ornamental divider + Reciter Identity Pill (neutral emblem + real selected
 *   reciter name & style + Mushaf medallion).
 * - ZERO Quran verse text, ZERO Surah title, ZERO ayah numbers, ZERO subtitles/captions/inputs.
 * - Center animated golden waveform directly coupled to playback state/signal; pauses and resets flat cleanly.
 */
@Composable
fun ImmersiveVerticalQuranOverlay(
    reciter: ReciterInfo,
    waveformLevels: List<Float>,
    playbackStatus: QuranPlaybackStatus,
    playbackError: String?,
    onStartPlayback: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    LaunchedEffect(Unit) {
        onStartPlayback()
    }

    // Hide system bars cleanly while full-screen immersive listening is open; restore on exit
    DisposableEffect(view, context) {
        val window = context.findOverlayWindow()
        val controller = if (window != null) WindowCompat.getInsetsController(window, view) else null
        try {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } catch (_: Exception) {
        }
        onDispose {
            try {
                controller?.show(WindowInsetsCompat.Type.systemBars())
            } catch (_: Exception) {
            }
        }
    }

    val isPlaying = playbackStatus == QuranPlaybackStatus.PLAYING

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
                .background(DeepNightTealTop),
            contentAlignment = Alignment.Center
        ) {
            // Vertical 9:16 Portrait Stage container (edge-to-edge on handheld portrait, centered 9:16 on tablets)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(9f / 16f, matchHeightConstraintsFirst = true)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(0.dp))
            ) {
                // 1. Scenic Islamic Artwork Background Layer (Moonlit Sky + Mosque + Water + Lantern + Ornamental Mushaf + Gold Arch & Columns)
                ImmersiveArchSceneryCanvas(
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize()
                )

                // 2. Foreground Structured Vertical Controls & Waveform Layer
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(6.dp))

                    // Top-center isolated solid bright RED circular 'X' button ONLY
                    Surface(
                        shape = CircleShape,
                        color = CrimsonCloseRed,
                        border = BorderStroke(1.5.dp, Color(0xFFFFB4B4).copy(alpha = 0.7f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() }
                            .testTag("vertical_quran_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Golden Basmala Calligraphy
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                            style = TextStyle(
                                fontFamily = AmiriFontFamily,
                                color = WarmGoldLight,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.85f),
                                    offset = Offset(0f, 3f),
                                    blurRadius = 10f
                                )
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vertical_quran_basmala")
                        )
                    }

                    // Thin Gold Filigree Ornament Divider
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(18.dp)
                    ) {
                        val w = size.width
                        val cy = size.height * 0.5f
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, RichAmberGold, WarmGoldLight, RichAmberGold, Color.Transparent)
                            ),
                            start = Offset(0f, cy),
                            end = Offset(w, cy),
                            strokeWidth = 1.6.dp.toPx()
                        )
                        val diamond = Path().apply {
                            moveTo(w * 0.5f, cy - 6.dp.toPx())
                            lineTo(w * 0.5f + 8.dp.toPx(), cy)
                            lineTo(w * 0.5f, cy + 6.dp.toPx())
                            lineTo(w * 0.5f - 8.dp.toPx(), cy)
                            close()
                        }
                        drawPath(diamond, WarmGoldLight)
                        drawCircle(RichAmberGold, radius = 2.6.dp.toPx(), center = Offset(w * 0.5f - 18.dp.toPx(), cy))
                        drawCircle(RichAmberGold, radius = 2.6.dp.toPx(), center = Offset(w * 0.5f + 18.dp.toPx(), cy))
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Reciter Identity Capsule (Real Reciter Name + Neutral Qari Mic Emblem + Ornamental Mushaf Badge)
                    ReciterIdentityPill(
                        reciter = reciter,
                        isPlaying = isPlaying,
                        modifier = Modifier
                            .fillMaxWidth(0.94f)
                            .testTag("vertical_quran_reciter_panel")
                    )

                    // Centerpiece Golden Animated Audio Waveform
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            QuranGoldenWaveformVisualizer(
                                levels = waveformLevels,
                                status = playbackStatus,
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .height(140.dp)
                                    .testTag("vertical_quran_waveform")
                            )

                            if (playbackStatus == QuranPlaybackStatus.LOADING) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = EmeraldDeep.copy(alpha = 0.78f),
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "جارٍ تهيئة التلاوة...",
                                        color = SoftChampagne,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                    )
                                }
                            } else if (playbackStatus == QuranPlaybackStatus.ERROR && !playbackError.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF2B0A0A).copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, RichAmberGold.copy(alpha = 0.7f)),
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = playbackError,
                                        color = SoftChampagne,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom 3 Circular Emerald-and-Gold Playback Control Buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrbitalControlCircle(
                            sizeDp = 52,
                            isPrimary = false,
                            onClick = onPrevious,
                            testTag = "vertical_quran_prev_button"
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "السابق",
                                tint = WarmGoldLight,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        OrbitalControlCircle(
                            sizeDp = 68,
                            isPrimary = true,
                            onClick = onTogglePlay,
                            testTag = "vertical_quran_play_pause_button"
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                                tint = WarmGoldLight,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        OrbitalControlCircle(
                            sizeDp = 52,
                            isPrimary = false,
                            onClick = onNext,
                            testTag = "vertical_quran_next_button"
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "التالي",
                                tint = WarmGoldLight,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    // Space reserved at bottom for the glowing decorative Mushaf & Rahle artwork
                    Spacer(modifier = Modifier.height(138.dp))
                }
            }
        }
    }
}

@Composable
private fun OrbitalControlCircle(
    sizeDp: Int,
    isPrimary: Boolean,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val borderStroke = if (isPrimary) 2.2.dp else 1.6.dp
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(sizeDp.dp)
            .shadow(if (isPrimary) 12.dp else 6.dp, CircleShape, ambientColor = RichAmberGold, spotColor = RichAmberGold)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0E4A39), Color(0xFF05241B))
                )
            )
            .border(borderStroke, Brush.linearGradient(listOf(WarmGoldLight, RichAmberGold, DeepBronzeGold)), CircleShape)
            .testTag(testTag)
    ) {
        content()
    }
}

@Composable
private fun ReciterIdentityPill(
    reciter: ReciterInfo,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = EmeraldDeep.copy(alpha = 0.88f),
        border = BorderStroke(1.8.dp, Brush.horizontalGradient(listOf(DeepBronzeGold, WarmGoldLight, DeepBronzeGold))),
        shadowElevation = 8.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Neutral Qari + Microphone Gold Emblem
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                RichAmberGold.copy(alpha = if (isPlaying) 0.34f else 0.22f),
                                Color(0xFF06271F)
                            )
                        )
                    )
                    .border(1.2.dp, BrightGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                NeutralQariMicEmblem(modifier = Modifier.size(34.dp))
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Center: Real Selected Reciter Name & Style (never invented, never verse text)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = reciter.nameAr,
                        color = WarmGoldLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = reciter.styleAr,
                        color = SoftChampagne.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Decorative Gold Arch Mushaf Medallion
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 46.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF134B3A), Color(0xFF042219))
                        )
                    )
                    .border(1.3.dp, WarmGoldLight, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 12.dp, bottomEnd = 12.dp)),
                contentAlignment = Alignment.Center
            ) {
                DecorativeMiniMushafGlyph(modifier = Modifier.size(34.dp))
            }
        }
    }
}

@Composable
private fun QuranGoldenWaveformVisualizer(
    levels: List<Float>,
    status: QuranPlaybackStatus,
    modifier: Modifier = Modifier
) {
    val barCount = SoundEngine.WAVEFORM_BAR_COUNT
    val normalizedLevels = List(barCount) { idx ->
        when (status) {
            QuranPlaybackStatus.PLAYING -> levels.getOrElse(idx) { 0.14f }.coerceIn(0.06f, 1f)
            QuranPlaybackStatus.PAUSED -> 0.08f
            QuranPlaybackStatus.LOADING -> if (idx in (barCount / 2 - 3)..(barCount / 2 + 3)) 0.14f else 0.05f
            QuranPlaybackStatus.IDLE,
            QuranPlaybackStatus.COMPLETED,
            QuranPlaybackStatus.ERROR -> 0.03f
        }
    }

    val animatedHeights = normalizedLevels.mapIndexed { idx, target ->
        animateFloatAsState(
            targetValue = target,
            animationSpec = tween(
                durationMillis = if (status == QuranPlaybackStatus.PLAYING) 95 else 240,
                easing = FastOutSlowInEasing
            ),
            label = "waveBar$idx"
        ).value
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f
        val slotW = w / barCount.toFloat()
        val barW = (slotW * 0.46f).coerceIn(3.dp.toPx(), 7.dp.toPx())
        val maxHalfBarH = h * 0.44f

        // Warm center radiant glow behind golden waveform when playing
        if (status == QuranPlaybackStatus.PLAYING) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WarmGoldLight.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.5f, cy),
                    radius = w * 0.38f
                ),
                radius = w * 0.38f,
                center = Offset(w * 0.5f, cy)
            )
        }

        animatedHeights.forEachIndexed { idx, frac ->
            val cx = slotW * idx + slotW * 0.5f
            val halfBar = (maxHalfBarH * frac).coerceAtLeast(barW * 0.55f)
            val top = cy - halfBar
            val barH = halfBar * 2f

            // Soft golden bloom around active bars
            if (status == QuranPlaybackStatus.PLAYING && frac > 0.18f) {
                drawRoundRect(
                    color = RichAmberGold.copy(alpha = 0.28f),
                    topLeft = Offset(cx - barW * 0.95f, top - 2.dp.toPx()),
                    size = Size(barW * 1.9f, barH + 4.dp.toPx()),
                    cornerRadius = CornerRadius(barW, barW)
                )
            }

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(RichAmberGold, WarmGoldLight, RichAmberGold),
                    startY = top,
                    endY = top + barH
                ),
                topLeft = Offset(cx - barW * 0.5f, top),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
            )
        }
    }
}

@Composable
private fun NeutralQariMicEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val goldGrad = Brush.verticalGradient(listOf(WarmGoldLight, RichAmberGold))

        // Stylized neutral head & turban silhouette (left side)
        drawCircle(
            brush = goldGrad,
            radius = w * 0.17f,
            center = Offset(w * 0.36f, h * 0.36f)
        )
        // Turban band
        drawRoundRect(
            color = EmeraldDeep,
            topLeft = Offset(w * 0.20f, h * 0.26f),
            size = Size(w * 0.32f, h * 0.08f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Shoulders silhouette
        val torso = Path().apply {
            moveTo(w * 0.14f, h * 0.86f)
            quadraticTo(w * 0.14f, h * 0.56f, w * 0.36f, h * 0.56f)
            quadraticTo(w * 0.58f, h * 0.56f, w * 0.58f, h * 0.86f)
            close()
        }
        drawPath(torso, goldGrad)

        // Classic microphone beside Qari (right side)
        drawRoundRect(
            brush = goldGrad,
            topLeft = Offset(w * 0.67f, h * 0.36f),
            size = Size(w * 0.16f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        drawArc(
            color = WarmGoldLight,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.61f, h * 0.44f),
            size = Size(w * 0.28f, h * 0.26f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        )
        drawLine(
            color = WarmGoldLight,
            start = Offset(w * 0.75f, h * 0.70f),
            end = Offset(w * 0.75f, h * 0.84f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = WarmGoldLight,
            start = Offset(w * 0.66f, h * 0.84f),
            end = Offset(w * 0.84f, h * 0.84f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun DecorativeMiniMushafGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Radiant background glow
        drawCircle(
            brush = Brush.radialGradient(
                listOf(WarmGoldLight.copy(alpha = 0.45f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.46f),
                radius = w * 0.46f
            ),
            radius = w * 0.46f,
            center = Offset(w * 0.5f, h * 0.46f)
        )
        // Small wooden Rahle X-stand
        drawLine(
            color = RichAmberGold,
            start = Offset(w * 0.26f, h * 0.58f),
            end = Offset(w * 0.74f, h * 0.90f),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = RichAmberGold,
            start = Offset(w * 0.74f, h * 0.58f),
            end = Offset(w * 0.26f, h * 0.90f),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Open ornamental golden pages (zero letters)
        val pages = Path().apply {
            moveTo(w * 0.14f, h * 0.44f)
            quadraticTo(w * 0.32f, h * 0.36f, w * 0.5f, h * 0.48f)
            quadraticTo(w * 0.68f, h * 0.36f, w * 0.86f, h * 0.44f)
            lineTo(w * 0.82f, h * 0.66f)
            quadraticTo(w * 0.66f, h * 0.58f, w * 0.5f, h * 0.68f)
            quadraticTo(w * 0.34f, h * 0.58f, w * 0.18f, h * 0.66f)
            close()
        }
        drawPath(pages, WarmGoldLight)
        drawPath(pages, DeepBronzeGold, style = Stroke(width = 1.dp.toPx()))
    }
}

@Composable
private fun ImmersiveArchSceneryCanvas(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. Deep Emerald Moonlit Sky Gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(DeepNightTealTop, DeepNightTealMid, DeepNightTealHorizon, DeepNightWater)
            )
        )

        // Subtle emerald nebula aura behind center
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF15695B).copy(alpha = 0.42f),
                    Color.Transparent
                ),
                center = Offset(w * 0.52f, h * 0.46f),
                radius = w * 0.75f
            ),
            radius = w * 0.75f,
            center = Offset(w * 0.52f, h * 0.46f)
        )

        // Twinkling Stars in upper night sky
        val starOffsets = listOf(
            0.22f to 0.16f, 0.34f to 0.14f, 0.45f to 0.19f, 0.62f to 0.15f, 0.74f to 0.19f,
            0.26f to 0.34f, 0.66f to 0.32f, 0.72f to 0.38f, 0.31f to 0.42f, 0.80f to 0.44f,
            0.40f to 0.40f, 0.58f to 0.41f, 0.21f to 0.49f, 0.78f to 0.51f
        )
        starOffsets.forEachIndexed { i, (xf, yf) ->
            val r = (1.1f + (i % 3) * 0.7f).dp.toPx()
            drawCircle(
                color = WarmGoldLight.copy(alpha = if (i % 2 == 0) 0.72f else 0.42f),
                radius = r,
                center = Offset(w * xf, h * yf)
            )
        }

        // Crescent Moon (top-right inside arch)
        val moonCenter = Offset(w * 0.80f, h * 0.265f)
        val moonR = w * 0.068f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(WarmGoldLight.copy(alpha = 0.30f), Color.Transparent),
                center = moonCenter,
                radius = moonR * 2.4f
            ),
            radius = moonR * 2.4f,
            center = moonCenter
        )
        drawCircle(color = WarmGoldLight, radius = moonR, center = moonCenter)
        drawCircle(
            color = DeepNightTealMid,
            radius = moonR * 0.88f,
            center = Offset(moonCenter.x - moonR * 0.36f, moonCenter.y - moonR * 0.22f)
        )

        // 2. Tranquil Reflecting Lake + Distant Shore Silhouettes
        val horizonY = h * 0.74f
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0A3B34), Color(0xFF04221E), Color(0xFF02110E)),
                startY = horizonY,
                endY = h
            ),
            topLeft = Offset(0f, horizonY),
            size = Size(w, h - horizonY)
        )

        // Illuminated Grand Mosque on Lower-Right Shore
        drawIlluminatedMosqueAndReflection(w, h, horizonY)

        // Foliage silhouettes framing left shoreline
        drawCircle(
            color = Color(0xFF082D22),
            radius = w * 0.24f,
            center = Offset(w * 0.08f, horizonY - h * 0.02f)
        )
        drawCircle(
            color = Color(0xFF0B3C2D),
            radius = w * 0.16f,
            center = Offset(w * 0.20f, horizonY)
        )
        // Small pink/cream blossoms in left foliage
        listOf(0.11f to 0.65f, 0.18f to 0.68f, 0.14f to 0.72f, 0.22f to 0.73f).forEach { (bx, by) ->
            drawCircle(color = Color(0xFFFADAD8), radius = 3.2.dp.toPx(), center = Offset(w * bx, h * by))
        }

        // 3. Ornate Glowing Golden Islamic Fanous Lantern on Lower-Left
        drawGoldenFanousLantern(w, h)

        // 4. Open Ornamental Glowing Mushaf on Wooden Rahle over Prayer Carpet (Bottom Center)
        drawBottomOrnamentalMushafAndRahle(w, h, isPlaying)

        // 5. Left & Right Golden Columns + Ornate Islamic Pointed Arch Overhead
        drawOrnateGoldenArchAndColumns(w, h)
    }
}

private fun DrawScope.drawIlluminatedMosqueAndReflection(w: Float, h: Float, horizonY: Float) {
    val mosqueGold = Brush.verticalGradient(listOf(WarmGoldLight, RichAmberGold, Color(0xFF9F7122)))
    val minaretPositions = listOf(0.66f, 0.77f, 0.87f, 0.92f)
    val minaretHeights = listOf(0.14f, 0.19f, 0.25f, 0.16f)

    // Minarets
    minaretPositions.forEachIndexed { idx, xFrac ->
        val mx = w * xFrac
        val mh = h * minaretHeights[idx]
        val mw = w * 0.018f
        drawRect(
            brush = mosqueGold,
            topLeft = Offset(mx - mw * 0.5f, horizonY - mh),
            size = Size(mw, mh)
        )
        drawCircle(color = WarmGoldLight, radius = mw * 0.9f, center = Offset(mx, horizonY - mh))
    }

    // Domes
    val domeSpecs = listOf(
        Triple(0.69f, 0.055f, 0.06f),
        Triple(0.79f, 0.078f, 0.085f),
        Triple(0.88f, 0.060f, 0.065f)
    )
    domeSpecs.forEach { (cxFrac, rxFrac, hFrac) ->
        val cx = w * cxFrac
        val rw = w * rxFrac
        val dh = h * hFrac
        val dome = Path().apply {
            moveTo(cx - rw, horizonY - h * 0.04f)
            quadraticTo(cx, horizonY - h * 0.04f - dh, cx + rw, horizonY - h * 0.04f)
            close()
        }
        drawPath(dome, mosqueGold)
    }

    // Main Mosque Base Facade & Lit Arches
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFF8DFA0), Color(0xFFC48F35))),
        topLeft = Offset(w * 0.56f, horizonY - h * 0.05f),
        size = Size(w * 0.39f, h * 0.05f)
    )
    for (i in 0 until 7) {
        val ax = w * (0.59f + i * 0.052f)
        drawRoundRect(
            color = Color(0xFFFFF6CF),
            topLeft = Offset(ax, horizonY - h * 0.036f),
            size = Size(w * 0.026f, h * 0.030f),
            cornerRadius = CornerRadius(12f, 12f)
        )
    }

    // Golden Water Reflection Shimmers below mosque
    for (row in 0 until 12) {
        val ry = horizonY + 5.dp.toPx() + row * 7.dp.toPx()
        val widthFactor = (1f - row * 0.055f).coerceAtLeast(0.25f)
        drawLine(
            color = WarmGoldLight.copy(alpha = (0.45f - row * 0.032f).coerceAtLeast(0.06f)),
            start = Offset(w * 0.60f, ry),
            end = Offset(w * (0.60f + 0.32f * widthFactor), ry),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawGoldenFanousLantern(w: Float, h: Float) {
    val lx = w * 0.14f
    val topY = h * 0.69f
    val botY = h * 0.87f
    val lw = w * 0.15f

    // Warm golden ambient glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFCA55).copy(alpha = 0.55f), Color.Transparent),
            center = Offset(lx, (topY + botY) * 0.5f),
            radius = lw * 1.6f
        ),
        radius = lw * 1.6f,
        center = Offset(lx, (topY + botY) * 0.5f)
    )

    // Lantern Top Spire
    val spire = Path().apply {
        moveTo(lx, topY - h * 0.035f)
        lineTo(lx - lw * 0.45f, topY + h * 0.02f)
        lineTo(lx + lw * 0.45f, topY + h * 0.02f)
        close()
    }
    drawPath(spire, Brush.verticalGradient(listOf(WarmGoldLight, Color(0xFF9F6E1E))))

    // Glowing Amber Lattice Body
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFF4BA), Color(0xFFFFAA2B))),
        topLeft = Offset(lx - lw * 0.42f, topY + h * 0.02f),
        size = Size(lw * 0.84f, botY - topY - h * 0.045f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = Color(0xFF6B420F),
        topLeft = Offset(lx - lw * 0.42f, topY + h * 0.02f),
        size = Size(lw * 0.84f, botY - topY - h * 0.045f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 2.dp.toPx())
    )
    // Base pedestal
    drawRoundRect(
        color = Color(0xFF8C5A18),
        topLeft = Offset(lx - lw * 0.50f, botY - h * 0.025f),
        size = Size(lw, h * 0.022f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

private fun DrawScope.drawBottomOrnamentalMushafAndRahle(w: Float, h: Float, isPlaying: Boolean) {
    // Emerald & Gold Prayer Rug Platform at very bottom
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0A3929), Color(0xFF041C14)),
            startY = h * 0.90f,
            endY = h
        ),
        topLeft = Offset(0f, h * 0.90f),
        size = Size(w, h * 0.10f)
    )
    drawLine(
        brush = Brush.horizontalGradient(listOf(DeepBronzeGold, WarmGoldLight, DeepBronzeGold)),
        start = Offset(0f, h * 0.905f),
        end = Offset(w, h * 0.905f),
        strokeWidth = 2.2.dp.toPx()
    )

    // Carved Wooden X-Shaped Rahle Stand
    val cx = w * 0.5f
    val woodBrush = Brush.linearGradient(listOf(Color(0xFF8E5824), Color(0xFF4D2A0D)))
    val legLeft = Path().apply {
        moveTo(cx - w * 0.22f, h * 0.88f)
        lineTo(cx + w * 0.24f, h * 0.985f)
        lineTo(cx + w * 0.16f, h * 0.995f)
        lineTo(cx - w * 0.28f, h * 0.895f)
        close()
    }
    val legRight = Path().apply {
        moveTo(cx + w * 0.22f, h * 0.88f)
        lineTo(cx - w * 0.24f, h * 0.985f)
        lineTo(cx - w * 0.16f, h * 0.995f)
        lineTo(cx + w * 0.28f, h * 0.895f)
        close()
    }
    drawPath(legLeft, woodBrush)
    drawPath(legRight, woodBrush)

    // Soft spiritual golden glow rising from open Mushaf
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                WarmGoldLight.copy(alpha = if (isPlaying) 0.34f else 0.18f),
                Color.Transparent
            ),
            center = Offset(cx, h * 0.84f),
            radius = w * 0.34f
        ),
        radius = w * 0.34f,
        center = Offset(cx, h * 0.84f)
    )

    // Open Illuminated Mushaf Pages (Pure decorative golden lines — ZERO text)
    val bookPath = Path().apply {
        moveTo(cx - w * 0.30f, h * 0.86f)
        lineTo(cx - w * 0.22f, h * 0.79f)
        quadraticTo(cx - w * 0.10f, h * 0.78f, cx, h * 0.82f)
        quadraticTo(cx + w * 0.10f, h * 0.78f, cx + w * 0.22f, h * 0.79f)
        lineTo(cx + w * 0.30f, h * 0.86f)
        quadraticTo(cx + w * 0.14f, h * 0.88f, cx, h * 0.92f)
        quadraticTo(cx - w * 0.14f, h * 0.88f, cx - w * 0.30f, h * 0.86f)
        close()
    }
    drawPath(bookPath, Brush.verticalGradient(listOf(Color(0xFFFFFAEA), Color(0xFFE7D3A3))))
    drawPath(bookPath, Color(0xFF9E6E24), style = Stroke(width = 2.dp.toPx()))
    // Spine crease
    drawLine(
        color = Color(0xFFAA8440),
        start = Offset(cx, h * 0.82f),
        end = Offset(cx, h * 0.92f),
        strokeWidth = 1.6.dp.toPx()
    )
    // Purely ornamental soft geometric rule lines inside pages (no script/words)
    for (lineIdx in 0 until 5) {
        val ly = h * (0.818f + lineIdx * 0.012f)
        drawLine(
            color = Color(0xFFC29E53).copy(alpha = 0.55f),
            start = Offset(cx - w * 0.21f, ly),
            end = Offset(cx - w * 0.05f, ly),
            strokeWidth = 1.1.dp.toPx()
        )
        drawLine(
            color = Color(0xFFC29E53).copy(alpha = 0.55f),
            start = Offset(cx + w * 0.05f, ly),
            end = Offset(cx + w * 0.21f, ly),
            strokeWidth = 1.1.dp.toPx()
        )
    }

    // Soft white & gold blossoms in extreme lower corners
    listOf(0.06f to 0.94f, 0.12f to 0.97f, 0.94f to 0.94f, 0.88f to 0.97f).forEach { (fx, fy) ->
        drawCircle(color = Color(0xFF154935), radius = 16.dp.toPx(), center = Offset(w * fx, h * fy))
        drawCircle(color = Color(0xFFFFF8E8), radius = 8.dp.toPx(), center = Offset(w * fx, h * fy))
        drawCircle(color = RichAmberGold, radius = 2.6.dp.toPx(), center = Offset(w * fx, h * fy))
    }
}

private fun DrawScope.drawOrnateGoldenArchAndColumns(w: Float, h: Float) {
    val colW = w * 0.055f
    val colTopY = h * 0.34f
    val colGoldBrush = Brush.horizontalGradient(
        colors = listOf(Color(0xFF7B5416), RichAmberGold, WarmGoldLight, Color(0xFF7B5416))
    )

    // Left & Right Golden Pillars
    drawRect(colGoldBrush, topLeft = Offset(0f, colTopY), size = Size(colW, h - colTopY))
    drawRect(colGoldBrush, topLeft = Offset(w - colW, colTopY), size = Size(colW, h - colTopY))

    // Pillar Capitals
    drawRoundRect(
        brush = colGoldBrush,
        topLeft = Offset(0f, colTopY - 12.dp.toPx()),
        size = Size(colW * 1.45f, 16.dp.toPx()),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        brush = colGoldBrush,
        topLeft = Offset(w - colW * 1.45f, colTopY - 12.dp.toPx()),
        size = Size(colW * 1.45f, 16.dp.toPx()),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Spandrel Dark Arabesque Fill above the Arch
    val archPath = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w, colTopY)
        lineTo(w - colW, colTopY)
        quadraticTo(w * 0.92f, h * 0.14f, w * 0.5f, h * 0.055f)
        quadraticTo(w * 0.08f, h * 0.14f, colW, colTopY)
        lineTo(0f, colTopY)
        close()
    }
    drawPath(archPath, Color(0xFF0A241C).copy(alpha = 0.88f))

    // Delicate Arabesque Lattice Arcs in Spandrels
    for (ring in 1..4) {
        val inset = ring * 10.dp.toPx()
        val latticeArc = Path().apply {
            moveTo(colW - inset * 0.3f, colTopY)
            quadraticTo(w * 0.08f, h * 0.14f - inset, w * 0.5f, (h * 0.055f - inset).coerceAtLeast(2f))
            quadraticTo(w * 0.92f, h * 0.14f - inset, w - colW + inset * 0.3f, colTopY)
        }
        drawPath(
            path = latticeArc,
            color = RichAmberGold.copy(alpha = 0.36f),
            style = Stroke(width = 1.dp.toPx())
        )
    }

    // Main Glowing Golden Pointed Arch Rim
    val archRim = Path().apply {
        moveTo(colW, colTopY)
        quadraticTo(w * 0.08f, h * 0.14f, w * 0.5f, h * 0.055f)
        quadraticTo(w * 0.92f, h * 0.14f, w - colW, colTopY)
    }
    drawPath(
        path = archRim,
        brush = Brush.horizontalGradient(listOf(DeepBronzeGold, WarmGoldLight, RichAmberGold, WarmGoldLight, DeepBronzeGold)),
        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
    )
}

private tailrec fun Context.findOverlayWindow(): android.view.Window? = when (this) {
    is Activity -> this.window
    is ContextWrapper -> baseContext.findOverlayWindow()
    else -> null
}
