package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.NetworkStatus
import com.example.data.IslamicStaticCatalog
import com.example.data.PrayerTimeCalculator
import com.example.data.SoundEngine
import com.example.model.AiDeliveryMode
import com.example.model.DailySchedule
import com.example.model.DuaRecommendationResult
import com.example.model.DuaTimingGuidance
import com.example.model.OfflineSemanticSearchResult
import com.example.model.PrayerTimeEntry
import com.example.model.UserGender
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.viewmodel.AiTaskState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DuaScreen(
    duaResultState: AiTaskState<DuaRecommendationResult>,
    duaTimingState: AiTaskState<DuaTimingGuidance>,
    soundEngine: SoundEngine,
    offlineSemanticResult: OfflineSemanticSearchResult? = null,
    gender: UserGender = UserGender.MALE,
    networkStatus: NetworkStatus? = null,
    onRetryNetworkCheck: (() -> Unit)? = null,
    onFindDuas: (String) -> Unit,
    onRequestPreferredTimings: () -> Unit,
    onSpeakDua: (String) -> Unit,
    onSaveDua: (String, String, String) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = مستشار الدعاء, 1 = الأدعية المأثورة
    var aiMode by remember { mutableStateOf(AiDeliveryMode.READ) }
    var needInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(IslamicStaticCatalog.duaCategoryPills.first()) }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) {
        onDispose { soundEngine.stopSpeaking() }
    }

    val startVoiceInput = rememberVoiceInputLauncher(
        onResult = { spoken ->
            voiceNotice = null
            needInput = spoken
            activeTab = 0
            onFindDuas(spoken)
        },
        onUnavailable = { msg -> voiceNotice = msg }
    )

    val visibleCuratedDuas = remember(selectedCategory, needInput) {
        val q = needInput.trim()
        if (q.isNotEmpty()) {
            val matched = IslamicStaticCatalog.curatedDuas.filter {
                it.title.contains(q) || it.arabicText.contains(q) || it.categoryAr.contains(q) || it.virtue.contains(q)
            }
            if (matched.isNotEmpty()) matched else IslamicStaticCatalog.curatedDuas
        } else {
            val byCat = IslamicStaticCatalog.curatedDuas.filter { it.categoryAr == selectedCategory }
            if (byCat.size >= 3) byCat else (byCat + IslamicStaticCatalog.curatedDuas.filter { it.categoryAr != selectedCategory }).take(3)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop(overlayImageRes = R.drawable.img_bg_dua_night, overlayAlpha = 0.22f)

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "قسم الدعاء",
                subtitle = "«ادْعُونِي أَسْتَجِبْ لَكُمْ»",
                accentColor = BrightGold,
                onBack = onBack,
                trailingContent = {
                    EightPointStarBadge(size = 24.dp, tint = BrightGold)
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
                        listOf("مستشار الدعاء" to 0, "الأدعية المأثورة" to 1).forEach { (label, idx) ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) RoyalGold else EmeraldCardElevated,
                                border = BorderStroke(1.2.dp, BrightGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeTab = idx }
                                    .testTag("dua_tab_$idx")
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

                // Glowing Gold Search / Need Pill Bar ("البحث عن دعاء")
                if (activeTab == 0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = EmeraldCardElevated.copy(alpha = 0.92f),
                            border = BorderStroke(1.5.dp, BrightGold),
                            shadowElevation = 8.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                OutlinedTextField(
                                    value = needInput,
                                    onValueChange = { needInput = it },
                                    placeholder = { Text("اكتب مشكلتك أو حاجتك (مثلاً: أنا قلق، ضيق رزق، قبل النوم)...", color = SoftChampagne) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Search, contentDescription = null, tint = BrightGold)
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = startVoiceInput,
                                            modifier = Modifier.size(48.dp).testTag("dua_voice_input_button")
                                        ) {
                                            Icon(Icons.Filled.Mic, contentDescription = "إدخال صوتي للدعاء", tint = BrightGold)
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dua_need_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BrightGold,
                                        unfocusedBorderColor = DeepBronzeGold,
                                        focusedTextColor = IvoryText,
                                        unfocusedTextColor = IvoryText
                                    )
                                )
                                if (voiceNotice != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(voiceNotice.orEmpty(), color = SoftChampagne, fontSize = 11.5.sp)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "خايف ومضغوط نفسياً",
                                        "رزقي ضيق ومحتاج فرج",
                                        "عايز أنام مطمن",
                                        "رايح امتحان أو شغل جديد"
                                    ).forEach { chip ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = EmeraldDeep,
                                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.72f)),
                                            modifier = Modifier.clickable {
                                                needInput = chip
                                                onFindDuas(chip)
                                            }
                                        ) {
                                            Text(
                                                text = chip,
                                                color = BrightGold,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                AiDeliveryModeSelector(
                                    selectedMode = aiMode,
                                    onSelectMode = { aiMode = it }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Royal3DButton(
                                    text = "ترشيح الأدعية والأحاديث لحاجتي",
                                    icon = Icons.Filled.VolunteerActivism,
                                    testTag = "dua_submit_button",
                                    onClick = {
                                        val query = needInput.ifBlank { selectedCategory }
                                        onFindDuas(query)
                                    },
                                    modifier = Modifier.fillMaxWidth()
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
                } else {
                    // Populated Rounded Gold-Bordered Category Pills (all 9 categories)
                    item {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = 3
                        ) {
                            IslamicStaticCatalog.duaCategoryPills.forEach { cat ->
                                val isSelected = selectedCategory == cat
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) RoyalGold else EmeraldSurface.copy(alpha = 0.94f),
                                    border = BorderStroke(1.2.dp, if (isSelected) BrightGold else RoyalGold.copy(alpha = 0.75f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            selectedCategory = cat
                                            needInput = ""
                                            onFindDuas(cat)
                                        }
                                ) {
                                    Text(
                                        text = cat,
                                        color = if (isSelected) EmeraldDeep else SoftChampagne,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Center Ornamental Gold Divider
                item {
                    AtmosphericCornerAccent(accentColor = BrightGold)
                }

                // Offline Semantic Problem-Aware Result (instant, authentic, honest note if unverified)
                if (activeTab == 0 && offlineSemanticResult != null) {
                    item {
                        RoyalCard(borderColor = EmeraldBright) {
                            Text(
                                text = "نتائج فورية موثقة لموضوع: ${offlineSemanticResult.matchedTopicAr}",
                                color = BrightGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            if (offlineSemanticResult.relatedAyahAr.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = EmeraldDeep.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "آية جامعة للطمأنينة: ${offlineSemanticResult.relatedAyahAr}",
                                        fontFamily = AmiriFontFamily,
                                        color = SoftChampagne,
                                        fontSize = 17.sp,
                                        lineHeight = 28.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Text(
                                text = offlineSemanticResult.honestyNoteAr,
                                color = EmeraldBright,
                                fontSize = 12.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                    items(offlineSemanticResult.duas, key = { "sem_${it.id}" }) { dua ->
                        DuaOrnateCard(
                            title = dua.title,
                            categoryLabel = dua.categoryAr,
                            arabicText = dua.arabicText,
                            source = dua.source,
                            virtue = dua.virtue,
                            meaningAr = dua.meaningAr,
                            relatedHadith = dua.relatedHadith,
                            hadithGrade = dua.hadithGrade,
                            relatedAyah = dua.relatedAyah,
                            soundEngine = soundEngine,
                            gender = gender,
                            onSpeak = { onSpeakDua(dua.arabicText) },
                            onSave = { onSaveDua(dua.title, "${dua.arabicText}\n\n${dua.virtue}", dua.source) }
                        )
                    }
                    items(offlineSemanticResult.hadiths, key = { "sem_h_${it.id}" }) { h ->
                        RoyalCard(borderColor = RoyalGold) {
                            Text("حديث نبوي مساند: ${h.narrator} (${h.grade})", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(h.text, fontFamily = AmiriFontFamily, fontSize = 18.sp, lineHeight = 30.sp, color = IvoryText)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(h.briefExplanation, color = SoftChampagne, fontSize = 12.5.sp)
                        }
                    }
                }

                // AI Result Section when active
                if (activeTab == 0) when (duaResultState) {
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard(borderColor = BrightGold) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("جارٍ اختيار الأدعية المأثورة لحاجتك...", color = SoftChampagne)
                                }
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        item {
                            RoyalCard(borderColor = EmeraldBright) {
                                Text(duaResultState.message, color = SoftChampagne, fontSize = 13.sp, lineHeight = 20.sp)
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        val result = duaResultState.data
                        item {
                            RoyalCard(borderColor = BrightGold) {
                                Text("ملخص التوجيه الإيماني لحاجتك:", color = BrightGold, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(6.dp))
                                AiAdaptiveResponseView(
                                    responseKey = "dua_summary_${result.situationSummary.hashCode()}",
                                    fullText = result.situationSummary,
                                    mode = aiMode,
                                    soundEngine = soundEngine,
                                    gender = gender,
                                    textColor = SoftChampagne
                                )
                            }
                        }
                        items(result.duas) { dua ->
                            DuaOrnateCard(
                                title = dua.title,
                                categoryLabel = "مختار لحاجتك",
                                arabicText = dua.arabicText,
                                source = dua.source,
                                virtue = dua.virtue,
                                meaningAr = dua.duaMeaning,
                                relatedHadith = dua.relatedHadith,
                                hadithGrade = dua.hadithGrade,
                                relatedAyah = dua.relatedAyah,
                                disclaimerNote = dua.disclaimerNote,
                                soundEngine = soundEngine,
                                gender = gender,
                                onSpeak = { onSpeakDua(dua.arabicText) },
                                onSave = { onSaveDua(dua.title, "${dua.arabicText}\n\n${dua.virtue}", dua.source) }
                            )
                        }
                        item {
                            RoyalCard(borderColor = BrightGold) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.AccessTime, contentDescription = null, tint = BrightGold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = result.askTimingPrompt,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BrightGold
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                if (duaTimingState is AiTaskState.Idle || duaTimingState is AiTaskState.Error) {
                                    Royal3DButton(
                                        text = "وضّح لي أوقات الإجابة المستحبة",
                                        icon = Icons.Filled.Schedule,
                                        goldPrimary = true,
                                        testTag = "dua_timing_confirm_button",
                                        onClick = onRequestPreferredTimings,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else if (duaTimingState is AiTaskState.Loading) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("جارٍ بيان الأوقات المستحبة...", color = SoftChampagne)
                                    }
                                } else if (duaTimingState is AiTaskState.Success) {
                                    val timing = duaTimingState.data
                                    Text("أوقات وأحوال استجابة الدعاء:", color = BrightGold, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    timing.bestTimes.forEach { t ->
                                        Text("• $t", color = IvoryText, lineHeight = 22.sp)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("آداب المناجاة: ${timing.etiquette}", color = SoftChampagne, lineHeight = 21.sp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(timing.encouragement, color = EmeraldBright, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    AiTaskState.Idle -> Unit
                }

                // Curated Dua Cards (shown in Tab 1 or when Tab 0 is idle)
                if (activeTab == 1 || (activeTab == 0 && offlineSemanticResult == null && duaResultState is AiTaskState.Idle)) {
                    items(visibleCuratedDuas, key = { it.id }) { dua ->
                        DuaOrnateCard(
                            title = dua.title,
                            categoryLabel = dua.categoryAr,
                            arabicText = dua.arabicText,
                            source = dua.source,
                            virtue = dua.virtue,
                            meaningAr = dua.meaningAr,
                            relatedHadith = dua.relatedHadith,
                            hadithGrade = dua.hadithGrade,
                            relatedAyah = dua.relatedAyah,
                            soundEngine = soundEngine,
                            gender = gender,
                            onSpeak = { onSpeakDua(dua.arabicText) },
                            onSave = { onSaveDua(dua.title, "${dua.arabicText}\n\n${dua.virtue}", dua.source) }
                        )
                    }
                }

                item {
                    ZoomableIllustrationCard(
                        drawableRes = R.drawable.img_illust_dua_hands,
                        title = "آداب الدعاء وأوقات الإجابة",
                        caption = "استقبل القبلة وارفع يديك بخشوع، وابدأ بالحمد والصلاة على النبي ﷺ خاصة في الثلث الأخير من الليل وبين الأذان والإقامة.",
                        accentColor = BrightGold
                    )
                }
            }

            EmeraldSectionBottomBar(
                onHome = onBack,
                onSettings = onOpenSettings
            )
        }
    }
}

@Composable
private fun DuaOrnateCard(
    title: String,
    categoryLabel: String,
    arabicText: String,
    source: String,
    virtue: String,
    meaningAr: String = "",
    relatedHadith: String = "",
    hadithGrade: String = "",
    relatedAyah: String = "",
    disclaimerNote: String = "",
    soundEngine: SoundEngine,
    gender: UserGender = UserGender.MALE,
    onSpeak: () -> Unit,
    onSave: () -> Unit
) {
    RoyalCard(
        borderColor = BrightGold.copy(alpha = 0.88f),
        containerColor = EmeraldVelvet.copy(alpha = 0.95f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = AmiriFontFamily,
                    color = BrightGold,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldCardElevated,
                border = BorderStroke(0.9.dp, RoyalGold)
            ) {
                Text(
                    text = categoryLabel,
                    color = SoftChampagne,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = EmeraldDeep.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = arabicText,
                fontFamily = AmiriFontFamily,
                fontSize = 20.sp,
                lineHeight = 34.sp,
                color = IvoryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(14.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("المصدر: $source", color = SoftChampagne, fontSize = 12.sp)
        Text("الفضل: $virtue", color = EmeraldBright, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        if (meaningAr.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text("المعنى: $meaningAr", color = IvoryText, fontSize = 12.5.sp, lineHeight = 20.sp)
        }
        if (relatedHadith.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EmeraldDeep.copy(alpha = 0.55f),
                border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = if (hadithGrade.isNotBlank()) "الحديث المرفق ($hadithGrade):" else "الحديث المرفق:",
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                    Text(relatedHadith, color = IvoryText, fontSize = 12.5.sp, lineHeight = 20.sp)
                }
            }
        }
        if (relatedAyah.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text("آية ذات صلة: $relatedAyah", color = SoftChampagne, fontSize = 12.sp)
        }
        if (disclaimerNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(disclaimerNote, color = MutedSandText, fontSize = 11.5.sp)
        }
        Spacer(modifier = Modifier.height(10.dp))
        SynchronizedSpeechCard(
            title = "الاستماع المتزامن للدعاء",
            textToSpeak = if (meaningAr.isNotBlank()) "$arabicText. المعنى: $meaningAr" else arabicText,
            soundEngine = soundEngine,
            gender = gender
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Royal3DButton(
                text = "سماع سريع",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                goldPrimary = false,
                onClick = onSpeak,
                modifier = Modifier.weight(1f)
            )
            Royal3DButton(
                text = "حفظ الدعاء",
                icon = Icons.Filled.BookmarkAdd,
                goldPrimary = true,
                onClick = onSave,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyGrowthScreen(
    city: String,
    timeZoneId: String = "Africa/Cairo",
    prayers: List<PrayerTimeEntry>,
    questionsState: AiTaskState<List<String>>,
    scheduleState: AiTaskState<Pair<String, List<String>>>,
    savedSchedules: List<DailySchedule>,
    soundEngine: SoundEngine? = null,
    gender: UserGender = UserGender.MALE,
    growthCoachState: AiTaskState<String> = AiTaskState.Idle,
    networkStatus: NetworkStatus? = null,
    onRetryNetworkCheck: (() -> Unit)? = null,
    onStartPlanning: (String) -> Unit,
    onBuildSchedule: (String) -> Unit,
    onSaveSchedule: (String, String, List<String>) -> Unit,
    onAskGrowthCoach: (question: String, goalsSummary: String) -> Unit = { _, _ -> },
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = خطة اليوم, 1 = الجداول المحفوظة
    var aiMode by remember { mutableStateOf(AiDeliveryMode.READ) }
    var goalsInput by remember { mutableStateOf("") }
    var coachQuestionInput by remember { mutableStateOf("") }
    val answersMap = remember { mutableStateMapOf<Int, String>() }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val nextPrayer = remember(prayers) { prayers.firstOrNull { it.isNext } ?: prayers.firstOrNull() }
    val safeTzId = timeZoneId.ifBlank { "Africa/Cairo" }
    val minsLeft = remember(prayers, safeTzId) {
        PrayerTimeCalculator.minutesUntilNextPrayer(
            prayers = prayers,
            calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(safeTzId))
        )
    }
    val completionPct = remember(prayers, savedSchedules) {
        val nextIdx = prayers.indexOfFirst { it.isNext }.takeIf { it >= 0 } ?: prayers.size
        val base = ((nextIdx.toFloat() / prayers.size.coerceAtLeast(1)) * 100f).toInt()
        (base + if (savedSchedules.isNotEmpty()) 15 else 0).coerceIn(18, 100)
    }
    DisposableEffect(Unit) {
        onDispose { soundEngine?.stopSpeaking() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop()

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "الازدياد المعلوماتي",
                subtitle = "يومك المبارك بميزان الصلوات في $city",
                accentColor = BrightGold,
                onBack = {
                    soundEngine?.stopSpeaking()
                    onBack()
                },
                trailingContent = {
                    Icon(Icons.Filled.WbSunny, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .testTag("daily_growth_list"),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("خطة اليوم" to 0, "الجداول المحفوظة (${savedSchedules.size})" to 1).forEach { (label, idx) ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) RoyalGold else EmeraldCardElevated,
                                border = BorderStroke(1.2.dp, BrightGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeTab = idx }
                                    .testTag("growth_tab_$idx")
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) EmeraldDeep else SoftChampagne,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                )
                            }
                        }
                    }
                }
                if (activeTab == 0) {
                    // Center Triple Emerald-and-Gold Circular Progress Ring (fully populated!)
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier.size(164.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeOuter = 5.dp.toPx()
                                    val strokeMid = 10.dp.toPx()
                                    drawCircle(
                                        color = BrightGold,
                                        radius = size.minDimension * 0.48f,
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                    drawCircle(
                                        color = EmeraldCardElevated,
                                        radius = size.minDimension * 0.42f,
                                        style = Stroke(width = strokeMid)
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(listOf(RoyalGold, BrightGold, EmeraldBright, RoyalGold)),
                                        startAngle = -90f,
                                        sweepAngle = 360f * (completionPct / 100f),
                                        useCenter = false,
                                        style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                                    )
                                    drawCircle(
                                        color = RoyalGold.copy(alpha = 0.7f),
                                        radius = size.minDimension * 0.35f,
                                        style = Stroke(width = 1.5.dp.toPx())
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$completionPct%",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontFamily = AmiriFontFamily,
                                            color = BrightGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 30.sp
                                        )
                                    )
                                    Text(
                                        text = nextPrayer?.let { "القادمة: ${it.nameAr}" } ?: "تنظيم اليوم",
                                        color = SoftChampagne,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "بعد ${minsLeft} د",
                                        color = EmeraldBright,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    // 5 Populated Emerald Gold-Bordered Prayer Pills
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            prayers.take(5).forEach { p ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (p.isNext) RoyalGold else EmeraldCardElevated,
                                    border = BorderStroke(1.2.dp, BrightGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = p.nameAr,
                                            color = if (p.isNext) EmeraldDeep else BrightGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = p.timeFormatted,
                                            color = if (p.isNext) EmeraldDeep else IvoryText,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2x2 Grid of Ornate Emerald Corner-Flourish Square Cards (all 4 filled!)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GrowthFeatureSquareCard(
                                    icon = Icons.Filled.RadioButtonChecked,
                                    title = "أهدافي اليومية",
                                    detail = if (goalsInput.isBlank()) "حدّد مهام العمل والعبادة اليومية" else goalsInput,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (goalsInput.isBlank()) {
                                            goalsInput = "قراءة ورد القرآن، إنجاز العمل الصباحي، صلة الرحم"
                                        }
                                    }
                                )
                                GrowthFeatureSquareCard(
                                    icon = Icons.Filled.Star,
                                    title = "الربط بالصلوات",
                                    detail = "توزيع المهام بين الفجر والظهر والعصر والمغرب والعشاء",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val seed = goalsInput.ifBlank { "حفظ صفحة قرآن، إنجاز المهام اليومية، ساعة للأسرة" }
                                        goalsInput = seed
                                        answersMap.clear()
                                        onStartPlanning(seed)
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GrowthFeatureSquareCard(
                                    icon = Icons.Filled.Bookmark,
                                    title = "جداول محفوظة",
                                    detail = "${savedSchedules.size} جدول محفوظ في خزانة التنظيم",
                                    modifier = Modifier.weight(1f),
                                    onClick = { activeTab = 1 }
                                )
                                GrowthFeatureSquareCard(
                                    icon = Icons.AutoMirrored.Filled.MenuBook,
                                    title = "الورد والمعرفة",
                                    detail = "صفحتان قرآن + أذكار الصباح والمساء + معلومة يومية",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("growth_wird_card"),
                                    onClick = {
                                        val wirdPlan = "قراءة صفحتين من القرآن الكريم + أذكار الصباح والمساء + تعلم معلومة دينية موثقة"
                                        goalsInput = wirdPlan
                                        answersMap.clear()
                                        onStartPlanning(wirdPlan)
                                    }
                                )
                            }
                        }
                    }

                    // Smart AI Daily Planner Card
                    item {
                        RoyalCard(borderColor = BrightGold) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = BrightGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("خطّط يومك حول الصلوات الخمس", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "اكتب مهامك وأهدافك اليوم؛ وسنطرح عليك أسئلة ذكية لنرتب جدولك الزمني متناغماً مع مواقيت $city.",
                                color = SoftChampagne,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = goalsInput,
                                onValueChange = { goalsInput = it },
                                label = { Text("ما مهامك وأهدافك اليوم؟") },
                                minLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("growth_goals_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrightGold,
                                    unfocusedBorderColor = DeepBronzeGold,
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText
                                )
                            )
                            if (soundEngine != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                AiDeliveryModeSelector(
                                    selectedMode = aiMode,
                                    onSelectMode = { aiMode = it }
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Royal3DButton(
                                text = "بدء التخطيط الذكي ليومي",
                                icon = Icons.Filled.CalendarMonth,
                                testTag = "growth_start_button",
                                onClick = {
                                    answersMap.clear()
                                    onStartPlanning(goalsInput)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                when (questionsState) {
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard(borderColor = BrightGold) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("جارٍ تجهيز أسئلة تنظيم يومك...", color = BrightGold)
                                }
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        item {
                            RoyalCard(borderColor = ErrorCrimson) {
                                Text(questionsState.message, color = ErrorCrimson)
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        val qs = questionsState.data
                        item {
                            RoyalCard(borderColor = BrightGold) {
                                Text("أجب باختصار لأرتب جدولك بدقة:", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                                Spacer(modifier = Modifier.height(8.dp))
                                qs.forEachIndexed { idx, q ->
                                    Text("${idx + 1}. $q", color = SoftChampagne, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = answersMap[idx] ?: "",
                                        onValueChange = { answersMap[idx] = it },
                                        placeholder = { Text("إجابتك...", color = MutedSandText) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = BrightGold,
                                            unfocusedBorderColor = DeepBronzeGold,
                                            focusedTextColor = IvoryText,
                                            unfocusedTextColor = IvoryText
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                Royal3DButton(
                                    text = "رتّب جدولي مع مواقيت الصلاة",
                                    icon = Icons.Filled.CheckCircle,
                                    testTag = "growth_build_schedule_button",
                                    onClick = {
                                        val combined = qs.mapIndexed { idx, q ->
                                            "س: $q\nج: ${answersMap[idx].orEmpty().ifBlank { "مرن" }}"
                                        }.joinToString("\n\n")
                                        onBuildSchedule(combined)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    AiTaskState.Idle -> Unit
                }

                if (activeTab == 0) when (scheduleState) {
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard(borderColor = BrightGold) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("جارٍ بناء جدولك اليومي المتكامل مع الصلوات...", color = BrightGold)
                                }
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        item {
                            RoyalCard(borderColor = ErrorCrimson) {
                                Text(scheduleState.message, color = ErrorCrimson)
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        val (summary, slots) = scheduleState.data
                        item {
                            RoyalCard(borderColor = BrightGold) {
                                Text("جدولك اليومي المبارك", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                                Spacer(modifier = Modifier.height(6.dp))
                                if (soundEngine != null) {
                                    AiAdaptiveResponseView(
                                        responseKey = "growth_${summary.hashCode()}",
                                        fullText = "$summary\n\n${slots.joinToString(" • ")}",
                                        mode = aiMode,
                                        soundEngine = soundEngine,
                                        gender = gender,
                                        textColor = SoftChampagne
                                    )
                                } else {
                                    Text(summary, color = SoftChampagne, lineHeight = 21.sp)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                slots.forEach { slot ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = EmeraldCardElevated,
                                        border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.65f)),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = slot,
                                            color = IvoryText,
                                            lineHeight = 20.sp,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Royal3DButton(
                                    text = "حفظ الجدول في مكتبتي",
                                    icon = Icons.Filled.BookmarkAdd,
                                    goldPrimary = true,
                                    onClick = { onSaveSchedule(todayKey, summary, slots) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    AiTaskState.Idle -> Unit
                }

                if (activeTab == 0) {
                    if (networkStatus != null) {
                        item {
                            ConnectivityNoticeBanner(
                                networkStatus = networkStatus,
                                onRetryCheck = onRetryNetworkCheck
                            )
                        }
                    }
                    item {
                        RoyalCard(
                            borderColor = RoyalGold,
                            containerColor = EmeraldCardElevated.copy(alpha = 0.94f)
                        ) {
                            Text(
                                text = "مستشار المواظبة وتجاوز العقبات",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "لو بتواجه فتور، تسويف، أو صعوبة في الالتزام مع ضغط اليوم — اسأل عن خطة عملية مناسبة لظروفك:",
                                color = SoftChampagne,
                                fontSize = 12.5.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "بكسّل عن صلاة الفجر",
                                    "عندى تسويف وتراكم شغل",
                                    "مش بلحق ورد القرآن مع الشغل",
                                    "حاسس بفتور وعايز أرجع"
                                ).forEach { chip ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = EmeraldDeep,
                                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.78f)),
                                        modifier = Modifier.clickable {
                                            coachQuestionInput = chip
                                            onAskGrowthCoach(chip, goalsInput)
                                        }
                                    ) {
                                        Text(
                                            text = chip,
                                            color = BrightGold,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = coachQuestionInput,
                                onValueChange = { coachQuestionInput = it },
                                placeholder = { Text("اكتب مشكلتك أو هدفك بالتفصيل (بالفصحى أو العامية)...", color = MutedSandText) },
                                minLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("growth_coach_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrightGold,
                                    unfocusedBorderColor = DeepBronzeGold,
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            when (growthCoachState) {
                                AiTaskState.Loading -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("جارٍ إعداد نصيحة عملية مرتبة...", color = BrightGold, fontWeight = FontWeight.Bold)
                                    }
                                }
                                else -> {
                                    Royal3DButton(
                                        text = "احصل على خطة علاج عملية",
                                        icon = Icons.Filled.CheckCircle,
                                        goldPrimary = false,
                                        testTag = "growth_coach_send",
                                        onClick = {
                                            val q = coachQuestionInput.trim().ifEmpty { "كيف أثبت على وردي اليومي وسط زحمة العمل؟" }
                                            onAskGrowthCoach(q, goalsInput)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            if (growthCoachState is AiTaskState.Error) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(growthCoachState.message, color = SoftChampagne, fontSize = 12.5.sp, lineHeight = 20.sp)
                            } else if (growthCoachState is AiTaskState.Success) {
                                Spacer(modifier = Modifier.height(10.dp))
                                if (soundEngine != null) {
                                    AiAdaptiveResponseView(
                                        responseKey = "growth_coach_${growthCoachState.data.hashCode()}",
                                        fullText = growthCoachState.data,
                                        mode = aiMode,
                                        soundEngine = soundEngine,
                                        gender = gender
                                    )
                                } else {
                                    StructuredArabicReadingView(fullText = growthCoachState.data)
                                }
                            }
                        }
                    }
                }

                if (activeTab == 1) {
                    if (savedSchedules.isEmpty()) {
                        item {
                            RoyalCard(borderColor = RoyalGold) {
                                Text(
                                    text = "لا توجد جداول محفوظة بعد. خطط ليومك من تبويب «خطة اليوم» ثم احفظ الجدول هنا.",
                                    color = SoftChampagne,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        item {
                            Text("جداولك المحفوظة", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        }
                        items(savedSchedules, key = { it.id }) { sched ->
                            RoyalCard(borderColor = RoyalGold.copy(alpha = 0.7f)) {
                                Text("جدول ${sched.dateKey}", color = BrightGold, fontWeight = FontWeight.Bold)
                                Text(sched.summary, color = SoftChampagne, fontSize = 13.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                sched.tasks.forEach { t ->
                                    Text("• $t", color = IvoryText, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                item {
                    ZoomableIllustrationCard(
                        drawableRes = R.drawable.img_nature_dawn_sky,
                        title = "البركة في تنظيم اليوم حول الصلوات",
                        caption = "ربط أوقات العمل والعبادة بمحطات الصلوات الخمس يزيد الإنتاجية والهدوء.",
                        accentColor = BrightGold
                    )
                }
            }

            EmeraldSectionBottomBar(
                onHome = {
                    soundEngine?.stopSpeaking()
                    onBack()
                },
                onSettings = onOpenSettings
            )
        }
    }
}

@Composable
private fun GrowthFeatureSquareCard(
    icon: ImageVector,
    title: String,
    detail: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    RoyalCard(
        modifier = modifier.clickable(onClick = onClick),
        contentPadding = PaddingValues(12.dp),
        borderColor = RoyalGold,
        containerColor = EmeraldVelvet.copy(alpha = 0.95f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = title, tint = BrightGold, modifier = Modifier.size(26.dp))
            Text(
                text = title,
                color = BrightGold,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                color = SoftChampagne,
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
