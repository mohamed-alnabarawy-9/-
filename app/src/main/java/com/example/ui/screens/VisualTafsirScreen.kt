package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.model.QuranAyah
import com.example.model.ReciterInfo
import com.example.model.SavedCategory
import com.example.model.UserProfile
import com.example.model.VisualTafsirScene
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldAccent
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VisualTafsirScreen(
    initialSurahNumber: Int,
    initialAyahNumber: Int,
    ayahsForSurah: List<QuranAyah>,
    profile: UserProfile?,
    visualTafsirState: AiTaskState<List<VisualTafsirScene>>,
    isAmbientPlaying: Boolean,
    onToggleAmbient: () -> Unit,
    onSelectSurah: (Int) -> Unit,
    onRequestVisualTafsir: (String, Int, Int, String) -> Unit,
    onPlayRecitation: (QuranAyah, ReciterInfo) -> Unit,
    onSpeakNarrator: (String) -> Unit,
    onStopAudio: () -> Unit,
    onSaveTafsir: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var chosenSurahNumber by remember(initialSurahNumber) { mutableIntStateOf(initialSurahNumber) }
    var chosenAyahInput by remember(initialAyahNumber) { mutableStateOf(initialAyahNumber.toString()) }
    var showSurahModal by remember { mutableStateOf(false) }
    var activeSceneIdx by remember { mutableIntStateOf(0) }
    var isSequencePlaying by remember { mutableStateOf(false) }

    val surahMeta = remember(chosenSurahNumber) {
        IslamicStaticCatalog.surahs.firstOrNull { it.number == chosenSurahNumber }
            ?: IslamicStaticCatalog.surahs.first()
    }
    val currentReciter = remember(profile?.preferredReciterId) {
        IslamicStaticCatalog.reciters.firstOrNull { it.id == profile?.preferredReciterId }
            ?: IslamicStaticCatalog.reciters.first()
    }

    val targetAyahNum = chosenAyahInput.toIntOrNull()?.coerceIn(1, surahMeta.ayahCount) ?: 1
    val matchedAyah = ayahsForSurah.firstOrNull { it.ayahNumber == targetAyahNum }
        ?: QuranAyah(
            surahNumber = surahMeta.number,
            surahName = surahMeta.nameAr,
            ayahNumber = targetAyahNum,
            text = "الآية $targetAyahNum من سورة ${surahMeta.nameAr}",
            page = surahMeta.startPage
        )

    // Auto-advance scenes while sequence playing
    val scenes = (visualTafsirState as? AiTaskState.Success)?.data.orEmpty()
    LaunchedEffect(isSequencePlaying, scenes.size, activeSceneIdx) {
        if (isSequencePlaying && scenes.isNotEmpty()) {
            delay(7000L)
            if (activeSceneIdx < scenes.lastIndex) {
                activeSceneIdx += 1
            } else {
                isSequencePlaying = false
            }
        }
    }

    val backdropRes = when (scenes.getOrNull(activeSceneIdx)?.backdropMood) {
        "DAWN_SKY" -> R.drawable.img_nature_dawn_sky
        "SEA" -> R.drawable.img_nature_sea_horizon
        "VALLEY" -> R.drawable.img_nature_valley_waterfall
        else -> R.drawable.img_nature_mountains_sunrise
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = backdropRes)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            RoyalSectionTopBar(
                title = "التفسير المرئي",
                isAmbientPlaying = isAmbientPlaying,
                onToggleAmbient = onToggleAmbient,
                onBack = {
                    isSequencePlaying = false
                    onStopAudio()
                    onBack()
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Surah & Ayah Selector Card
                RoyalCard {
                    Text(
                        text = "اختر السورة والآية لعرض مشهدها وتفسيرها المرئي",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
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
                                .weight(1.4f)
                                .clickable { showSurahModal = true }
                                .testTag("tafsir_surah_picker")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("السورة", fontSize = 11.sp, color = MutedSandText)
                                Text("سورة ${surahMeta.nameAr}", color = BrightGold, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedTextField(
                            value = chosenAyahInput,
                            onValueChange = { v -> chosenAyahInput = v.filter { it.isDigit() }.take(3) },
                            label = { Text("رقم الآية (1-${surahMeta.ayahCount})") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalGold,
                                unfocusedBorderColor = DeepBronzeGold,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Royal3DButton(
                        text = "تشغيل المشهد المرئي والتلاوة",
                        icon = Icons.Filled.AutoAwesome,
                        testTag = "generate_visual_tafsir_button",
                        onClick = {
                            activeSceneIdx = 0
                            isSequencePlaying = true
                            onPlayRecitation(matchedAyah, currentReciter)
                            onRequestVisualTafsir(
                                surahMeta.nameAr,
                                surahMeta.number,
                                targetAyahNum,
                                matchedAyah.text
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                when (visualTafsirState) {
                    AiTaskState.Idle -> {
                        RoyalCard {
                            Text(
                                text = "نبذة عن التفسير المرئي",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "يعرض هذا القسم أحداث الآيات كمشاهد متتابعة مع التزام كامل بالأدب الشرعي؛ حيث يُرمز لمقام الأنبياء عليهم السلام بهالة نورانية وقورة دون أي تجسيد، مع ظهور الكلمات والتعريفات فوق كل عنصر ونص الآية أسفل الشاشة بالتزامن مع التلاوة.",
                                color = IvoryText,
                                lineHeight = 22.sp
                            )
                        }
                    }
                    AiTaskState.Loading -> {
                        RoyalCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(color = RoyalGold)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("جارٍ إعداد المشاهد المتتابعة والتفسير الموثق...", color = BrightGold)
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
                        val scene = sceneList.getOrElse(activeSceneIdx) { sceneList.first() }

                        // Scene Switcher Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            sceneList.forEachIndexed { idx, s ->
                                val selected = idx == activeSceneIdx
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) RoyalGold else ObsidianBlack.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, RoyalGold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            activeSceneIdx = idx
                                            isSequencePlaying = false
                                        }
                                ) {
                                    Text(
                                        text = "مشهد ${idx + 1}",
                                        color = if (selected) ObsidianBlack else BrightGold,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        // Animated Narrative Stage Card
                        AnimatedContent(targetState = scene, label = "sceneStage") { curScene ->
                            RoyalCard(borderColor = BrightGold) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = curScene.sceneTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = BrightGold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = OnyxElevated,
                                        border = BorderStroke(1.dp, RoyalGold),
                                        modifier = Modifier.clickable {
                                            if (isSequencePlaying) {
                                                isSequencePlaying = false
                                                onStopAudio()
                                            } else {
                                                isSequencePlaying = true
                                                onSpeakNarrator(curScene.tafsirSummary)
                                            }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (isSequencePlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                                tint = BrightGold,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isSequencePlaying) "إيقاف" else "تتابع",
                                                color = SoftChampagne,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                    }
                                }

                                // Element & Character Explanatory Labels
                                if (curScene.elementLabels.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        curScene.elementLabels.forEach { lbl ->
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = EmeraldAccent.copy(alpha = 0.85f),
                                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f))
                                            ) {
                                                Text(
                                                    text = lbl,
                                                    color = IvoryText,
                                                    fontSize = 11.5.sp,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Respectful Prophetic Light Aura if applicable
                                if (curScene.prophetLightSymbolism.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    PropheticLightEmblem(description = curScene.prophetLightSymbolism)
                                }

                                // Character Dialogues & Speech Bubbles above elements
                                Spacer(modifier = Modifier.height(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    curScene.characterDialogues.forEach { dlg ->
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            // Speech bubble above speaker
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (dlg.isPropheticLight) Color(0xFF2B230F) else OnyxElevated,
                                                border = BorderStroke(
                                                    1.2.dp,
                                                    if (dlg.isPropheticLight) BrightGold else DeepBronzeGold
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "«${dlg.line}»",
                                                    color = IvoryText,
                                                    fontSize = 14.sp,
                                                    lineHeight = 22.sp,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(12.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            // Explanatory label on element/character
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (dlg.isPropheticLight) RoyalGold else OnyxSurface,
                                                border = BorderStroke(1.dp, RoyalGold)
                                            ) {
                                                Text(
                                                    text = dlg.speakerLabel,
                                                    color = if (dlg.isPropheticLight) ObsidianBlack else BrightGold,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                // Ayah Subtitle Strip at the bottom of the visual scene
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ObsidianBlack,
                                    border = BorderStroke(1.5.dp, BrightGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${curScene.ayahArabicText} (${curScene.ayahRange})",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 20.sp,
                                        lineHeight = 32.sp,
                                        color = BrightGold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "خلاصة التفسير: ${curScene.tafsirSummary}",
                                    color = SoftChampagne,
                                    lineHeight = 22.sp
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Royal3DButton(
                                        text = "سماع الشرح",
                                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                                        goldPrimary = false,
                                        onClick = { onSpeakNarrator(curScene.tafsirSummary) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Royal3DButton(
                                        text = "حفظ التفسير",
                                        icon = Icons.Filled.BookmarkAdd,
                                        goldPrimary = true,
                                        onClick = {
                                            onSaveTafsir(
                                                "تفسير ${surahMeta.nameAr} (${curScene.ayahRange})",
                                                "${curScene.ayahArabicText}\n\n${curScene.tafsirSummary}",
                                                "التفسير المرئي — سورة ${surahMeta.nameAr}"
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSurahModal) {
        ModalBottomSheet(onDismissRequest = { showSurahModal = false }, containerColor = ObsidianBlack) {
            LazyColumn(
                modifier = Modifier.padding(16.dp).heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(IslamicStaticCatalog.surahs) { meta ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (meta.number == chosenSurahNumber) RoyalGold.copy(alpha = 0.2f) else OnyxSurface,
                        border = BorderStroke(1.dp, DeepBronzeGold),
                        modifier = Modifier.fillMaxWidth().clickable {
                            chosenSurahNumber = meta.number
                            chosenAyahInput = "1"
                            onSelectSurah(meta.number)
                            showSurahModal = false
                        }
                    ) {
                        Text(
                            text = "${meta.number}. سورة ${meta.nameAr} (${meta.ayahCount} آية)",
                            color = BrightGold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PropheticLightEmblem(description: String) {
    val transition = rememberInfiniteTransition(label = "lightAura")
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "pulse"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1F1909))
            .border(1.dp, BrightGold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer { scaleX = pulse; scaleY = pulse }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF8DC), BrightGold, Color.Transparent)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.WbSunny, contentDescription = "نور رمزي وقور", tint = ObsidianBlack, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = description,
            color = SoftChampagne,
            fontSize = 12.5.sp,
            lineHeight = 19.sp,
            modifier = Modifier.weight(1f)
        )
    }
}
