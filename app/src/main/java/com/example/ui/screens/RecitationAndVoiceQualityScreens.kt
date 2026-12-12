package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.model.QuranAyah
import com.example.model.RecitationTestResult
import com.example.model.SurahMeta
import com.example.model.UserGender
import com.example.model.VoiceJudgingMode
import com.example.model.VoiceQualityResult
import com.example.ui.theme.AmiriFontFamily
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
import com.example.ui.theme.RoyalCharcoal
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.viewmodel.AiTaskState
import kotlin.math.sin

@Composable
fun RecitationTestScreen(
    selectedSurahNumber: Int,
    ayahs: List<QuranAyah>,
    isSurahLoading: Boolean,
    isRecording: Boolean,
    recordingAmplitude: Float,
    recordingSeconds: Int,
    hasRecordedAudio: Boolean,
    recitationState: AiTaskState<RecitationTestResult>,
    userName: String,
    gender: UserGender,
    onSelectSurah: (Int) -> Unit,
    onStartRecording: () -> Boolean,
    onStopRecording: () -> ByteArray?,
    onPlayRecorded: () -> Unit,
    onEvaluateRecitation: (
        surahName: String,
        surahNumber: Int,
        ayahRangeLabel: String,
        expectedTextWithNumbers: String,
        audioBytes: ByteArray?,
        typedText: String?
    ) -> Unit,
    onSpeakText: (String) -> Unit,
    onSaveResult: (title: String, content: String, reference: String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentSurah = remember(selectedSurahNumber) {
        IslamicStaticCatalog.surahs.firstOrNull { it.number == selectedSurahNumber }
            ?: IslamicStaticCatalog.surahs.first()
    }

    var startAyah by remember(selectedSurahNumber) { mutableIntStateOf(1) }
    var endAyah by remember(selectedSurahNumber, ayahs.size) {
        mutableIntStateOf(ayahs.size.coerceAtMost(10).coerceAtLeast(1))
    }
    var hideQuranText by remember { mutableStateOf(true) }
    var showFirstWordHint by remember { mutableStateOf(false) }
    var typedFallback by remember { mutableStateOf("") }
    var capturedAudioBytes by remember(selectedSurahNumber) { mutableStateOf<ByteArray?>(null) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionMessage = null
            val started = onStartRecording()
            if (!started) {
                permissionMessage = "تعذّر بدء الميكروفون. تأكد من عدم استخدامه في تطبيق آخر."
            }
        } else {
            permissionMessage = "مطلوب إذن الميكروفون لتسميع القرآن بصوتك، أو يمكنك كتابة التسميع أدناه."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) onStopRecording()
        }
    }

    val safeEnd = endAyah.coerceIn(startAyah, ayahs.size.coerceAtLeast(1))
    val targetAyahs = remember(ayahs, startAyah, safeEnd) {
        ayahs.filter { it.ayahNumber in startAyah..safeEnd }
    }
    val rangeLabel = "من الآية $startAyah إلى الآية $safeEnd"

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_bg_mushaf_sanctuary)

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "حلقة التسميع للشيخ",
                subtitle = "اختبر حفظك بصوتك مع تصحيح فوري دقيق",
                accentColor = EmeraldBright,
                onBack = onBack,
                trailingContent = {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(22.dp))
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Surah & Ayah Range Selector
                item {
                    RoyalCard(borderColor = RoyalGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "اختر السورة للتسميع",
                                    style = MaterialTheme.typography.labelLarge.copy(color = MutedSandText)
                                )
                                Text(
                                    text = "سورة ${currentSurah.nameAr} (${currentSurah.ayahCount} آية)",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = AmiriFontFamily,
                                        color = BrightGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Royal3DButton(
                                text = "تغيير السورة",
                                onClick = { showSurahPicker = true },
                                modifier = Modifier.width(136.dp),
                                goldPrimary = false,
                                testTag = "recitation_pick_surah_button"
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (isSurahLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(18.dp))
                                Text("جارٍ تحميل آيات السورة...", color = SoftChampagne, fontSize = 13.sp)
                            }
                        } else if (ayahs.isNotEmpty()) {
                            val maxAyah = ayahs.size
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AyahStepCounter(
                                    label = "من آية",
                                    value = startAyah,
                                    onDecrement = { if (startAyah > 1) startAyah-- },
                                    onIncrement = { if (startAyah < safeEnd) startAyah++ },
                                    modifier = Modifier.weight(1f)
                                )
                                AyahStepCounter(
                                    label = "إلى آية",
                                    value = safeEnd,
                                    onDecrement = { if (safeEnd > startAyah) endAyah = safeEnd - 1 },
                                    onIncrement = { if (safeEnd < maxAyah) endAyah = safeEnd + 1 },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (hideQuranText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = null,
                                        tint = BrightGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("وضع الحفظ (إخفاء الآيات)", color = IvoryText, fontSize = 13.sp)
                                }
                                Switch(
                                    checked = hideQuranText,
                                    onCheckedChange = { hideQuranText = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBlack,
                                        checkedTrackColor = RoyalGold
                                    )
                                )
                            }

                            if (!hideQuranText || showFirstWordHint) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = OnyxElevated,
                                    border = BorderStroke(0.9.dp, DeepBronzeGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        targetAyahs.forEach { ayah ->
                                            val display = if (!hideQuranText) {
                                                "${ayah.text} ﴿${ayah.ayahNumber}﴾"
                                            } else {
                                                val previewWords = ayah.text.split(" ").take(2).joinToString(" ")
                                                "الآية ${ayah.ayahNumber}: $previewWords ..."
                                            }
                                            Text(
                                                text = display,
                                                fontFamily = AmiriFontFamily,
                                                fontSize = 19.sp,
                                                lineHeight = 32.sp,
                                                color = SoftChampagne
                                            )
                                        }
                                    }
                                }
                            } else {
                                TextButton(onClick = { showFirstWordHint = true }) {
                                    Text("إظهار تلميح بأول كل آية", color = RoyalGold, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }

                // 2. Live Voice Recorder Studio
                item {
                    RoyalCard(borderColor = if (isRecording) EmeraldBright else RoyalGold) {
                        Text(
                            text = "تسميع مباشر للشيخ الذكي",
                            style = MaterialTheme.typography.titleLarge.copy(color = BrightGold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "اضغط على الميكروفون وسمّع $rangeLabel من سورة ${currentSurah.nameAr} بوضوح.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = MutedSandText)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        AudioWaveformStudioBox(
                            isRecording = isRecording,
                            amplitude = recordingAmplitude,
                            seconds = recordingSeconds,
                            hasRecorded = hasRecordedAudio && capturedAudioBytes != null
                        )

                        if (permissionMessage != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(permissionMessage.orEmpty(), color = ErrorCrimson, fontSize = 12.5.sp)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Royal3DButton(
                            text = if (isRecording) "إيقاف التسميع ومراجعته الآن" else "ابدأ التسميع للشيخ بالميكروفون",
                            icon = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                            goldPrimary = !isRecording,
                            testTag = "recitation_record_button",
                            onClick = {
                                if (isRecording) {
                                    val bytes = onStopRecording()
                                    capturedAudioBytes = bytes
                                    if (bytes != null && targetAyahs.isNotEmpty()) {
                                        val expected = targetAyahs.joinToString("\n") { "(${it.ayahNumber}) ${it.text}" }
                                        onEvaluateRecitation(
                                            currentSurah.nameAr,
                                            currentSurah.number,
                                            rangeLabel,
                                            expected,
                                            bytes,
                                            typedFallback.ifBlank { null }
                                        )
                                    }
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        permissionMessage = null
                                        val ok = onStartRecording()
                                        if (!ok) {
                                            permissionMessage = "تعذّر تشغيل الميكروفون."
                                        }
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (hasRecordedAudio && capturedAudioBytes != null && !isRecording) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Royal3DButton(
                                    text = "استمع لتسجيلي",
                                    icon = Icons.Filled.PlayArrow,
                                    goldPrimary = false,
                                    onClick = onPlayRecorded,
                                    modifier = Modifier.weight(1f),
                                    testTag = "recitation_play_own_button"
                                )
                                Royal3DButton(
                                    text = "إعادة التحكيم",
                                    icon = Icons.Filled.CheckCircle,
                                    goldPrimary = true,
                                    onClick = {
                                        val expected = targetAyahs.joinToString("\n") { "(${it.ayahNumber}) ${it.text}" }
                                        onEvaluateRecitation(
                                            currentSurah.nameAr,
                                            currentSurah.number,
                                            rangeLabel,
                                            expected,
                                            capturedAudioBytes,
                                            typedFallback.ifBlank { null }
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "recitation_recheck_button"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = typedFallback,
                            onValueChange = { typedFallback = it },
                            label = { Text("أو اكتب ما تحفظه نصياً (اختياري)", color = MutedSandText) },
                            placeholder = { Text("اكتب الآيات هنا إذا تعذّر استخدام الميكروفون...", color = MutedSandText.copy(alpha = 0.6f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalGold,
                                unfocusedBorderColor = DeepBronzeGold,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                        if (typedFallback.isNotBlank() && !isRecording) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Royal3DButton(
                                text = "تصحيح التسميع المكتوب",
                                icon = Icons.Filled.CheckCircle,
                                goldPrimary = false,
                                onClick = {
                                    val expected = targetAyahs.joinToString("\n") { "(${it.ayahNumber}) ${it.text}" }
                                    onEvaluateRecitation(
                                        currentSurah.nameAr,
                                        currentSurah.number,
                                        rangeLabel,
                                        expected,
                                        capturedAudioBytes,
                                        typedFallback
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "recitation_submit_text_button"
                            )
                        }
                    }
                }

                // 3. Sheikh Evaluation Result
                when (recitationState) {
                    AiTaskState.Idle -> Unit
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(26.dp))
                                    Text(
                                        text = "يستمع الشيخ لتسميعك ويقارنه بالمصحف بدقة...",
                                        color = SoftChampagne,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        item {
                            RoyalCard(borderColor = ErrorCrimson) {
                                Text(recitationState.message, color = ErrorCrimson)
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        val res = recitationState.data
                        item {
                            RecitationEvaluationCard(
                                result = res,
                                userName = userName,
                                gender = gender,
                                onSpeak = {
                                    onSpeakText("نتيجة التسميع في سورة ${res.surahName}: التقدير ${res.gradeLabel} بنسبة ${res.overallScore} في المئة. ${res.sheikhFeedback}")
                                },
                                onSave = {
                                    val summary = buildString {
                                        appendLine("التقدير: ${res.gradeLabel} (${res.overallScore}%)")
                                        appendLine("النص المُسمّع: ${res.transcribedRecitation}")
                                        if (res.mistakes.isNotEmpty()) {
                                            appendLine("الملاحظات:")
                                            res.mistakes.forEach {
                                                appendLine("- آية ${it.ayahNumber}: الصواب (${it.expectedText}) | قرأت (${it.userSaidText})")
                                            }
                                        }
                                        appendLine("توجيه الشيخ: ${res.sheikhFeedback}")
                                    }
                                    onSaveResult("تسميع سورة ${res.surahName}", summary, res.ayahRangeLabel)
                                }
                            )
                        }
                    }
                }

                item {
                    FixedDuaFooterCard()
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        if (showSurahPicker) {
            SurahSelectorDialog(
                surahs = IslamicStaticCatalog.surahs,
                onSelect = { surah ->
                    onSelectSurah(surah.number)
                    showSurahPicker = false
                },
                onDismiss = { showSurahPicker = false }
            )
        }
    }
}

@Composable
fun VoiceQualityScreen(
    selectedSurahNumber: Int,
    ayahs: List<QuranAyah>,
    isSurahLoading: Boolean,
    isRecording: Boolean,
    recordingAmplitude: Float,
    recordingSeconds: Int,
    hasRecordedAudio: Boolean,
    voiceQualityState: AiTaskState<VoiceQualityResult>,
    onSelectSurah: (Int) -> Unit,
    onPlayReferenceAyah: (QuranAyah) -> Unit,
    onStartRecording: () -> Boolean,
    onStopRecording: () -> ByteArray?,
    onPlayRecorded: () -> Unit,
    onEvaluateVoiceQuality: (
        surahName: String,
        surahNumber: Int,
        ayahNumber: Int,
        ayahText: String,
        mode: VoiceJudgingMode,
        audioBytes: ByteArray?
    ) -> Unit,
    onSpeakText: (String) -> Unit,
    onSaveResult: (title: String, content: String, reference: String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentSurah = remember(selectedSurahNumber) {
        IslamicStaticCatalog.surahs.firstOrNull { it.number == selectedSurahNumber }
            ?: IslamicStaticCatalog.surahs.first()
    }

    var selectedAyahNumber by remember(selectedSurahNumber) { mutableIntStateOf(1) }
    var selectedMode by remember { mutableStateOf(VoiceJudgingMode.TAJWEED_AND_TARTEEL) }
    var capturedAudioBytes by remember(selectedSurahNumber, selectedAyahNumber) { mutableStateOf<ByteArray?>(null) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionMessage = null
            if (!onStartRecording()) {
                permissionMessage = "تعذّر تشغيل الميكروفون."
            }
        } else {
            permissionMessage = "يرجى السماح بإذن الميكروفون لتلاوة الآية وتقييم الصوت والجودة."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) onStopRecording()
        }
    }

    val targetAyah = remember(ayahs, selectedAyahNumber) {
        ayahs.firstOrNull { it.ayahNumber == selectedAyahNumber } ?: ayahs.firstOrNull()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_sea_horizon)

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "ستوديو الصوت والمقامات",
                subtitle = "تحكيم التجويد والترتيل والمقام الصوتي",
                accentColor = Color(0xFF7DD3FC),
                onBack = onBack,
                trailingContent = {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(22.dp))
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    MaqamAcousticWaveHero()
                }
                // 1. Choose Surah & Specific Ayah
                item {
                    RoyalCard(borderColor = RoyalGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "اختر السورة والآية للتلاوة",
                                    style = MaterialTheme.typography.labelLarge.copy(color = MutedSandText)
                                )
                                Text(
                                    text = "سورة ${currentSurah.nameAr} — آية ${targetAyah?.ayahNumber ?: selectedAyahNumber}",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = AmiriFontFamily,
                                        color = BrightGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Royal3DButton(
                                text = "اختر سورة",
                                onClick = { showSurahPicker = true },
                                modifier = Modifier.width(124.dp),
                                goldPrimary = false,
                                testTag = "voice_pick_surah_button"
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (isSurahLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(18.dp))
                                Text("جارٍ تحميل الآيات...", color = SoftChampagne, fontSize = 13.sp)
                            }
                        } else if (ayahs.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ayahs) { ayah ->
                                    val active = ayah.ayahNumber == (targetAyah?.ayahNumber ?: selectedAyahNumber)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) RoyalGold else OnyxElevated,
                                        border = BorderStroke(1.dp, if (active) BrightGold else DeepBronzeGold),
                                        modifier = Modifier.clickable { selectedAyahNumber = ayah.ayahNumber }
                                    ) {
                                        Text(
                                            text = "آية ${ayah.ayahNumber}",
                                            color = if (active) ObsidianBlack else IvoryText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }

                            if (targetAyah != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = OnyxElevated,
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "${targetAyah.text} ﴿${targetAyah.ayahNumber}﴾",
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 23.sp,
                                            lineHeight = 38.sp,
                                            color = IvoryText,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        TextButton(
                                            onClick = { onPlayReferenceAyah(targetAyah) },
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = null,
                                                tint = BrightGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("استمع أولاً للقارئ المرجعي", color = BrightGold, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Judging Mode Selector (4 choices: Tajweed / Tarteel / Both / Maqamat)
                item {
                    RoyalCard(borderColor = RoyalGold) {
                        Text(
                            text = "اختر نوع التحكيم والتقييم",
                            style = MaterialTheme.typography.titleLarge.copy(color = BrightGold)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val modePairs = VoiceJudgingMode.entries.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            modePairs.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { mode ->
                                        val isSelected = mode == selectedMode
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSelected) RoyalGold.copy(alpha = 0.22f) else OnyxElevated,
                                            border = BorderStroke(
                                                width = if (isSelected) 1.8.dp else 1.dp,
                                                color = if (isSelected) BrightGold else DeepBronzeGold
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { selectedMode = mode }
                                                .testTag("judge_mode_${mode.name.lowercase()}")
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = mode.titleAr,
                                                    color = if (isSelected) BrightGold else IvoryText,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.5.sp
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = mode.subtitleAr,
                                                    color = MutedSandText,
                                                    fontSize = 11.5.sp,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. High-Quality Audio Capture & Judge
                item {
                    RoyalCard(borderColor = if (isRecording) EmeraldBright else RoyalGold) {
                        Text(
                            text = "سجّل تلاوتك بجودة عالية",
                            style = MaterialTheme.typography.titleLarge.copy(color = BrightGold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "المعيار المختار: ${selectedMode.titleAr}",
                            style = MaterialTheme.typography.bodyMedium.copy(color = SoftChampagne, fontWeight = FontWeight.Bold)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        AudioWaveformStudioBox(
                            isRecording = isRecording,
                            amplitude = recordingAmplitude,
                            seconds = recordingSeconds,
                            hasRecorded = hasRecordedAudio && capturedAudioBytes != null
                        )

                        if (permissionMessage != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(permissionMessage.orEmpty(), color = ErrorCrimson, fontSize = 12.5.sp)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Royal3DButton(
                            text = if (isRecording) "إيقاف التلاوة وتحكيمها الآن" else "اضغط لقراءة الآية بالميكروفون",
                            icon = if (isRecording) Icons.Filled.Stop else Icons.Filled.GraphicEq,
                            goldPrimary = !isRecording,
                            enabled = targetAyah != null,
                            testTag = "voice_quality_record_button",
                            onClick = {
                                val ayah = targetAyah ?: return@Royal3DButton
                                if (isRecording) {
                                    val bytes = onStopRecording()
                                    capturedAudioBytes = bytes
                                    if (bytes != null) {
                                        onEvaluateVoiceQuality(
                                            currentSurah.nameAr,
                                            currentSurah.number,
                                            ayah.ayahNumber,
                                            ayah.text,
                                            selectedMode,
                                            bytes
                                        )
                                    }
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        permissionMessage = null
                                        if (!onStartRecording()) {
                                            permissionMessage = "تعذّر تشغيل الميكروفون."
                                        }
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (hasRecordedAudio && capturedAudioBytes != null && !isRecording && targetAyah != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Royal3DButton(
                                    text = "استمع لتسجيلي",
                                    icon = Icons.Filled.PlayArrow,
                                    goldPrimary = false,
                                    onClick = onPlayRecorded,
                                    modifier = Modifier.weight(1f),
                                    testTag = "voice_quality_play_own_button"
                                )
                                Royal3DButton(
                                    text = "إعادة التحكيم",
                                    icon = Icons.Filled.CheckCircle,
                                    goldPrimary = true,
                                    onClick = {
                                        onEvaluateVoiceQuality(
                                            currentSurah.nameAr,
                                            currentSurah.number,
                                            targetAyah.ayahNumber,
                                            targetAyah.text,
                                            selectedMode,
                                            capturedAudioBytes
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "voice_quality_rejudge_button"
                                )
                            }
                        }
                    }
                }

                // 4. Voice & Recitation Quality Result
                when (voiceQualityState) {
                    AiTaskState.Idle -> Unit
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(26.dp))
                                    Text(
                                        text = "يحلل المحكّم تلاوتك في ${selectedMode.titleAr}...",
                                        color = SoftChampagne,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        item {
                            RoyalCard(borderColor = ErrorCrimson) {
                                Text(voiceQualityState.message, color = ErrorCrimson)
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        val res = voiceQualityState.data
                        item {
                            VoiceQualityEvaluationCard(
                                result = res,
                                onSpeak = {
                                    onSpeakText("تقييم الصوت والجودة في ${res.mode.titleAr} لسورة ${res.surahName} آية ${res.ayahNumber}: الدرجة ${res.overallScore} في المئة. ${res.expertAdvice}")
                                },
                                onSave = {
                                    val summary = buildString {
                                        appendLine("التحكيم: ${res.mode.titleAr} — الدرجة: ${res.overallScore}%")
                                        appendLine("الطابع / المقام: ${res.detectedMaqamOrStyle}")
                                        if (res.strengths.isNotEmpty()) {
                                            appendLine("نقاط القوة: ${res.strengths.joinToString(" • ")}")
                                        }
                                        if (res.mistakes.isNotEmpty()) {
                                            appendLine("ملاحظات التحسين:")
                                            res.mistakes.forEach {
                                                appendLine("- ${it.locationInAyah} (${it.ruleOrAspect}): ${it.issueDescription} -> ${it.howToFix}")
                                            }
                                        }
                                        appendLine("توجيه الخبير: ${res.expertAdvice}")
                                    }
                                    onSaveResult(
                                        "الصوت والجودة — ${res.mode.titleAr}",
                                        summary,
                                        "سورة ${res.surahName} • الآية ${res.ayahNumber}"
                                    )
                                }
                            )
                        }
                    }
                }

                item {
                    FixedDuaFooterCard()
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        if (showSurahPicker) {
            SurahSelectorDialog(
                surahs = IslamicStaticCatalog.surahs,
                onSelect = { surah ->
                    onSelectSurah(surah.number)
                    showSurahPicker = false
                },
                onDismiss = { showSurahPicker = false }
            )
        }
    }
}

@Composable
private fun MaqamAcousticWaveHero() {
    val accentBlue = Color(0xFF7DD3FC)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianBlack.copy(alpha = 0.90f),
        border = BorderStroke(1.2.dp, accentBlue.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(width = 72.dp, height = 42.dp)) {
                val bars = 12
                val step = size.width / bars
                for (i in 0 until bars) {
                    val hNorm = 0.3f + 0.65f * kotlin.math.abs(sin(i * 0.72)).toFloat()
                    val bh = size.height * hNorm
                    val top = (size.height - bh) / 2f
                    drawLine(
                        brush = Brush.verticalGradient(listOf(accentBlue, BrightGold)),
                        start = Offset(i * step + step * 0.5f, top),
                        end = Offset(i * step + step * 0.5f, top + bh),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("مختبر التحكيم الصوتي والتجويد", color = BrightGold, fontWeight = FontWeight.Bold)
                Text(
                    text = "تلاوة نقية بمرجعية القراء، وتحليل دقيق للتجويد والترتيل والمقامات.",
                    color = SoftChampagne,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

@Composable
private fun AudioWaveformStudioBox(
    isRecording: Boolean,
    amplitude: Float,
    seconds: Int,
    hasRecorded: Boolean
) {
    val mins = seconds / 60
    val secs = seconds % 60
    val formattedTime = String.format(java.util.Locale.US, "%02d:%02d", mins, secs)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OnyxSurface,
        border = BorderStroke(1.dp, if (isRecording) EmeraldBright else DeepBronzeGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isRecording -> EmeraldBright
                                    hasRecorded -> RoyalGold
                                    else -> MutedSandText.copy(alpha = 0.5f)
                                }
                            )
                    )
                    Text(
                        text = when {
                            isRecording -> "جارٍ الاستماع والتسجيل..."
                            hasRecorded -> "تم تسجيل التلاوة بنجاح"
                            else -> "جاهز للتسجيل بجودة عالية (AAC 44.1kHz)"
                        },
                        color = if (isRecording) EmeraldBright else SoftChampagne,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = formattedTime,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 22) {
                    val harmonic = 0.45f + 0.55f * kotlin.math.abs(sin((i * 0.65) + seconds * 1.4)).toFloat()
                    val level = if (isRecording) (amplitude * harmonic).coerceIn(0.14f, 1f) else if (hasRecorded) (0.28f * harmonic) else 0.14f
                    val barHeight by animateDpAsState(
                        targetValue = (8 + (level * 30)).dp,
                        animationSpec = tween(durationMillis = 80),
                        label = "waveBar$i"
                    )
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.verticalGradient(
                                    if (isRecording) listOf(EmeraldBright, BrightGold)
                                    else listOf(RoyalGold, DeepBronzeGold)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun AyahStepCounter(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = OnyxElevated,
        border = BorderStroke(0.9.dp, DeepBronzeGold),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = MutedSandText, fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrement, modifier = Modifier.size(34.dp)) {
                    Text("-", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Text("$value", color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                IconButton(onClick = onIncrement, modifier = Modifier.size(34.dp)) {
                    Text("+", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun RecitationEvaluationCard(
    result: RecitationTestResult,
    userName: String,
    gender: UserGender,
    onSpeak: () -> Unit,
    onSave: () -> Unit
) {
    RoyalCard(borderColor = BrightGold) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "نتيجة التسميع — ${result.surahName}",
                    style = MaterialTheme.typography.titleLarge.copy(color = BrightGold)
                )
                Text(
                    text = "${result.gradeLabel} • ${result.ayahRangeLabel}",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SoftChampagne, fontWeight = FontWeight.Bold)
                )
            }
            Surface(
                shape = CircleShape,
                color = if (result.overallScore >= 75) EmeraldAccent else DeepBronzeGold,
                border = BorderStroke(1.5.dp, BrightGold),
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${result.overallScore}%",
                        color = IvoryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(10.dp), color = EmeraldAccent.copy(alpha = 0.35f)) {
                Text(
                    text = "مواضع صحيحة: ${result.correctCount}",
                    color = IvoryText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (result.mistakesCount == 0) EmeraldAccent.copy(alpha = 0.35f) else ErrorCrimson.copy(alpha = 0.25f)
            ) {
                Text(
                    text = "الأخطاء: ${result.mistakesCount}",
                    color = IvoryText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (result.transcribedRecitation.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = OnyxElevated,
                border = BorderStroke(0.8.dp, DeepBronzeGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("ما سمعه الشيخ منك:", color = RoyalGold, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = result.transcribedRecitation,
                        fontFamily = AmiriFontFamily,
                        fontSize = 18.sp,
                        lineHeight = 29.sp,
                        color = IvoryText
                    )
                }
            }
        }

        if (result.mistakes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text("الأخطاء والتصحيحات:", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(6.dp))
            result.mistakes.forEach { m ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OnyxSurface,
                    border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("الآية ${m.ayahNumber}", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("الصواب: ${m.expectedText}", color = EmeraldBright, fontSize = 13.sp)
                        Text("ما ذُكر: ${m.userSaidText}", color = ErrorCrimson, fontSize = 13.sp)
                        if (m.correctionNote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(m.correctionNote, color = IvoryText, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "توجيه الشيخ ${if (gender == UserGender.MALE) "للأخ" else "للأخت"} $userName:",
            color = RoyalGold,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(result.sheikhFeedback, color = IvoryText, lineHeight = 23.sp)

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Royal3DButton(
                text = "استمع للتقييم",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                goldPrimary = false,
                onClick = onSpeak,
                modifier = Modifier.weight(1f)
            )
            Royal3DButton(
                text = "حفظ النتيجة",
                icon = Icons.Filled.BookmarkAdd,
                goldPrimary = true,
                onClick = onSave,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun VoiceQualityEvaluationCard(
    result: VoiceQualityResult,
    onSpeak: () -> Unit,
    onSave: () -> Unit
) {
    RoyalCard(borderColor = BrightGold) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تقييم ${result.mode.titleAr}",
                    style = MaterialTheme.typography.titleLarge.copy(color = BrightGold)
                )
                Text(
                    text = "سورة ${result.surahName} • الآية ${result.ayahNumber}",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SoftChampagne)
                )
            }
            Surface(
                shape = CircleShape,
                color = if (result.overallScore >= 75) EmeraldAccent else DeepBronzeGold,
                border = BorderStroke(1.5.dp, BrightGold),
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${result.overallScore}%",
                        color = IvoryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = OnyxElevated,
            border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "المقام / الطابع الملاحظ: ${result.detectedMaqamOrStyle}",
                color = BrightGold,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier.padding(10.dp)
            )
        }

        if (result.strengths.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text("نقاط القوة والإتقان:", color = EmeraldBright, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(4.dp))
            result.strengths.forEach { s ->
                Text("• $s", color = IvoryText, fontSize = 13.5.sp, lineHeight = 20.sp)
            }
        }

        if (result.mistakes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text("ملاحظات التحسين والأخطاء:", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(6.dp))
            result.mistakes.forEach { m ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OnyxSurface,
                    border = BorderStroke(1.dp, DeepBronzeGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${m.locationInAyah} — ${m.ruleOrAspect}", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text("الملاحظة: ${m.issueDescription}", color = ErrorCrimson, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("التصحيح العملي: ${m.howToFix}", color = EmeraldBright, fontSize = 13.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("نصيحة الخبير:", color = RoyalGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(result.expertAdvice, color = IvoryText, lineHeight = 23.sp)

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Royal3DButton(
                text = "سماع التقييم",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                goldPrimary = false,
                onClick = onSpeak,
                modifier = Modifier.weight(1f)
            )
            Royal3DButton(
                text = "حفظ التقييم",
                icon = Icons.Filled.BookmarkAdd,
                goldPrimary = true,
                onClick = onSave,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SurahSelectorDialog(
    surahs: List<SurahMeta>,
    onSelect: (SurahMeta) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, surahs) {
        if (query.isBlank()) surahs
        else surahs.filter { it.nameAr.contains(query.trim()) || it.number.toString() == query.trim() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalCharcoal,
        title = {
            Text("اختر السورة الكريمة", color = BrightGold, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث باسم السورة أو رقمها...", color = MutedSandText) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalGold) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = DeepBronzeGold,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(filtered, key = { it.number }) { surah ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OnyxElevated,
                            border = BorderStroke(0.7.dp, DeepBronzeGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { onSelect(surah) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${surah.number}. سورة ${surah.nameAr}",
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${surah.ayahCount} آية",
                                    color = MutedSandText,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", color = RoyalGold)
            }
        }
    )
}
