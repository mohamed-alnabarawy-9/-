package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.NetworkStatus
import com.example.data.IslamicStaticCatalog
import com.example.data.OfflineSheikhKnowledgeBase
import com.example.data.SoundEngine
import com.example.model.AiDeliveryMode
import com.example.model.HadithEntry
import com.example.model.SheikhChatMessage
import com.example.model.UserGender
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MintCreamCard
import com.example.ui.theme.ParchmentDarkText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.viewmodel.AiTaskState

private val SHEIKH_PILL_TOPICS = listOf(
    "فجر فاتني" to "صلاة الفجر راحت عليا ونمت، أعمل إيه لما أصحى؟",
    "تأخير الصلاة" to "هل يجوز تأخير الصلاة عشان الشغل أو المواصلات؟",
    "الزكاة" to "ما هي شروط ومقادير الزكاة الواجبة؟",
    "الصيام" to "ما هي مبطلات الصيام وآدابه المستحبة؟",
    "أحكام الصلاة" to "ما هي شروط وأركان الصلاة والخشوع فيها؟",
    "الوضوء" to "ما هي فرائض الوضوء ونواقضه؟"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheikhScreen(
    messages: List<SheikhChatMessage>,
    isStreaming: Boolean,
    errorMsg: String?,
    soundEngine: SoundEngine,
    gender: UserGender = UserGender.MALE,
    networkStatus: NetworkStatus? = null,
    onRetryNetworkCheck: (() -> Unit)? = null,
    onSendQuestion: (String) -> Unit,
    onSaveAnswer: (String) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var input by remember { mutableStateOf("") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var aiMode by remember { mutableStateOf(AiDeliveryMode.READ) }
    var showOfflineQaSheet by remember { mutableStateOf(false) }
    var offlineQaSearch by remember { mutableStateOf("") }
    DisposableEffect(Unit) {
        onDispose { soundEngine.stopSpeaking() }
    }

    val startVoiceInput = rememberVoiceInputLauncher(
        onResult = { spoken ->
            voiceNotice = null
            input = spoken
        },
        onUnavailable = { msg -> voiceNotice = msg }
    )

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop(overlayImageRes = R.drawable.img_bg_sheikh_library, overlayAlpha = 0.30f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            DistinctSectionTopBar(
                title = "اسأل الشيخ",
                subtitle = "إرشاد شرعي وبحث علمي موثق بالدليل",
                accentColor = BrightGold,
                onBack = onBack,
                trailingContent = {
                    Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Clean minimal focus header — background already conveys the serene library atmosphere

                // Warm Mint-Cream Ornate Scalloped Question Box ("اكتب سؤالك" + "اسأل الشيخ")
                item {
                    OrnateParchmentCard(
                        backgroundColor = MintCreamCard,
                        borderColor = RoyalGold
                    ) {
                        Text(
                            text = "اكتب سؤالك للشيخ",
                            fontFamily = AmiriFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDarkText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = { Text("اكتب أو تحدّث بسؤالك في الفقه أو العقيدة أو التفسير...", color = Color(0xFF4A6657)) },
                            trailingIcon = {
                                IconButton(
                                    onClick = startVoiceInput,
                                    modifier = Modifier.size(48.dp).testTag("sheikh_voice_input_button")
                                ) {
                                    Icon(Icons.Filled.Mic, contentDescription = "طرح سؤال بالصوت", tint = EmeraldAccent)
                                }
                            },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sheikh_question_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldAccent,
                                unfocusedBorderColor = DeepBronzeGold,
                                focusedTextColor = EmeraldDarkText,
                                unfocusedTextColor = EmeraldDarkText
                            )
                        )
                        if (voiceNotice != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(voiceNotice.orEmpty(), color = ErrorCrimson, fontSize = 11.5.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "أداة مساعدة للتثقيف والبحث الديني من الكتاب والسنة، وتُراجع الفتاوى الخاصة والنوازل مع أهل العلم.",
                            color = EmeraldDarkText.copy(alpha = 0.78f),
                            fontSize = 11.5.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (isStreaming) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(color = EmeraldDarkText, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("يُعدّ الشيخ الجواب العلمي...", color = EmeraldDarkText, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Royal3DButton(
                                text = "اسأل الشيخ",
                                icon = Icons.Filled.RecordVoiceOver,
                                goldPrimary = true,
                                testTag = "sheikh_send_button",
                                onClick = {
                                    val q = input
                                    if (q.isNotBlank()) {
                                        input = ""
                                        onSendQuestion(q)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 3+ Populated Gold-Bordered Emerald Topic Pills ("الزكاة", "الصيام", "أحكام الصلاة")
                item {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SHEIKH_PILL_TOPICS) { (label, prompt) ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EmeraldCardElevated,
                                border = BorderStroke(1.2.dp, BrightGold),
                                modifier = Modifier.clickable(enabled = !isStreaming) {
                                    onSendQuestion(prompt)
                                }
                            ) {
                                Text(
                                    text = label,
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    Royal3DButton(
                        text = "الأسئلة الشرعية الموثّقة (${OfflineSheikhKnowledgeBase.entries.size} — تعمل دون إنترنت)",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        goldPrimary = false,
                        testTag = "sheikh_offline_kb_button",
                        onClick = { showOfflineQaSheet = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (networkStatus != null) {
                    item {
                        ConnectivityNoticeBanner(
                            networkStatus = networkStatus,
                            onRetryCheck = onRetryNetworkCheck
                        )
                    }
                }

                if (errorMsg != null) {
                    item {
                        RoyalCard(borderColor = ErrorCrimson) {
                            Text(errorMsg, color = SoftChampagne, fontSize = 13.sp, lineHeight = 20.sp)
                        }
                    }
                }

                // Conversation Bubbles
                items(messages, key = { it.id }) { msg ->
                    val borderColor = when {
                        msg.isOutOfScopeWarning -> ErrorCrimson
                        msg.isUser -> EmeraldBright
                        else -> BrightGold
                    }
                    RoyalCard(
                        borderColor = borderColor,
                        containerColor = if (msg.isUser) EmeraldCardElevated.copy(alpha = 0.95f) else EmeraldDeep.copy(alpha = 0.94f)
                    ) {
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
                                    text = if (msg.isUser) "سؤالك للشيخ" else "اسأل الشيخ — إرشاد موثق",
                                    color = if (msg.isOutOfScopeWarning) ErrorCrimson else if (msg.isUser) EmeraldBright else BrightGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            if (!msg.isUser && !msg.isOutOfScopeWarning && msg.id != "welcome" && msg.text != "...") {
                                IconButton(
                                    onClick = { onSaveAnswer(msg.text) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.BookmarkAdd, contentDescription = "حفظ الإجابة", tint = BrightGold, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                        if (!msg.isUser && msg.sourceBadgeAr.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (msg.isLocalKnowledgeBase) EmeraldCardElevated else EmeraldSurface,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (msg.isLocalKnowledgeBase) EmeraldBright else RoyalGold
                                ),
                                modifier = Modifier.testTag(
                                    if (msg.isLocalKnowledgeBase) "sheikh_source_badge_local" else "sheikh_source_badge_cloud"
                                )
                            ) {
                                Text(
                                    text = msg.sourceBadgeAr,
                                    color = if (msg.isLocalKnowledgeBase) EmeraldBright else BrightGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (!msg.isUser && !msg.isOutOfScopeWarning && msg.id != "welcome" && msg.text != "..." && !isStreaming) {
                            AiAdaptiveResponseView(
                                responseKey = msg.id,
                                fullText = msg.text,
                                mode = aiMode,
                                soundEngine = soundEngine,
                                gender = gender
                            )
                        } else {
                            Text(
                                text = msg.text,
                                color = if (msg.isOutOfScopeWarning) ErrorCrimson else IvoryText,
                                fontSize = 15.5.sp,
                                lineHeight = 26.sp
                            )
                        }
                    }
                }
            }

            EmeraldSectionBottomBar(
                onHome = {
                    soundEngine.stopSpeaking()
                    onBack()
                },
                onSettings = onOpenSettings
            )
        }
    }

    if (showOfflineQaSheet) {
        val qaResults = remember(offlineQaSearch) {
            OfflineSheikhKnowledgeBase.search(offlineQaSearch)
        }
        ModalBottomSheet(
            onDismissRequest = { showOfflineQaSheet = false },
            containerColor = EmeraldDeep
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "قاعدة المعرفة المحلية (دون إنترنت)",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = offlineQaSearch,
                    onValueChange = { offlineQaSearch = it },
                    label = { Text("ابحث في الأسئلة الموثّقة...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = BrightGold) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("sheikh_offline_kb_search"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrightGold,
                        unfocusedBorderColor = DeepBronzeGold,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText
                    )
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(qaResults, key = { it.id }) { entry ->
                        RoyalCard(borderColor = RoyalGold.copy(alpha = 0.7f)) {
                            Text(entry.categoryAr, color = EmeraldBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(entry.questionAr, color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(entry.answerAr, color = IvoryText, fontSize = 13.sp, lineHeight = 21.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("الدليل: ${entry.evidenceAr}", color = SoftChampagne, fontSize = 12.sp)
                            if (entry.fiqhDifferenceNoteAr.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("تنبيه فقهي: ${entry.fiqhDifferenceNoteAr}", color = EmeraldBright, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun HadithScreen(
    hadithAiState: AiTaskState<String>,
    soundEngine: SoundEngine,
    gender: UserGender = UserGender.MALE,
    networkStatus: NetworkStatus? = null,
    onRetryNetworkCheck: (() -> Unit)? = null,
    onQueryHadithAi: (String) -> Unit,
    onSpeakHadith: (String) -> Unit,
    onSaveHadith: (String, String, String) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = المكتبة الموثقة, 1 = البحث والشرح الذكي
    var aiMode by remember { mutableStateOf(AiDeliveryMode.READ) }
    var selectedCategoryId by remember { mutableStateOf(IslamicStaticCatalog.hadithCategories.first().id) }
    var customTopicInput by remember { mutableStateOf("") }
    var expandedHadithId by remember { mutableStateOf<String?>(null) }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) {
        onDispose { soundEngine.stopSpeaking() }
    }

    val startVoiceInput = rememberVoiceInputLauncher(
        onResult = { spoken ->
            voiceNotice = null
            customTopicInput = spoken
            activeTab = 1
            onQueryHadithAi(spoken)
        },
        onUnavailable = { msg -> voiceNotice = msg }
    )

    val filteredHadiths = remember(selectedCategoryId) {
        IslamicStaticCatalog.hadiths.filter { it.categoryId == selectedCategoryId }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop()

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            DistinctSectionTopBar(
                title = "قِسْمُ الأَحَادِيثِ",
                subtitle = "صحيح السنة النبوية بشرحها وتخريجها",
                accentColor = BrightGold,
                onBack = {
                    soundEngine.stopSpeaking()
                    onBack()
                },
                trailingContent = {
                    Icon(Icons.Filled.AutoStories, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("المكتبة الموثقة" to 0, "البحث والشرح الذكي" to 1).forEach { (label, idx) ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) RoyalGold else EmeraldCardElevated,
                                border = BorderStroke(1.2.dp, BrightGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeTab = idx }
                                    .testTag("hadith_tab_$idx")
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) EmeraldDeep else SoftChampagne,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Mint-Cream Rounded Search Pill ("البحث عن حديث")
                if (activeTab == 1) {
                    item {
                        OrnateParchmentCard(
                            backgroundColor = MintCreamCard,
                            borderColor = RoyalGold,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            OutlinedTextField(
                                value = customTopicInput,
                                onValueChange = { customTopicInput = it },
                                placeholder = { Text("البحث عن حديث أو موضوع أو سؤال...", color = Color(0xFF4A6657)) },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = DeepBronzeGold) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = startVoiceInput,
                                        modifier = Modifier.size(48.dp).testTag("hadith_voice_input_button")
                                    ) {
                                        Icon(Icons.Filled.Mic, contentDescription = "بحث صوتي عن حديث", tint = EmeraldAccent)
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hadith_query_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EmeraldAccent,
                                    unfocusedBorderColor = RoyalGold,
                                    focusedTextColor = EmeraldDarkText,
                                    unfocusedTextColor = EmeraldDarkText
                                )
                            )
                            if (voiceNotice != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(voiceNotice.orEmpty(), color = ErrorCrimson, fontSize = 11.5.sp)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Royal3DButton(
                                    text = "بحث وشرح الحديث",
                                    goldPrimary = true,
                                    testTag = "hadith_search_button",
                                    onClick = {
                                        val q = customTopicInput.ifBlank { "أحاديث صحيحة في الأخلاق والذكر" }
                                        onQueryHadithAi(q)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                Royal3DButton(
                                    text = "أجور عظيمة",
                                    goldPrimary = false,
                                    onClick = {
                                        onQueryHadithAi("اذكر لي ٣ أحاديث صحيحة ذات أجر عظيم ومضاعف مع شرحها الميسر وتخريجها.")
                                    },
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }
                    }

                    if (networkStatus != null) {
                        item {
                            ConnectivityNoticeBanner(
                                networkStatus = networkStatus,
                                onRetryCheck = onRetryNetworkCheck
                            )
                        }
                    }

                    when (hadithAiState) {
                        AiTaskState.Loading -> {
                            item {
                                RoyalCard(borderColor = BrightGold) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("جارٍ البحث والتحقق من صحة الأحاديث...", color = BrightGold)
                                    }
                                }
                            }
                        }
                        is AiTaskState.Error -> {
                            item {
                                RoyalCard(borderColor = ErrorCrimson) {
                                    Text(hadithAiState.message, color = SoftChampagne, fontSize = 13.sp, lineHeight = 20.sp)
                                }
                            }
                        }
                        is AiTaskState.Success -> {
                            item {
                                OrnateParchmentCard(backgroundColor = MintCreamCard, borderColor = BrightGold) {
                                    Text("نتيجة البحث والشرح الحديثي", style = MaterialTheme.typography.titleMedium, color = EmeraldDarkText)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    AiAdaptiveResponseView(
                                        responseKey = "hadith_${hadithAiState.data.hashCode()}",
                                        fullText = hadithAiState.data,
                                        mode = aiMode,
                                        soundEngine = soundEngine,
                                        gender = gender,
                                        textColor = ParchmentDarkText
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Royal3DButton(
                                            text = "حفظ نتيجة البحث",
                                            icon = Icons.Filled.BookmarkAdd,
                                            goldPrimary = true,
                                            onClick = { onSaveHadith("بحث حديثي", hadithAiState.data, "قسم الأحاديث") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                        AiTaskState.Idle -> Unit
                    }
                } else {
                    // 5 Populated Category Pill Tabs (plus any remaining scrollable)
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(IslamicStaticCatalog.hadithCategories) { cat ->
                                val selected = cat.id == selectedCategoryId
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) RoyalGold else EmeraldSurface.copy(alpha = 0.94f),
                                    border = BorderStroke(1.2.dp, if (selected) BrightGold else RoyalGold.copy(alpha = 0.7f)),
                                    modifier = Modifier.clickable { selectedCategoryId = cat.id }
                                ) {
                                    Text(
                                        text = cat.titleAr,
                                        color = if (selected) EmeraldDeep else SoftChampagne,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Mint-Cream Gold-Bordered Cards with Open Book Gold Icon & Populated Content
                    items(filteredHadiths, key = { it.id }) { h ->
                        HadithMintCardItem(
                            entry = h,
                            soundEngine = soundEngine,
                            gender = gender,
                            isExpanded = expandedHadithId == h.id,
                            onToggleExpand = {
                                expandedHadithId = if (expandedHadithId == h.id) null else h.id
                            },
                            onListen = { onSpeakHadith("${h.text}. ${h.briefExplanation}") },
                            onDeepExplain = {
                                activeTab = 1
                                onQueryHadithAi("اشرح لي هذا الحديث شرحاً وافياً وبيّن فوائده التربوية والأجر المترتب عليه: ${h.text}")
                            },
                            onSave = {
                                onSaveHadith(h.rewardOrLesson, "${h.text}\n\nالشرح: ${h.briefExplanation}", "${h.narrator} — ${h.grade}")
                            }
                        )
                    }
                }
            }

            EmeraldSectionBottomBar(
                onHome = {
                    soundEngine.stopSpeaking()
                    onBack()
                },
                onSettings = onOpenSettings
            )
        }
    }
}

@Composable
private fun HadithMintCardItem(
    entry: HadithEntry,
    soundEngine: SoundEngine,
    gender: UserGender,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onListen: () -> Unit,
    onDeepExplain: () -> Unit,
    onSave: () -> Unit
) {
    OrnateParchmentCard(
        backgroundColor = MintCreamCard,
        borderColor = RoyalGold
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = DeepBronzeGold,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.text,
                    fontFamily = AmiriFontFamily,
                    fontSize = 19.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDarkText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Brush.horizontalGradient(listOf(RoyalGold, Color.Transparent)))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldVelvet
                    ) {
                        Text(
                            text = entry.narrator,
                            color = SoftChampagne,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DeepBronzeGold.copy(alpha = 0.22f),
                        border = BorderStroke(0.9.dp, DeepBronzeGold)
                    ) {
                        Text(
                            text = entry.grade,
                            color = EmeraldDarkText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = EmeraldDeep.copy(alpha = 0.08f),
            border = BorderStroke(0.9.dp, EmeraldAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "الأجر والفائدة: ${entry.rewardOrLesson}",
                color = EmeraldDarkText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(10.dp)
            )
        }

        if (isExpanded) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "التفسير الميسّر: ${entry.briefExplanation}",
                color = ParchmentDarkText,
                fontSize = 14.sp,
                lineHeight = 22.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Royal3DButton(
                text = if (isExpanded) "شرح أوسع" else "التفسير",
                icon = Icons.Filled.MenuBook,
                goldPrimary = false,
                onClick = { if (!isExpanded) onToggleExpand() else onDeepExplain() },
                modifier = Modifier.weight(1f)
            )
            Royal3DButton(
                text = "حفظ",
                icon = Icons.Filled.BookmarkAdd,
                goldPrimary = true,
                onClick = onSave,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
