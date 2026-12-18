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
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.data.SoundEngine
import com.example.model.AiDeliveryMode
import com.example.model.ConceptCorrectionItem
import com.example.model.DailyFactItem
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
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.ui.theme.WarmGoldPanel
import com.example.viewmodel.AiTaskState
import java.util.Calendar

@Composable
fun ConceptCorrectionScreen(
    conceptCheckState: AiTaskState<ConceptCorrectionItem>,
    soundEngine: SoundEngine,
    gender: UserGender = UserGender.MALE,
    onVerifyConcept: (String) -> Unit,
    onSaveCorrection: (ConceptCorrectionItem) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = فحص مفهوم, 1 = مكتبة المفاهيم
    var aiMode by remember { mutableStateOf(AiDeliveryMode.READ) }
    var habitInput by remember { mutableStateOf("") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var librarySearch by remember { mutableStateOf("") }
    var conceptsRevealed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { soundEngine.stopSpeaking() }
    }

    val startVoiceInput = rememberVoiceInputLauncher(
        onResult = { spoken ->
            voiceNotice = null
            habitInput = spoken
            conceptsRevealed = true
            activeTab = 0
            onVerifyConcept(spoken)
        },
        onUnavailable = { msg -> voiceNotice = msg }
    )

    LaunchedEffect(conceptCheckState) {
        if (conceptCheckState is AiTaskState.Loading || conceptCheckState is AiTaskState.Success) {
            conceptsRevealed = true
        }
    }

    val categories = remember {
        IslamicStaticCatalog.conceptCorrections.map { it.categoryAr }.distinct()
    }
    val visibleItems = remember(selectedCategory, librarySearch) {
        val all = IslamicStaticCatalog.conceptCorrections
        val byCat = if (selectedCategory == null) all else all.filter { it.categoryAr == selectedCategory }
        val q = librarySearch.trim()
        if (q.isEmpty()) byCat else byCat.filter {
            it.commonMistake.contains(q) ||
                it.correctConcept.contains(q) ||
                it.evidence.contains(q) ||
                it.categoryAr.contains(q)
        }
    }
    var highlightedItem by remember(conceptCheckState) {
        mutableStateOf(
            (conceptCheckState as? AiTaskState.Success)?.data
                ?: IslamicStaticCatalog.conceptCorrections.first()
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop()

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "تَصْحِيحُ المَفَاهِيم",
                subtitle = "رد الشائعات والأخطاء الشائعة إلى الدليل الصحيح",
                accentColor = BrightGold,
                onBack = {
                    soundEngine.stopSpeaking()
                    onBack()
                },
                trailingContent = {
                    Icon(Icons.Filled.Balance, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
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
                        listOf("فحص مفهوم" to 0, "مكتبة المفاهيم (${IslamicStaticCatalog.conceptCorrections.size})" to 1).forEach { (label, idx) ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) RoyalGold else EmeraldCardElevated,
                                border = BorderStroke(1.2.dp, BrightGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeTab = idx }
                                    .testTag("concept_tab_$idx")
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

                if (activeTab == 0) {
                    // Ornate Wide Emerald Card #1: Interactive Concept Checker + Voice Input
                    item {
                        RoyalCard(borderColor = BrightGold) {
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
                                trailingIcon = {
                                    IconButton(
                                        onClick = startVoiceInput,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Mic, contentDescription = "إدخال بالصوت", tint = BrightGold)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("concept_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrightGold,
                                    unfocusedBorderColor = DeepBronzeGold,
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText
                                )
                            )
                            if (voiceNotice != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(voiceNotice.orEmpty(), color = SoftChampagne, fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Royal3DButton(
                                text = if (habitInput.isNotBlank()) "صحح لي هذا المفهوم" else "صحح لي مفهومًا",
                                icon = Icons.Filled.FactCheck,
                                testTag = "verify_concept_button",
                                onClick = {
                                    conceptsRevealed = true
                                    if (habitInput.isNotBlank()) {
                                        onVerifyConcept(habitInput)
                                    } else {
                                        highlightedItem = IslamicStaticCatalog.conceptCorrections.random()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (conceptsRevealed) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RoyalCard(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(12.dp),
                                    borderColor = BrightGold,
                                    containerColor = EmeraldCardElevated
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("الصواب الموثق", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(highlightedItem.correctConcept, color = IvoryText, fontSize = 12.5.sp, lineHeight = 19.sp)
                                }

                                OrnateParchmentCard(
                                    modifier = Modifier.weight(1f),
                                    backgroundColor = WarmGoldPanel,
                                    borderColor = BrightGold,
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = Color(0xFF7F1D1D), modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("الخطأ الشائع", color = EmeraldDarkText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(highlightedItem.commonMistake, color = EmeraldDarkText, fontSize = 12.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }

                        item {
                            val spokenCorrection = "الخطأ الشائع: ${highlightedItem.commonMistake}. أما الصواب بالدليل: ${highlightedItem.correctConcept}. الدليل: ${highlightedItem.evidence}"
                            RoyalCard(borderColor = RoyalGold) {
                                Text("البيان العلمي الموثق", color = BrightGold, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(6.dp))
                                AiAdaptiveResponseView(
                                    responseKey = "concept_${highlightedItem.id}",
                                    fullText = spokenCorrection,
                                    mode = aiMode,
                                    soundEngine = soundEngine,
                                    gender = gender
                                )
                            }
                        }

                        when (conceptCheckState) {
                            AiTaskState.Loading -> {
                                item {
                                    RoyalCard(borderColor = BrightGold) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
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
                                        onSelectComparison = { highlightedItem = conceptCheckState.data },
                                        onSave = { onSaveCorrection(conceptCheckState.data) }
                                    )
                                }
                            }
                            AiTaskState.Idle -> Unit
                        }
                    }
                } else {
                    item {
                        OutlinedTextField(
                            value = librarySearch,
                            onValueChange = { librarySearch = it },
                            label = { Text("ابحث في المفاهيم والأدلة...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = BrightGold) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("concept_library_search"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrightGold,
                                unfocusedBorderColor = DeepBronzeGold,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText,
                                focusedLabelColor = BrightGold,
                                unfocusedLabelColor = SoftChampagne
                            )
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selectedCategory == null) RoyalGold else EmeraldSurface,
                                    border = BorderStroke(1.dp, BrightGold),
                                    modifier = Modifier
                                        .clickable { selectedCategory = null }
                                        .testTag("concept_cat_all")
                                ) {
                                    Text(
                                        text = "الكل (${IslamicStaticCatalog.conceptCorrections.size})",
                                        color = if (selectedCategory == null) EmeraldDeep else SoftChampagne,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }
                            items(categories, key = { it }) { cat ->
                                val isSel = selectedCategory == cat
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isSel) RoyalGold else EmeraldSurface,
                                    border = BorderStroke(1.dp, BrightGold),
                                    modifier = Modifier.clickable { selectedCategory = cat }
                                ) {
                                    Text(
                                        text = cat,
                                        color = if (isSel) EmeraldDeep else SoftChampagne,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (visibleItems.isEmpty()) {
                        item {
                            RoyalCard(borderColor = DeepBronzeGold) {
                                Text(
                                    text = "لا توجد مفاهيم مطابقة لبحثك. جرّب كلمة أخرى أو اختر «الكل».",
                                    color = SoftChampagne,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    items(visibleItems, key = { it.id }) { item ->
                        ConceptCorrectionCard(
                            item = item,
                            highlightNew = item.id == highlightedItem.id,
                            onSelectComparison = {
                                highlightedItem = item
                                conceptsRevealed = true
                                activeTab = 0
                            },
                            onSave = { onSaveCorrection(item) }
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
private fun ConceptCorrectionCard(
    item: ConceptCorrectionItem,
    highlightNew: Boolean,
    onSelectComparison: () -> Unit,
    onSave: () -> Unit
) {
    RoyalCard(
        modifier = Modifier.clickable(onClick = onSelectComparison),
        borderColor = if (highlightNew) BrightGold else RoyalGold.copy(alpha = 0.72f),
        containerColor = EmeraldVelvet.copy(alpha = 0.95f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldCardElevated,
                border = BorderStroke(1.dp, RoyalGold)
            ) {
                Text(
                    text = item.categoryAr,
                    color = BrightGold,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text("اضغط للمقارنة في الأعلى", color = SoftChampagne.copy(alpha = 0.8f), fontSize = 11.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF47171B).copy(alpha = 0.55f),
            border = BorderStroke(0.9.dp, ErrorCrimson.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(11.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("الخطأ الشائع:", color = ErrorCrimson, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(item.commonMistake, color = IvoryText, fontSize = 14.5.sp, lineHeight = 23.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = EmeraldCardElevated.copy(alpha = 0.9f),
            border = BorderStroke(0.9.dp, EmeraldBright.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(11.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("الصواب بالدليل:", color = EmeraldBright, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(item.correctConcept, color = SoftChampagne, fontSize = 15.sp, lineHeight = 24.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "الدليل: ${item.evidence}",
            color = BrightGold,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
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
    soundEngine: SoundEngine,
    gender: UserGender = UserGender.MALE,
    onCheckMidnightRefresh: () -> Unit,
    onRefreshWithAi: () -> Unit,
    onSaveFact: (DailyFactItem) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    LaunchedEffect(Unit) {
        onCheckMidnightRefresh()
    }
    DisposableEffect(Unit) {
        onDispose { soundEngine.stopSpeaking() }
    }

    var selectedTopic by remember { mutableStateOf<String?>(null) }
    var factsRevealed by remember { mutableStateOf(false) }
    var aiMode by remember { mutableStateOf(AiDeliveryMode.READ) }

    val midnightCountdown = remember {
        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val rem = (24 * 60 - nowMin).coerceAtLeast(1)
        val h = rem / 60
        val m = rem % 60
        "${h} س و ${m} د للتجديد"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop()

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "المعلومات اليومية",
                subtitle = "تتجدد كل ليلة عند ١٢:٠٠ منتصف الليل",
                accentColor = BrightGold,
                onBack = {
                    soundEngine.stopSpeaking()
                    onBack()
                },
                trailingContent = {
                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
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
                // Top Calendar Hero Emerald Gold-Bordered Card (Calm Initial View)
                item {
                    RoyalCard(
                        borderColor = BrightGold,
                        containerColor = EmeraldCardElevated.copy(alpha = 0.95f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = BrightGold, modifier = Modifier.size(34.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (!factsRevealed) "واحة المعلومات اليومية — $dateKey" else "٣ حقائق إيمانية ليوم $dateKey",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = AmiriFontFamily,
                                    color = BrightGold,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EmeraldDeep,
                                border = BorderStroke(1.dp, RoyalGold)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("التجديد التلقائي ١٢:٠٠ ص • $midnightCountdown", color = SoftChampagne, fontSize = 12.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (!factsRevealed) {
                                Royal3DButton(
                                    text = "اعرض معلومة اليوم",
                                    icon = Icons.Filled.Lightbulb,
                                    goldPrimary = true,
                                    testTag = "reveal_daily_facts_button",
                                    onClick = { factsRevealed = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (aiRefreshState is AiTaskState.Loading) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("جارٍ استلهام ٣ معلومات إضافية موثقة...", color = BrightGold)
                                }
                            } else {
                                Royal3DButton(
                                    text = "توليد ٣ معلومات موثقة إضافية",
                                    icon = Icons.Filled.Refresh,
                                    goldPrimary = true,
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
                }

                if (factsRevealed) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IslamicStaticCatalog.dailyTopicTags.forEach { tag ->
                                val isSel = selectedTopic == tag
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isSel) RoyalGold else EmeraldSurface,
                                    border = BorderStroke(1.1.dp, BrightGold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            selectedTopic = if (selectedTopic == tag) null else tag
                                        }
                                ) {
                                    Text(
                                        text = tag,
                                        color = if (isSel) EmeraldDeep else SoftChampagne,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(facts) { index, fact ->
                        RoyalCard(borderColor = BrightGold.copy(alpha = 0.88f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(BrightGold),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = fact.title,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = AmiriFontFamily,
                                        color = BrightGold,
                                        fontSize = 20.sp
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = fact.explanation,
                                color = IvoryText,
                                fontSize = 15.sp,
                                lineHeight = 24.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldDeep.copy(alpha = 0.72f),
                                border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("الأجر والثواب: ${fact.reward}", color = EmeraldBright, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text("الدليل الصحيح: ${fact.evidence}", color = SoftChampagne, fontSize = 13.sp, lineHeight = 21.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Royal3DButton(
                                text = "حفظ المعلومة في خزانة الحفظ",
                                icon = Icons.Filled.BookmarkAdd,
                                goldPrimary = false,
                                onClick = { onSaveFact(fact) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item {
                        RoyalCard(
                            borderColor = BrightGold,
                            containerColor = EmeraldCardElevated
                        ) {
                            Text(
                                text = "تحدّي العمل الصالح لليوم${if (selectedTopic != null) " ($selectedTopic)" else ""}",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "حافظ اليوم على قراءة آية الكرسي بعد كل صلاة مكتوبة، مع قول «سبحان الله وبحمده» ١٠٠ مرة صباحاً ومساءً لتُحط الخطايا وتُملأ صحيفتك بركة.",
                                color = SoftChampagne,
                                lineHeight = 23.sp,
                                fontSize = 14.sp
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
}
