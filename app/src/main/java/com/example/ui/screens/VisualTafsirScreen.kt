package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.data.SoundEngine
import com.example.model.AiDeliveryMode
import com.example.model.QuranAyah
import com.example.model.ReciterInfo
import com.example.model.TafsirEntry
import com.example.model.UserGender
import com.example.model.UserProfile
import com.example.model.VisualTafsirMode
import com.example.model.VisualTafsirScene
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.OnyxSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.viewmodel.AiTaskState
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class TafsirAudioTrack(val labelAr: String) {
    NARRATOR("صوت المفسّر"),
    QURAN("تلاوة الآية"),
    MUTE("صامت")
}

private data class QuickVideoPreset(
    val titleAr: String,
    val surahNum: Int,
    val ayahNum: Int?,
    val mode: VisualTafsirMode
)

private val QUICK_VIDEO_PRESETS = listOf(
    QuickVideoPreset("سورة الفاتحة كاملة", 1, null, VisualTafsirMode.FULL_SURAH),
    QuickVideoPreset("آية الكرسي (البقرة ٢٥٥)", 2, 255, VisualTafsirMode.SPECIFIC_AYAH),
    QuickVideoPreset("سورة يوسف كاملة", 12, null, VisualTafsirMode.FULL_SURAH),
    QuickVideoPreset("سورة الكهف كاملة", 18, null, VisualTafsirMode.FULL_SURAH),
    QuickVideoPreset("سورة يس كاملة", 36, null, VisualTafsirMode.FULL_SURAH),
    QuickVideoPreset("سورة الرحمن كاملة", 55, null, VisualTafsirMode.FULL_SURAH),
    QuickVideoPreset("سورة الملك كاملة", 67, null, VisualTafsirMode.FULL_SURAH),
    QuickVideoPreset("سورة الإخلاص كاملة", 112, null, VisualTafsirMode.FULL_SURAH)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VisualTafsirScreen(
    initialSurahNumber: Int,
    initialAyahNumber: Int,
    ayahsForSurah: List<QuranAyah>,
    profile: UserProfile?,
    visualTafsirState: AiTaskState<List<VisualTafsirScene>>,
    surahTafsirState: AiTaskState<List<TafsirEntry>>,
    soundEngine: SoundEngine,
    gender: UserGender = UserGender.MALE,
    onSelectSurah: (Int) -> Unit,
    onLoadRealTafsir: (Int) -> Unit,
    onRequestVisualTafsir: (VisualTafsirMode, String, Int, Int?, List<QuranAyah>) -> Unit,
    onPlayRecitation: (QuranAyah, ReciterInfo) -> Unit,
    onSpeakNarrator: (String) -> Unit,
    onStopAudio: () -> Unit,
    onSaveTafsir: (String, String, String) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var activePrimaryTab by remember { mutableIntStateOf(0) } // 0 = التفسير الميسّر الموثق, 1 = العرض المرئي التوضيحي
    var tafsirAiMode by remember { mutableStateOf(AiDeliveryMode.READ) }
    var chosenMode by remember { mutableStateOf(VisualTafsirMode.FULL_SURAH) }
    var chosenSurahNumber by remember(initialSurahNumber) { mutableIntStateOf(initialSurahNumber) }
    var chosenAyahInput by remember(initialAyahNumber) { mutableStateOf(initialAyahNumber.toString()) }
    var showSurahModal by remember { mutableStateOf(false) }

    LaunchedEffect(chosenSurahNumber) {
        onLoadRealTafsir(chosenSurahNumber)
    }

    // Video Player Engine State
    var activeSceneIdx by remember { mutableIntStateOf(0) }
    var sceneElapsedSec by remember { mutableFloatStateOf(0f) }
    var isPlaying by remember { mutableStateOf(false) }
    var audioTrack by remember { mutableStateOf(TafsirAudioTrack.NARRATOR) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isLandscapeGateReady by remember { mutableStateOf(false) }

    val surahMeta = remember(chosenSurahNumber) {
        IslamicStaticCatalog.surahs.firstOrNull { it.number == chosenSurahNumber }
            ?: IslamicStaticCatalog.surahs.first()
    }
    val currentReciter = remember(profile?.preferredReciterId) {
        IslamicStaticCatalog.reciters.firstOrNull { it.id == profile?.preferredReciterId }
            ?: IslamicStaticCatalog.reciters.first()
    }

    val targetAyahNum = chosenAyahInput.toIntOrNull()?.coerceIn(1, surahMeta.ayahCount) ?: 1
    val matchedAyah = ayahsForSurah.firstOrNull {
        it.surahNumber == chosenSurahNumber && it.ayahNumber == targetAyahNum
    } ?: QuranAyah(
        surahNumber = surahMeta.number,
        surahName = surahMeta.nameAr,
        ayahNumber = targetAyahNum,
        text = "الآية $targetAyahNum من سورة ${surahMeta.nameAr}",
        page = surahMeta.startPage
    )

    val scenes = (visualTafsirState as? AiTaskState.Success)?.data.orEmpty()
    val currentScene = scenes.getOrNull(activeSceneIdx)

    // Auto-start playback once video scenes load cleanly
    LaunchedEffect(visualTafsirState) {
        if (visualTafsirState is AiTaskState.Success && visualTafsirState.data.isNotEmpty()) {
            activeSceneIdx = 0
            sceneElapsedSec = 0f
            isPlaying = true
        } else if (visualTafsirState is AiTaskState.Loading) {
            isPlaying = false
            onStopAudio()
        }
    }

    // Trigger narration or Quran audio when scene switches during active playback
    LaunchedEffect(isPlaying, activeSceneIdx, audioTrack, scenes.size) {
        val scene = scenes.getOrNull(activeSceneIdx) ?: return@LaunchedEffect
        if (isPlaying) {
            when (audioTrack) {
                TafsirAudioTrack.NARRATOR -> {
                    onStopAudio()
                    onSpeakNarrator(scene.narrationScript.ifBlank { scene.tafsirSummary })
                }
                TafsirAudioTrack.QURAN -> {
                    onStopAudio()
                    val sceneAyahNum = Regex("\\d+").find(scene.ayahRange)?.value?.toIntOrNull()
                        ?: if (chosenMode == VisualTafsirMode.SPECIFIC_AYAH) targetAyahNum else 1
                    val ayahForAudio = ayahsForSurah.firstOrNull {
                        it.surahNumber == chosenSurahNumber && it.ayahNumber == sceneAyahNum
                    } ?: matchedAyah
                    onPlayRecitation(ayahForAudio, currentReciter)
                }
                TafsirAudioTrack.MUTE -> Unit
            }
        } else {
            onStopAudio()
        }
    }

    // Real 100ms frame playback ticker for continuous video playback
    LaunchedEffect(isPlaying, activeSceneIdx, scenes) {
        if (!isPlaying || scenes.isEmpty()) return@LaunchedEffect
        val sceneDuration = (scenes.getOrNull(activeSceneIdx)?.durationSeconds ?: 12).toFloat()
        while (isPlaying) {
            delay(100L)
            sceneElapsedSec += 0.1f
            if (sceneElapsedSec >= sceneDuration) {
                if (activeSceneIdx < scenes.lastIndex) {
                    activeSceneIdx += 1
                    sceneElapsedSec = 0f
                } else {
                    isPlaying = false
                    sceneElapsedSec = sceneDuration
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            isPlaying = false
            onStopAudio()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop(
            overlayImageRes = R.drawable.img_bg_tafsir_cosmos,
            overlayAlpha = 0.24f
        )

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "سينما التفسير المرئي",
                subtitle = "مشاهد فيديو تفاعلية لأي سورة كاملة أو آية",
                accentColor = BrightGold,
                onBack = {
                    isPlaying = false
                    onStopAudio()
                    onBack()
                },
                trailingContent = {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(24.dp)
                    )
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Primary Mode Switcher: Real Tafsir vs Storyboard Cinema
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("التفسير الميسّر الموثق" to 0, "العرض المرئي التوضيحي" to 1).forEach { (label, idx) ->
                        val active = activePrimaryTab == idx
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) RoyalGold else OnyxElevated,
                            border = BorderStroke(1.2.dp, BrightGold),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { activePrimaryTab = idx }
                                .testTag("tafsir_tab_$idx")
                        ) {
                            Text(
                                text = label,
                                color = if (active) ObsidianBlack else IvoryText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 6.dp)
                            )
                        }
                    }
                }

                if (activePrimaryTab == 0) {
                    RoyalCard(borderColor = BrightGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "التفسير الميسّر الموثق — سورة ${surahMeta.nameAr}",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = OnyxElevated,
                                border = BorderStroke(1.dp, RoyalGold),
                                modifier = Modifier.clickable { showSurahModal = true }
                            ) {
                                Text(
                                    text = "تغيير السورة",
                                    color = BrightGold,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "المصدر: التفسير الميسّر — مجمع الملك فهد لطباعة المصحف الشريف (يعمل دون إنترنت للسور المحفوظة وبصورة فورية عبر الشبكة لباقي السور).",
                            color = SoftChampagne,
                            fontSize = 12.sp,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AiDeliveryModeSelector(
                            selectedMode = tafsirAiMode,
                            onSelectMode = { tafsirAiMode = it }
                        )
                    }

                    when (surahTafsirState) {
                        AiTaskState.Loading -> {
                            RoyalCard(borderColor = BrightGold) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("جارٍ تحميل التفسير الميسّر لسورة ${surahMeta.nameAr}...", color = BrightGold)
                                }
                            }
                        }
                        is AiTaskState.Error -> {
                            RoyalCard(borderColor = ErrorCrimson) {
                                Text(surahTafsirState.message, color = ErrorCrimson)
                            }
                        }
                        is AiTaskState.Success -> {
                            val entries = surahTafsirState.data
                            var selectedTafsirAyah by remember(entries, chosenSurahNumber) {
                                mutableIntStateOf(entries.firstOrNull()?.ayahNumber ?: 1)
                            }
                            if (entries.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(entries.take(80)) { entry ->
                                        val sel = entry.ayahNumber == selectedTafsirAyah
                                        FilterChip(
                                            selected = sel,
                                            onClick = { selectedTafsirAyah = entry.ayahNumber },
                                            label = { Text("آية ${entry.ayahNumber}", fontSize = 12.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RoyalGold,
                                                selectedLabelColor = ObsidianBlack,
                                                containerColor = OnyxSurface,
                                                labelColor = IvoryText
                                            )
                                        )
                                    }
                                }
                                val currentEntry = entries.firstOrNull { it.ayahNumber == selectedTafsirAyah } ?: entries.first()
                                val matchingAyah = ayahsForSurah.firstOrNull {
                                    it.surahNumber == chosenSurahNumber && it.ayahNumber == currentEntry.ayahNumber
                                } ?: QuranAyah(
                                    surahNumber = chosenSurahNumber,
                                    surahName = surahMeta.nameAr,
                                    ayahNumber = currentEntry.ayahNumber,
                                    text = currentEntry.ayahText.ifBlank { "الآية ${currentEntry.ayahNumber}" },
                                    page = surahMeta.startPage
                                )

                                RoyalCard(borderColor = BrightGold) {
                                    Text(
                                        text = "سورة ${surahMeta.nameAr} — الآية ${currentEntry.ayahNumber}",
                                        color = BrightGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    if (matchingAyah.text.isNotBlank()) {
                                        Text(
                                            text = "${matchingAyah.text} ﴿${currentEntry.ayahNumber}﴾",
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 20.sp,
                                            lineHeight = 34.sp,
                                            color = SoftChampagne
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    Text(
                                        text = currentEntry.tafsirText,
                                        color = IvoryText,
                                        fontSize = 15.sp,
                                        lineHeight = 25.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "المصدر: ${currentEntry.sourceAr}",
                                        color = MutedSandText,
                                        fontSize = 11.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Royal3DButton(
                                            text = "تلاوة الآية",
                                            icon = Icons.Filled.PlayArrow,
                                            goldPrimary = false,
                                            onClick = { onPlayRecitation(matchingAyah, currentReciter) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        Royal3DButton(
                                            text = "حفظ التفسير",
                                            icon = Icons.Filled.BookmarkAdd,
                                            goldPrimary = true,
                                            onClick = {
                                                onSaveTafsir(
                                                    "التفسير الميسّر: ${surahMeta.nameAr} (${currentEntry.ayahNumber})",
                                                    "${matchingAyah.text}\n\n${currentEntry.tafsirText}",
                                                    currentEntry.sourceAr
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                RoyalCard(borderColor = RoyalGold) {
                                    Text("التفسير الميسّر بالصوت أو القراءة", color = BrightGold, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AiAdaptiveResponseView(
                                        responseKey = "tafsir_${chosenSurahNumber}_${currentEntry.ayahNumber}",
                                        fullText = currentEntry.tafsirText,
                                        mode = tafsirAiMode,
                                        soundEngine = soundEngine,
                                        gender = gender
                                    )
                                }
                            }
                        }
                        AiTaskState.Idle -> Unit
                    }
                } else {
                    // Truthful educational framing for Storyboard Visual Tafsir
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = OnyxElevated,
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "تنويه علمي: العرض المرئي التوضيحي يقدّم مشاهد طبيعية ورمزية نورانية متسلسلة مع التفسير الصوتي الموثق للمساعدة على التدبر، ولا يدّعي تصوير أحداث تاريخية أو تمثيل أشخاص الأنبياء.",
                            color = SoftChampagne,
                            fontSize = 12.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                // 1. Video Setup & Scope Selection Studio
                RoyalCard(borderColor = BrightGold) {
                    Text(
                        text = "اختر نطاق التفسير المرئي",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Mode Toggle: Full Surah vs Specific Ayah
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VisualTafsirMode.entries.forEach { mode ->
                            val selected = mode == chosenMode
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) RoyalGold else OnyxElevated,
                                border = BorderStroke(1.2.dp, if (selected) BrightGold else DeepBronzeGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { chosenMode = mode }
                                    .testTag("tafsir_mode_${mode.name.lowercase()}")
                            ) {
                                Text(
                                    text = if (mode == VisualTafsirMode.FULL_SURAH) "السورة كاملة" else "آية معينة",
                                    color = if (selected) ObsidianBlack else IvoryText,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 11.dp, horizontal = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Surah & Optional Ayah Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OnyxElevated,
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier
                                .weight(1.3f)
                                .clickable { showSurahModal = true }
                                .testTag("tafsir_surah_picker")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("السورة المختارة (١١٤ سورة)", fontSize = 11.sp, color = MutedSandText)
                                Text(
                                    text = "سورة ${surahMeta.nameAr} (${surahMeta.ayahCount} آية)",
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (chosenMode == VisualTafsirMode.SPECIFIC_AYAH) {
                            OutlinedTextField(
                                value = chosenAyahInput,
                                onValueChange = { v -> chosenAyahInput = v.filter { it.isDigit() }.take(3) },
                                label = { Text("الآية (1-${surahMeta.ayahCount})") },
                                singleLine = true,
                                modifier = Modifier.weight(0.9f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RoyalGold,
                                    unfocusedBorderColor = DeepBronzeGold,
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText
                                )
                            )
                        }
                    }

                    // Quick Ayah Chips when in SPECIFIC_AYAH mode
                    if (chosenMode == VisualTafsirMode.SPECIFIC_AYAH && ayahsForSurah.isNotEmpty() && ayahsForSurah.firstOrNull()?.surahNumber == chosenSurahNumber) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ayahsForSurah.take(40)) { a ->
                                val isSel = a.ayahNumber == targetAyahNum
                                FilterChip(
                                    selected = isSel,
                                    onClick = { chosenAyahInput = a.ayahNumber.toString() },
                                    label = { Text("آية ${a.ayahNumber}", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalGold,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = OnyxSurface,
                                        labelColor = IvoryText
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OnyxElevated,
                            border = BorderStroke(0.9.dp, DeepBronzeGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${matchedAyah.text} ﴿${matchedAyah.ayahNumber}﴾",
                                fontFamily = AmiriFontFamily,
                                fontSize = 18.sp,
                                lineHeight = 30.sp,
                                color = SoftChampagne,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("مختارات سريعة جاهزة للتشغيل:", color = MutedSandText, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(QUICK_VIDEO_PRESETS) { preset ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = OnyxSurface,
                                border = BorderStroke(1.dp, DeepBronzeGold),
                                modifier = Modifier.clickable {
                                    chosenMode = preset.mode
                                    chosenSurahNumber = preset.surahNum
                                    if (preset.ayahNum != null) {
                                        chosenAyahInput = preset.ayahNum.toString()
                                    }
                                    onSelectSurah(preset.surahNum)
                                    val meta = IslamicStaticCatalog.surahs.first { it.number == preset.surahNum }
                                    onRequestVisualTafsir(
                                        preset.mode,
                                        meta.nameAr,
                                        meta.number,
                                        preset.ayahNum,
                                        emptyList()
                                    )
                                }
                            ) {
                                Text(
                                    text = preset.titleAr,
                                    color = BrightGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Royal3DButton(
                        text = if (chosenMode == VisualTafsirMode.FULL_SURAH) {
                            "إنتاج وتشغيل فيديو سورة ${surahMeta.nameAr} كاملة"
                        } else {
                            "تشغيل فيديو تفسير الآية $targetAyahNum"
                        },
                        icon = Icons.Filled.AutoAwesome,
                        testTag = "generate_visual_tafsir_button",
                        onClick = {
                            onRequestVisualTafsir(
                                chosenMode,
                                surahMeta.nameAr,
                                surahMeta.number,
                                if (chosenMode == VisualTafsirMode.SPECIFIC_AYAH) targetAyahNum else null,
                                ayahsForSurah
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 2. Video Player & Storyboard Area
                when (visualTafsirState) {
                    AiTaskState.Idle -> {
                        IllustrativeConceptBanner(
                            drawableRes = R.drawable.img_bg_tafsir_cosmos,
                            title = "مسرح الفيديو القرآني الموثق",
                            subtitle = "اختر أي سورة كاملة أو آية محددة لإنتاج مشاهد تفسير مرئية متسلسلة مع التلاوة والشرح الصوتي المنطوق والالتزام التام بالأدب الشرعي.",
                            accentColor = BrightGold
                        )
                    }

                    AiTaskState.Loading -> {
                        RoyalCard(borderColor = BrightGold) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = if (chosenMode == VisualTafsirMode.FULL_SURAH) {
                                        "جارٍ إخراج فيديو التفسير المرئي لسورة ${surahMeta.nameAr} كاملة..."
                                    } else {
                                        "جارٍ إخراج فيديو التفسير المرئي للآية $targetAyahNum..."
                                    },
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "يتم تجهيز المشاهد المتسلسلة، الرمزية النورانية، والشرح الصوتي الموثق",
                                    color = MutedSandText,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    is AiTaskState.Error -> {
                        RoyalCard(borderColor = ErrorCrimson) {
                            Text(visualTafsirState.message, color = ErrorCrimson)
                        }
                    }

                    is AiTaskState.Success -> {
                        val sceneList = visualTafsirState.data
                        val safeIdx = activeSceneIdx.coerceIn(0, (sceneList.size - 1).coerceAtLeast(0))
                        val scene = sceneList[safeIdx]

                        VisualTafsirVideoPlayerCard(
                            surahName = surahMeta.nameAr,
                            scenes = sceneList,
                            activeIndex = safeIdx,
                            sceneElapsedSec = sceneElapsedSec,
                            isPlaying = isPlaying,
                            audioTrack = audioTrack,
                            onTogglePlay = {
                                if (!isPlaying && safeIdx == sceneList.lastIndex && sceneElapsedSec >= scene.durationSeconds - 0.2f) {
                                    activeSceneIdx = 0
                                    sceneElapsedSec = 0f
                                }
                                isPlaying = !isPlaying
                            },
                            onSelectScene = { idx ->
                                activeSceneIdx = idx.coerceIn(0, sceneList.lastIndex)
                                sceneElapsedSec = 0f
                            },
                            onSeekGlobal = { targetGlobalSec ->
                                var acc = 0f
                                var foundIdx = 0
                                var localOffset = 0f
                                for (i in sceneList.indices) {
                                    val dur = sceneList[i].durationSeconds.toFloat()
                                    if (targetGlobalSec <= acc + dur || i == sceneList.lastIndex) {
                                        foundIdx = i
                                        localOffset = (targetGlobalSec - acc).coerceIn(0f, dur)
                                        break
                                    }
                                    acc += dur
                                }
                                activeSceneIdx = foundIdx
                                sceneElapsedSec = localOffset
                            },
                            onCycleAudioTrack = {
                                val nextOrd = (audioTrack.ordinal + 1) % TafsirAudioTrack.entries.size
                                audioTrack = TafsirAudioTrack.entries[nextOrd]
                            },
                            onEnterFullscreen = {
                                isPlaying = false
                                onStopAudio()
                                isFullscreen = true
                            },
                            onSpeakSummary = { onSpeakNarrator(scene.narrationScript.ifBlank { scene.tafsirSummary }) },
                            onSaveScene = {
                                onSaveTafsir(
                                    "تفسير ${surahMeta.nameAr} (${scene.ayahRange})",
                                    "${scene.ayahArabicText}\n\n${scene.tafsirSummary}",
                                    "التفسير المرئي — سورة ${surahMeta.nameAr}"
                                )
                            }
                        )

                        Royal3DButton(
                            text = "تشغيل التفسير بالوضع الأفقي (مشهد الطبيعة الكامل)",
                            icon = Icons.Filled.Fullscreen,
                            goldPrimary = true,
                            testTag = "tafsir_landscape_edit_button",
                            onClick = {
                                isPlaying = false
                                onStopAudio()
                                isFullscreen = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Interactive Video Storyboard Chapters
                        Text(
                            text = "فصول ومشاهد الفيديو (${sceneList.size} مشاهد)",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold
                        )
                        sceneList.forEachIndexed { idx, s ->
                            val active = idx == safeIdx
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (active) OnyxElevated else ObsidianBlack.copy(alpha = 0.90f),
                                border = BorderStroke(if (active) 1.6.dp else 1.dp, if (active) BrightGold else DeepBronzeGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeSceneIdx = idx
                                        sceneElapsedSec = 0f
                                        isPlaying = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (active) BrightGold else OnyxSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            color = if (active) ObsidianBlack else BrightGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.sceneTitle,
                                            color = BrightGold,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${s.ayahRange} • ${s.durationSeconds} ث",
                                            color = MutedSandText,
                                            fontSize = 11.5.sp
                                        )
                                        Text(
                                            text = s.tafsirSummary,
                                            color = IvoryText,
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = if (active && isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "تشغيل المشهد",
                                        tint = BrightGold
                                    )
                                }
                            }
                        }
                    }
                }
                } // end activePrimaryTab == 1
                Spacer(modifier = Modifier.height(10.dp))
            }

            EmeraldSectionBottomBar(
                onHome = {
                    isPlaying = false
                    onStopAudio()
                    onBack()
                },
                onSettings = onOpenSettings
            )
        }
    }

    // Fullscreen Landscape Nature Video Edit Cinema (same Fade Out/In + Gate + Ornate Font experience)
    if (isFullscreen && scenes.isNotEmpty()) {
        val safeIdx = activeSceneIdx.coerceIn(0, scenes.lastIndex)
        val scene = scenes[safeIdx]
        val sceneProg = (sceneElapsedSec / scene.durationSeconds.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        val sceneTextForEdit = buildString {
            if (scene.ayahArabicText.isNotBlank()) {
                append(scene.ayahArabicText)
                append(" ")
            }
            if (scene.tafsirSummary.isNotBlank()) {
                append("— ")
                append(scene.tafsirSummary)
            }
        }.trim()

        CinematicLandscapeVideoEditOverlay(
            headerTitle = "التفسير المرئي • سورة ${surahMeta.nameAr}",
            sceneIndexBadge = "مشهد ${safeIdx + 1} من ${scenes.size} (${scene.ayahRange})",
            currentArabicText = sceneTextForEdit.ifBlank { scene.sceneTitle },
            secondaryCaption = scene.narrationScript.ifBlank { scene.sceneTitle },
            progress = sceneProg,
            isPlaying = isPlaying,
            sceneStepIndex = safeIdx,
            preferredBackdropRes = when (scene.backdropMood) {
                "DAWN_SKY" -> R.drawable.img_nature_dawn_sky
                "SEA" -> R.drawable.img_nature_sea_horizon
                "VALLEY" -> R.drawable.img_nature_valley_waterfall
                "MOUNTAINS" -> R.drawable.img_nature_mountains_sunrise
                else -> null
            },
            reciters = IslamicStaticCatalog.reciters,
            selectedReciter = currentReciter,
            onSelectReciter = null,
            onTogglePlay = {
                if (isLandscapeGateReady) {
                    if (!isPlaying && safeIdx == scenes.lastIndex && sceneElapsedSec >= scene.durationSeconds - 0.2f) {
                        activeSceneIdx = 0
                        sceneElapsedSec = 0f
                    }
                    isPlaying = !isPlaying
                }
            },
            onPrevious = if (safeIdx > 0) {
                {
                    activeSceneIdx = safeIdx - 1
                    sceneElapsedSec = 0f
                }
            } else null,
            onNext = if (safeIdx < scenes.lastIndex) {
                {
                    activeSceneIdx = safeIdx + 1
                    sceneElapsedSec = 0f
                }
            } else null,
            onLandscapeGateStateChanged = { ready ->
                isLandscapeGateReady = ready
                if (ready) {
                    isPlaying = true
                } else {
                    isPlaying = false
                    onStopAudio()
                }
            },
            onDismiss = {
                isFullscreen = false
                isLandscapeGateReady = false
                isPlaying = false
                onStopAudio()
            }
        )
    }

    // All 114 Surahs Picker Bottom Sheet
    if (showSurahModal) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(search) {
            val q = search.trim()
            if (q.isEmpty()) IslamicStaticCatalog.surahs
            else IslamicStaticCatalog.surahs.filter { it.nameAr.contains(q) || it.number.toString() == q }
        }
        ModalBottomSheet(onDismissRequest = { showSurahModal = false }, containerColor = ObsidianBlack) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("اختر السورة للتفسير المرئي (١١٤ سورة)", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("ابحث باسم السورة أو رقمها...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalGold) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = DeepBronzeGold,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered) { meta ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (meta.number == chosenSurahNumber) RoyalGold.copy(alpha = 0.22f) else OnyxSurface,
                            border = BorderStroke(1.dp, DeepBronzeGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    chosenSurahNumber = meta.number
                                    chosenAyahInput = "1"
                                    onSelectSurah(meta.number)
                                    showSurahModal = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${meta.number}. سورة ${meta.nameAr}", color = BrightGold, fontWeight = FontWeight.Bold)
                                Text("${meta.ayahCount} آية", color = MutedSandText, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualTafsirVideoPlayerCard(
    surahName: String,
    scenes: List<VisualTafsirScene>,
    activeIndex: Int,
    sceneElapsedSec: Float,
    isPlaying: Boolean,
    audioTrack: TafsirAudioTrack,
    onTogglePlay: () -> Unit,
    onSelectScene: (Int) -> Unit,
    onSeekGlobal: (Float) -> Unit,
    onCycleAudioTrack: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onSpeakSummary: () -> Unit,
    onSaveScene: () -> Unit
) {
    val curScene = scenes[activeIndex]
    val totalDurationSec = remember(scenes) { scenes.sumOf { it.durationSeconds }.coerceAtLeast(1).toFloat() }
    val elapsedBeforeCurrent = remember(scenes, activeIndex) {
        scenes.take(activeIndex).sumOf { it.durationSeconds }.toFloat()
    }
    val globalElapsed = (elapsedBeforeCurrent + sceneElapsedSec).coerceIn(0f, totalDurationSec)
    val sceneProgress = (sceneElapsedSec / curScene.durationSeconds.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    RoyalCard(borderColor = BrightGold, contentPadding = PaddingValues(12.dp)) {
        // Video Header Status Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "مشهد ${activeIndex + 1} من ${scenes.size} • سورة $surahName",
                    color = SoftChampagne,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = curScene.sceneTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = BrightGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = OnyxElevated,
                border = BorderStroke(1.dp, RoyalGold),
                modifier = Modifier
                    .clickable(onClick = onCycleAudioTrack)
                    .testTag("tafsir_audio_track_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (audioTrack == TafsirAudioTrack.MUTE) {
                            Icons.AutoMirrored.Filled.VolumeOff
                        } else {
                            Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(audioTrack.labelAr, color = SoftChampagne, fontSize = 11.5.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Animated 60fps Video Canvas Stage
        AnimatedCinemaViewport(
            scene = curScene,
            sceneProgress = sceneProgress,
            isPlaying = isPlaying,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(10f / 9f)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Seekbar & Time Readout
        Slider(
            value = globalElapsed,
            onValueChange = onSeekGlobal,
            valueRange = 0f..totalDurationSec,
            colors = SliderDefaults.colors(
                thumbColor = BrightGold,
                activeTrackColor = RoyalGold,
                inactiveTrackColor = DeepBronzeGold.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tafsir_video_seekbar")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatVideoTime(globalElapsed.toInt()),
                color = SoftChampagne,
                fontSize = 12.sp
            )
            // Interactive Transport Buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (activeIndex > 0) onSelectScene(activeIndex - 1) },
                    enabled = activeIndex > 0,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "المشهد السابق",
                        tint = if (activeIndex > 0) BrightGold else MutedSandText
                    )
                }
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(RoyalGold)
                        .testTag("tafsir_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                        tint = ObsidianBlack,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(
                    onClick = { if (activeIndex < scenes.lastIndex) onSelectScene(activeIndex + 1) },
                    enabled = activeIndex < scenes.lastIndex,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "المشهد التالي",
                        tint = if (activeIndex < scenes.lastIndex) BrightGold else MutedSandText
                    )
                }
                IconButton(
                    onClick = onEnterFullscreen,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fullscreen,
                        contentDescription = "ملء الشاشة",
                        tint = BrightGold
                    )
                }
            }
            Text(
                text = formatVideoTime(totalDurationSec.toInt()),
                color = MutedSandText,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Spoken Explanation & Save Actions
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = OnyxElevated,
            border = BorderStroke(0.9.dp, DeepBronzeGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "التفسير الميسّر للمشهد:",
                    color = BrightGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = curScene.tafsirSummary,
                    color = IvoryText,
                    fontSize = 13.5.sp,
                    lineHeight = 22.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Royal3DButton(
                text = "إعادة الشرح",
                icon = Icons.Filled.RecordVoiceOver,
                goldPrimary = false,
                onClick = onSpeakSummary,
                modifier = Modifier.weight(1f)
            )
            Royal3DButton(
                text = "حفظ المشهد",
                icon = Icons.Filled.BookmarkAdd,
                goldPrimary = true,
                onClick = onSaveScene,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimatedCinemaViewport(
    scene: VisualTafsirScene,
    sceneProgress: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val backdropRes = when (scene.backdropMood) {
        "DAWN_SKY" -> R.drawable.img_nature_dawn_sky
        "SEA" -> R.drawable.img_nature_sea_horizon
        "VALLEY" -> R.drawable.img_nature_valley_waterfall
        "MOUNTAINS" -> R.drawable.img_nature_mountains_sunrise
        "NIGHT_SANCTUARY" -> R.drawable.img_bg_dua_night
        "MIHRAB" -> R.drawable.img_bg_prayer_mihrab
        else -> R.drawable.img_bg_tafsir_cosmos
    }

    val infiniteTransition = rememberInfiniteTransition(label = "cinemaLoop")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerPhase"
    )

    // Smooth Ken Burns camera zoom & subtle pan synced to sceneProgress
    val camScale = 1.02f + (sceneProgress * 0.14f)
    val camShiftX = (if (scene.sceneIndex % 2 == 0) 1f else -1f) * (sceneProgress * 22f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(1.6.dp, BrightGold, RoundedCornerShape(18.dp))
            .background(ObsidianBlack)
    ) {
        // 1. Moving Ken Burns Scenery Backdrop
        Image(
            painter = painterResource(id = backdropRes),
            contentDescription = scene.sceneTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = camScale
                    scaleY = camScale
                    translationX = camShiftX
                }
        )

        // 2. Dynamic Atmospheric Light & Visual Motif Overlay on Canvas (respects Islamic etiquette)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.34f)
            val motif = scene.visualMotif

            when {
                motif == "PROPHETIC_LIGHT" || scene.prophetLightSymbolism.isNotBlank() -> {
                    val pulseR = w * (0.14f + 0.03f * sin(shimmerPhase))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF8DC).copy(alpha = 0.85f),
                                BrightGold.copy(alpha = 0.45f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = pulseR * 1.9f
                        ),
                        center = center,
                        radius = pulseR * 1.9f
                    )
                    for (ray in 0 until 8) {
                        val angle = (ray * PI / 4.0) + (shimmerPhase * 0.15)
                        val startR = pulseR * 0.6f
                        val endR = pulseR * 1.65f
                        drawLine(
                            color = BrightGold.copy(alpha = 0.55f),
                            start = Offset(
                                center.x + (cos(angle) * startR).toFloat(),
                                center.y + (sin(angle) * startR).toFloat()
                            ),
                            end = Offset(
                                center.x + (cos(angle) * endR).toFloat(),
                                center.y + (sin(angle) * endR).toFloat()
                            ),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                motif == "SEA_HORIZON" || motif == "FLOWING_PARADISE" -> {
                    for (wave in 0..3) {
                        val yBase = h * (0.62f + wave * 0.05f)
                        val xShift = sin(shimmerPhase + wave) * 28f
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, SoftChampagne.copy(alpha = 0.35f), Color.Transparent)
                            ),
                            start = Offset(w * 0.1f + xShift, yBase),
                            end = Offset(w * 0.9f + xShift, yBase),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                else -> {
                    // Celestial starlight / sunbeam particles
                    for (p in 0 until 10) {
                        val px = w * ((0.12f + p * 0.085f + 0.03f * sin(shimmerPhase + p)) % 1f)
                        val py = h * (0.12f + ((p * 0.17f + sceneProgress * 0.15f) % 0.48f))
                        val alpha = 0.35f + 0.45f * kotlin.math.abs(sin(shimmerPhase + p * 0.8f))
                        drawCircle(
                            color = BrightGold.copy(alpha = alpha),
                            radius = if (p % 2 == 0) 4.5f else 3f,
                            center = Offset(px, py)
                        )
                    }
                }
            }

            // Subtle vignette frame edge only at very top/bottom for readable subtitles
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ObsidianBlack.copy(alpha = 0.55f),
                        Color.Transparent,
                        Color.Transparent,
                        ObsidianBlack.copy(alpha = 0.85f)
                    )
                )
            )
            drawRect(
                color = RoyalGold.copy(alpha = if (isPlaying) 0.5f else 0.25f),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // 3. Animated Top Story Labels & Prophetic Light Symbolism Badge
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnimatedVisibility(
                visible = sceneProgress >= 0.02f,
                enter = fadeIn(tween(400)) + slideInVertically { -12 }
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scene.elementLabels.take(4).forEach { lbl ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldAccent.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = lbl,
                                color = IvoryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (scene.prophetLightSymbolism.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF221A08).copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, BrightGold)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WbSunny,
                            contentDescription = "نور نبوي وقور",
                            tint = BrightGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = scene.prophetLightSymbolism,
                            color = SoftChampagne,
                            fontSize = 11.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. Mid-Frame Timed Dialogue Bubble Callout
        val activeDialogue = remember(scene.characterDialogues, sceneProgress) {
            val list = scene.characterDialogues
            if (list.isEmpty()) null
            else {
                val idx = ((sceneProgress * list.size).toInt()).coerceIn(0, list.lastIndex)
                list[idx]
            }
        }
        if (activeDialogue != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = (if (activeDialogue.isPropheticLight) Color(0xFF2B210B) else ObsidianBlack).copy(alpha = 0.88f),
                border = BorderStroke(1.2.dp, if (activeDialogue.isPropheticLight) BrightGold else RoyalGold),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = activeDialogue.speakerLabel,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "«${activeDialogue.line}»",
                        color = IvoryText,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 5. Bottom Quranic Ayah Subtitle & Live Voiceover Caption Strip
        Surface(
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
            color = ObsidianBlack.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${scene.ayahArabicText} (${scene.ayahRange})",
                    fontFamily = AmiriFontFamily,
                    fontSize = 17.5.sp,
                    lineHeight = 27.sp,
                    color = BrightGold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (scene.narrationScript.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = scene.narrationScript,
                        color = SoftChampagne,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun formatVideoTime(totalSeconds: Int): String {
    val m = (totalSeconds.coerceAtLeast(0)) / 60
    val s = (totalSeconds.coerceAtLeast(0)) % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}
