package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.model.ConceptCorrectionItem
import com.example.model.DailyFactItem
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
import java.util.Calendar

private val CORRECTION_ACCENT = Color(0xFF4ADE80)
private val DAILY_INFO_ACCENT = Color(0xFFFBBF24)

@Composable
fun ConceptCorrectionScreen(
    conceptCheckState: AiTaskState<ConceptCorrectionItem>,
    onVerifyConcept: (String) -> Unit,
    onSaveCorrection: (ConceptCorrectionItem) -> Unit,
    onBack: () -> Unit
) {
    var habitInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val categories = remember {
        IslamicStaticCatalog.conceptCorrections.map { it.categoryAr }.distinct()
    }
    val visibleItems = remember(selectedCategory) {
        val all = IslamicStaticCatalog.conceptCorrections
        if (selectedCategory == null) all else all.filter { it.categoryAr == selectedCategory }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_valley_waterfall)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            DistinctSectionTopBar(
                title = "ميزان تصحيح المفاهيم",
                subtitle = "رد الشائعات والأخطاء الشائعة إلى الدليل الصحيح",
                accentColor = CORRECTION_ACCENT,
                onBack = onBack,
                trailingContent = {
                    Icon(Icons.Filled.Balance, contentDescription = null, tint = CORRECTION_ACCENT, modifier = Modifier.size(22.dp))
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mizan Scale Desk Header
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    MizanScaleHeroCard()
                }

                item {
                    RoyalCard(borderColor = CORRECTION_ACCENT.copy(alpha = 0.75f)) {
                        Text(
                            text = "افحص أي عادة أو مقولة متداولة بالدليل الشرعي",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = habitInput,
                            onValueChange = { habitInput = it },
                            label = { Text("اكتب عادة يومية أو مفهوماً تريد التحقق منه...") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("concept_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CORRECTION_ACCENT,
                                unfocusedBorderColor = DeepBronzeGold,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Royal3DButton(
                            text = "زن المفهوم بالدليل الشرعي",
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
                            RoyalCard(borderColor = CORRECTION_ACCENT) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = CORRECTION_ACCENT, modifier = Modifier.size(24.dp))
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

                // Category Filters
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("الكل") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CORRECTION_ACCENT,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = ObsidianBlack.copy(alpha = 0.9f),
                                    labelColor = IvoryText
                                )
                            )
                        }
                        items(categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CORRECTION_ACCENT,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = ObsidianBlack.copy(alpha = 0.9f),
                                    labelColor = IvoryText
                                )
                            )
                        }
                    }
                }

                items(visibleItems) { item ->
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
private fun MizanScaleHeroCard() {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianBlack.copy(alpha = 0.91f),
        border = BorderStroke(1.2.dp, CORRECTION_ACCENT.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(56.dp)) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                // Vertical golden pillar
                drawLine(RoyalGold, Offset(cx, 8f), Offset(cx, h - 8f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(RoyalGold, Offset(cx - 14f, h - 8f), Offset(cx + 14f, h - 8f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                // Balance beam tilted slightly toward truth
                drawLine(BrightGold, Offset(8f, 20f), Offset(w - 8f, 12f), strokeWidth = 3f, cap = StrokeCap.Round)
                // Error pan (higher/lighter) vs Truth pan (firm)
                drawCircle(ErrorCrimson, radius = 7f, center = Offset(11f, 34f))
                drawCircle(CORRECTION_ACCENT, radius = 8f, center = Offset(w - 11f, 30f))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("مقارنة الخطأ الشائع بالصواب الموثق", color = BrightGold, fontWeight = FontWeight.Bold)
                Text(
                    text = "تمييز واضح بين العادة الخاطئة والحكم الشرعي الصحيح بدليله.",
                    color = SoftChampagne,
                    fontSize = 12.sp
                )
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
    RoyalCard(borderColor = if (highlightNew) BrightGold else CORRECTION_ACCENT.copy(alpha = 0.55f)) {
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
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ErrorCrimson.copy(alpha = 0.12f),
            border = BorderStroke(0.8.dp, ErrorCrimson.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("المفهوم أو الخطأ الشائع:", color = ErrorCrimson, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text(item.commonMistake, color = IvoryText, lineHeight = 21.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = EmeraldAccent.copy(alpha = 0.22f),
            border = BorderStroke(0.8.dp, CORRECTION_ACCENT.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = CORRECTION_ACCENT, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("الصواب بالدليل:", color = CORRECTION_ACCENT, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text(item.correctConcept, color = SoftChampagne, lineHeight = 22.sp)
                }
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
            text = "حفظ التصحيح في خزانة المحفوظات",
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
    onCheckMidnightRefresh: () -> Unit,
    onRefreshWithAi: () -> Unit,
    onSaveFact: (DailyFactItem) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) {
        onCheckMidnightRefresh()
    }

    val midnightCountdown = remember {
        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val rem = (24 * 60 - nowMin).coerceAtLeast(1)
        val h = rem / 60
        val m = rem % 60
        "${h} س و ${m} د للتجديد"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_dawn_sky)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            DistinctSectionTopBar(
                title = "منارة المعلومة اليومية",
                subtitle = "تتجدد كل ليلة عند ١٢:٠٠ منتصف الليل",
                accentColor = DAILY_INFO_ACCENT,
                onBack = onBack,
                trailingContent = {
                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = DAILY_INFO_ACCENT, modifier = Modifier.size(22.dp))
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    RoyalCard(borderColor = DAILY_INFO_ACCENT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = DAILY_INFO_ACCENT)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("٣ حقائق إيمانية ليوم $dateKey", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OnyxElevated,
                            border = BorderStroke(1.dp, DAILY_INFO_ACCENT.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = DAILY_INFO_ACCENT, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("التجديد التلقائي ١٢:٠٠ ص", color = SoftChampagne, fontSize = 12.sp)
                                }
                                Text(midnightCountdown, color = DAILY_INFO_ACCENT, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (aiRefreshState is AiTaskState.Loading) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = DAILY_INFO_ACCENT, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جارٍ استلهام ٣ معلومات إضافية موثقة...", color = BrightGold)
                            }
                        } else {
                            Royal3DButton(
                                text = "توليد ٣ معلومات موثقة إضافية",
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

                itemsIndexed(facts) { index, fact ->
                    RoyalCard(borderColor = DAILY_INFO_ACCENT.copy(alpha = 0.8f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(DAILY_INFO_ACCENT),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    color = ObsidianBlack,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = fact.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = BrightGold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = fact.explanation,
                            color = IvoryText,
                            lineHeight = 22.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OnyxSurface,
                            border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("الأجر والثواب: ${fact.reward}", color = EmeraldBright, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Text("الدليل الصحيح: ${fact.evidence}", color = SoftChampagne, fontSize = 13.sp, lineHeight = 20.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Royal3DButton(
                            text = "حفظ المعلومة في خزانة الحفظ",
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
