package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.NetworkStatus
import com.example.data.SoundEngine
import com.example.model.QuranAyah
import com.example.model.RecitationTestResult
import com.example.model.UserGender
import com.example.model.VoiceJudgingMode
import com.example.model.VoiceQualityResult
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.viewmodel.AiTaskState

/**
 * Combined Recitation & Sweet Voice studio uniting:
 * - Tab 0 («التلاوة والتجويد»): calm listening tracks, Tajweed/Tarteel/Maqamat judging, and Tajweed coach.
 * - Tab 1 («التسميع والحفظ»): memorization testing with ayah hide/show & hint toggles.
 */
@Composable
fun UnifiedRecitationStudioScreen(
    initialTab: Int = 0,
    selectedSurahNumber: Int,
    ayahs: List<QuranAyah>,
    isSurahLoading: Boolean,
    isRecording: Boolean,
    recordingAmplitude: Float,
    recordingSeconds: Int,
    hasRecordedAudio: Boolean,
    recitationState: AiTaskState<RecitationTestResult>,
    voiceQualityState: AiTaskState<VoiceQualityResult>,
    voiceCoachState: AiTaskState<String>,
    soundEngine: SoundEngine,
    userName: String,
    gender: UserGender,
    networkStatus: NetworkStatus? = null,
    onRetryNetworkCheck: (() -> Unit)? = null,
    onSelectSurah: (Int) -> Unit,
    onPlayReferenceAyah: (QuranAyah) -> Unit,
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
    onEvaluateVoiceQuality: (
        surahName: String,
        surahNumber: Int,
        ayahNumber: Int,
        ayahText: String,
        mode: VoiceJudgingMode,
        audioBytes: ByteArray?
    ) -> Unit,
    onAskVoiceCoach: (question: String, surahName: String, ayahNumber: Int, lastFeedback: String) -> Unit,
    onSaveResult: (title: String, content: String, reference: String) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact unified mode switcher strip above the chosen studio view
            Surface(
                color = EmeraldDeep,
                border = BorderStroke(1.dp, DeepBronzeGold.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(0, "الصوت والتجويد", Icons.Filled.Headphones),
                        Triple(1, "التسميع والحفظ", Icons.Filled.Mic)
                    ).forEach { (tabIdx, label, icon) ->
                        val selected = activeTab == tabIdx
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) RoyalGold else EmeraldCardElevated,
                            border = BorderStroke(1.2.dp, if (selected) BrightGold else DeepBronzeGold),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { activeTab = tabIdx }
                                .testTag(if (tabIdx == 0) "studio_tab_voice" else "studio_tab_recitation")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) EmeraldDarkText else BrightGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    color = if (selected) EmeraldDarkText else SoftChampagne,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(EmeraldDeep)
            ) {
                if (activeTab == 0) {
                    VoiceQualityScreen(
                        selectedSurahNumber = selectedSurahNumber,
                        ayahs = ayahs,
                        isSurahLoading = isSurahLoading,
                        isRecording = isRecording,
                        recordingAmplitude = recordingAmplitude,
                        recordingSeconds = recordingSeconds,
                        hasRecordedAudio = hasRecordedAudio,
                        voiceQualityState = voiceQualityState,
                        soundEngine = soundEngine,
                        gender = gender,
                        voiceCoachState = voiceCoachState,
                        networkStatus = networkStatus,
                        onRetryNetworkCheck = onRetryNetworkCheck,
                        onAskVoiceCoach = onAskVoiceCoach,
                        onSelectSurah = onSelectSurah,
                        onPlayReferenceAyah = onPlayReferenceAyah,
                        onStartRecording = onStartRecording,
                        onStopRecording = onStopRecording,
                        onPlayRecorded = onPlayRecorded,
                        onEvaluateVoiceQuality = onEvaluateVoiceQuality,
                        onSpeakText = {},
                        onSaveResult = onSaveResult,
                        onBack = onBack,
                        onOpenSettings = onOpenSettings
                    )
                } else {
                    RecitationTestScreen(
                        selectedSurahNumber = selectedSurahNumber,
                        ayahs = ayahs,
                        isSurahLoading = isSurahLoading,
                        isRecording = isRecording,
                        recordingAmplitude = recordingAmplitude,
                        recordingSeconds = recordingSeconds,
                        hasRecordedAudio = hasRecordedAudio,
                        recitationState = recitationState,
                        soundEngine = soundEngine,
                        networkStatus = networkStatus,
                        onRetryNetworkCheck = onRetryNetworkCheck,
                        userName = userName,
                        gender = gender,
                        onSelectSurah = onSelectSurah,
                        onStartRecording = onStartRecording,
                        onStopRecording = onStopRecording,
                        onPlayRecorded = onPlayRecorded,
                        onEvaluateRecitation = onEvaluateRecitation,
                        onSpeakText = {},
                        onSaveResult = onSaveResult,
                        onBack = onBack,
                        onOpenSettings = onOpenSettings
                    )
                }
            }
        }
    }
}
