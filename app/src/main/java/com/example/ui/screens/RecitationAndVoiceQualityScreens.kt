package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.NetworkStatus
import com.example.data.IslamicStaticCatalog
import com.example.data.SoundEngine
import com.example.model.AiDeliveryMode
import com.example.model.QuranAyah
import com.example.model.RecitationTestResult
import com.example.model.SurahMeta
import com.example.model.UserGender
import com.example.model.VoiceJudgingMode
import com.example.model.VoiceQualityResult
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.ui.theme.WarmGoldPanel
import com.example.viewmodel.AiTaskState
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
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
    soundEngine: SoundEngine? = null,
    networkStatus: NetworkStatus? = null,
    onRetryNetworkCheck: (() -> Unit)? = null,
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
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val currentSurah = remember(selectedSurahNumber) {
        IslamicStaticCatalog.surahs.firstOrNull { it.number == selectedSurahNumber }
            ?: IslamicStaticCatalog.surahs.first()
    }

    var aiMode by remember { mutableStateOf(AiDeliveryMode.READ) }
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

    val latestIsRecording by rememberUpdatedState(isRecording)
    val latestOnStopRecording by rememberUpdatedState(onStopRecording)
    DisposableEffect(Unit) {
        onDispose {
            if (latestIsRecording) latestOnStopRecording()
            soundEngine?.stopSpeaking()
        }
    }

    val safeEnd = endAyah.coerceIn(startAyah, ayahs.size.coerceAtLeast(1))
    val targetAyahs = remember(ayahs, startAyah, safeEnd) {
        ayahs.filter { it.ayahNumber in startAyah..safeEnd }
    }
    val rangeLabel = "من الآية $startAyah إلى الآية $safeEnd"

    val activeStage = when {
        recitationState is AiTaskState.Success -> 5
        recitationState is AiTaskState.Loading -> 4
        hasRecordedAudio && capturedAudioBytes != null -> 3
        isRecording -> 3
        ayahs.isNotEmpty() -> 2
        else -> 1
    }

    fun triggerRecordToggle() {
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
                if (!onStartRecording()) {
                    permissionMessage = "تعذّر تشغيل الميكروفون."
                }
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop(
            overlayImageRes = R.drawable.img_bg_mushaf_sanctuary,
            overlayAlpha = 0.16f
        )

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "التسميع",
                subtitle = "سمّع للشيخ غيباً مع التحقق الدقيق كلمة بكلمة",
                accentColor = BrightGold,
                onBack = {
                    soundEngine?.stopSpeaking()
                    onBack()
                },
                trailingContent = {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Center Ornate Cream Parchment Frame with Gold Mic Emblem (matching c6efe101.jpeg)
                item {
                    OrnateParchmentCard(
                        backgroundColor = CreamParchment,
                        borderColor = RoyalGold,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        // Top Microphone Emblem flanked by golden divider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(Brush.horizontalGradient(listOf(Color.Transparent, DeepBronzeGold)))
                            )
                            Surface(
                                shape = CircleShape,
                                color = WarmGoldPanel,
                                border = BorderStroke(1.3.dp, DeepBronzeGold),
                                modifier = Modifier
                                    .padding(horizontal = 10.dp)
                                    .size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = "حلقة التسميع",
                                        tint = EmeraldDarkText,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(Brush.horizontalGradient(listOf(DeepBronzeGold, Color.Transparent)))
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "سورة ${currentSurah.nameAr} • ${currentSurah.ayahCount} آية",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = AmiriFontFamily,
                                color = EmeraldDarkText,
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "نطاق التسميع: $rangeLabel",
                            color = DeepBronzeGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (isSurahLoading) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(color = EmeraldAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جارٍ تحميل آيات السورة...", color = EmeraldDarkText, fontSize = 13.sp)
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

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (hideQuranText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = null,
                                        tint = EmeraldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "وضع الحفظ (إخفاء الآيات)",
                                        color = EmeraldDarkText,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                                Switch(
                                    checked = hideQuranText,
                                    onCheckedChange = { hideQuranText = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = CreamParchment,
                                        checkedTrackColor = EmeraldAccent
                                    )
                                )
                            }

                            if (!hideQuranText || showFirstWordHint) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.72f),
                                    border = BorderStroke(0.9.dp, RoyalGold),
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
                                                color = EmeraldDarkText
                                            )
                                        }
                                    }
                                }
                            } else {
                                TextButton(
                                    onClick = { showFirstWordHint = true },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text("إظهار تلميح بأول كل آية", color = EmeraldAccent, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Live Microphone Studio Waveform inside Parchment
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldVelvet,
                            border = BorderStroke(1.1.dp, if (isRecording) EmeraldBright else RoyalGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AudioWaveformStudioBox(
                                isRecording = isRecording,
                                amplitude = recordingAmplitude,
                                seconds = recordingSeconds,
                                hasRecorded = hasRecordedAudio && capturedAudioBytes != null
                            )
                        }

                        if (permissionMessage != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(permissionMessage.orEmpty(), color = ErrorCrimson, fontSize = 12.5.sp)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = typedFallback,
                            onValueChange = { typedFallback = it },
                            label = { Text("أو اكتب ما تحفظه نصياً (اختياري)", color = EmeraldDarkText.copy(alpha = 0.7f)) },
                            placeholder = { Text("اكتب الآيات هنا لتصحيحها بالرسم العثماني...", color = EmeraldDarkText.copy(alpha = 0.45f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldAccent,
                                unfocusedBorderColor = DeepBronzeGold.copy(alpha = 0.65f),
                                focusedTextColor = EmeraldDarkText,
                                unfocusedTextColor = EmeraldDarkText,
                                focusedContainerColor = Color.White.copy(alpha = 0.72f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.60f)
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                    }
                }

                // 2. Five Circular Progress Dots (matching c6efe101.jpeg)
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val stages = listOf("السورة", "الآيات", "التلاوة", "المراجعة", "النتيجة")
                            stages.forEachIndexed { idx, _ ->
                                val reached = (idx + 1) <= activeStage
                                Surface(
                                    shape = CircleShape,
                                    color = if (reached) BrightGold else CreamParchment,
                                    border = BorderStroke(1.5.dp, DeepBronzeGold),
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (reached) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(EmeraldDeep)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = when (activeStage) {
                                5 -> "الخطوة ٥ من ٥: تم تقييم حفظك بالكامل"
                                4 -> "الخطوة ٤ من ٥: الشيخ يراجع تسميعك الآن"
                                3 -> if (isRecording) "الخطوة ٣ من ٥: جارٍ تسجيل تلاوتك" else "الخطوة ٣ من ٥: تسجيل التلاوة جاهز"
                                else -> "الخطوة ٢ من ٥: حدد نطاق الآيات وابدأ التسميع"
                            },
                            color = SoftChampagne,
                            fontSize = 11.5.sp
                        )
                    }
                }

                // 3. AI Response Delivery Toggle + Primary Record Button
                if (soundEngine != null) {
                    item {
                        AiDeliveryModeSelector(
                            selectedMode = aiMode,
                            onSelectMode = { aiMode = it }
                        )
                    }
                }
                item {
                    Royal3DButton(
                        text = if (isRecording) "إيقاف التسميع ومراجعته الآن" else "ابدأ التسميع للشيخ بالميكروفون",
                        icon = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        goldPrimary = true,
                        testTag = "recitation_record_button",
                        onClick = { triggerRecordToggle() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 4. Dual Cream Gold-Bordered Pill Buttons (matching c6efe101.jpeg)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ParchmentPillActionButton(
                            text = "تغيير السورة",
                            icon = Icons.Filled.MenuBook,
                            testTag = "recitation_pick_surah_button",
                            onClick = { showSurahPicker = true },
                            modifier = Modifier.weight(1f)
                        )
                        if (hasRecordedAudio && capturedAudioBytes != null && !isRecording) {
                            ParchmentPillActionButton(
                                text = "استمع لتسجيلي",
                                icon = Icons.Filled.PlayArrow,
                                testTag = "recitation_play_own_button",
                                onClick = onPlayRecorded,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            ParchmentPillActionButton(
                                text = "تصحيح النص",
                                icon = Icons.Filled.CheckCircle,
                                testTag = "recitation_submit_text_button",
                                enabled = typedFallback.isNotBlank() && !isRecording && targetAyahs.isNotEmpty(),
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
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 5. Bottom Circular Glowing Gold Orb Mic/Re-check Button (matching c6efe101.jpeg)
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = {
                                if (hasRecordedAudio && capturedAudioBytes != null && !isRecording && targetAyahs.isNotEmpty()) {
                                    val expected = targetAyahs.joinToString("\n") { "(${it.ayahNumber}) ${it.text}" }
                                    onEvaluateRecitation(
                                        currentSurah.nameAr,
                                        currentSurah.number,
                                        rangeLabel,
                                        expected,
                                        capturedAudioBytes,
                                        typedFallback.ifBlank { null }
                                    )
                                } else {
                                    triggerRecordToggle()
                                }
                            },
                            modifier = Modifier
                                .size(62.dp)
                                .shadow(10.dp, CircleShape)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(listOf(GoldHighlight, BrightGold, DeepBronzeGold))
                                )
                                .border(1.8.dp, GoldHighlight, CircleShape)
                                .testTag("recitation_recheck_button")
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = "بدء أو إعادة التسميع",
                                tint = EmeraldDarkText,
                                modifier = Modifier.size(28.dp)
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

                // 6. Sheikh Evaluation Result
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
                            RoyalCard(borderColor = ErrorCrimson.copy(alpha = 0.85f)) {
                                Text("تنبيه حول التسميع الذكي", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(recitationState.message, color = SoftChampagne, fontSize = 13.sp, lineHeight = 20.sp)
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
                                aiMode = aiMode,
                                soundEngine = soundEngine,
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
                    Spacer(modifier = Modifier.height(10.dp))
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
private fun ParchmentPillActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (enabled) CreamParchment else CreamParchment.copy(alpha = 0.55f),
        border = BorderStroke(1.4.dp, RoyalGold),
        shadowElevation = 6.dp,
        modifier = modifier
            .height(48.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = EmeraldDarkText, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                color = EmeraldDarkText,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    soundEngine: SoundEngine? = null,
    gender: UserGender = UserGender.MALE,
    voiceCoachState: AiTaskState<String> = AiTaskState.Idle,
    networkStatus: NetworkStatus? = null,
    onRetryNetworkCheck: (() -> Unit)? = null,
    onAskVoiceCoach: (question: String, surahName: String, ayahNumber: Int, lastFeedback: String) -> Unit = { _, _, _, _ -> },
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
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val currentSurah = remember(selectedSurahNumber) {
        IslamicStaticCatalog.surahs.firstOrNull { it.number == selectedSurahNumber }
            ?: IslamicStaticCatalog.surahs.first()
    }

    var aiMode by remember { mutableStateOf(AiDeliveryMode.READ) }
    var selectedAyahNumber by remember(selectedSurahNumber) { mutableIntStateOf(1) }
    var selectedMode by remember { mutableStateOf(VoiceJudgingMode.TAJWEED_AND_TARTEEL) }
    var capturedAudioBytes by remember(selectedSurahNumber, selectedAyahNumber) { mutableStateOf<ByteArray?>(null) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }
    var activeSweetTrackId by remember { mutableStateOf<String?>(null) }
    var voiceCoachInput by remember { mutableStateOf("") }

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

    val latestIsRecording by rememberUpdatedState(isRecording)
    val latestOnStopRecording by rememberUpdatedState(onStopRecording)
    DisposableEffect(Unit) {
        onDispose {
            if (latestIsRecording) latestOnStopRecording()
            soundEngine?.stopSpeaking()
        }
    }

    val targetAyah = remember(ayahs, selectedAyahNumber) {
        ayahs.firstOrNull { it.ayahNumber == selectedAyahNumber } ?: ayahs.firstOrNull()
    }

    fun triggerMicOrJudge() {
        val ayah = targetAyah ?: return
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
    }

    val activeResultScore = (voiceQualityState as? AiTaskState.Success)?.data?.overallScore

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop(
            overlayImageRes = R.drawable.img_nature_sea_horizon,
            overlayAlpha = 0.20f,
            showSunbeams = true
        )

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "الصوت العذب",
                subtitle = "استماع هادئ ومطمئن • تحكيم التجويد والترتيل والمقامات",
                accentColor = BrightGold,
                onBack = {
                    soundEngine?.stopSpeaking()
                    onBack()
                },
                trailingContent = {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Emerald-Gold Acoustic Studio Player Card with Golden Laurel Medallion + Glowing Wave (matching 34774011.jpeg)
                item {
                    LaurelStudioPlayerCard(
                        surahName = currentSurah.nameAr,
                        ayahNumber = targetAyah?.ayahNumber ?: selectedAyahNumber,
                        modeTitle = selectedMode.titleAr,
                        isRecording = isRecording,
                        amplitude = recordingAmplitude,
                        seconds = recordingSeconds,
                        hasRecorded = hasRecordedAudio && capturedAudioBytes != null,
                        scorePercent = activeResultScore,
                        onPlayReference = { targetAyah?.let(onPlayReferenceAyah) },
                        onToggleRecord = { triggerMicOrJudge() },
                        onPlayOwn = {
                            if (hasRecordedAudio && capturedAudioBytes != null) onPlayRecorded()
                            else targetAyah?.let(onPlayReferenceAyah)
                        }
                    )
                    if (permissionMessage != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(permissionMessage.orEmpty(), color = ErrorCrimson, fontSize = 12.5.sp)
                    }
                }

                // 2. Surah & Specific Ayah Selector Card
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
                                    style = MaterialTheme.typography.headlineSmall.copy(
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
                                        color = if (active) RoyalGold else EmeraldCardElevated,
                                        border = BorderStroke(1.dp, if (active) BrightGold else DeepBronzeGold),
                                        modifier = Modifier.clickable { selectedAyahNumber = ayah.ayahNumber }
                                    ) {
                                        Text(
                                            text = "آية ${ayah.ayahNumber}",
                                            color = if (active) EmeraldDarkText else IvoryText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }

                            if (targetAyah != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OrnateParchmentCard(
                                    backgroundColor = CreamParchment,
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Text(
                                        text = "${targetAyah.text} ﴿${targetAyah.ayahNumber}﴾",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 22.sp,
                                        lineHeight = 36.sp,
                                        color = EmeraldDarkText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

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

                // 3. Judging Mode Selector (4 choices: Tajweed / Tarteel / Both / Maqamat)
                item {
                    RoyalCard(borderColor = RoyalGold) {
                        Text(
                            text = "اختر نوع التحكيم والتقييم",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold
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
                                            color = if (isSelected) RoyalGold.copy(alpha = 0.25f) else EmeraldSurface,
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
                        if (soundEngine != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AiDeliveryModeSelector(
                                selectedMode = aiMode,
                                onSelectMode = { aiMode = it }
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

                // 4. AI Voice & Recitation Quality Result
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
                            RoyalCard(borderColor = ErrorCrimson.copy(alpha = 0.85f)) {
                                Text("تنبيه حول التحكيم السحابي", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(voiceQualityState.message, color = SoftChampagne, fontSize = 13.sp, lineHeight = 20.sp)
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        val res = voiceQualityState.data
                        item {
                            VoiceQualityEvaluationCard(
                                result = res,
                                aiMode = aiMode,
                                soundEngine = soundEngine,
                                gender = gender,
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

                // 5. Contextual Tajweed & Maqamat AI Coach
                item {
                    val lastFeedback = (voiceQualityState as? AiTaskState.Success)?.data?.expertAdvice.orEmpty()
                    val ayahNum = targetAyah?.ayahNumber ?: selectedAyahNumber
                    RoyalCard(borderColor = RoyalGold, containerColor = EmeraldCardElevated.copy(alpha = 0.94f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = BrightGold, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "اسأل معلم التجويد والمقامات",
                                color = BrightGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "اسأل عن مخارج الحروف، الغنة والمدود، أو المقام المناسب لسورة ${currentSurah.nameAr}:",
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
                                "إزاي أضبط الغنة والمد؟",
                                "أين أقف وأبدأ في الآية؟",
                                "إزاي أحافظ على نفسي في التلاوة؟",
                                "إيه المقام المناسب للآية دي؟"
                            ).forEach { chip ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = EmeraldDeep,
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.78f)),
                                    modifier = Modifier.clickable {
                                        voiceCoachInput = chip
                                        onAskVoiceCoach(chip, currentSurah.nameAr, ayahNum, lastFeedback)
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
                            value = voiceCoachInput,
                            onValueChange = { voiceCoachInput = it },
                            placeholder = { Text("اكتب سؤالك في التجويد أو تحسين الصوت...", color = MutedSandText) },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_coach_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrightGold,
                                unfocusedBorderColor = DeepBronzeGold,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        when (voiceCoachState) {
                            AiTaskState.Loading -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("جارٍ إعداد نصيحة التجويد والأداء...", color = BrightGold, fontWeight = FontWeight.Bold)
                                }
                            }
                            else -> {
                                Royal3DButton(
                                    text = "اسأل معلم التجويد",
                                    icon = Icons.Filled.RecordVoiceOver,
                                    goldPrimary = false,
                                    testTag = "voice_coach_send",
                                    onClick = {
                                        val q = voiceCoachInput.trim().ifEmpty { "كيف أحسّن مخارج الحروف والمدود في هذه الآية؟" }
                                        onAskVoiceCoach(q, currentSurah.nameAr, ayahNum, lastFeedback)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (voiceCoachState is AiTaskState.Error) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(voiceCoachState.message, color = SoftChampagne, fontSize = 12.5.sp, lineHeight = 20.sp)
                        } else if (voiceCoachState is AiTaskState.Success) {
                            Spacer(modifier = Modifier.height(10.dp))
                            if (soundEngine != null) {
                                AiAdaptiveResponseView(
                                    responseKey = "voice_coach_${voiceCoachState.data.hashCode()}",
                                    fullText = voiceCoachState.data,
                                    mode = aiMode,
                                    soundEngine = soundEngine,
                                    gender = gender
                                )
                            } else {
                                StructuredArabicReadingView(fullText = voiceCoachState.data)
                            }
                        }
                    }
                }

                // 6. "المقاطع" — 4 Gold-Bordered Emerald Capsule Waveform Track Cards (matching 34774011.jpeg)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "المقاطع والتلاوات المختارة",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = AmiriFontFamily,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        IslamicStaticCatalog.sweetVoiceTracks.forEachIndexed { idx, track ->
                            val isActiveTrack = activeSweetTrackId == track.id
                            SweetVoiceTrackCapsule(
                                title = track.titleAr,
                                reciterAndMaqam = "${track.reciterName} • ${track.maqamAr}",
                                duration = track.durationLabel,
                                seedOffset = idx,
                                isActive = isActiveTrack,
                                onPlay = {
                                    activeSweetTrackId = track.id
                                    onSelectSurah(track.surahNumber)
                                    selectedAyahNumber = track.ayahNumber
                                    val matched = IslamicStaticCatalog.bundledSurahAyahs[track.surahNumber]
                                        ?.firstOrNull { it.ayahNumber == track.ayahNumber }
                                        ?: IslamicStaticCatalog.surahs.firstOrNull { it.number == track.surahNumber }?.let { meta ->
                                            QuranAyah(meta.number, meta.nameAr, track.ayahNumber, track.titleAr, meta.startPage)
                                        }
                                    if (matched != null) onPlayReferenceAyah(matched)
                                }
                            )
                        }
                    }
                }

                item {
                    FixedDuaFooterCard()
                    Spacer(modifier = Modifier.height(10.dp))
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
private fun LaurelStudioPlayerCard(
    surahName: String,
    ayahNumber: Int,
    modeTitle: String,
    isRecording: Boolean,
    amplitude: Float,
    seconds: Int,
    hasRecorded: Boolean,
    scorePercent: Int?,
    onPlayReference: () -> Unit,
    onToggleRecord: () -> Unit,
    onPlayOwn: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "voiceWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    val mins = seconds / 60
    val secs = seconds % 60
    val timeText = String.format(Locale.US, "%02d:%02d", mins, secs)

    RoyalCard(borderColor = BrightGold, contentPadding = PaddingValues(16.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Golden Laurel Wreath Medallion
            Box(
                modifier = Modifier.size(152.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val ringR = size.minDimension * 0.36f
                    // Outer glowing gold ring
                    drawCircle(
                        brush = Brush.sweepGradient(listOf(BrightGold, DeepBronzeGold, GoldHighlight, BrightGold)),
                        radius = ringR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.6.dp.toPx())
                    )
                    // Inner dashed circle
                    drawCircle(
                        color = RoyalGold.copy(alpha = 0.55f),
                        radius = ringR - 7.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    // Laurel wreath leaf accents left & right
                    for (side in listOf(-1f, 1f)) {
                        for (k in 0..7) {
                            val angleDeg = 110f + k * 14f
                            val rad = Math.toRadians(angleDeg.toDouble())
                            val bx = cx + side * ((ringR + 9.dp.toPx()) * sin(rad)).toFloat()
                            val by = cy - ((ringR + 9.dp.toPx()) * cos(rad)).toFloat()
                            drawOval(
                                color = BrightGold.copy(alpha = 0.85f),
                                topLeft = Offset(bx - 4.dp.toPx(), by - 2.5.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(8.dp.toPx(), 5.dp.toPx())
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (scorePercent != null) "$scorePercent%" else "سورة $surahName",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = AmiriFontFamily,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (scorePercent != null) 28.sp else 18.sp
                        )
                    )
                    Text(
                        text = if (scorePercent != null) "سورة $surahName ($ayahNumber)" else "الآية $ayahNumber • $modeTitle",
                        color = SoftChampagne,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Glowing Smooth Golden Sine Wave Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                val midY = size.height / 2f
                val activeAmp = if (isRecording) (0.35f + amplitude * 0.65f) else if (hasRecorded) 0.42f else 0.28f
                listOf(1f to 0f, 0.65f to 1.2f, 0.42f to 2.4f).forEachIndexed { idx, (scale, shift) ->
                    val path = Path()
                    val steps = 48
                    for (s in 0..steps) {
                        val t = s.toFloat() / steps.toFloat()
                        val x = t * size.width
                        val envelope = sin(t * PI).toFloat()
                        val y = midY + sin((t * 4.5 * PI) + wavePhase + shift).toFloat() *
                            (size.height * 0.38f * activeAmp * scale * envelope)
                        if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                if (idx == 0) GoldHighlight else BrightGold.copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        ),
                        style = Stroke(width = if (idx == 0) 2.5.dp.toPx() else 1.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Progress Track + Time Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(EmeraldSurface)
                ) {
                    val fillFraction = if (isRecording) ((seconds % 30) / 30f).coerceIn(0.12f, 1f) else if (hasRecorded) 1f else 0.25f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFraction)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(DeepBronzeGold, BrightGold, GoldHighlight)))
                    )
                }
                Text(
                    text = timeText,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
            }

            // 3 Golden Circular Transport Controls (matching 34774011.jpeg)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Listen to reference Qari
                IconButton(
                    onClick = onPlayReference,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EmeraldCardElevated)
                        .border(1.2.dp, RoyalGold, CircleShape)
                ) {
                    Icon(Icons.Filled.FastRewind, contentDescription = "سماع القارئ المرجعي", tint = BrightGold)
                }

                // Center Large Glowing Gold Orb (Record / Stop & Evaluate)
                IconButton(
                    onClick = onToggleRecord,
                    modifier = Modifier
                        .size(64.dp)
                        .shadow(10.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(GoldHighlight, BrightGold, DeepBronzeGold)))
                        .border(1.8.dp, GoldHighlight, CircleShape)
                        .testTag("voice_quality_record_button")
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (isRecording) "إيقاف التلاوة وتحكيمها" else "بدء تسجيل التلاوة",
                        tint = EmeraldDarkText,
                        modifier = Modifier.size(30.dp)
                    )
                }

                // Replay own recording
                IconButton(
                    onClick = onPlayOwn,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EmeraldCardElevated)
                        .border(1.2.dp, RoyalGold, CircleShape)
                ) {
                    Icon(Icons.Filled.FastForward, contentDescription = "إعادة تشغيل التلاوة", tint = BrightGold)
                }
            }

            Text(
                text = when {
                    isRecording -> "جارٍ الاستماع والتحليل الصوتي... اضغط زر الإيقاف لتحكيم $modeTitle"
                    hasRecorded -> "تم التقاط صوتك بنقاء AAC 44.1kHz — جاهز لإعادة التحكيم أو الاستماع"
                    else -> "استمع أولاً للقارئ (◀◀) ثم اضغط زر الميكروفون لقراءة الآية وتحكيمها"
                },
                color = SoftChampagne,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SweetVoiceTrackCapsule(
    title: String,
    reciterAndMaqam: String,
    duration: String,
    seedOffset: Int,
    isActive: Boolean,
    onPlay: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isActive) EmeraldCardElevated else EmeraldVelvet.copy(alpha = 0.94f),
        border = BorderStroke(if (isActive) 1.6.dp else 1.2.dp, if (isActive) BrightGold else RoyalGold.copy(alpha = 0.8f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isActive) BrightGold else EmeraldDeep,
                border = BorderStroke(1.2.dp, BrightGold),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "تشغيل $title",
                        tint = if (isActive) EmeraldDarkText else BrightGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = reciterAndMaqam,
                    color = SoftChampagne,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Crisp Golden Audio Waveform Bars
            Canvas(modifier = Modifier.size(width = 74.dp, height = 26.dp)) {
                val count = 18
                val step = size.width / count
                for (i in 0 until count) {
                    val norm = 0.25f + 0.72f * abs(sin((i * 0.65) + seedOffset * 1.1)).toFloat()
                    val h = size.height * norm
                    val top = (size.height - h) / 2f
                    drawLine(
                        color = if (isActive) BrightGold else RoyalGold.copy(alpha = 0.8f),
                        start = Offset(i * step + step * 0.5f, top),
                        end = Offset(i * step + step * 0.5f, top + h),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Text(
                text = duration,
                color = BrightGold,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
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
    val formattedTime = String.format(Locale.US, "%02d:%02d", mins, secs)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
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
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = formattedTime,
                color = BrightGold,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until 20) {
                val harmonic = 0.45f + 0.55f * abs(sin((i * 0.65) + seconds * 1.4)).toFloat()
                val level = if (isRecording) (amplitude * harmonic).coerceIn(0.16f, 1f) else if (hasRecorded) (0.34f * harmonic) else 0.16f
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height((8 + (level * 22)).dp)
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
        color = EmeraldVelvet,
        border = BorderStroke(1.dp, RoyalGold),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = SoftChampagne, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrement, modifier = Modifier.size(48.dp)) {
                    Text("-", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Text("$value", color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                IconButton(onClick = onIncrement, modifier = Modifier.size(48.dp)) {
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
    aiMode: AiDeliveryMode = AiDeliveryMode.READ,
    soundEngine: SoundEngine? = null,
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
            Surface(shape = RoundedCornerShape(10.dp), color = EmeraldAccent.copy(alpha = 0.55f)) {
                Text(
                    text = "مواضع صحيحة: ${result.correctCount}",
                    color = IvoryText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (result.mistakesCount == 0) EmeraldAccent.copy(alpha = 0.55f) else ErrorCrimson.copy(alpha = 0.25f)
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
                color = EmeraldCardElevated,
                border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("ما سمعه الشيخ منك:", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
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
                    color = EmeraldSurface,
                    border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.7f)),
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
            color = BrightGold,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (soundEngine != null) {
            AiAdaptiveResponseView(
                responseKey = "rec_${result.surahName}_${result.overallScore}_${result.sheikhFeedback.hashCode()}",
                fullText = "نتيجة التسميع في سورة ${result.surahName}: التقدير ${result.gradeLabel} بنسبة ${result.overallScore} في المئة. ${result.sheikhFeedback}",
                mode = aiMode,
                soundEngine = soundEngine,
                gender = gender
            )
        } else {
            Text(result.sheikhFeedback, color = IvoryText, lineHeight = 23.sp)
        }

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
    aiMode: AiDeliveryMode = AiDeliveryMode.READ,
    soundEngine: SoundEngine? = null,
    gender: UserGender = UserGender.MALE,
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
            color = EmeraldCardElevated,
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
                    color = EmeraldSurface,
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
        Text("نصيحة الخبير:", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(4.dp))
        if (soundEngine != null) {
            AiAdaptiveResponseView(
                responseKey = "vq_${result.surahName}_${result.ayahNumber}_${result.overallScore}_${result.expertAdvice.hashCode()}",
                fullText = "تقييم الصوت والجودة في ${result.mode.titleAr}: الدرجة ${result.overallScore} في المئة. ${result.expertAdvice}",
                mode = aiMode,
                soundEngine = soundEngine,
                gender = gender
            )
        } else {
            Text(result.expertAdvice, color = IvoryText, lineHeight = 23.sp)
        }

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
        containerColor = EmeraldDeep,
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
                            color = EmeraldVelvet,
                            border = BorderStroke(0.8.dp, DeepBronzeGold),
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
