package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiIslamicRepository
import com.example.data.IslamicStaticCatalog
import com.example.data.QuranNetworkRepository
import com.example.data.SoundEngine
import com.example.model.ConceptCorrectionItem
import com.example.model.DailyFactItem
import com.example.model.DuaRecommendationResult
import com.example.model.DuaTimingGuidance
import com.example.model.OfflineSemanticSearchResult
import com.example.model.PrayerTimeEntry
import com.example.model.QuranAyah
import com.example.model.RecitationTestResult
import com.example.model.SheikhChatMessage
import com.example.model.TafsirEntry
import com.example.model.UserGender
import com.example.model.VisualTafsirMode
import com.example.model.VisualTafsirScene
import com.example.model.VoiceJudgingMode
import com.example.model.VoiceQualityResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

class IslamicAiViewModel(
    private val aiRepository: AiIslamicRepository,
    private val soundEngine: SoundEngine
) : ViewModel() {

    private companion object {
        const val TAG = "IslamicAiVM"
        const val OUT_OF_SCOPE_MSG = "هذا السؤال غير مرتبط بالدين الإسلامي. يرجى سؤال سؤال آخر."
    }

    private fun friendlyAiError(e: Exception, fallbackArabic: String): String {
        val raw = e.message.orEmpty().lowercase()
        return when {
            "app check" in raw || "attestation" in raw || "recaptcha" in raw ->
                "تتطلب هذه الخدمة المباشرة اتصالاً نشطاً بالإنترنت حالياً، بينما تظل جميع السور والأدعية والأحاديث والمواقيت ودروس الصلاة متاحة بالكامل دون اتصال."
            "network" in raw || "unable to resolve host" in raw || "connect" in raw ->
                "لا يتوفر اتصال بالإنترنت حالياً. يمكنك استخدام المحتوى المدمج بالكامل أو إعادة المحاولة عند عودة الشبكة."
            "quota" in raw || "429" in raw || "overloaded" in raw ->
                "الخدمة مزدحمة مؤقتاً، انتظر لحظات ثم أعد المحاولة."
            else -> fallbackArabic
        }
    }

    // 1. Sheikh Assistant ("اسأل الشيخ") — replaces previous visible answer instead of stacking
    private val sheikhConversationHistory = mutableListOf<Pair<Boolean, String>>()
    private val _sheikhMessages = MutableStateFlow<List<SheikhChatMessage>>(
        listOf(
            SheikhChatMessage(
                id = "welcome",
                isUser = false,
                text = "السلام عليكم ورحمة الله وبركاته. أهلاً بك في قسم اسأل الشيخ؛ اختر «استماع» أو «قراءة» ثم اكتب سؤالك في القرآن الكريم أو السنة الصحيحة أو الفقه."
            )
        )
    )
    val sheikhMessages: StateFlow<List<SheikhChatMessage>> = _sheikhMessages.asStateFlow()

    private val _isSheikhStreaming = MutableStateFlow(false)
    val isSheikhStreaming: StateFlow<Boolean> = _isSheikhStreaming.asStateFlow()

    private val _sheikhError = MutableStateFlow<String?>(null)
    val sheikhError: StateFlow<String?> = _sheikhError.asStateFlow()

    fun sendSheikhQuestion(question: String, userName: String, gender: UserGender) {
        val clean = question.trim()
        if (clean.isEmpty() || _isSheikhStreaming.value) return
        _sheikhError.value = null
        soundEngine.stopSpeaking()

        val userMsg = SheikhChatMessage("u_${System.currentTimeMillis()}", isUser = true, text = clean)
        val botId = "b_${System.currentTimeMillis()}"
        val historySnapshot = sheikhConversationHistory.takeLast(6).toList()
        _sheikhMessages.value = listOf(userMsg, SheikhChatMessage(botId, isUser = false, text = "..."))
        _isSheikhStreaming.value = true

        viewModelScope.launch {
            try {
                var finalAnswer = ""
                aiRepository.askSheikhStream(clean, historySnapshot, userName, gender).collect { partial ->
                    finalAnswer = partial
                    val isOut = partial.trim() == OUT_OF_SCOPE_MSG || partial.contains("غير مرتبط بالدين الإسلامي")
                    _sheikhMessages.value = _sheikhMessages.value.map { msg ->
                        if (msg.id == botId) msg.copy(text = partial, isOutOfScopeWarning = isOut) else msg
                    }
                }
                if (finalAnswer.isNotBlank()) {
                    sheikhConversationHistory.add(true to clean)
                    sheikhConversationHistory.add(false to finalAnswer)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Sheikh timed out", e)
                _sheikhError.value = "انتهت مهلة الاتصال بالشيخ، يُرجى المحاولة مجدداً."
                _sheikhMessages.value = listOf(userMsg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sheikh error", e)
                _sheikhError.value = friendlyAiError(e, "حدث خطأ أثناء الاتصال بخدمة الشيخ، يُرجى المحاولة مجدداً.")
                _sheikhMessages.value = listOf(userMsg)
            } finally {
                _isSheikhStreaming.value = false
            }
        }
    }

    // 2. Real Al-Muyassar Tafsir + Visual Storyboard Tafsir
    private val _surahTafsirState = MutableStateFlow<AiTaskState<Pair<List<TafsirEntry>, Boolean>>>(AiTaskState.Idle)
    val surahTafsirState: StateFlow<AiTaskState<Pair<List<TafsirEntry>, Boolean>>> = _surahTafsirState.asStateFlow()

    fun loadRealSurahTafsir(surahNumber: Int) {
        _surahTafsirState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val res = QuranNetworkRepository.getSurahTafsir(surahNumber)
                _surahTafsirState.value = AiTaskState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _surahTafsirState.value = AiTaskState.Error("تعذّر تحميل التفسير الميسّر حالياً.")
            }
        }
    }

    private val _visualTafsirState = MutableStateFlow<AiTaskState<List<VisualTafsirScene>>>(AiTaskState.Idle)
    val visualTafsirState: StateFlow<AiTaskState<List<VisualTafsirScene>>> = _visualTafsirState.asStateFlow()

    fun loadVisualTafsir(
        mode: VisualTafsirMode,
        surahName: String,
        surahNumber: Int,
        ayahNumber: Int?,
        ayahs: List<QuranAyah>
    ) {
        _visualTafsirState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val resolvedAyahs = if (ayahs.isNotEmpty() && ayahs.firstOrNull()?.surahNumber == surahNumber) {
                    ayahs
                } else {
                    QuranNetworkRepository.getSurahAyahs(surahNumber)
                }
                val scenes = aiRepository.generateVisualTafsirScenes(
                    mode = mode,
                    surahName = surahName,
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    ayahsList = resolvedAyahs
                )
                _visualTafsirState.value = AiTaskState.Success(scenes)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Visual tafsir timeout", e)
                _visualTafsirState.value = AiTaskState.Error("استغرق تحضير العرض وقتاً أطول من المعتاد، يُرجى المحاولة مجدداً.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Visual tafsir error", e)
                _visualTafsirState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر إنشاء العرض التوضيحي للتفسير."))
            }
        }
    }

    // 3. Concept Correction
    private val _conceptCheckState = MutableStateFlow<AiTaskState<ConceptCorrectionItem>>(AiTaskState.Idle)
    val conceptCheckState: StateFlow<AiTaskState<ConceptCorrectionItem>> = _conceptCheckState.asStateFlow()

    fun verifyDailyConcept(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        _conceptCheckState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val res = aiRepository.verifyDailyConcept(clean)
                _conceptCheckState.value = AiTaskState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _conceptCheckState.value = AiTaskState.Error("انتهت المهلة، أعد المحاولة.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Concept check error", e)
                _conceptCheckState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر التحقق من المفهوم."))
            }
        }
    }

    // 4. Daily 3 Facts (midnight date sync)
    private val _todayDateKey = MutableStateFlow(currentDateKey())
    val todayDateKey: StateFlow<String> = _todayDateKey.asStateFlow()

    private val _dailyFacts = MutableStateFlow<List<DailyFactItem>>(IslamicStaticCatalog.getTodayThreeFacts())
    val dailyFacts: StateFlow<List<DailyFactItem>> = _dailyFacts.asStateFlow()

    private val _dailyFactsAiState = MutableStateFlow<AiTaskState<Unit>>(AiTaskState.Idle)
    val dailyFactsAiState: StateFlow<AiTaskState<Unit>> = _dailyFactsAiState.asStateFlow()

    fun checkMidnightRefresh() {
        val nowKey = currentDateKey()
        if (nowKey != _todayDateKey.value) {
            _todayDateKey.value = nowKey
            _dailyFacts.value = IslamicStaticCatalog.getTodayThreeFacts()
        }
    }

    fun refreshDailyFactsWithAi() {
        _dailyFactsAiState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val nowKey = currentDateKey()
                _todayDateKey.value = nowKey
                val generated = aiRepository.generateThreeDailyFacts(nowKey)
                if (generated.isNotEmpty()) {
                    _dailyFacts.value = generated
                    _dailyFactsAiState.value = AiTaskState.Success(Unit)
                } else {
                    _dailyFactsAiState.value = AiTaskState.Error("لم تصل معلومات كافية.")
                }
            } catch (e: TimeoutCancellationException) {
                _dailyFactsAiState.value = AiTaskState.Error("انتهت المهلة، حاول مجدداً.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily facts AI error", e)
                _dailyFactsAiState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر تحديث المعلومات اليومية."))
            }
        }
    }

    private fun currentDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // 5. Hadith Query / Explain
    private val _hadithAiState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val hadithAiState: StateFlow<AiTaskState<String>> = _hadithAiState.asStateFlow()

    fun queryHadith(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        _hadithAiState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                aiRepository.queryOrExplainHadithStream(clean).collect { text ->
                    _hadithAiState.value = AiTaskState.Success(text)
                }
            } catch (e: TimeoutCancellationException) {
                _hadithAiState.value = AiTaskState.Error("انتهت المهلة أثناء البحث عن الأحاديث.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Hadith AI error", e)
                _hadithAiState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر جلب الأحاديث."))
            }
        }
    }

    // 6. Dua Advisor (Offline Semantic + Cloud Recommendation) + Preferred Timings
    private val _offlineSemanticDuaResult = MutableStateFlow<OfflineSemanticSearchResult?>(null)
    val offlineSemanticDuaResult: StateFlow<OfflineSemanticSearchResult?> = _offlineSemanticDuaResult.asStateFlow()

    private val _duaResultState = MutableStateFlow<AiTaskState<DuaRecommendationResult>>(AiTaskState.Idle)
    val duaResultState: StateFlow<AiTaskState<DuaRecommendationResult>> = _duaResultState.asStateFlow()

    private val _duaTimingState = MutableStateFlow<AiTaskState<DuaTimingGuidance>>(AiTaskState.Idle)
    val duaTimingState: StateFlow<AiTaskState<DuaTimingGuidance>> = _duaTimingState.asStateFlow()

    private var lastDuaNeed: String = ""

    fun findDuasForNeed(need: String, userName: String, gender: UserGender) {
        val clean = need.trim()
        if (clean.isEmpty()) return
        lastDuaNeed = clean
        _offlineSemanticDuaResult.value = IslamicStaticCatalog.searchOfflineSemanticDuaAndHadith(clean)
        _duaTimingState.value = AiTaskState.Idle
        _duaResultState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val res = aiRepository.recommendDuas(clean, userName, gender)
                _duaResultState.value = AiTaskState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _duaResultState.value = AiTaskState.Error("انتهت المهلة، يمكنك الاعتماد على النتائج الموثقة بالأسفل أو إعادة المحاولة.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Dua error", e)
                _duaResultState.value = AiTaskState.Error(friendlyAiError(e, "تم عرض الأدعية والأحاديث الموثقة أدناه."))
            }
        }
    }

    fun requestDuaPreferredTimings() {
        val currentDuas = (_duaResultState.value as? AiTaskState.Success)?.data?.duas ?: return
        _duaTimingState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val guidance = aiRepository.getDuaPreferredTimings(lastDuaNeed, currentDuas.map { it.title })
                _duaTimingState.value = AiTaskState.Success(guidance)
            } catch (e: TimeoutCancellationException) {
                _duaTimingState.value = AiTaskState.Error("انتهت المهلة، أعد المحاولة.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Dua timing error", e)
                _duaTimingState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر جلب أوقات الدعاء المستحبة."))
            }
        }
    }

    // 7. Daily Growth ("ازدياد المعلومية")
    private val _clarifyingQuestionsState = MutableStateFlow<AiTaskState<List<String>>>(AiTaskState.Idle)
    val clarifyingQuestionsState: StateFlow<AiTaskState<List<String>>> = _clarifyingQuestionsState.asStateFlow()

    private val _generatedScheduleState = MutableStateFlow<AiTaskState<Pair<String, List<String>>>>(AiTaskState.Idle)
    val generatedScheduleState: StateFlow<AiTaskState<Pair<String, List<String>>>> = _generatedScheduleState.asStateFlow()

    private var currentGoals: String = ""

    fun startDailyPlanning(goals: String, userName: String, gender: UserGender) {
        val clean = goals.trim()
        if (clean.isEmpty()) return
        currentGoals = clean
        _generatedScheduleState.value = AiTaskState.Idle
        _clarifyingQuestionsState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val qs = aiRepository.generateClarifyingDayQuestions(clean, userName, gender)
                _clarifyingQuestionsState.value = AiTaskState.Success(qs)
            } catch (e: TimeoutCancellationException) {
                _clarifyingQuestionsState.value = AiTaskState.Error("انتهت المهلة، حاول مجدداً.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Questions error", e)
                _clarifyingQuestionsState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر توليد الأسئلة."))
            }
        }
    }

    fun submitAnswersAndBuildSchedule(
        questionsAndAnswers: String,
        prayers: List<PrayerTimeEntry>,
        city: String,
        userName: String,
        gender: UserGender
    ) {
        _generatedScheduleState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val result = aiRepository.buildPrayerAlignedSchedule(
                    userGoals = currentGoals,
                    questionsAndAnswers = questionsAndAnswers,
                    prayers = prayers,
                    city = city,
                    userName = userName,
                    gender = gender
                )
                _generatedScheduleState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _generatedScheduleState.value = AiTaskState.Error("انتهت المهلة أثناء ترتيب الجدول.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Schedule error", e)
                _generatedScheduleState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر إنشاء الجدول."))
            }
        }
    }

    // 8. Spoken Prayer Benefit ("فائدة الصلاة بالتحدث")
    private val _prayerBenefitState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val prayerBenefitState: StateFlow<AiTaskState<String>> = _prayerBenefitState.asStateFlow()

    fun speakPrayerBenefits(userName: String, gender: UserGender, prayerName: String) {
        _prayerBenefitState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val speechText = aiRepository.generatePrayerBenefitNarration(userName, gender, prayerName)
                _prayerBenefitState.value = AiTaskState.Success(speechText)
            } catch (e: TimeoutCancellationException) {
                _prayerBenefitState.value = AiTaskState.Error("انتهت المهلة، حاول مجدداً.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prayer speech error", e)
                _prayerBenefitState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر توليد الشرح الصوتي."))
            }
        }
    }

    // 9. Surah Memorization / Recitation Test ("التسميع للشيخ")
    private val _recitationTestState = MutableStateFlow<AiTaskState<RecitationTestResult>>(AiTaskState.Idle)
    val recitationTestState: StateFlow<AiTaskState<RecitationTestResult>> = _recitationTestState.asStateFlow()

    fun resetRecitationTest() {
        _recitationTestState.value = AiTaskState.Idle
    }

    fun evaluateRecitation(
        surahName: String,
        surahNumber: Int,
        ayahRangeLabel: String,
        expectedTextWithNumbers: String,
        audioBytes: ByteArray?,
        typedText: String?,
        userName: String,
        gender: UserGender
    ) {
        if (audioBytes == null && typedText.isNullOrBlank()) {
            _recitationTestState.value = AiTaskState.Error("سجّل صوتك أو اكتب التسميع أولاً ليراجعه الشيخ.")
            return
        }
        _recitationTestState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val res = aiRepository.evaluateSurahRecitation(
                    surahName = surahName,
                    surahNumber = surahNumber,
                    ayahRangeLabel = ayahRangeLabel,
                    expectedTextWithNumbers = expectedTextWithNumbers,
                    audioBytes = audioBytes,
                    typedText = typedText,
                    userName = userName,
                    gender = gender
                )
                _recitationTestState.value = AiTaskState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _recitationTestState.value = AiTaskState.Error("انتهت مهلة تحليل التسميع، حاول مجدداً.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Recitation evaluation error", e)
                _recitationTestState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر تقييم التسميع."))
            }
        }
    }

    // 10. Voice & Recitation Quality ("الصوت والجودة": Tajweed / Tarteel / Both / Maqamat)
    private val _voiceQualityState = MutableStateFlow<AiTaskState<VoiceQualityResult>>(AiTaskState.Idle)
    val voiceQualityState: StateFlow<AiTaskState<VoiceQualityResult>> = _voiceQualityState.asStateFlow()

    fun resetVoiceQuality() {
        _voiceQualityState.value = AiTaskState.Idle
    }

    fun evaluateVoiceQuality(
        surahName: String,
        surahNumber: Int,
        ayahNumber: Int,
        ayahText: String,
        mode: VoiceJudgingMode,
        audioBytes: ByteArray?,
        userName: String,
        gender: UserGender
    ) {
        if (audioBytes == null || audioBytes.size < 200) {
            _voiceQualityState.value = AiTaskState.Error("يرجى تسجيل تلاوتك للآية أولاً ليتمكن المحكّم من تقييم الصوت والجودة.")
            return
        }
        _voiceQualityState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val res = aiRepository.evaluateAyahVoiceQuality(
                    surahName = surahName,
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    ayahText = ayahText,
                    mode = mode,
                    audioBytes = audioBytes,
                    userName = userName,
                    gender = gender
                )
                _voiceQualityState.value = AiTaskState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _voiceQualityState.value = AiTaskState.Error("انتهت مهلة تحليل التلاوة، أعد المحاولة.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice quality evaluation error", e)
                _voiceQualityState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر تقييم الصوت والجودة."))
            }
        }
    }
}
