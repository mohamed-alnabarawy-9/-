package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.model.VoiceGenderMode
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne

@DrawableRes
internal fun resolvePrayerStepDrawable(illustrationKey: String): Int {
    return when (illustrationKey) {
        "wudu" -> R.drawable.img_learn_wudu_1797165157629
        "qibla" -> R.drawable.img_learn_qibla_masjid_1797165160331
        "niyyah" -> R.drawable.img_step_niyyah_standing
        "qiyam_takbir" -> R.drawable.img_step_qiyam_takbir
        "fatihah_qiraah" -> R.drawable.img_bg_mushaf_sanctuary
        "ruku" -> R.drawable.img_step_ruku
        "itidal" -> R.drawable.img_step_itidal_rising
        "sujud" -> R.drawable.img_step_sujud
        "jalsa" -> R.drawable.img_step_jalsa_between_sujud
        "tashahhud" -> R.drawable.img_step_tashahhud
        "salawat_dua" -> R.drawable.img_illust_dua_hands
        "tasleem" -> R.drawable.img_step_tasleem
        "rakaat_count" -> R.drawable.img_illust_prayer_steps_1797073694429
        "mistakes" -> R.drawable.img_step_prayer_mistakes
        "jamaah" -> R.drawable.img_bg_prayer_mihrab
        "traveler" -> R.drawable.img_nature_sea_horizon
        "patient" -> R.drawable.img_learn_ruku_sujud_1797165157660
        "postures" -> R.drawable.img_learn_ruku_sujud_1797165157660
        else -> R.drawable.img_illust_prayer_steps_1797073694429
    }
}

