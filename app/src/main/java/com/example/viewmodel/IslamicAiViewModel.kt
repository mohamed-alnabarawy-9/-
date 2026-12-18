package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AiErrorClassifier
import com.example.core.ConnectivityState
import com.example.core.NetworkMonitor
import com.example.core.NetworkStatus
import com.example.data.AiIslamicRepository
import com.example.data.DailyVisualTafsirCache
import com.example.data.IslamicStaticCatalog
import com.example.data.OfflineSheikhKnowledgeBase
import com.example.data.QuranNetworkRepository
import com.example.data.SoundEngine
import com.example.data.VisualTafsirQuotaManager
import com.example.data.VisualTafsirQuotaStatus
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
import java.net.UnknownHostException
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
    private val soundEngine: SoundEngine,
    private val networkMonitor: NetworkMonitor? = null,
    private val visualTafsirQuotaManager: VisualTafsirQuotaManager? = null
) : ViewModel() {

    private companion object {
        const val TAG = "IslamicAiVM"
        const val OUT_OF_SCOPE_MSG = "هذا السؤال غير مرتبط بالدين الإسلامي. يرجى سؤال سؤال آخر."
    }

    val networkStatus: StateFlow<NetworkStatus> =
        networkMonitor?.status ?: MutableStateFlow(
            NetworkStatus(
                state = ConnectivityState.ONLINE,
                hasInternetCapability = true,
                isValidated = true,
                transportLabelAr = "متصل"
            )
        ).asStateFlow()

    private fun isDeviceConnected(): Boolean =
        networkMonitor?.isNetworkInterfaceConnected() ?: true

    private fun offlineNoticeMessage(fallbackArabic: String): String =
        AiErrorClassifier.classify(
            error = UnknownHostException("No active network interface"),
            networkConnected = false,
            fallbackArabic = fallbackArabic
        ).userMessageAr

    private fun friendlyAiError(e: Exception, fallbackArabic: String): String {
        val assessment = AiErrorClassifier.classify(
            error = e,
            networkConnected = isDeviceConnected(),
            fallbackArabic = fallbackArabic
        )
        Log.w(TAG, "AI error classified as ${assessment.category}: ${assessment.technicalHintAr}", e)
        return assessment.userMessageAr
    }

    // 1. Sheikh Assistant ("اسأل الشيخ")
    private val sheikhConversationHistory = mutableListOf<Pair<Boolean, String>>()
    private val _sheikhMessages = MutableStateFlow<List<SheikhChatMessage>>(
        listOf(
            SheikhChatMessage(
                id = "welcome",
                isUser = false,
                text = "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ. أَهْلاً بِكَ فِي قِسْمِ «اسْأَلِ الشَّيْخَ»؛ اكْتُبْ سُؤَالَكَ بِالفُصْحَى أَوْ بِالْعَامِّيَّةِ فِي الْقُرْآنِ أَوِ السُّنَّةِ أَوِ الْفِقْهِ، وَسَتَصِلُكَ إِجَابَةٌ مُوَثَّقَةٌ وَمُنَسَّقَةٌ."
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
        if (!isDeviceConnected()) {
            val localMatch = OfflineSheikhKnowledgeBase.findBestMatch(clean)
            if (localMatch != null) {
                val botMsg = SheikhChatMessage(
                    id = "local_${System.currentTimeMillis()}",
                    isUser = false,
                    text = OfflineSheikhKnowledgeBase.formatAnswerText(localMatch),
                    isLocalKnowledgeBase = true,
                    sourceBadgeAr = "إجابة من قاعدة المعرفة المحلية الموثّقة (دون إنترنت)"
                )
                _sheikhMessages.value = listOf(userMsg, botMsg)
                _sheikhError.value = null
            } else {
                _sheikhMessages.value = listOf(userMsg)
                _sheikhError.value = "لا تتوفر إجابة مطابقة لهذا السؤال في قاعدة المعرفة المحلية المحفوظة. للحصول على إجابة مباشرة من الذكاء الاصطناعي السحابي يُرجى الاتصال بالإنترنت، ولا يتم اختلاق أي فتاوى دون مصدر موثق."
            }
            return
        }

        val botId = "b_${System.currentTimeMillis()}"
        val historySnapshot = sheikhConversationHistory.takeLast(10).toList()
        _sheikhMessages.value = listOf(
            userMsg,
            SheikhChatMessage(
                id = botId,
                isUser = false,
                text = "...",
                isLocalKnowledgeBase = false,
                sourceBadgeAr = "إجابة مباشرة من الذكاء الاصطناعي السحابي"
            )
        )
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
                    while (sheikhConversationHistory.size > 16) {
                        sheikhConversationHistory.removeAt(0)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Sheikh timed out", e)
                _sheikhError.value = friendlyAiError(e, "انتهت مهلة الاتصال بالشيخ، يُرجى المحاولة مجدداً.")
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

    private val _visualTafsirQuotaStatus = MutableStateFlow(
        VisualTafsirQuotaStatus(
            canGenerate = true,
            remainingCooldownMs = 0L,
            cachedPresentation = null
        )
    )
    val visualTafsirQuotaStatus: StateFlow<VisualTafsirQuotaStatus> = _visualTafsirQuotaStatus.asStateFlow()

    init {
        viewModelScope.launch {
            val status = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                visualTafsirQuotaManager?.getStatus()
            }
            if (status != null) {
                _visualTafsirQuotaStatus.value = status
                val cached = status.cachedPresentation
                if (!status.canGenerate && cached != null && cached.scenes.isNotEmpty()) {
                    _visualTafsirState.value = AiTaskState.Success(cached.scenes)
                }
            }
        }
    }

    fun refreshVisualTafsirQuota() {
        viewModelScope.launch {
            val status = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                visualTafsirQuotaManager?.getStatus()
            } ?: return@launch
            _visualTafsirQuotaStatus.value = status
        }
    }

    fun generateDailyVisualTafsir() {
        val status = visualTafsirQuotaManager?.getStatus()
        if (status != null) {
            _visualTafsirQuotaStatus.value = status
            if (!status.canGenerate) {
                val cached = status.cachedPresentation
                if (cached != null && cached.scenes.isNotEmpty()) {
                    _visualTafsirState.value = AiTaskState.Success(cached.scenes)
                } else {
                    _visualTafsirState.value = AiTaskState.Error(
                        "تم استخدام العرض المرئي التوضيحي اليومي؛ يتجدد تلقائياً بعد ${status.formatRemainingCooldownAr()}."
                    )
                }
                return
            }
        }
        if (!isDeviceConnected()) {
            _visualTafsirState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر إنشاء العرض المرئي التوضيحي اليومي."))
            return
        }
        _visualTafsirState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val nowKey = currentDateKey()
                val daySeed = (System.currentTimeMillis() / 86_400_000L).toInt()
                val generated = aiRepository.generateDailyTopicVisualTafsir(
                    dateKey = nowKey,
                    daySeed = daySeed
                )
                if (generated.scenes.isEmpty()) {
                    throw IllegalStateException("لم تصل مشاهد كافية للعرض اليومي.")
                }
                visualTafsirQuotaManager?.recordSuccessfulGeneration(
                    topicTitleAr = generated.topicTitleAr,
                    surahNumber = generated.surahNumber,
                    surahNameAr = generated.surahNameAr,
                    scenes = generated.scenes
                )
                _visualTafsirQuotaStatus.value = visualTafsirQuotaManager?.getStatus()
                    ?: VisualTafsirQuotaStatus(
                        canGenerate = false,
                        remainingCooldownMs = VisualTafsirQuotaManager.COOLDOWN_MS,
                        cachedPresentation = DailyVisualTafsirCache(
                            generatedAtMs = System.currentTimeMillis(),
                            topicTitleAr = generated.topicTitleAr,
                            surahNumber = generated.surahNumber,
                            surahNameAr = generated.surahNameAr,
                            scenes = generated.scenes
                        )
                    )
                _visualTafsirState.value = AiTaskState.Success(generated.scenes)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily visual tafsir timeout", e)
                _visualTafsirState.value = AiTaskState.Error(friendlyAiError(e, "استغرق تحضير العرض اليومي وقتاً أطول من المعتاد، يُرجى المحاولة مجدداً."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily visual tafsir error", e)
                _visualTafsirState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر إنشاء العرض المرئي التوضيحي اليومي."))
            }
        }
    }

    fun loadVisualTafsir(
        mode: VisualTafsirMode,
        surahName: String,
        surahNumber: Int,
        ayahNumber: Int?,
        ayahs: List<QuranAyah>
    ) {
        if (!isDeviceConnected()) {
            _visualTafsirState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر إنشاء العرض التوضيحي للتفسير."))
            return
        }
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
                _visualTafsirState.value = AiTaskState.Error(friendlyAiError(e, "استغرق تحضير العرض وقتاً أطول من المعتاد، يُرجى المحاولة مجدداً."))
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
        if (!isDeviceConnected()) {
            _conceptCheckState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر التحقق من المفهوم."))
            return
        }
        _conceptCheckState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val res = aiRepository.verifyDailyConcept(clean)
                _conceptCheckState.value = AiTaskState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _conceptCheckState.value = AiTaskState.Error(friendlyAiError(e, "انتهت المهلة، أعد المحاولة."))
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
        if (!isDeviceConnected()) {
            _dailyFactsAiState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر تحديث المعلومات اليومية."))
            return
        }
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
                _dailyFactsAiState.value = AiTaskState.Error(friendlyAiError(e, "انتهت المهلة، حاول مجدداً."))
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
        if (!isDeviceConnected()) {
            _hadithAiState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر جلب الأحاديث."))
            return
        }
        _hadithAiState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                aiRepository.queryOrExplainHadithStream(clean).collect { text ->
                    _hadithAiState.value = AiTaskState.Success(text)
                }
            } catch (e: TimeoutCancellationException) {
                _hadithAiState.value = AiTaskState.Error(friendlyAiError(e, "انتهت المهلة أثناء البحث عن الأحاديث."))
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
        if (!isDeviceConnected()) {
            _duaResultState.value = AiTaskState.Error(offlineNoticeMessage("تم عرض الأدعية والأحاديث الموثقة أدناه."))
            return
        }
        _duaResultState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val res = aiRepository.recommendDuas(clean, userName, gender)
                _duaResultState.value = AiTaskState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _duaResultState.value = AiTaskState.Error(friendlyAiError(e, "انتهت المهلة، يمكنك الاعتماد على النتائج الموثقة بالأسفل أو إعادة المحاولة."))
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
        if (!isDeviceConnected()) {
            _duaTimingState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر جلب أوقات الدعاء المستحبة."))
            return
        }
        _duaTimingState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val guidance = aiRepository.getDuaPreferredTimings(lastDuaNeed, currentDuas.map { it.title })
                _duaTimingState.value = AiTaskState.Success(guidance)
            } catch (e: TimeoutCancellationException) {
                _duaTimingState.value = AiTaskState.Error(friendlyAiError(e, "انتهت المهلة، أعد المحاولة."))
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
        if (!isDeviceConnected()) {
            _clarifyingQuestionsState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر توليد الأسئلة."))
            return
        }
        _clarifyingQuestionsState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val qs = aiRepository.generateClarifyingDayQuestions(clean, userName, gender)
                _clarifyingQuestionsState.value = AiTaskState.Success(qs)
            } catch (e: TimeoutCancellationException) {
                _clarifyingQuestionsState.value = AiTaskState.Error(friendlyAiError(e, "انتهت المهلة، حاول مجدداً."))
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
        if (!isDeviceConnected()) {
            _generatedScheduleState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر إنشاء الجدول."))
            return
        }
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
                _generatedScheduleState.value = AiTaskState.Error(friendlyAiError(e, "انتهت المهلة أثناء ترتيب الجدول."))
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
        if (!isDeviceConnected()) {
            _prayerBenefitState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر توليد الشرح الصوتي."))
            return
        }
        _prayerBenefitState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val speechText = aiRepository.generatePrayerBenefitNarration(userName, gender, prayerName)
                _prayerBenefitState.value = AiTaskState.Success(speechText)
            } catch (e: TimeoutCancellationException) {
                _prayerBenefitState.value = AiTaskState.Error(friendlyAiError(e, "انتهت المهلة، حاول مجدداً."))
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
        if (!isDeviceConnected()) {
            _recitationTestState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر تقييم التسميع."))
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
                _recitationTestState.value = AiTaskState.Error(friendlyAiError(e, "انتهت مهلة تحليل التسميع، حاول مجدداً."))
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
        if (!isDeviceConnected()) {
            _voiceQualityState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر تقييم الصوت والجودة."))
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
                _voiceQualityState.value = AiTaskState.Error(friendlyAiError(e, "انتهت مهلة تحليل التلاوة، أعد المحاولة."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice quality evaluation error", e)
                _voiceQualityState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر تقييم الصوت والجودة."))
            }
        }
    }

    // 11. Contextual AI Problem-Solving for «صلِّ صح»
    private val prayerGuidanceHistory = mutableListOf<Pair<Boolean, String>>()
    private val _prayerGuidanceMessages = MutableStateFlow<List<SheikhChatMessage>>(emptyList())
    val prayerGuidanceMessages: StateFlow<List<SheikhChatMessage>> = _prayerGuidanceMessages.asStateFlow()

    private val _isPrayerGuidanceStreaming = MutableStateFlow(false)
    val isPrayerGuidanceStreaming: StateFlow<Boolean> = _isPrayerGuidanceStreaming.asStateFlow()

    private val _prayerGuidanceError = MutableStateFlow<String?>(null)
    val prayerGuidanceError: StateFlow<String?> = _prayerGuidanceError.asStateFlow()

    fun askPrayerGuidance(
        question: String,
        prayerContext: String,
        userName: String,
        gender: UserGender
    ) {
        val clean = question.trim()
        if (clean.isEmpty() || _isPrayerGuidanceStreaming.value) return
        _prayerGuidanceError.value = null
        soundEngine.stopSpeaking()

        val userMsg = SheikhChatMessage("pg_u_${System.currentTimeMillis()}", isUser = true, text = clean)
        if (!isDeviceConnected()) {
            _prayerGuidanceMessages.value = listOf(userMsg)
            _prayerGuidanceError.value = offlineNoticeMessage("تعذّر الاتصال بمساعد الصلاة.")
            return
        }

        val botId = "pg_b_${System.currentTimeMillis()}"
        val historySnapshot = prayerGuidanceHistory.takeLast(6).toList()
        _prayerGuidanceMessages.value = listOf(userMsg, SheikhChatMessage(botId, isUser = false, text = "..."))
        _isPrayerGuidanceStreaming.value = true

        viewModelScope.launch {
            try {
                var finalAnswer = ""
                aiRepository.askPrayerSituationalGuidance(
                    question = clean,
                    prayerContext = prayerContext,
                    history = historySnapshot,
                    userName = userName,
                    gender = gender
                ).collect { partial ->
                    finalAnswer = partial
                    _prayerGuidanceMessages.value = _prayerGuidanceMessages.value.map { msg ->
                        if (msg.id == botId) msg.copy(text = partial) else msg
                    }
                }
                if (finalAnswer.isNotBlank()) {
                    prayerGuidanceHistory.add(true to clean)
                    prayerGuidanceHistory.add(false to finalAnswer)
                    while (prayerGuidanceHistory.size > 10) {
                        prayerGuidanceHistory.removeAt(0)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _prayerGuidanceError.value = friendlyAiError(e, "انتهت المهلة أثناء جلب التوجيه الفقهي.")
                _prayerGuidanceMessages.value = listOf(userMsg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prayer guidance error", e)
                _prayerGuidanceError.value = friendlyAiError(e, "تعذّر جلب التوجيه الفقهي للصلاة.")
                _prayerGuidanceMessages.value = listOf(userMsg)
            } finally {
                _isPrayerGuidanceStreaming.value = false
            }
        }
    }

    // 12. Contextual AI Coach for «الازدياد المعلوماتي»
    private val _growthCoachState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val growthCoachState: StateFlow<AiTaskState<String>> = _growthCoachState.asStateFlow()

    fun resetGrowthCoach() {
        _growthCoachState.value = AiTaskState.Idle
    }

    fun askGrowthCoach(
        question: String,
        goals: String,
        prayers: List<PrayerTimeEntry>,
        userName: String,
        gender: UserGender
    ) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        if (!isDeviceConnected()) {
            _growthCoachState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر الاتصال بمستشار التخطيط."))
            return
        }
        _growthCoachState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                aiRepository.askGrowthCoachFollowUp(
                    question = clean,
                    currentGoals = goals.ifBlank { currentGoals },
                    prayers = prayers,
                    userName = userName,
                    gender = gender
                ).collect { partial ->
                    _growthCoachState.value = AiTaskState.Success(partial)
                }
            } catch (e: TimeoutCancellationException) {
                _growthCoachState.value = AiTaskState.Error(friendlyAiError(e, "انتهت المهلة، حاول مجدداً."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Growth coach error", e)
                _growthCoachState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر جلب الاستشارة اليومية."))
            }
        }
    }

    // 13. Contextual AI Coach for «الصوت العذب» & «التسميع»
    private val _voiceCoachState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val voiceCoachState: StateFlow<AiTaskState<String>> = _voiceCoachState.asStateFlow()

    fun resetVoiceCoach() {
        _voiceCoachState.value = AiTaskState.Idle
    }

    fun askVoiceCoach(
        question: String,
        surahName: String,
        ayahNumber: Int,
        lastFeedback: String,
        userName: String,
        gender: UserGender
    ) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        if (!isDeviceConnected()) {
            _voiceCoachState.value = AiTaskState.Error(offlineNoticeMessage("تعذّر الاتصال بمعلم التجويد."))
            return
        }
        _voiceCoachState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                aiRepository.askVoiceCoachFollowUp(
                    question = clean,
                    surahName = surahName,
                    ayahNumber = ayahNumber,
                    lastFeedback = lastFeedback,
                    userName = userName,
                    gender = gender
                ).collect { partial ->
                    _voiceCoachState.value = AiTaskState.Success(partial)
                }
            } catch (e: TimeoutCancellationException) {
                _voiceCoachState.value = AiTaskState.Error(friendlyAiError(e, "انتهت المهلة، حاول مجدداً."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice coach error", e)
                _voiceCoachState.value = AiTaskState.Error(friendlyAiError(e, "تعذّر جلب توجيه معلم التجويد."))
            }
        }
    }
}

