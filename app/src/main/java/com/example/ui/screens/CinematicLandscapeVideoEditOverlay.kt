package com.example.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.ReciterInfo
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.OnyxSurface
import com.example.ui.theme.ReemKufiFontFamily
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val NATURE_VIDEO_FRAMES = listOf(
    R.drawable.img_nature_dawn_sky,
    R.drawable.img_nature_mountains_sunrise,
    R.drawable.img_nature_sea_horizon,
    R.drawable.img_nature_valley_waterfall
)

/**
 * Shared full-screen Cinematic Landscape Video Edit overlay used by:
 * 1) QuranScreen («سماع السورة كاملة» mode)
 * 2) VisualTafsirScreen (Cinema Horizontal Tafsir Edit)
 *
 * Behavior:
 * - Screen gradually fades to black (Fade Out) and smoothly reveals (Fade In).
 * - Requires physical device rotation to Configuration.ORIENTATION_LANDSCAPE before audio/edit begins.
 * - Renders full-bleed animated Ken Burns nature scenes + golden particle atmosphere.
 * - Reveals spoken Arabic text word-by-word in ornate decorative calligraphy (ArefRuqaaFontFamily),
 *   visually distinct from standard Mushaf typography.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CinematicLandscapeVideoEditOverlay(
    headerTitle: String,
    sceneIndexBadge: String,
    currentArabicText: String,
    secondaryCaption: String? = null,
    progress: Float,
    isPlaying: Boolean,
    sceneStepIndex: Int = 0,
    preferredBackdropRes: Int? = null,
    reciters: List<ReciterInfo> = emptyList(),
    selectedReciter: ReciterInfo? = null,
    onSelectReciter: ((ReciterInfo) -> Unit)? = null,
    onTogglePlay: () -> Unit,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    onLandscapeGateStateChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    hideVerseNumbersAndBadges: Boolean = false
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Phase 1: Gradual screen Fade Out (0 -> 1 black curtain) then Fade In (1 -> 0 reveal)
    val blackCurtainAlpha = remember { Animatable(0f) }
    var fadeOutCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        fadeOutCompleted = false
        // Fade screen out gently into darkness
        blackCurtainAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
        delay(140L)
        fadeOutCompleted = true
        // Fade back in gradually onto the gate or full landscape edit
        blackCurtainAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
        )
    }

    // Re-trigger a gentle cinematic fade-in when user physically rotates into landscape
    LaunchedEffect(isLandscape, fadeOutCompleted) {
        if (fadeOutCompleted) {
            onLandscapeGateStateChanged(isLandscape)
            if (isLandscape) {
                blackCurtainAlpha.snapTo(0.85f)
                blackCurtainAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
                )
            }
        } else {
            onLandscapeGateStateChanged(false)
        }
    }

    // Smooth fallback ticker if external player progress stays at 0 while playing (e.g., TTS fallback)
    var fallbackProgress by remember(currentArabicText, isPlaying) { mutableFloatStateOf(0f) }
    LaunchedEffect(currentArabicText, isPlaying, isLandscape, progress) {
        if (!isPlaying || !isLandscape) {
            fallbackProgress = 0f
            return@LaunchedEffect
        }
        if (progress > 0.01f) return@LaunchedEffect
        val wordCount = currentArabicText.trim().split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(1)
        val estMs = (wordCount * 580L).coerceIn(3500L, 18000L)
        val steps = 80
        for (i in 1..steps) {
            if (!isPlaying || !isLandscape) break
            if (progress > 0.02f) break
            delay(estMs / steps)
            fallbackProgress = (i.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
        }
    }

    val effectiveProgress = if (progress > 0.005f) progress.coerceIn(0f, 1f) else fallbackProgress

    var showReciterSheet by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler {
            onDismiss()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (fadeOutCompleted) {
                if (!isLandscape) {
                    LandscapeRotationGateScreen(
                        headerTitle = headerTitle,
                        reciterName = selectedReciter?.nameAr,
                        onDismiss = onDismiss
                    )
                } else {
                    FullScreenNatureVideoEditStage(
                        headerTitle = headerTitle,
                        sceneIndexBadge = sceneIndexBadge,
                        currentArabicText = currentArabicText,
                        secondaryCaption = secondaryCaption,
                        effectiveProgress = effectiveProgress,
                        isPlaying = isPlaying,
                        sceneStepIndex = sceneStepIndex,
                        preferredBackdropRes = preferredBackdropRes,
                        selectedReciter = selectedReciter,
                        hasReciterPicker = reciters.isNotEmpty() && onSelectReciter != null,
                        onOpenReciterPicker = { showReciterSheet = true },
                        onTogglePlay = onTogglePlay,
                        onPrevious = onPrevious,
                        onNext = onNext,
                        onDismiss = onDismiss,
                        hideVerseNumbersAndBadges = hideVerseNumbersAndBadges
                    )
                }
            }

            // Black Fade-Out / Fade-In Curtain
            if (blackCurtainAlpha.value > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = blackCurtainAlpha.value.coerceIn(0f, 1f)))
                )
            }
        }
    }

    if (showReciterSheet && onSelectReciter != null && reciters.isNotEmpty()) {
        ModalBottomSheet(
            onDismissRequest = { showReciterSheet = false },
            containerColor = EmeraldDeep
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "تغيير القارئ أثناء العرض الأفقي",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrightGold
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(reciters) { reciter ->
                        val isSelected = reciter.id == selectedReciter?.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) RoyalGold.copy(alpha = 0.24f) else OnyxSurface,
                            border = BorderStroke(1.dp, if (isSelected) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectReciter(reciter)
                                    showReciterSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(reciter.nameAr, color = BrightGold, fontWeight = FontWeight.Bold)
                                Text("${reciter.originAr} • ${reciter.styleAr}", color = MutedSandText, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeRotationGateScreen(
    headerTitle: String,
    reciterName: String?,
    onDismiss: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rotatePrompt")
    val phoneAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "phoneTiltAngle"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncDrawableImage(
            drawableRes = R.drawable.img_nature_dawn_sky,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            targetMaxDimPx = 1080,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.72f),
                            EmeraldDeep.copy(alpha = 0.84f),
                            Color.Black.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldCardElevated.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, RoyalGold)
                ) {
                    Text(
                        text = headerTitle,
                        fontFamily = ReemKufiFontFamily,
                        color = BrightGold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(OnyxSurface.copy(alpha = 0.9f))
                        .border(1.2.dp, RoyalGold, CircleShape)
                        .testTag("landscape_gate_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = BrightGold)
                }
            }

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = ObsidianBlack.copy(alpha = 0.86f),
                border = BorderStroke(1.6.dp, BrightGold),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("landscape_rotation_gate_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(EmeraldVelvet)
                            .border(1.8.dp, BrightGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ScreenRotation,
                            contentDescription = "تدوير الهاتف إلى الوضع الأفقي",
                            tint = GoldHighlight,
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer { rotationZ = phoneAngle }
                        )
                    }

                    Text(
                        text = "يرجى تدوير الهاتف إلى الوضع الأفقي",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = ReemKufiFontFamily,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        ),
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "قم بتدوير الهاتف فعلياً بالعرض (Landscape) لتنفتح شاشة الإيديت الكاملة على مناظر الطبيعة وتبدأ القراءة بالتشكيل والزخرفة كلمةً بكلمة.",
                        color = SoftChampagne,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    )

                    if (!reciterName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldCardElevated,
                            border = BorderStroke(1.dp, RoyalGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = BrightGold, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "القارئ: $reciterName",
                                    color = IvoryText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Royal3DButton(
                text = "رجوع وإلغاء العرض الأفقي",
                icon = Icons.Filled.Close,
                goldPrimary = false,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private enum class OverlayWordColor(val labelAr: String, val color: Color) {
    GOLD("ذهبي", Color(0xFFFFE082)),
    IVORY("لؤلؤي", Color(0xFFFCFBF7)),
    MINT("زمردي", Color(0xFFA7F3D0))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullScreenNatureVideoEditStage(
    headerTitle: String,
    sceneIndexBadge: String,
    currentArabicText: String,
    secondaryCaption: String?,
    effectiveProgress: Float,
    isPlaying: Boolean,
    sceneStepIndex: Int,
    preferredBackdropRes: Int?,
    selectedReciter: ReciterInfo?,
    hasReciterPicker: Boolean,
    onOpenReciterPicker: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onDismiss: () -> Unit,
    hideVerseNumbersAndBadges: Boolean = false
) {
    var wordColorOption by remember { mutableStateOf(OverlayWordColor.GOLD) }
    var fontSizeOffset by remember { mutableStateOf(0) }
    var wordByWordMode by remember { mutableStateOf(true) }
    val infiniteTransition = rememberInfiniteTransition(label = "natureEditMotion")
    val cameraCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cameraCycle"
    )
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particlePhase"
    )

    // Pick full-screen nature scene drawable and blend smoothly across ayah/scene switches
    val activeNatureRes = remember(sceneStepIndex, preferredBackdropRes) {
        if (preferredBackdropRes != null) preferredBackdropRes
        else NATURE_VIDEO_FRAMES[sceneStepIndex.coerceAtLeast(0) % NATURE_VIDEO_FRAMES.size]
    }

    val camScale = 1.07f + 0.07f * ((sin(cameraCycle) + 1f) * 0.5f)
    val camPanX = sin(cameraCycle * 0.7f) * 28f
    val camPanY = cos(cameraCycle * 0.5f) * 14f

    val words = remember(currentArabicText) {
        currentArabicText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    val visibleWordCount = remember(effectiveProgress, words.size, wordByWordMode) {
        com.example.data.SoundEngine.computeVisibleWordCount(
            totalWords = words.size,
            progress = effectiveProgress,
            wordByWordMode = wordByWordMode
        )
    }
    val visibleWords = remember(words, visibleWordCount) {
        words.take(visibleWordCount)
    }
    val activeWordIdx = (visibleWordCount - 1).coerceAtLeast(0)

    val adaptiveWordFontSp = (when {
        words.size <= 10 -> 36
        words.size <= 22 -> 30
        words.size <= 36 -> 25
        else -> 21
    } + fontSizeOffset).coerceIn(18, 44)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("landscape_nature_video_stage")
    ) {
        // 1. Animated Full-Bleed Nature Scenery Video Layer
        Crossfade(
            targetState = activeNatureRes,
            animationSpec = tween(durationMillis = 1100),
            label = "natureCrossfade"
        ) { frameRes ->
            AsyncDrawableImage(
                drawableRes = frameRes,
                contentDescription = headerTitle,
                contentScale = ContentScale.Crop,
                targetMaxDimPx = 1280,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = camScale
                        scaleY = camScale
                        translationX = camPanX
                        translationY = camPanY
                    }
            )
        }

        // 2. Pure Luminous Nature Atmosphere (no dark screen overlay)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Warm top-right golden sun glow
            val glowCenter = Offset(w * 0.82f, h * 0.16f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoldHighlight.copy(alpha = 0.24f),
                        RoyalGold.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = glowCenter,
                    radius = w * 0.36f
                ),
                center = glowCenter,
                radius = w * 0.36f
            )

            // Gentle floating golden dust motes
            for (i in 0 until 16) {
                val px = w * ((0.06f + i * 0.061f + 0.02f * sin(particlePhase + i)) % 1f)
                val py = h * ((0.14f + i * 0.053f + 0.04f * cos(particlePhase * 0.8f + i * 0.7f)) % 0.88f)
                val moteAlpha = 0.25f + 0.50f * abs(sin(particlePhase + i * 0.65f))
                drawCircle(
                    color = BrightGold.copy(alpha = moteAlpha),
                    radius = if (i % 3 == 0) 4.2f else 2.6f,
                    center = Offset(px, py)
                )
            }
        }

        // 3. Main Landscape HUD + Word-by-Word Ornate Calligraphy Layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Floating Cinema Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianBlack.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.75f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hideVerseNumbersAndBadges || sceneIndexBadge.isBlank()) headerTitle else "$headerTitle • $sceneIndexBadge",
                                fontFamily = ReemKufiFontFamily,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (selectedReciter != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldDeep.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                            modifier = if (hasReciterPicker) Modifier.clickable(onClick = onOpenReciterPicker) else Modifier
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = SoftChampagne, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = selectedReciter.nameAr,
                                    color = SoftChampagne,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.72f))
                        .border(1.2.dp, BrightGold, CircleShape)
                        .testTag("landscape_edit_exit_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق العرض الأفقي", tint = BrightGold)
                }
            }

            // Center Calligraphic Stage: Spoken Words Only (never show unspoken future words prematurely)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = visibleWords,
                    transitionSpec = {
                        fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                    },
                    label = "ayahWordsStage"
                ) { wordList ->
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                wordList.forEachIndexed { idx, word ->
                                    val isCurrent = idx == activeWordIdx && isPlaying
                                    val wordScale by animateFloatAsState(
                                        targetValue = if (isCurrent) 1.15f else 1.0f,
                                        animationSpec = tween(durationMillis = 220),
                                        label = "wordScale"
                                    )
                                    val wordColor by animateColorAsState(
                                        targetValue = if (isCurrent) wordColorOption.color else wordColorOption.color.copy(alpha = 0.90f),
                                        animationSpec = tween(durationMillis = 240),
                                        label = "wordColor"
                                    )

                                    Text(
                                        text = word,
                                        style = TextStyle(
                                            fontFamily = ArefRuqaaFontFamily,
                                            fontSize = adaptiveWordFontSp.sp,
                                            lineHeight = (adaptiveWordFontSp * 1.55f).sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                            color = wordColor,
                                            shadow = Shadow(
                                                color = if (isCurrent) EmeraldDeep.copy(alpha = 0.96f) else Color.Black.copy(alpha = 0.88f),
                                                offset = Offset(0f, 3f),
                                                blurRadius = if (isCurrent) 18f else 12f
                                            )
                                        ),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = wordScale
                                            scaleY = wordScale
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Optional Caption + Customization Controls + Progress & Transport Bar
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!secondaryCaption.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldDeep.copy(alpha = 0.36f),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        Text(
                            text = secondaryCaption,
                            color = SoftChampagne,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // In-overlay customization: Color, Font Size, Word-by-Word vs Full Ayah
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OverlayWordColor.entries.forEach { opt ->
                        val active = opt == wordColorOption
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) opt.color else EmeraldDeep.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, opt.color),
                            modifier = Modifier.clickable { wordColorOption = opt }
                        ) {
                            Text(
                                text = opt.labelAr,
                                color = if (active) ObsidianBlack else opt.color,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldDeep.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, BrightGold),
                        modifier = Modifier.clickable { fontSizeOffset = (fontSizeOffset - 2).coerceAtLeast(-6) }
                    ) {
                        Text("أ-", color = BrightGold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldDeep.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, BrightGold),
                        modifier = Modifier.clickable { fontSizeOffset = (fontSizeOffset + 2).coerceAtMost(10) }
                    ) {
                        Text("أ+", color = BrightGold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (wordByWordMode) BrightGold else EmeraldDeep.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, BrightGold),
                        modifier = Modifier.clickable { wordByWordMode = !wordByWordMode }
                    ) {
                        Text(
                            text = if (wordByWordMode) "كلمة بكلمة" else "الآية كاملة",
                            color = if (wordByWordMode) ObsidianBlack else BrightGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { effectiveProgress },
                    color = BrightGold,
                    trackColor = OnyxElevated.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onPrevious != null) {
                        IconButton(
                            onClick = onPrevious,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ObsidianBlack.copy(alpha = 0.65f))
                                .border(1.dp, RoyalGold.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = "السابق", tint = BrightGold)
                        }
                    }

                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(RoyalGold)
                            .border(1.5.dp, GoldHighlight, CircleShape)
                            .testTag("landscape_edit_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                            tint = ObsidianBlack,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    if (onNext != null) {
                        IconButton(
                            onClick = onNext,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ObsidianBlack.copy(alpha = 0.65f))
                                .border(1.dp, RoyalGold.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "التالي", tint = BrightGold)
                        }
                    }
                }
            }
        }
    }
}
