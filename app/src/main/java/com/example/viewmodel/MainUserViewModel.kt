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
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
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
    val soundEngine: SoundEngine,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "MainUserVM"
        const val STOP_MS = 5000L
    }

    private val _profileRetryTrigger = MutableStateFlow(0)
    private val _localProfileFallback = MutableStateFlow<UserProfile?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val profileState: StateFlow<DataUiState<UserProfile?>> = _profileRetryTrigger
        .flatMapLatest {
            userRepository.observeProfile(currentUserId)
                .map<UserProfile?, DataUiState<UserProfile?>> { profile ->
                    if (profile != null) {
                        soundEngine.setGender(UserGender.fromRaw(profile.gender))
                    }
                    DataUiState.Success(profile)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing profile", root)
                    emit(DataUiState.Error(root.localizedMessage ?: "تعذّر تحميل بيانات الملف الشخصي"))
                }
        }
        .combine(_localProfileFallback) { remoteState, fallback ->
            if (fallback != null && (remoteState !is DataUiState.Success || remoteState.data == null)) {
                DataUiState.Success(fallback)
            } else {
                remoteState
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), DataUiState.Loading)

    fun retryObserveProfile() {
        _localProfileFallback.value = null
        _profileRetryTrigger.value += 1
    }

    fun continueWithLocalOnboardingFallback() {
        _localProfileFallback.value = UserProfile(
            userId = currentUserId,
            onboardingCompleted = false
        )
    }

    val savedItemsState: StateFlow<DataUiState<List<SavedItem>>> = userRepository.observeSavedItems(currentUserId)
        .map<List<SavedItem>, DataUiState<List<SavedItem>>> { DataUiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing saved items", root)
            emit(DataUiState.Error(root.localizedMessage ?: "تعذّر تحميل المحفوظات"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), DataUiState.Loading)

    val quranBookmarksState: StateFlow<DataUiState<List<QuranBookmark>>> = userRepository.observeQuranBookmarks(currentUserId)
        .map<List<QuranBookmark>, DataUiState<List<QuranBookmark>>> { DataUiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing bookmarks", root)
            emit(DataUiState.Error(root.localizedMessage ?: "تعذّر تحميل علامات المصحف"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), DataUiState.Loading)

    val schedulesState: StateFlow<DataUiState<List<DailySchedule>>> = userRepository.observeDailySchedules(currentUserId)
        .map<List<DailySchedule>, DataUiState<List<DailySchedule>>> { DataUiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing schedules", root)
            emit(DataUiState.Error(root.localizedMessage ?: "تعذّر تحميل الجداول"))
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
        notifyDhikr: Boolean,
        ambientSoundEnabled: Boolean
    ) {
        viewModelScope.launch {
            val current = (profileState.value as? DataUiState.Success)?.data
            val profile = (current ?: UserProfile(userId = currentUserId)).copy(
                userId = currentUserId,
                displayName = displayName.trim().ifEmpty { "مستخدم كريم" },
                gender = gender.name,
                locationCity = city.cityAr,
                locationCountry = city.countryAr,
                latitude = city.lat,
                longitude = city.lon,
                notifyPrayer = notifyPrayer,
                notifyDailyInfo = notifyDailyInfo,
                notifyDhikr = notifyDhikr,
                ambientSoundEnabled = ambientSoundEnabled,
                onboardingCompleted = true
            )
            soundEngine.setGender(gender)
            soundEngine.toggleAmbientNatureSound(ambientSoundEnabled)
            _localProfileFallback.value = profile

            val res = kotlinx.coroutines.withTimeoutOrNull(12_000L) {
                userRepository.saveOrUpdateProfile(profile)
            }
            if (res == null) {
                _statusFeedback.value = "تم الدخول بالإعدادات المحلية (جارٍ المزامنة السحابية لاحقاً)."
            } else if (res.isSuccess) {
                _statusFeedback.value = "تم حفظ بياناتك وإعداداتك بنجاح."
            } else {
                _statusFeedback.value = res.exceptionOrNull()?.localizedMessage ?: "تم الحفظ محلياً، تعذّرت المزامنة السحابية."
            }
        }
    }

    fun updateProfileSettings(transform: (UserProfile) -> UserProfile) {
        viewModelScope.launch {
            val current = (profileState.value as? DataUiState.Success)?.data ?: UserProfile(userId = currentUserId, onboardingCompleted = true)
            val updated = transform(current).copy(userId = currentUserId)
            soundEngine.setGender(UserGender.fromRaw(updated.gender))
            soundEngine.toggleAmbientNatureSound(updated.ambientSoundEnabled)
            _localProfileFallback.value = updated

            val res = kotlinx.coroutines.withTimeoutOrNull(12_000L) {
                userRepository.saveOrUpdateProfile(updated)
            }
            if (res == null) {
                _statusFeedback.value = "تم تطبيق الإعدادات محلياً."
            } else if (res.isSuccess) {
                _statusFeedback.value = "تم تحديث الإعدادات."
            } else {
                _statusFeedback.value = res.exceptionOrNull()?.localizedMessage ?: "تعذّرت المزامنة السحابية."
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

    fun playAyahRecitation(ayah: QuranAyah, reciter: ReciterInfo, autoContinue: Boolean = false) {
        val key = "${ayah.surahNumber}:${ayah.ayahNumber}"
        if (_playingAyahKey.value == key) {
            soundEngine.stopAudioStream()
            _playingAyahKey.value = null
            return
        }
        _playingAyahKey.value = key
        val url = IslamicStaticCatalog.buildAyahAudioUrl(reciter, ayah.surahNumber, ayah.ayahNumber)
        soundEngine.playAudioUrl(
            url = url,
            onComplete = {
                if (autoContinue) {
                    val list = _surahAyahs.value
                    val idx = list.indexOfFirst { it.ayahNumber == ayah.ayahNumber }
                    if (idx >= 0 && idx + 1 < list.size) {
                        playAyahRecitation(list[idx + 1], reciter, autoContinue = true)
                    } else {
                        _playingAyahKey.value = null
                    }
                } else {
                    _playingAyahKey.value = null
                }
            },
            onErrorFallback = {
                _playingAyahKey.value = null
                soundEngine.speakArabic(ayah.text)
            }
        )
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
                "تم الحفظ في خانة الحفظ بنجاح."
            } else {
                "تعذّر الحفظ في خانة الحفظ."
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
                "تم حفظ جدولك اليومي ومزامنته."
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
