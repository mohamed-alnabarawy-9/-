package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.model.ConceptCorrectionItem
import com.example.model.DailyFactItem
import com.example.model.SavedCategory
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.viewmodel.AiTaskState

@Composable
fun ConceptCorrectionScreen(
    conceptCheckState: AiTaskState<ConceptCorrectionItem>,
    isAmbientPlaying: Boolean,
    onToggleAmbient: () -> Unit,
    onVerifyConcept: (String) -> Unit,
    onSaveCorrection: (ConceptCorrectionItem) -> Unit,
    onBack: () -> Unit
) {
    var habitInput by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_valley_waterfall)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            RoyalSectionTopBar(
                title = "تصحيح المفاهيم",
                isAmbientPlaying = isAmbientPlaying,
                onToggleAmbient = onToggleAmbient,
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    RoyalCard(borderColor = RoyalGold) {
                        Text(
                            text = "تحقق من أي عادة أو فعل يومي بدليله",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = habitInput,
                            onValueChange = { habitInput = it },
                            label = { Text("اكتب عادة يومية أو مفهوماً تريد التحقق منه...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("concept_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalGold,
                                unfocusedBorderColor = DeepBronzeGold,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Royal3DButton(
                            text = "تحقق بالدليل الشرعي",
                            icon = Icons.Filled.FactCheck,
                            testTag = "verify_concept_button",
                            onClick = { onVerifyConcept(habitInput) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                when (conceptCheckState) {
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("جارٍ التحقق العلمي من المفهوم...", color = BrightGold)
                                }
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        item {
                            RoyalCard(borderColor = ErrorCrimson) {
                                Text(conceptCheckState.message, color = ErrorCrimson)
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        item {
                            ConceptCorrectionCard(
                                item = conceptCheckState.data,
                                highlightNew = true,
                                onSave = { onSaveCorrection(conceptCheckState.data) }
                            )
                        }
                    }
                    AiTaskState.Idle -> {}
                }

                item {
                    Text(
                        text = "أبرز المفاهيم والأخطاء اليومية الشائعة وتصحيحها",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(IslamicStaticCatalog.conceptCorrections) { item ->
                    ConceptCorrectionCard(
                        item = item,
                        highlightNew = false,
                        onSave = { onSaveCorrection(item) }
                    )
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun ConceptCorrectionCard(
    item: ConceptCorrectionItem,
    highlightNew: Boolean,
    onSave: () -> Unit
) {
    RoyalCard(borderColor = if (highlightNew) BrightGold else RoyalGold.copy(alpha = 0.65f)) {
        Surface(
            shape = RoundedCornerShape(50),
            color = OnyxElevated,
            border = BorderStroke(1.dp, DeepBronzeGold)
        ) {
            Text(
                text = item.categoryAr,
                color = BrightGold,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text("الخطأ الشائع:", color = ErrorCrimson, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(item.commonMistake, color = IvoryText, lineHeight = 21.sp)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text("الصواب:", color = EmeraldBright, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(item.correctConcept, color = SoftChampagne, lineHeight = 22.sp)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = OnyxElevated,
            border = BorderStroke(0.8.dp, DeepBronzeGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "الدليل: ${item.evidence}",
                color = BrightGold,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(10.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Royal3DButton(
            text = "حفظ التصحيح في خانة الحفظ",
            icon = Icons.Filled.BookmarkAdd,
            goldPrimary = false,
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun DailyInfoScreen(
    dateKey: String,
    facts: List<DailyFactItem>,
    aiRefreshState: AiTaskState<Unit>,
    isAmbientPlaying: Boolean,
    onToggleAmbient: () -> Unit,
    onCheckMidnightRefresh: () -> Unit,
    onRefreshWithAi: () -> Unit,
    onSaveFact: (DailyFactItem) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) {
        onCheckMidnightRefresh()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_valley_waterfall)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            RoyalSectionTopBar(
                title = "المعلومة اليومية",
                isAmbientPlaying = isAmbientPlaying,
                onToggleAmbient = onToggleAmbient,
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    RoyalCard(borderColor = BrightGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = BrightGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("٣ معلومات متجددة يومياً", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = OnyxElevated,
                                border = BorderStroke(1.dp, DeepBronzeGold)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("١٢:٠٠ ص", color = SoftChampagne, fontSize = 11.5.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "تاريخ اليوم: $dateKey — تتجدد هذه المعلومات تلقائياً في تمام الساعة ١٢ منتصف الليل.",
                            color = MutedSandText,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (aiRefreshState is AiTaskState.Loading) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جارٍ استلهام ٣ معلومات إضافية موثقة...", color = BrightGold)
                            }
                        } else {
                            Royal3DButton(
                                text = "توليد ٣ معلومات موثقة أخرى لليوم",
                                icon = Icons.Filled.Refresh,
                                goldPrimary = false,
                                testTag = "refresh_daily_facts_button",
                                onClick = onRefreshWithAi,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (aiRefreshState is AiTaskState.Error) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(aiRefreshState.message, color = ErrorCrimson, fontSize = 12.sp)
                        }
                    }
                }

                items(facts) { fact ->
                    RoyalCard {
                        Text(
                            text = fact.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = fact.explanation,
                            color = IvoryText,
                            lineHeight = 22.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OnyxElevated,
                            border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("الأجر والثواب: ${fact.reward}", color = EmeraldBright, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Text("الإثبات والدليل: ${fact.evidence}", color = SoftChampagne, fontSize = 13.sp, lineHeight = 20.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Royal3DButton(
                            text = "حفظ المعلومة في خانة الحفظ",
                            icon = Icons.Filled.BookmarkAdd,
                            goldPrimary = true,
                            onClick = { onSaveFact(fact) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}
