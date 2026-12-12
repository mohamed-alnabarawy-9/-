package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.model.HadithEntry
import com.example.model.SheikhChatMessage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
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

@Composable
fun SheikhScreen(
    messages: List<SheikhChatMessage>,
    isStreaming: Boolean,
    errorMsg: String?,
    isAmbientPlaying: Boolean,
    onToggleAmbient: () -> Unit,
    onSendQuestion: (String) -> Unit,
    onSaveAnswer: (String) -> Unit,
    onBack: () -> Unit
) {
    var input by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_dawn_sky)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
        ) {
            RoyalSectionTopBar(
                title = "قسم الشيخ",
                isAmbientPlaying = isAmbientPlaying,
                onToggleAmbient = onToggleAmbient,
                onBack = onBack
            )

            // Distinct Identity Banner matching "الدين الإسلامي"
            Surface(
                color = ObsidianBlack.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, RoyalGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Mosque, contentDescription = null, tint = BrightGold, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "شيخ تطبيق «الدين الإسلامي»",
                            style = MaterialTheme.typography.titleMedium.copy(color = BrightGold, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "للأسئلة الشرعية والفقهية والعقدية والتفسير فقط",
                            style = MaterialTheme.typography.labelSmall.copy(color = SoftChampagne)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val borderColor = when {
                        msg.isOutOfScopeWarning -> ErrorCrimson
                        msg.isUser -> BrightGold
                        else -> DeepBronzeGold
                    }
                    val bgColor = when {
                        msg.isOutOfScopeWarning -> ObsidianBlack.copy(alpha = 0.95f)
                        msg.isUser -> OnyxElevated.copy(alpha = 0.95f)
                        else -> ObsidianBlack.copy(alpha = 0.93f)
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = bgColor,
                        border = BorderStroke(1.2.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (msg.isOutOfScopeWarning) {
                                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = if (msg.isUser) "سؤالك" else "الشيخ — الدين الإسلامي",
                                        color = if (msg.isOutOfScopeWarning) ErrorCrimson else BrightGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                                if (!msg.isUser && !msg.isOutOfScopeWarning && msg.id != "welcome" && msg.text != "...") {
                                    IconButton(
                                        onClick = { onSaveAnswer(msg.text) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Filled.BookmarkAdd, contentDescription = "حفظ الإجابة", tint = RoyalGold, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = msg.text,
                                color = if (msg.isOutOfScopeWarning) ErrorCrimson else IvoryText,
                                lineHeight = 24.sp
                            )
                        }
                    }
                }
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg,
                    color = ErrorCrimson,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Input bar
            Surface(
                color = ObsidianBlack.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, RoyalGold),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("اكتب سؤالك الديني هنا...", color = MutedSandText) },
                        maxLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sheikh_question_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalGold,
                            unfocusedBorderColor = DeepBronzeGold,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (isStreaming) {
                        CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(32.dp))
                    } else {
                        IconButton(
                            onClick = {
                                val q = input
                                input = ""
                                onSendQuestion(q)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("sheikh_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال السؤال", tint = BrightGold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HadithScreen(
    hadithAiState: AiTaskState<String>,
    isAmbientPlaying: Boolean,
    onToggleAmbient: () -> Unit,
    onQueryHadithAi: (String) -> Unit,
    onSpeakHadith: (String) -> Unit,
    onSaveHadith: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var selectedCategoryId by remember { mutableStateOf(IslamicStaticCatalog.hadithCategories.first().id) }
    var customTopicInput by remember { mutableStateOf("") }
    var expandedHadithId by remember { mutableStateOf<String?>(null) }

    val filteredHadiths = remember(selectedCategoryId) {
        IslamicStaticCatalog.hadiths.filter { it.categoryId == selectedCategoryId }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_valley_waterfall)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            RoyalSectionTopBar(
                title = "قسم الأحاديث",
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
                // Ready-to-browse categories
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "أبواب الأحاديث الجاهزة للتصفح المباشر",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(IslamicStaticCatalog.hadithCategories) { cat ->
                            val selected = cat.id == selectedCategoryId
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.titleAr, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = ObsidianBlack.copy(alpha = 0.9f),
                                    labelColor = IvoryText
                                )
                            )
                        }
                    }
                }

                // Request Hadith on specific topic / high reward / explain specific hadith
                item {
                    RoyalCard {
                        Text(
                            text = "اطلب أحاديث في موضوع معين أو تفسير حديث",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = customTopicInput,
                            onValueChange = { customTopicInput = it },
                            label = { Text("مثال: أحاديث عن الصدقة، أو اشرح حديث (إنما الأعمال بالنيات)") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalGold) },
                            modifier = Modifier.fillMaxWidth().testTag("hadith_query_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalGold,
                                unfocusedBorderColor = DeepBronzeGold,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Royal3DButton(
                                text = "بحث / تفسير",
                                goldPrimary = true,
                                testTag = "hadith_search_button",
                                onClick = { onQueryHadithAi(customTopicInput) },
                                modifier = Modifier.weight(1f)
                            )
                            Royal3DButton(
                                text = "أحاديث أجر عالٍ",
                                goldPrimary = false,
                                onClick = {
                                    onQueryHadithAi("اذكر لي ٣ أحاديث صحيحة ذات أجر عظيم ومضاعف مع شرحها الميسر وتخريجها.")
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                when (hadithAiState) {
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("جارٍ البحث والتحقق من صحة الأحاديث...", color = BrightGold)
                                }
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        item {
                            RoyalCard(borderColor = ErrorCrimson) {
                                Text(hadithAiState.message, color = ErrorCrimson)
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        item {
                            RoyalCard(borderColor = BrightGold) {
                                Text("نتيجة البحث والتفسير الحديثي", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(hadithAiState.data, color = IvoryText, lineHeight = 23.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Royal3DButton(
                                        text = "استماع بصوت طبيعي",
                                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                                        goldPrimary = false,
                                        onClick = { onSpeakHadith(hadithAiState.data) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Royal3DButton(
                                        text = "حفظ",
                                        icon = Icons.Filled.BookmarkAdd,
                                        goldPrimary = true,
                                        onClick = {
                                            onSaveHadith("بحث حديثي", hadithAiState.data, "قسم الأحاديث")
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    AiTaskState.Idle -> {}
                }

                items(filteredHadiths, key = { it.id }) { h ->
                    HadithCardItem(
                        entry = h,
                        isExpanded = expandedHadithId == h.id,
                        onToggleExpand = {
                            expandedHadithId = if (expandedHadithId == h.id) null else h.id
                        },
                        onListen = { onSpeakHadith("${h.text}. ${h.briefExplanation}") },
                        onDeepExplain = {
                            onQueryHadithAi("اشرح لي هذا الحديث شرحاً وافياً وبيّن فوائده التربوية والأجر المترتب عليه: ${h.text}")
                        },
                        onSave = {
                            onSaveHadith(h.rewardOrLesson, "${h.text}\n\nالشرح: ${h.briefExplanation}", "${h.narrator} — ${h.grade}")
                        }
                    )
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun HadithCardItem(
    entry: HadithEntry,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onListen: () -> Unit,
    onDeepExplain: () -> Unit,
    onSave: () -> Unit
) {
    RoyalCard {
        Text(
            text = entry.text,
            fontFamily = AmiriFontFamily,
            fontSize = 20.sp,
            lineHeight = 32.sp,
            color = BrightGold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "الراوي: ${entry.narrator} • ${entry.grade}",
            color = MutedSandText,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = OnyxElevated,
            border = BorderStroke(0.8.dp, EmeraldBright.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "الأجر والفائدة: ${entry.rewardOrLesson}",
                color = EmeraldBright,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(10.dp)
            )
        }
        if (isExpanded) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "التفسير الميسّر: ${entry.briefExplanation}",
                color = IvoryText,
                lineHeight = 22.sp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Royal3DButton(
                text = "استماع",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                goldPrimary = false,
                onClick = onListen,
                modifier = Modifier.weight(1f)
            )
            Royal3DButton(
                text = if (isExpanded) "شرح موسع" else "التفسير",
                icon = Icons.Filled.MenuBook,
                goldPrimary = false,
                onClick = {
                    if (!isExpanded) onToggleExpand() else onDeepExplain()
                },
                modifier = Modifier.weight(1f)
            )
            Royal3DButton(
                text = "حفظ",
                icon = Icons.Filled.BookmarkAdd,
                goldPrimary = true,
                onClick = onSave,
                modifier = Modifier.weight(0.9f)
            )
        }
    }
}