private fun toArabicDigits(num: Int): String {
    val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return num.toString().map { ch ->
        if (ch in '0'..'9') map[ch - '0'] else ch
    }.joinToString("")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnPrayerScreen(
    soundEngine: SoundEngine,
    gender: UserGender = UserGender.MALE,
    prayerGuidanceMessages: List<SheikhChatMessage> = emptyList(),
    isPrayerGuidanceStreaming: Boolean = false,
    prayerGuidanceError: String? = null,
    networkStatus: NetworkStatus? = null,
    onRetryNetworkCheck: (() -> Unit)? = null,
    onAskPrayerGuidance: (question: String, prayerContext: String) -> Unit = { _, _ -> },
    onSaveLesson: (PrayerLessonStep) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    // 0 = صلوات الفريضة مرقّمة عمودياً, 1 = دليل الوضوء والشروط والأخطاء الكامل (١٧ خطوة)
    var primaryTab by remember { mutableIntStateOf(0) }
    var selectedPrayer by remember { mutableStateOf(ObligatoryPrayerGuide.FAJR) }
    var selectedGroup by remember { mutableStateOf(PrayerLessonGroup.ALL) }
    var deliveryMode by remember { mutableStateOf(AiDeliveryMode.READ) }
    var guidanceInput by remember { mutableStateOf("") }
    var guidanceVoiceNotice by remember { mutableStateOf<String?>(null) }
    var activeAudioStepKey by remember { mutableStateOf<String?>(null) }
    var zoomedImagePair by remember { mutableStateOf<Pair<Int, String>?>(null) }

    val isSpeaking by soundEngine.isSpeaking.collectAsStateWithLifecycle()
    val voiceGenderMode by soundEngine.voiceGenderMode.collectAsStateWithLifecycle()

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

    val activeStepList = if (primaryTab == 0) prayerSteps else filteredGeneralSteps
    val checkedMap = remember { mutableStateMapOf<String, Boolean>() }

    val totalChecklistCount = remember(activeStepList) {
        activeStepList.sumOf { it.checklistAr.size }.coerceAtLeast(1)
    }
    val checkedCount = activeStepList.sumOf { step ->
        step.checklistAr.indices.count { idx ->
            checkedMap["${primaryTab}_${selectedPrayer.id}_${step.id}_$idx"] == true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop(
            overlayImageRes = R.drawable.img_bg_prayer_mihrab,
            overlayAlpha = 0.22f
        )

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "صلِّ صح",
                subtitle = "دليل مرئي متكامل بالترتيب • مرّر لأسفل لتطبيق جميع الخطوات",
                accentColor = BrightGold,
                onBack = {
                    soundEngine.stopSpeaking()
                    onBack()
                },
                trailingContent = {
                    Icon(
                        imageVector = Icons.Filled.Mosque,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .testTag("learn_prayer_vertical_list"),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Primary Mode Switcher + Prayer Selector + Voice Preference Bar
                item(key = "learn_header_controls") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.testTag("learn_header_controls")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("learn_mode_tabs"),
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
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            soundEngine.stopSpeaking()
                                            activeAudioStepKey = null
                                            primaryTab = tabIdx
                                        }
                                        .testTag("learn_primary_tab_$tabIdx")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = title,
                                            color = if (active) ObsidianBlack else SoftChampagne,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        if (primaryTab == 0) {
                            RoyalCard(borderColor = RoyalGold, contentPadding = PaddingValues(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "اختر الصلاة لعرض كل خطواتها بالتسلسل:",
                                        color = BrightGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = EmeraldDeep,
                                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f))
                                    ) {
                                        Text(
                                            text = "${toArabicDigits(activeStepList.size)} خطوة",
                                            color = BrightGold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ObligatoryPrayerGuide.entries) { guide ->
                                        val active = guide == selectedPrayer
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (active) RoyalGold else EmeraldSurface,
                                            border = BorderStroke(1.2.dp, if (active) BrightGold else DeepBronzeGold),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    soundEngine.stopSpeaking()
                                                    activeAudioStepKey = null
                                                    selectedPrayer = guide
                                                }
                                                .testTag("learn_prayer_select_${guide.id}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = "${guide.nameAr.removePrefix("صلاة ")} (${guide.rakaatCount} ركعات)",
                                                    color = if (active) ObsidianBlack else SoftChampagne,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp
                                                )
                                            }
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
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PrayerLessonGroup.entries) { grp ->
                                    val active = grp == selectedGroup
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (active) RoyalGold else EmeraldSurface,
                                        border = BorderStroke(1.dp, BrightGold),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                soundEngine.stopSpeaking()
                                                activeAudioStepKey = null
                                                selectedGroup = grp
                                            }
                                            .testTag("prayer_group_${grp.name.lowercase()}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = grp.labelAr,
                                                color = if (active) ObsidianBlack else SoftChampagne,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Voice Guidance Picker + Mastery Summary Strip
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldCardElevated.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "نقاط الإتقان: ${toArabicDigits(checkedCount)} / ${toArabicDigits(totalChecklistCount)}",
                                    color = EmeraldBright,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    VoiceGenderMode.entries.forEach { vMode ->
                                        val isCur = voiceGenderMode == vMode
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isCur) RoyalGold else EmeraldDeep,
                                            border = BorderStroke(1.dp, if (isCur) BrightGold else DeepBronzeGold),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable { soundEngine.setVoiceGenderMode(vMode) }
                                                .testTag("learn_voice_mode_${vMode.name.lowercase()}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if (vMode == VoiceGenderMode.MALE) "صوت رجل" else "صوت امرأة",
                                                    color = if (isCur) ObsidianBlack else SoftChampagne,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ALL Prayer Steps Vertically Stacked (One Beneath Another) with Thin Gold Dividers
                itemsIndexed(
                    items = activeStepList,
                    key = { _, step -> "${primaryTab}_${selectedPrayer.id}_${selectedGroup.name}_${step.id}" }
                ) { index, step ->
                    val stepKey = "${primaryTab}_${selectedPrayer.id}_${step.id}"
                    val isThisStepSpeaking = isSpeaking && activeAudioStepKey == stepKey

                    Column(modifier = Modifier.fillMaxWidth()) {
                        VerticalPrayerStepCard(
                            step = step,
                            stepIndex = index,
                            totalSteps = activeStepList.size,
                            stepStatePrefix = stepKey,
                            checkedMap = checkedMap,
                            isSpeakingThisStep = isThisStepSpeaking,
                            onZoomImage = { resId, title -> zoomedImagePair = resId to title },
                            onToggleAudio = {
                                if (isThisStepSpeaking) {
                                    soundEngine.stopSpeaking()
                                    activeAudioStepKey = null
                                } else {
                                    activeAudioStepKey = stepKey
                                    soundEngine.speakArabic(step.spokenScriptAr, gender)
                                }
                            },
                            onSaveStep = { onSaveLesson(step) }
                        )

                        if (index < activeStepList.lastIndex) {
                            Spacer(modifier = Modifier.height(12.dp))
                            LearnPrayerGoldDivider()
                        }
                    }
                }

                // Gold Divider before Situational Prayer AI Guide
                item(key = "learn_ai_divider") {
                    LearnPrayerGoldDivider()
                }

                // Contextual AI Situational Prayer Helper
                item(key = "learn_ai_helper") {
                    val prayerCtx = if (primaryTab == 0) {
                        "${selectedPrayer.nameAr} — دليل الخطوات"
                    } else {
                        "دليل الوضوء والشروط والأخطاء"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (networkStatus != null) {
                            ConnectivityNoticeBanner(
                                networkStatus = networkStatus,
                                onRetryCheck = onRetryNetworkCheck
                            )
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
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable(enabled = !isPrayerGuidanceStreaming) {
                                                guidanceInput = chip
                                                onAskPrayerGuidance(chip, prayerCtx)
                                            }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = chip,
                                                color = BrightGold,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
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

                item(key = "learn_fixed_dua") {
                    FixedDuaFooterCard()
                    Spacer(modifier = Modifier.height(8.dp))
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

        val activeZoom = zoomedImagePair
        if (activeZoom != null) {
            PrayerIllustrationZoomDialog(
                drawableRes = activeZoom.first,
                title = activeZoom.second,
                onDismiss = { zoomedImagePair = null }
            )
        }
    }
}

@Composable
private fun LearnPrayerGoldDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, RoyalGold.copy(alpha = 0.75f), BrightGold)
                    )
                )
        )
        Canvas(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .size(10.dp)
        ) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(size.width / 2f, size.height)
                lineTo(0f, size.height / 2f)
                close()
            }
            drawPath(path = path, color = BrightGold)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(BrightGold, RoyalGold.copy(alpha = 0.75f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun VerticalPrayerStepCard(
    step: PrayerLessonStep,
    stepIndex: Int,
    totalSteps: Int,
    stepStatePrefix: String,
    checkedMap: MutableMap<String, Boolean>,
    isSpeakingThisStep: Boolean,
    onZoomImage: (drawableRes: Int, title: String) -> Unit,
    onToggleAudio: () -> Unit,
    onSaveStep: () -> Unit
) {
    val illustrationRes = resolvePrayerStepDrawable(step.illustrationKey)
    val cleanTitle = step.titleAr.substringAfter(". ").ifBlank { step.titleAr }
    val imageCaption = step.imageCaptionAr.ifBlank { step.shortCueAr }

    RoyalCard(
        borderColor = if (isSpeakingThisStep) BrightGold else RoyalGold.copy(alpha = 0.88f),
        containerColor = EmeraldVelvet.copy(alpha = 0.96f),
        modifier = Modifier.testTag("learn_step_card_${step.id}")
    ) {
        // 1. Gold Step Badge + Large Arabic Title + Bookmark
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = BrightGold,
                border = BorderStroke(1.5.dp, SoftChampagne),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = toArabicDigits(step.id),
                        color = ObsidianBlack,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cleanTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = AmiriFontFamily,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 28.sp
                    )
                )
                Text(
                    text = "خطوة ${toArabicDigits(stepIndex + 1)} من ${toArabicDigits(totalSteps)} • ${step.shortCueAr}",
                    color = SoftChampagne,
                    fontSize = 11.5.sp
                )
            }
            IconButton(
                onClick = onSaveStep,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("learn_save_step_${step.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.BookmarkAdd,
                    contentDescription = "حفظ الخطوة",
                    tint = BrightGold,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Large Zoomable Unique Relevant Illustration + Arabic Caption
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(194.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.2.dp, BrightGold.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                    .clickable { onZoomImage(illustrationRes, cleanTitle) }
            ) {
                AsyncDrawableImage(
                    drawableRes = illustrationRes,
                    contentDescription = cleanTitle,
                    contentScale = ContentScale.Crop,
                    targetMaxDimPx = 640,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldDeep.copy(alpha = 0.85f),
                    border = BorderStroke(0.9.dp, BrightGold.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "تكبير الصورة 🔍",
                        color = BrightGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = imageCaption,
                color = SoftChampagne.copy(alpha = 0.92f),
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. "ماذا تفعل:" Beginner-Friendly Physical Instructions
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = EmeraldDeep.copy(alpha = 0.78f),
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
                    text = step.explanationAr,
                    color = IvoryText,
                    fontSize = 15.sp,
                    lineHeight = 25.sp
                )
            }
        }

        // 4. "ماذا تقول (التشكيل والنطق):" + Per-Step Listen / Stop Button
        if (step.exactAdhkarAr.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            OrnateParchmentCard(
                backgroundColor = CreamParchment,
                borderColor = RoyalGold,
                contentPadding = PaddingValues(13.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ماذا تقول (التشكيل والنطق):",
                        color = EmeraldDarkText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSpeakingThisStep) Color(0xFF6B1E23) else EmeraldDeep,
                        border = BorderStroke(1.1.dp, BrightGold),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable(onClick = onToggleAudio)
                            .testTag("learn_step_audio_${step.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isSpeakingThisStep) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isSpeakingThisStep) "إيقاف صوت الخطوة" else "استمع للخطوة",
                                tint = BrightGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isSpeakingThisStep) "إيقاف الصوت" else "استمع للخطوة",
                                color = BrightGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                step.exactAdhkarAr.forEach { dhikr ->
                    Text(
                        text = "• $dhikr",
                        fontFamily = AmiriFontFamily,
                        color = ObsidianBlack,
                        fontSize = 17.5.sp,
                        lineHeight = 29.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }

        // 5. Practical Mastery Checklist (48dp interactive rows)
        if (step.checklistAr.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldDeep.copy(alpha = 0.65f),
                border = BorderStroke(0.9.dp, EmeraldBright.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "نقاط التحقق لإتقان الخطوة:",
                        color = EmeraldBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    step.checklistAr.forEachIndexed { idx, itemText ->
                        val key = "${stepStatePrefix}_$idx"
                        val checked = checkedMap[key] == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { checkedMap[key] = !checked }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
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
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }
        }

        // 6. Common Mistakes ("أخطاء تجنّبها")
        if (step.commonMistakesAr.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF2B1214).copy(alpha = 0.72f),
                border = BorderStroke(0.9.dp, ErrorCrimson.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "أخطاء تجنّبها:",
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    step.commonMistakesAr.forEach { mistake ->
                        Text(
                            text = "• $mistake",
                            color = SoftChampagne,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }

        // 7. Fiqh Note & Authentic Source
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = EmeraldCardElevated.copy(alpha = 0.85f),
            border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "فائدة فقهية وتوثيق",
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = step.fiqhNoteAr,
                    color = SoftChampagne,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "المصدر: ${step.sourceAr}",
                    color = MutedSandText,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

@Composable
private fun PrayerIllustrationZoomDialog(
    @DrawableRes drawableRes: Int,
    title: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            AsyncDrawableImage(
                drawableRes = drawableRes,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                targetMaxDimPx = 1280,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            if (nextScale > 1f) {
                                offsetX = (offsetX + pan.x).coerceIn(-600f, 600f)
                                offsetY = (offsetY + pan.y).coerceIn(-600f, 600f)
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                    }
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldDeep.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, RoyalGold),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                Text(
                    text = "$title • اسحب بإصبعين للتكبير",
                    color = SoftChampagne,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(EmeraldDeep.copy(alpha = 0.9f))
                    .border(1.2.dp, BrightGold, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "إغلاق التكبير",
                    tint = BrightGold
                )
            }
        }
    }
}
