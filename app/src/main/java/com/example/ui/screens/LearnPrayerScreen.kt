package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.NetworkStatus
import com.example.data.IslamicStaticCatalog
import com.example.data.SoundEngine
import com.example.model.AiDeliveryMode
import com.example.model.ObligatoryPrayerGuide
import com.example.model.PrayerLessonGroup
import com.example.model.PrayerLessonStep
import com.example.model.SheikhChatMessage
import com.example.model.UserGender
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnPrayerScreen(
    soundEngine: SoundEngine,
    gender: UserGender = UserGender.MALE,
    prayerGuidanceMessages: List<SheikhChatMessage> = emptyList(),
    isPrayerGuidanceStreaming: Boolean = false,
    prayerGuidanceError: String? = null,
    networkStatus: NetworkStatus? = null,
    onAskPrayerGuidance: (question: String, prayerContext: String) -> Unit = { _, _ -> },
    onSaveLesson: (PrayerLessonStep) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    // 0 = صلوات الفريضة خطوة بخطوة (الفجر..العشاء), 1 = دروس الوضوء والشروط والأخطاء (١٧ درساً)
    var primaryTab by remember { mutableIntStateOf(0) }
    var selectedPrayer by remember { mutableStateOf(ObligatoryPrayerGuide.FAJR) }
    var selectedGroup by remember { mutableStateOf(PrayerLessonGroup.ALL) }
    var deliveryMode by remember { mutableStateOf(AiDeliveryMode.READ) }
    var guidanceInput by remember { mutableStateOf("") }
    var guidanceVoiceNotice by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { soundEngine.stopSpeaking() }
    }

    val startGuidanceVoice = rememberVoiceInputLauncher(
        onResult = { spoken ->
            guidanceVoiceNotice = null
            guidanceInput = spoken
        },
        onUnavailable = { msg -> guidanceVoiceNotice = msg }
    )

    val prayerSteps = remember(selectedPrayer) {
        IslamicStaticCatalog.getPrayerStepsFor(selectedPrayer)
    }
    val generalSteps = IslamicStaticCatalog.prayerCurriculumSteps
    val filteredGeneralSteps = remember(selectedGroup) {
        if (selectedGroup == PrayerLessonGroup.ALL) generalSteps
        else generalSteps.filter { it.group == selectedGroup }
    }

    var selectedStepId by remember(primaryTab, selectedPrayer, selectedGroup) {
        mutableIntStateOf(
            if (primaryTab == 0) prayerSteps.first().id else filteredGeneralSteps.first().id
        )
    }

    val activeStepList = if (primaryTab == 0) prayerSteps else filteredGeneralSteps
    val currentStep = activeStepList.firstOrNull { it.id == selectedStepId } ?: activeStepList.first()
    val currentIdxInList = activeStepList.indexOfFirst { it.id == currentStep.id }.coerceAtLeast(0)

    val checkedMap = remember { mutableStateMapOf<String, Boolean>() }

    val illustrationRes = when (currentStep.illustrationKey) {
        "wudu" -> R.drawable.img_learn_wudu_1797165157629
        "qibla" -> R.drawable.img_learn_qibla_masjid_1797165160331
        "qiyam_takbir" -> R.drawable.img_step_qiyam_takbir
        "ruku" -> R.drawable.img_step_ruku
        "sujud" -> R.drawable.img_step_sujud
        "tashahhud" -> R.drawable.img_step_tashahhud
        "tasleem" -> R.drawable.img_step_tasleem
        "postures" -> R.drawable.img_learn_ruku_sujud_1797165157660
        else -> R.drawable.img_illust_prayer_steps_1797073694429
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop(
            overlayImageRes = R.drawable.img_bg_prayer_mihrab,
            overlayAlpha = 0.22f
        )

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "صلِّ صح",
                subtitle = "اختيار الصلاة • تسلسل مرقّم من ١ إلى النهاية • ماذا تفعل وماذا تقول",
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
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Primary Mode Switcher: Obligatory Prayers Guide vs Wudu/Conditions/Mistakes Curriculum
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0 to "الصلوات الخمس خطوة بخطوة",
                            1 to "الوضوء والشروط والأخطاء (١٧)"
                        ).forEach { (tabIdx, title) ->
                            val active = primaryTab == tabIdx
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) RoyalGold else EmeraldSurface,
                                border = BorderStroke(1.2.dp, BrightGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        soundEngine.stopSpeaking()
                                        primaryTab = tabIdx
                                    }
                                    .testTag("learn_primary_tab_$tabIdx")
                            ) {
                                Text(
                                    text = title,
                                    color = if (active) ObsidianBlack else SoftChampagne,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                if (primaryTab == 0) {
                    // 5 Obligatory Prayers Selector Pills
                    item {
                        RoyalCard(borderColor = RoyalGold, contentPadding = PaddingValues(12.dp)) {
                            Text(
                                text = "اختر الصلاة لتطبيق خطواتها بالترتيب:",
                                color = BrightGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ObligatoryPrayerGuide.entries) { guide ->
                                    val active = guide == selectedPrayer
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (active) RoyalGold else EmeraldSurface,
                                        border = BorderStroke(1.2.dp, if (active) BrightGold else DeepBronzeGold),
                                        modifier = Modifier
                                            .clickable {
                                                soundEngine.stopSpeaking()
                                                selectedPrayer = guide
                                            }
                                            .testTag("learn_prayer_select_${guide.id}")
                                    ) {
                                        Text(
                                            text = "${guide.nameAr.removePrefix("صلاة ")} (${guide.rakaatCount} ركعات)",
                                            color = if (active) ObsidianBlack else SoftChampagne,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = selectedPrayer.rakaatSummaryAr,
                                color = SoftChampagne,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else {
                    // General 17 Lessons Group Filter Chips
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
                                            soundEngine.stopSpeaking()
                                            selectedGroup = grp
                                            val firstMatch = if (grp == PrayerLessonGroup.ALL) generalSteps.first() else generalSteps.first { it.group == grp }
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
                }

                // Ordered Sequence Chips 1, 2, 3, 4...
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(activeStepList) { _, step ->
                            val isSelected = step.id == currentStep.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) RoyalGold else EmeraldCardElevated,
                                border = BorderStroke(1.1.dp, if (isSelected) BrightGold else DeepBronzeGold),
                                modifier = Modifier
                                    .clickable {
                                        soundEngine.stopSpeaking()
                                        selectedStepId = step.id
                                    }
                                    .testTag("prayer_step_${step.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) EmeraldDeep else RoyalGold.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${step.id}",
                                            color = BrightGold,
                                            fontSize = 11.5.sp,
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

                // Step Posture Illustration (Tap to zoom)
                item {
                    ZoomableIllustrationCard(
                        drawableRes = illustrationRes,
                        title = currentStep.titleAr,
                        caption = currentStep.shortCueAr,
                        accentColor = BrightGold
                    )
                }

                // Clear Structured Action & Words Card: "ماذا تفعل" + "ماذا تقول"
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
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EmeraldDeep,
                                border = BorderStroke(1.dp, RoyalGold)
                            ) {
                                Text(
                                    text = "خطوة ${currentStep.id} من ${activeStepList.size}",
                                    color = SoftChampagne,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldDeep.copy(alpha = 0.72f),
                            border = BorderStroke(0.9.dp, EmeraldBright.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "ماذا تفعل:",
                                    color = EmeraldBright,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = currentStep.explanationAr,
                                    color = IvoryText,
                                    fontSize = 15.sp,
                                    lineHeight = 25.sp
                                )
                            }
                        }
                    }
                }

                if (currentStep.exactAdhkarAr.isNotEmpty()) {
                    item {
                        OrnateParchmentCard(borderColor = RoyalGold) {
                            Text(
                                text = "ماذا تقول (الأذكار والأدعية المأثورة):",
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

                // Listen vs Read Synchronized Narration Card
                item {
                    RoyalCard(borderColor = RoyalGold) {
                        Text(
                            text = "طريقة عرض الشرح الصوتي:",
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AiDeliveryModeSelector(
                            selectedMode = deliveryMode,
                            onSelectMode = { deliveryMode = it }
                        )
                        if (deliveryMode == AiDeliveryMode.LISTEN) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AiAdaptiveResponseView(
                                responseKey = "learn_${primaryTab}_${selectedPrayer.id}_${currentStep.id}",
                                fullText = currentStep.spokenScriptAr,
                                mode = deliveryMode,
                                soundEngine = soundEngine,
                                gender = gender
                            )
                        }
                    }
                }

                // Practical Mastery Checklist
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
                            val key = "${primaryTab}_${selectedPrayer.id}_${currentStep.id}_$idx"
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

                // Credible Jurisprudential Differences & Authentic Source
                item {
                    RoyalCard(
                        borderColor = RoyalGold.copy(alpha = 0.75f),
                        containerColor = EmeraldCardElevated.copy(alpha = 0.94f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("الاختلافات الفقهية المعتبرة والتوثيق", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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

                // Prev / Next Step ("السابق" / "التالي") & Save Controls
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Royal3DButton(
                            text = "السابق",
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            goldPrimary = false,
                            testTag = "learn_prev_step_button",
                            enabled = currentIdxInList > 0,
                            onClick = {
                                if (currentIdxInList > 0) {
                                    soundEngine.stopSpeaking()
                                    selectedStepId = activeStepList[currentIdxInList - 1].id
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Royal3DButton(
                            text = "التالي",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            goldPrimary = true,
                            testTag = "learn_next_step_button",
                            enabled = currentIdxInList < activeStepList.lastIndex,
                            onClick = {
                                if (currentIdxInList < activeStepList.lastIndex) {
                                    soundEngine.stopSpeaking()
                                    selectedStepId = activeStepList[currentIdxInList + 1].id
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Royal3DButton(
                        text = "حفظ الخطوة في المحفوظات",
                        icon = Icons.Filled.BookmarkAdd,
                        goldPrimary = false,
                        onClick = { onSaveLesson(currentStep) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Contextual AI Situational Prayer Helper
                item {
                    val prayerCtx = if (primaryTab == 0) {
                        "${selectedPrayer.nameAr} — ${currentStep.titleAr}"
                    } else {
                        currentStep.titleAr
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (networkStatus != null) {
                            ConnectivityNoticeBanner(networkStatus = networkStatus)
                        }
                        RoyalCard(
                            borderColor = BrightGold,
                            containerColor = EmeraldCardElevated.copy(alpha = 0.95f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = BrightGold, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "اسأل عن موقف عملي في الصلاة",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = BrightGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "اكتب سؤالك بالفصحى أو بالعامية المصرية عن أي موقف أثناء الوضوء أو الصلاة:",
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
                                    "نسيت ركعة أعمل إيه؟",
                                    "الشك في الوضوء",
                                    "صلاة المريض والمسافر",
                                    "قضاء الصلوات الفائتة",
                                    "أخشع إزاي في الصلاة؟"
                                ).forEach { chip ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = EmeraldDeep,
                                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.78f)),
                                        modifier = Modifier.clickable(enabled = !isPrayerGuidanceStreaming) {
                                            guidanceInput = chip
                                            onAskPrayerGuidance(chip, prayerCtx)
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
                                value = guidanceInput,
                                onValueChange = { guidanceInput = it },
                                placeholder = { Text("مثلاً: سهوت في الركعة الثالثة أو سرحت في التشهد...", color = MutedSandText) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = startGuidanceVoice,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Mic, contentDescription = "إدخال صوتي", tint = BrightGold)
                                    }
                                },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("learn_prayer_ai_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrightGold,
                                    unfocusedBorderColor = DeepBronzeGold,
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText
                                )
                            )
                            if (guidanceVoiceNotice != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(guidanceVoiceNotice.orEmpty(), color = SoftChampagne, fontSize = 11.5.sp)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            AiDeliveryModeSelector(
                                selectedMode = deliveryMode,
                                onSelectMode = { deliveryMode = it }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (isPrayerGuidanceStreaming) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("جارٍ إعداد الإرشاد الفقهي الموثق...", color = BrightGold, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Royal3DButton(
                                    text = "إرشاد فوري لهذا الموقف",
                                    icon = Icons.Filled.RecordVoiceOver,
                                    goldPrimary = true,
                                    testTag = "learn_prayer_ai_send",
                                    onClick = {
                                        val q = guidanceInput.trim()
                                        if (q.isNotEmpty()) {
                                            guidanceInput = ""
                                            onAskPrayerGuidance(q, prayerCtx)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (!prayerGuidanceError.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = EmeraldDeep,
                                    border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.8f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = prayerGuidanceError,
                                        color = SoftChampagne,
                                        fontSize = 12.5.sp,
                                        lineHeight = 20.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (prayerGuidanceMessages.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    prayerGuidanceMessages.takeLast(4).forEach { msg ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (msg.isUser) EmeraldSurface else EmeraldDeep.copy(alpha = 0.9f),
                                            border = BorderStroke(1.dp, if (msg.isUser) EmeraldBright.copy(alpha = 0.7f) else BrightGold.copy(alpha = 0.75f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = if (msg.isUser) "سؤالك:" else "التوجيه الفقهي الموثق:",
                                                    color = if (msg.isUser) EmeraldBright else BrightGold,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                if (!msg.isUser && !isPrayerGuidanceStreaming && msg.text != "...") {
                                                    AiAdaptiveResponseView(
                                                        responseKey = msg.id,
                                                        fullText = msg.text,
                                                        mode = deliveryMode,
                                                        soundEngine = soundEngine,
                                                        gender = gender
                                                    )
                                                } else {
                                                    Text(
                                                        text = msg.text,
                                                        color = IvoryText,
                                                        fontSize = 14.5.sp,
                                                        lineHeight = 23.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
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
