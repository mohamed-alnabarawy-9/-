package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.data.SoundEngine
import com.example.model.PrayerLessonGroup
import com.example.model.PrayerLessonStep
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne

@Composable
fun LearnPrayerScreen(
    soundEngine: SoundEngine,
    onSaveLesson: (PrayerLessonStep) -> Unit,
    onBack: () -> Unit
) {
    var selectedGroup by remember { mutableStateOf(PrayerLessonGroup.ALL) }
    DisposableEffect(Unit) {
        onDispose { soundEngine.stopSpeaking() }
    }
    val allSteps = IslamicStaticCatalog.prayerCurriculumSteps
    val filteredSteps = remember(selectedGroup) {
        if (selectedGroup == PrayerLessonGroup.ALL) allSteps
        else allSteps.filter { it.group == selectedGroup }
    }
    var selectedStepId by remember { mutableIntStateOf(allSteps.first().id) }
    val currentStep = filteredSteps.firstOrNull { it.id == selectedStepId } ?: filteredSteps.first()
    val currentIdxInFiltered = filteredSteps.indexOfFirst { it.id == currentStep.id }.coerceAtLeast(0)

    val checkedMap = remember { mutableStateMapOf<String, Boolean>() }

    val illustrationRes = when (currentStep.illustrationKey) {
        "wudu" -> R.drawable.img_learn_wudu_1797165157629
        "postures" -> R.drawable.img_learn_ruku_sujud_1797165157660
        "qibla" -> R.drawable.img_learn_qibla_masjid_1797165160331
        else -> R.drawable.img_illust_prayer_steps_1797073694429
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop(
            overlayImageRes = R.drawable.img_bg_prayer_mihrab,
            overlayAlpha = 0.22f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            DistinctSectionTopBar(
                title = "صلِّ صح",
                subtitle = "منهج متدرج لتعلم الوضوء والصلاة الصحيحة خطوة بخطوة",
                accentColor = BrightGold,
                onBack = {
                    soundEngine.stopSpeaking()
                    onBack()
                },
                trailingContent = {
                    Icon(Icons.Filled.Mosque, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Group filter chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PrayerLessonGroup.entries) { grp ->
                            val active = grp == selectedGroup
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) RoyalGold else EmeraldSurface,
                                border = BorderStroke(1.dp, BrightGold),
                                modifier = Modifier
                                    .clickable {
                                        selectedGroup = grp
                                        val firstMatch = if (grp == PrayerLessonGroup.ALL) allSteps.first() else allSteps.first { it.group == grp }
                                        selectedStepId = firstMatch.id
                                    }
                                    .testTag("prayer_group_${grp.name.lowercase()}")
                            ) {
                                Text(
                                    text = grp.labelAr,
                                    color = if (active) ObsidianBlack else SoftChampagne,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }

                // 17 Step selector chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(filteredSteps) { idx, step ->
                            val isSelected = step.id == currentStep.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) RoyalGold else EmeraldCardElevated,
                                border = BorderStroke(1.1.dp, if (isSelected) BrightGold else DeepBronzeGold),
                                modifier = Modifier
                                    .clickable { selectedStepId = step.id }
                                    .testTag("prayer_step_${step.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) EmeraldDeep else RoyalGold.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${step.id}",
                                            color = BrightGold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = step.titleAr.substringAfter(". "),
                                        color = if (isSelected) ObsidianBlack else IvoryText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Visual Illustration Card (Responsive side-by-side + tap-to-zoom)
                item {
                    ZoomableIllustrationCard(
                        drawableRes = illustrationRes,
                        title = currentStep.titleAr,
                        caption = currentStep.shortCueAr,
                        accentColor = BrightGold
                    )
                }

                // Explanation Card
                item {
                    RoyalCard(borderColor = BrightGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentStep.titleAr,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = AmiriFontFamily,
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${currentStep.id} / ${allSteps.size}",
                                color = SoftChampagne,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = currentStep.explanationAr,
                            color = IvoryText,
                            fontSize = 15.sp,
                            lineHeight = 25.sp
                        )
                    }
                }

                // Exact Adhkar Card
                if (currentStep.exactAdhkarAr.isNotEmpty()) {
                    item {
                        OrnateParchmentCard(borderColor = RoyalGold) {
                            Text(
                                text = "الأذكار والصيغ المأثورة:",
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            currentStep.exactAdhkarAr.forEach { dhikr ->
                                Text(
                                    text = "• $dhikr",
                                    fontFamily = AmiriFontFamily,
                                    color = ObsidianBlack,
                                    fontSize = 17.sp,
                                    lineHeight = 28.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }

                // Interactive Practical Checklist
                item {
                    RoyalCard(borderColor = EmeraldBright.copy(alpha = 0.7f)) {
                        Text(
                            text = "نقاط التحقق العملية (اضغط عند الإتقان):",
                            color = EmeraldBright,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        currentStep.checklistAr.forEachIndexed { idx, itemText ->
                            val key = "${currentStep.id}_$idx"
                            val checked = checkedMap[key] == true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { checkedMap[key] = !checked }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = if (checked) "مكتمل" else "غير مكتمل",
                                    tint = if (checked) EmeraldBright else BrightGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = itemText,
                                    color = if (checked) SoftChampagne else IvoryText,
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp
                                )
                            }
                        }
                    }
                }

                // Fiqh Note & Authentic Source
                item {
                    RoyalCard(
                        borderColor = RoyalGold.copy(alpha = 0.75f),
                        containerColor = EmeraldCardElevated.copy(alpha = 0.94f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("فائدة فقهية ومصدر التوثيق", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentStep.fiqhNoteAr,
                            color = SoftChampagne,
                            fontSize = 13.5.sp,
                            lineHeight = 21.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "المصدر: ${currentStep.sourceAr}",
                            color = MutedSandText,
                            fontSize = 12.sp
                        )
                    }
                }

                // Synchronized Arabic Voice Player for this Step
                item {
                    SynchronizedSpeechCard(
                        title = "استمع للخطوة بصوت متزامن",
                        textToSpeak = currentStep.spokenScriptAr,
                        soundEngine = soundEngine
                    )
                }

                // Prev / Next Step & Save Controls
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Royal3DButton(
                            text = "السابقة",
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            goldPrimary = false,
                            enabled = currentIdxInFiltered > 0,
                            onClick = {
                                if (currentIdxInFiltered > 0) {
                                    selectedStepId = filteredSteps[currentIdxInFiltered - 1].id
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Royal3DButton(
                            text = "التالية",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            goldPrimary = true,
                            enabled = currentIdxInFiltered < filteredSteps.lastIndex,
                            onClick = {
                                if (currentIdxInFiltered < filteredSteps.lastIndex) {
                                    selectedStepId = filteredSteps[currentIdxInFiltered + 1].id
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Royal3DButton(
                        text = "حفظ الدرس في المحفوظات",
                        icon = Icons.Filled.BookmarkAdd,
                        goldPrimary = false,
                        onClick = { onSaveLesson(currentStep) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
