package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.IslamicStaticCatalog
import com.example.data.PrayerTimeCalculator
import com.example.data.QuranNetworkRepository
import com.example.data.SoundEngine
import com.example.data.UserRepository
import com.example.model.CityLocation
import com.example.model.DailySchedule
import com.example.model.HighlightColor
import com.example.model.PrayerTimeEntry
import com.example.model.QuranAyah
import com.example.model.QuranBookmark
import com.example.model.QuranFontStyle
import com.example.model.ReciterInfo
import com.example.model.SavedCategory
import com.example.model.SavedItem
import com.example.model.UserGender
import com.example.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

class MainUserViewModel(
    private val userRepository: UserRepository,
    val soundEngine: SoundEngine
) : ViewModel() {

    private companion object {
        const val TAG = "MainUserVM"
        const val STOP_MS = 5000L
    }

    val profileState: StateFlow<DataUiState<UserProfile?>> = userRepository.observeProfile()
        .map<UserProfile?, DataUiState<UserProfile?>> { profile ->
            if (profile != null) {
                soundEngine.setGender(UserGender.fromRaw(profile.gender))
            }
            DataUiState.Success(profile)
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local profile", error)
            emit(DataUiState.Error(error.localizedMessage ?: "تعذّر تحميل بيانات الملف الشخصي"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), DataUiState.Loading)

    val savedItemsState: StateFlow<DataUiState<List<SavedItem>>> = userRepository.observeSavedItems()
        .map<List<SavedItem>, DataUiState<List<SavedItem>>> { DataUiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing saved items", error)
            emit(DataUiState.Error(error.localizedMessage ?: "تعذّر تحميل المحفوظات"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), DataUiState.Loading)

    val quranBookmarksState: StateFlow<DataUiState<List<QuranBookmark>>> = userRepository.observeQuranBookmarks()
        .map<List<QuranBookmark>, DataUiState<List<QuranBookmark>>> { DataUiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing bookmarks", error)
            emit(DataUiState.Error(error.localizedMessage ?: "تعذّر تحميل علامات المصحف"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), DataUiState.Loading)

    val schedulesState: StateFlow<DataUiState<List<DailySchedule>>> = userRepository.observeDailySchedules()
        .map<List<DailySchedule>, DataUiState<List<DailySchedule>>> { DataUiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing schedules", error)
            emit(DataUiState.Error(error.localizedMessage ?: "تعذّر تحميل الجداول"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), DataUiState.Loading)

    private val _selectedSurahNumber = MutableStateFlow(1)
    val selectedSurahNumber: StateFlow<Int> = _selectedSurahNumber.asStateFlow()

    private val _surahAyahs = MutableStateFlow<List<QuranAyah>>(IslamicStaticCatalog.bundledSurahAyahs[1].orEmpty())
    val surahAyahs: StateFlow<List<QuranAyah>> = _surahAyahs.asStateFlow()

    private val _isSurahLoading = MutableStateFlow(false)
    val isSurahLoading: StateFlow<Boolean> = _isSurahLoading.asStateFlow()

    private val _playingAyahKey = MutableStateFlow<String?>(null)
    val playingAyahKey: StateFlow<String?> = _playingAyahKey.asStateFlow()

    private val _statusFeedback = MutableStateFlow<String?>(null)
    val statusFeedback: StateFlow<String?> = _statusFeedback.asStateFlow()

    private val _showPrayerWakeAlert = MutableStateFlow<PrayerTimeEntry?>(null)
    val showPrayerWakeAlert: StateFlow<PrayerTimeEntry?> = _showPrayerWakeAlert.asStateFlow()

    init {
        loadSurah(1)
    }

    fun clearStatusFeedback() {
        _statusFeedback.value = null
    }

    fun saveOnboardingAndProfile(
        displayName: String,
        gender: UserGender,
        city: CityLocation,
        notifyPrayer: Boolean,
        notifyDailyInfo: Boolean,
        notifyDhikr: Boolean
    ) {
        viewModelScope.launch {
            val current = (profileState.value as? DataUiState.Success)?.data
            val profile = (current ?: UserProfile()).copy(
                id = "local_user",
                displayName = displayName.trim().ifEmpty { "مسلم كريم" },
                gender = gender.name,
                locationCity = city.cityAr,
                locationCountry = city.countryAr,
                latitude = city.lat,
                longitude = city.lon,
                notifyPrayer = notifyPrayer,
                notifyDailyInfo = notifyDailyInfo,
                notifyDhikr = notifyDhikr,
                ambientSoundEnabled = false,
                onboardingCompleted = true
            )
            soundEngine.setGender(gender)

            val res = userRepository.saveOrUpdateProfile(profile)
            _statusFeedback.value = if (res.isSuccess) {
                "تم حفظ بياناتك وإعداداتك بنجاح."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "تعذّر حفظ الإعدادات."
            }
        }
    }

    fun updateProfileSettings(transform: (UserProfile) -> UserProfile) {
        viewModelScope.launch {
            val current = (profileState.value as? DataUiState.Success)?.data
                ?: UserProfile(onboardingCompleted = true)
            val updated = transform(current).copy(id = "local_user", ambientSoundEnabled = false)
            soundEngine.setGender(UserGender.fromRaw(updated.gender))

            val res = userRepository.saveOrUpdateProfile(updated)
            _statusFeedback.value = if (res.isSuccess) {
                "تم تحديث الإعدادات."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "تعذّر تحديث الإعدادات."
            }
        }
    }

    fun loadSurah(surahNumber: Int) {
        val safeNum = surahNumber.coerceIn(1, 114)
        _selectedSurahNumber.value = safeNum
        viewModelScope.launch {
            _isSurahLoading.value = true
            val ayahs = QuranNetworkRepository.getSurahAyahs(safeNum)
            _surahAyahs.value = ayahs
            _isSurahLoading.value = false
        }
    }

    fun updateQuranDisplayPrefs(fontStyle: QuranFontStyle? = null, fontSizeSp: Int? = null, reciterId: String? = null) {
        updateProfileSettings { cur ->
            cur.copy(
                quranFontStyle = fontStyle?.name ?: cur.quranFontStyle,
                quranFontSizeSp = fontSizeSp?.toLong()?.coerceIn(14L, 38L) ?: cur.quranFontSizeSp,
                preferredReciterId = reciterId ?: cur.preferredReciterId
            )
        }
    }

    fun toggleAyahBookmark(ayah: QuranAyah, color: HighlightColor) {
        viewModelScope.launch {
            val res = if (color == HighlightColor.NONE) {
                userRepository.deleteQuranBookmark(ayah.surahNumber, ayah.ayahNumber)
            } else {
                userRepository.upsertQuranBookmark(
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber,
                    surahName = ayah.surahName,
                    ayahText = ayah.text,
                    color = color
                )
            }
            if (res.isSuccess) {
                _statusFeedback.value = if (color == HighlightColor.NONE) {
                    "تمت إزالة التمييز عن الآية ${ayah.ayahNumber}."
                } else {
                    "تم تعليم الآية ${ayah.ayahNumber} بـ ${color.labelAr}."
                }
            } else {
                _statusFeedback.value = "تعذّر حفظ العلامة."
            }
        }
    }

    val audioProgress: StateFlow<Float> = soundEngine.audioProgress
    val isAudioStreaming: StateFlow<Boolean> = soundEngine.isAudioStreaming

    fun playAyahRecitation(ayah: QuranAyah, reciter: ReciterInfo, autoContinue: Boolean = false) {
        val key = "${ayah.surahNumber}:${ayah.ayahNumber}"
        if (_playingAyahKey.value == key) {
            soundEngine.stopAudioStream()
            _playingAyahKey.value = null
            return
        }
        val list = _surahAyahs.value.filter { it.surahNumber == ayah.surahNumber }
        if (autoContinue && list.isNotEmpty()) {
            val startIdx = list.indexOfFirst { it.ayahNumber == ayah.ayahNumber }.coerceAtLeast(0)
            val urls = list.map { IslamicStaticCatalog.buildAyahAudioUrl(reciter, it.surahNumber, it.ayahNumber) }
            _playingAyahKey.value = key
            soundEngine.playContinuousUrls(
                urls = urls,
                startIndex = startIdx,
                onTrackStarted = { activeIdx ->
                    list.getOrNull(activeIdx)?.let { active ->
                        _playingAyahKey.value = "${active.surahNumber}:${active.ayahNumber}"
                    }
                },
                onQueueFinished = {
                    _playingAyahKey.value = null
                },
                onErrorFallback = { failedIdx ->
                    _playingAyahKey.value = null
                    list.getOrNull(failedIdx)?.let { soundEngine.speakArabic(it.text) }
                }
            )
            return
        }

        _playingAyahKey.value = key
        val url = IslamicStaticCatalog.buildAyahAudioUrl(reciter, ayah.surahNumber, ayah.ayahNumber)
        soundEngine.playAudioUrl(
            url = url,
            onComplete = {
                _playingAyahKey.value = null
            },
            onErrorFallback = {
                _playingAyahKey.value = null
                soundEngine.speakArabic(ayah.text)
            }
        )
    }

    fun startFullSurahRecitation(reciter: ReciterInfo, startAyahNumber: Int = 1) {
        val list = _surahAyahs.value
        if (list.isEmpty()) return
        val startAyah = list.firstOrNull { it.ayahNumber == startAyahNumber } ?: list.first()
        val key = "${startAyah.surahNumber}:${startAyah.ayahNumber}"
        if (_playingAyahKey.value != key) {
            playAyahRecitation(startAyah, reciter, autoContinue = true)
        } else if (!soundEngine.isAudioStreaming.value) {
            soundEngine.resumeAudioStream()
        }
    }

    fun restartSurahFromAyah(reciter: ReciterInfo, ayahNumber: Int) {
        val list = _surahAyahs.value
        if (list.isEmpty()) return
        val target = list.firstOrNull { it.ayahNumber == ayahNumber } ?: list.first()
        soundEngine.stopAudioStream()
        _playingAyahKey.value = null
        playAyahRecitation(target, reciter, autoContinue = true)
    }

    fun pauseRecitation() {
        soundEngine.pauseAudioStream()
    }

    fun resumeRecitation() {
        soundEngine.resumeAudioStream()
    }

    fun stopRecitation() {
        soundEngine.stopAudioStream()
        soundEngine.stopSpeaking()
        _playingAyahKey.value = null
    }

    fun saveItemToVault(
        category: SavedCategory,
        title: String,
        content: String,
        reference: String = "",
        color: HighlightColor = HighlightColor.GOLD
    ) {
        viewModelScope.launch {
            val res = userRepository.addSavedItem(category, title, content, reference, color)
            _statusFeedback.value = if (res.isSuccess) {
                "تم الحفظ بنجاح (يمكنك إدارتها من الإعدادات)."
            } else {
                "تعذّر حفظ العنصر."
            }
        }
    }

    fun deleteSavedItem(itemId: String) {
        viewModelScope.launch {
            val res = userRepository.deleteSavedItem(itemId)
            if (res.isFailure) {
                _statusFeedback.value = "تعذّر حذف العنصر."
            }
        }
    }

    fun deleteQuranBookmark(surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch {
            val res = userRepository.deleteQuranBookmark(surahNumber, ayahNumber)
            _statusFeedback.value = if (res.isSuccess) {
                "تم حذف العلامة من المصحف."
            } else {
                "تعذّر حذف العلامة."
            }
        }
    }

    fun saveSchedule(dateKey: String, summary: String, tasks: List<String>) {
        viewModelScope.launch {
            val res = userRepository.saveDailySchedule(dateKey, summary, tasks)
            _statusFeedback.value = if (res.isSuccess) {
                "تم حفظ جدولك اليومي بنجاح."
            } else {
                "تعذّر حفظ الجدول."
            }
        }
    }

    fun computePrayersForProfile(profile: UserProfile?): List<PrayerTimeEntry> {
        val lat = profile?.latitude ?: 21.4225
        val lon = profile?.longitude ?: 39.8262
        return PrayerTimeCalculator.calculateDailyPrayers(lat, lon)
    }

    fun triggerPrayerAlertPreview(prayer: PrayerTimeEntry, voiceUrl: String) {
        _showPrayerWakeAlert.value = prayer
        soundEngine.playAudioUrl(
            url = voiceUrl,
            onErrorFallback = {
                soundEngine.speakArabic("حي على الصلاة، حي على الفلاح، قوم صلي ${prayer.nameAr} بارك الله فيك")
            }
        )
    }

    fun dismissPrayerWakeAlert() {
        _showPrayerWakeAlert.value = null
        soundEngine.stopAudioStream()
    }
}
