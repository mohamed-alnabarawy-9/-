package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DailySchedule
import com.example.model.DuaRecommendationResult
import com.example.model.DuaTimingGuidance
import com.example.model.PrayerTimeEntry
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DUA_SACRED_ACCENT = Color(0xFF8ECAE6)

private val QUICK_DUA_NEEDS = listOf(
    "تفريج همّ وكرب",
    "سعة الرزق والبركة",
    "شفاء وعافية لي ولأهلي",
    "توفيق وتيسير في أموري",
    "طمأنينة القلب والثبات"
)

@Composable
fun DuaScreen(
    duaResultState: AiTaskState<DuaRecommendationResult>,
    duaTimingState: AiTaskState<DuaTimingGuidance>,
    onFindDuas: (String) -> Unit,
    onRequestPreferredTimings: () -> Unit,
    onSpeakDua: (String) -> Unit,
    onSaveDua: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var needInput by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        // Serene starry night desert sky for contemplative Munajat
        NatureBackdrop(drawableRes = R.drawable.img_bg_dua_night)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            DistinctSectionTopBar(
                title = "محراب الدعاء والمناجاة",
                subtitle = "«ادْعُونِي أَسْتَجِبْ لَكُمْ»",
                accentColor = DUA_SACRED_ACCENT,
                onBack = onBack,
                trailingContent = {
                    Icon(
                        imageVector = Icons.Filled.NightsStay,
                        contentDescription = null,
                        tint = DUA_SACRED_ACCENT,
                        modifier = Modifier.size(22.dp)
                    )
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Raised Hands Supplication Atmospheric Sanctuary Hero
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    RaisedHandsDuaHero()
                }

                // Supplication Need Input & Quick Presets
                item {
                    RoyalCard(
                        borderColor = DUA_SACRED_ACCENT.copy(alpha = 0.7f),
                        containerColor = Color(0xFF0A101D).copy(alpha = 0.92f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VolunteerActivism, contentDescription = null, tint = BrightGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ارفع حاجتك وناجِ ربك بالدعاء المأثور",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(QUICK_DUA_NEEDS) { preset ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF142038),
                                    border = BorderStroke(1.dp, DUA_SACRED_ACCENT.copy(alpha = 0.65f)),
                                    modifier = Modifier.clickable {
                                        needInput = preset
                                        onFindDuas(preset)
                                    }
                                ) {
                                    Text(
                                        text = preset,
                                        color = SoftChampagne,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = needInput,
                            onValueChange = { needInput = it },
                            label = { Text("اكتب حاجتك أو ما في قلبك...") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dua_need_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DUA_SACRED_ACCENT,
                                unfocusedBorderColor = DeepBronzeGold,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Royal3DButton(
                            text = "ترشيح الأدعية المأثورة لحاجتي",
                            icon = Icons.Filled.VolunteerActivism,
                            testTag = "dua_submit_button",
                            onClick = { onFindDuas(needInput) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                when (duaResultState) {
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard(
                                borderColor = DUA_SACRED_ACCENT,
                                containerColor = Color(0xFF0A101D).copy(alpha = 0.92f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = DUA_SACRED_ACCENT, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("جارٍ اختيار الأدعية المأثورة لحاجتك...", color = SoftChampagne)
                                }
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        item {
                            RoyalCard(borderColor = ErrorCrimson) {
                                Text(duaResultState.message, color = ErrorCrimson)
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        val result = duaResultState.data
                        item {
                            RoyalCard(
                                borderColor = DUA_SACRED_ACCENT.copy(alpha = 0.7f),
                                containerColor = Color(0xFF0D1526).copy(alpha = 0.92f)
                            ) {
                                Text(result.situationSummary, color = SoftChampagne, lineHeight = 23.sp)
                            }
                        }
                        items(result.duas) { dua ->
                            // Reverent Mihrab Scroll Card for each Recommended Dua
                            RoyalCard(
                                borderColor = BrightGold,
                                containerColor = Color(0xFF0B1222).copy(alpha = 0.94f)
                            ) {
                                AtmosphericCornerAccent(accentColor = DUA_SACRED_ACCENT)
                                Text(dua.title, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF131D33),
                                    border = BorderStroke(1.dp, DUA_SACRED_ACCENT.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = dua.arabicText,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 21.sp,
                                        lineHeight = 35.sp,
                                        color = IvoryText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("المصدر: ${dua.source}", color = DUA_SACRED_ACCENT, fontSize = 12.sp)
                                Text("الفضل: ${dua.virtue}", color = EmeraldBright, fontSize = 13.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Royal3DButton(
                                        text = "سماع الدعاء",
                                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                                        goldPrimary = false,
                                        onClick = { onSpeakDua(dua.arabicText) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Royal3DButton(
                                        text = "حفظ الدعاء",
                                        icon = Icons.Filled.BookmarkAdd,
                                        goldPrimary = true,
                                        onClick = { onSaveDua(dua.title, "${dua.arabicText}\n\n${dua.virtue}", dua.source) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Preferred Response Times Sanctuary Card
                        item {
                            RoyalCard(
                                borderColor = DUA_SACRED_ACCENT,
                                containerColor = Color(0xFF0A101D).copy(alpha = 0.94f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.AccessTime, contentDescription = null, tint = DUA_SACRED_ACCENT)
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
                                        text = "نعم، وضّح لي أوقات الإجابة المستحبة",
                                        icon = Icons.Filled.Schedule,
                                        goldPrimary = true,
                                        testTag = "dua_timing_confirm_button",
                                        onClick = onRequestPreferredTimings,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (duaTimingState is AiTaskState.Error) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(duaTimingState.message, color = ErrorCrimson, fontSize = 12.sp)
                                    }
                                } else if (duaTimingState is AiTaskState.Loading) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(color = DUA_SACRED_ACCENT, modifier = Modifier.size(22.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("جارٍ بيان الأوقات المستحبة لهذا الدعاء...", color = SoftChampagne)
                                    }
                                } else if (duaTimingState is AiTaskState.Success) {
                                    val timing = duaTimingState.data
                                    Text("أوقات وأحوال استجابة الدعاء:", color = DUA_SACRED_ACCENT, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    timing.bestTimes.forEach { t ->
                                        Text("• $t", color = IvoryText, lineHeight = 22.sp)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("آداب المناجاة: ${timing.etiquette}", color = SoftChampagne, lineHeight = 21.sp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(timing.encouragement, color = EmeraldBright, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    AiTaskState.Idle -> {}
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

/**
 * Custom Canvas artwork illustrating open hands raised in humble supplication
 * with ascending golden light rays and calm twilight serenity.
 */
@Composable
private fun RaisedHandsDuaHero() {
    val transition = rememberInfiniteTransition(label = "duaGlow")
    val rayPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "rayPulse"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0A1120).copy(alpha = 0.90f),
        border = BorderStroke(1.3.dp, DUA_SACRED_ACCENT.copy(alpha = 0.75f)),
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height * 0.56f

                    // Ascending golden halo behind the raised hands
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                BrightGold.copy(alpha = 0.34f + 0.08f * sin(rayPulse)),
                                DUA_SACRED_ACCENT.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy - 16f),
                            radius = size.height * 0.65f
                        ),
                        center = Offset(cx, cy - 16f),
                        radius = size.height * 0.65f
                    )

                    // Rising light beams representing ascending supplication
                    for (i in -2..2) {
                        val xOff = cx + i * 24f
                        val rise = (sin(rayPulse + i * 0.9f) * 8f)
                        drawLine(
                            brush = Brush.verticalGradient(
                                listOf(Color.Transparent, BrightGold.copy(alpha = 0.6f), Color.Transparent)
                            ),
                            start = Offset(xOff, 14f + rise),
                            end = Offset(xOff, cy - 18f),
                            strokeWidth = 2.4f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Stylized Left & Right Palms Cupped Together in Dua
                    val palmGold = BrightGold
                    val leftHand = Path().apply {
                        moveTo(cx - 4f, cy + 28f)
                        cubicTo(cx - 26f, cy + 24f, cx - 44f, cy + 4f, cx - 36f, cy - 18f)
                        cubicTo(cx - 28f, cy - 8f, cx - 18f, cy + 4f, cx - 4f, cy + 8f)
                        close()
                    }
                    val rightHand = Path().apply {
                        moveTo(cx + 4f, cy + 28f)
                        cubicTo(cx + 26f, cy + 24f, cx + 44f, cy + 4f, cx + 36f, cy - 18f)
                        cubicTo(cx + 28f, cy - 8f, cx + 18f, cy + 4f, cx + 4f, cy + 8f)
                        close()
                    }
                    drawPath(leftHand, color = palmGold.copy(alpha = 0.28f))
                    drawPath(leftHand, color = palmGold, style = Stroke(width = 2.4f, cap = StrokeCap.Round))
                    drawPath(rightHand, color = palmGold.copy(alpha = 0.28f))
                    drawPath(rightHand, color = palmGold, style = Stroke(width = 2.4f, cap = StrokeCap.Round))

                    // Delicate crescent above
                    val moonCenter = Offset(cx, 24f)
                    drawCircle(color = DUA_SACRED_ACCENT, radius = 9f, center = moonCenter)
                    drawCircle(color = Color(0xFF0A1120), radius = 7.5f, center = Offset(cx - 3.5f, 22f))
                }
            }
            Text(
                text = "خلوة الدعاء والسكينة",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = AmiriFontFamily,
                    color = BrightGold,
                    fontSize = 20.sp
                )
            )
            Text(
                text = "ارفع كفيك بيقين، فالله قريب مجيب الدعاء",
                color = DUA_SACRED_ACCENT,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun DailyGrowthScreen(
    city: String,
    prayers: List<PrayerTimeEntry>,
    questionsState: AiTaskState<List<String>>,
    scheduleState: AiTaskState<Pair<String, List<String>>>,
    savedSchedules: List<DailySchedule>,
    onStartPlanning: (String) -> Unit,
    onBuildSchedule: (String) -> Unit,
    onSaveSchedule: (String, String, List<String>) -> Unit,
    onBack: () -> Unit
) {
    var goalsInput by remember { mutableStateOf("") }
    val answersMap = remember { mutableStateMapOf<Int, String>() }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_bg_tafsir_cosmos)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            DistinctSectionTopBar(
                title = "ازدياد المعلومية",
                subtitle = "يومك المبارك بميزان الصلوات في $city",
                accentColor = EmeraldBright,
                onBack = onBack,
                trailingContent = {
                    Icon(
                        imageVector = Icons.Filled.WbSunny,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Visual Solar Horizon Prayer Arc Timeline
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    PrayerSunArcHeader(prayers = prayers)
                }

                item {
                    RoyalCard(borderColor = EmeraldBright) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = EmeraldBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("خطّط يومك حول الصلوات الخمس", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "اكتب مهامك وأهدافك اليوم؛ وسنطرح عليك أسئلة ذكية لنرتب جدولك الزمني متناغماً مع مواقيت $city.",
                            color = MutedSandText,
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
                                focusedBorderColor = EmeraldBright,
                                unfocusedBorderColor = DeepBronzeGold,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            )
                        )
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

                when (questionsState) {
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard(borderColor = EmeraldBright) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = EmeraldBright, modifier = Modifier.size(22.dp))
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
                                            focusedBorderColor = EmeraldBright,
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
                    AiTaskState.Idle -> {}
                }

                when (scheduleState) {
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard(borderColor = EmeraldBright) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = EmeraldBright, modifier = Modifier.size(22.dp))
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
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(summary, color = SoftChampagne, lineHeight = 21.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                slots.forEach { slot ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = OnyxElevated,
                                        border = BorderStroke(0.8.dp, EmeraldBright.copy(alpha = 0.65f)),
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
                    AiTaskState.Idle -> {}
                }

                if (savedSchedules.isNotEmpty()) {
                    item {
                        Text("جداولك المحفوظة", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    }
                    items(savedSchedules, key = { it.id }) { sched ->
                        RoyalCard(borderColor = EmeraldBright.copy(alpha = 0.6f)) {
                            Text("جدول ${sched.dateKey}", color = BrightGold, fontWeight = FontWeight.Bold)
                            Text(sched.summary, color = SoftChampagne, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            sched.tasks.forEach { t ->
                                Text("• $t", color = IvoryText, fontSize = 13.sp)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun PrayerSunArcHeader(prayers: List<PrayerTimeEntry>) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianBlack.copy(alpha = 0.91f),
        border = BorderStroke(1.2.dp, EmeraldBright.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Canvas(modifier = Modifier.fillMaxWidth().height(56.dp)) {
                val w = size.width
                val h = size.height
                val left = 24f
                val right = w - 24f
                val arcSpan = right - left
                val baseline = h - 10f

                // Horizon baseline
                drawLine(
                    color = DeepBronzeGold,
                    start = Offset(left, baseline),
                    end = Offset(right, baseline),
                    strokeWidth = 2f
                )
                // Solar arc curve
                val path = Path().apply {
                    moveTo(left, baseline)
                    quadraticTo(w / 2f, 4f, right, baseline)
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(EmeraldBright, BrightGold, EmeraldBright)),
                    style = Stroke(width = 3f, cap = StrokeCap.Round)
                )

                val count = prayers.size.coerceAtLeast(1)
                prayers.forEachIndexed { idx, p ->
                    val t = if (count == 1) 0.5f else idx.toFloat() / (count - 1).toFloat()
                    // Quadratic Bezier point along arc
                    val oneMinus = 1f - t
                    val px = (oneMinus * oneMinus * left) + (2 * oneMinus * t * (w / 2f)) + (t * t * right)
                    val py = (oneMinus * oneMinus * baseline) + (2 * oneMinus * t * 4f) + (t * t * baseline)
                    drawCircle(
                        color = if (p.isNext) BrightGold else EmeraldBright,
                        radius = if (p.isNext) 8f else 5f,
                        center = Offset(px, py)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                prayers.forEach { p ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = p.nameAr,
                            color = if (p.isNext) BrightGold else SoftChampagne,
                            fontSize = 11.sp,
                            fontWeight = if (p.isNext) FontWeight.Bold else FontWeight.Normal
                        )
                        Text(
                            text = p.timeFormatted,
                            color = MutedSandText,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}
