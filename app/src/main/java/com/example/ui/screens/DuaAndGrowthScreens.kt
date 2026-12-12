package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VolunteerActivism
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.viewmodel.AiTaskState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DuaScreen(
    duaResultState: AiTaskState<DuaRecommendationResult>,
    duaTimingState: AiTaskState<DuaTimingGuidance>,
    isAmbientPlaying: Boolean,
    onToggleAmbient: () -> Unit,
    onFindDuas: (String) -> Unit,
    onRequestPreferredTimings: () -> Unit,
    onSpeakDua: (String) -> Unit,
    onSaveDua: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var needInput by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_sea_horizon)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            RoyalSectionTopBar(
                title = "قسم الدعاء",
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
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    RoyalCard(borderColor = RoyalGold) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VolunteerActivism, contentDescription = null, tint = BrightGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("اعرض حاجتك أو همّك لنرشّح لك الدعاء المناسب", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = needInput,
                            onValueChange = { needInput = it },
                            label = { Text("مثال: أريد تيسير رزق، أو تفريج كرب، أو نجاحاً في أمر...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("dua_need_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalGold,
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
                            RoyalCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("جارٍ اختيار الأدعية المأثورة لحاجتك...", color = BrightGold)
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
                            RoyalCard {
                                Text(result.situationSummary, color = SoftChampagne, lineHeight = 22.sp)
                            }
                        }
                        items(result.duas) { dua ->
                            RoyalCard(borderColor = BrightGold) {
                                Text(dua.title, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = dua.arabicText,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 21.sp,
                                    lineHeight = 34.sp,
                                    color = IvoryText
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("المصدر: ${dua.source}", color = MutedSandText, fontSize = 12.sp)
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

                        // Follow-up Question asking if user wants to know the preferred time for this Dua
                        item {
                            RoyalCard(borderColor = RoyalGold) {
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
                                        text = "نعم، وضّح لي الوقت المستحب لهذا الدعاء",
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
                                        CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(22.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("جارٍ بيان الأوقات المستحبة لهذا الدعاء...", color = BrightGold)
                                    }
                                } else if (duaTimingState is AiTaskState.Success) {
                                    val timing = duaTimingState.data
                                    Text("الأوقات والأحوال المستحبة:", color = BrightGold, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    timing.bestTimes.forEach { t ->
                                        Text("• $t", color = IvoryText, lineHeight = 22.sp)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("آداب الدعاء: ${timing.etiquette}", color = SoftChampagne, lineHeight = 21.sp)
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

@Composable
fun DailyGrowthScreen(
    city: String,
    prayers: List<PrayerTimeEntry>,
    questionsState: AiTaskState<List<String>>,
    scheduleState: AiTaskState<Pair<String, List<String>>>,
    savedSchedules: List<DailySchedule>,
    isAmbientPlaying: Boolean,
    onToggleAmbient: () -> Unit,
    onStartPlanning: (String) -> Unit,
    onBuildSchedule: (String) -> Unit,
    onSaveSchedule: (String, String, List<String>) -> Unit,
    onBack: () -> Unit
) {
    var goalsInput by remember { mutableStateOf("") }
    val answersMap = remember { mutableStateMapOf<Int, String>() }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_dawn_sky)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            RoyalSectionTopBar(
                title = "ازدياد المعلومية",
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
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    RoyalCard(borderColor = RoyalGold) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = BrightGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("نظّم يومك بالكامل حول الصلوات الخمس", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "أخبرني بما لديك اليوم وما تريد إنجازه؛ وسأطرح عليك أسئلة سريعة ثم أرتب جدولك متزامناً مع مواقيت الصلاة في $city.",
                            color = MutedSandText,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = goalsInput,
                            onValueChange = { goalsInput = it },
                            label = { Text("ما مهامك وأهدافك اليوم؟") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("growth_goals_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalGold,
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

                // Step 2: Clarifying Questions
                when (questionsState) {
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(22.dp))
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
                                            focusedBorderColor = RoyalGold,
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

                // Step 3: Generated Schedule
                when (scheduleState) {
                    AiTaskState.Loading -> {
                        item {
                            RoyalCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(22.dp))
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
                                        border = BorderStroke(0.8.dp, DeepBronzeGold),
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
                                    text = "حفظ الجدول في حسابي",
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
                        RoyalCard {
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
