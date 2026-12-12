package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.data.AiIslamicRepository
import com.example.data.IslamicStaticCatalog
import com.example.data.SoundEngine
import com.example.data.UserRepository
import com.example.model.AppSection
import com.example.model.HighlightColor
import com.example.model.SavedCategory
import com.example.model.UserGender
import com.example.ui.auth.signOutUser
import com.example.ui.screens.ConceptCorrectionScreen
import com.example.ui.screens.DailyGrowthScreen
import com.example.ui.screens.DailyInfoScreen
import com.example.ui.screens.DuaScreen
import com.example.ui.screens.FirstTimeOnboardingScreen
import com.example.ui.screens.GoogleAuthGateScreen
import com.example.ui.screens.HadithScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.NatureBackdrop
import com.example.ui.screens.PrayersScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.RecitationTestScreen
import com.example.ui.screens.Royal3DButton
import com.example.ui.screens.RoyalCard
import com.example.ui.screens.SavedVaultScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SheikhScreen
import com.example.ui.screens.VisualTafsirScreen
import com.example.ui.screens.VoiceQualityScreen
import com.example.ui.theme.AldeenAlIslamiTheme
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.viewmodel.DataUiState
import com.example.viewmodel.IslamicAiViewModel
import com.example.viewmodel.MainUserViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private const val ROUTE_HOME = "home"
private const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory App Check initialization BEFORE setContent, ViewModels, or Firebase ops
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            AldeenAlIslamiTheme {
                AppNavigation()
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        GoogleAuthGateScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedAppRoot(
                currentUserId = user.uid,
                googleDisplayName = user.displayName.orEmpty(),
                googleEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedAppRoot(
    currentUserId: String,
    googleDisplayName: String,
    googleEmail: String?
) {
    val context = LocalContext.current
    val soundEngine = remember(currentUserId) { SoundEngine(context.applicationContext) }
    DisposableEffect(soundEngine) {
        onDispose { soundEngine.release() }
    }

    val userVm: MainUserViewModel = viewModel(
        key = "user_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MainUserViewModel(
                    userRepository = UserRepository(db),
                    soundEngine = soundEngine,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val aiVm: IslamicAiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer {
                IslamicAiViewModel(
                    aiRepository = AiIslamicRepository(),
                    soundEngine = soundEngine
                )
            }
        }
    )

    val profileState by userVm.profileState.collectAsStateWithLifecycle()
    val savedItemsState by userVm.savedItemsState.collectAsStateWithLifecycle()
    val bookmarksState by userVm.quranBookmarksState.collectAsStateWithLifecycle()
    val schedulesState by userVm.schedulesState.collectAsStateWithLifecycle()
    val isAmbientPlaying by soundEngine.isAmbientPlaying.collectAsStateWithLifecycle()
    val isSpeaking by soundEngine.isSpeaking.collectAsStateWithLifecycle()
    val statusFeedback by userVm.statusFeedback.collectAsStateWithLifecycle()
    val prayerWakeAlert by userVm.showPrayerWakeAlert.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusFeedback) {
        val msg = statusFeedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            userVm.clearStatusFeedback()
        }
    }

    val credentialManager = remember(context) { CredentialManager.create(context) }
    val authScope = rememberCoroutineScope()

    when (val pState = profileState) {
        DataUiState.Loading -> {
            var showSlowFallbackActions by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(4_000L)
                showSlowFallbackActions = true
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                NatureBackdrop(drawableRes = R.drawable.img_nature_mountains_sunrise)
                RoyalCard(modifier = Modifier.padding(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = RoyalGold)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "جارٍ تهيئة حسابك في الدين الإسلامي...",
                            color = BrightGold,
                            textAlign = TextAlign.Center
                        )
                        if (showSlowFallbackActions) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "استغرق الاتصال بالخادم وقتاً أطول من المعتاد.",
                                color = SoftChampagne,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Royal3DButton(
                                text = "المتابعة لإعداد الحساب الآن",
                                onClick = { userVm.continueWithLocalOnboardingFallback() },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "loading_fallback_continue_button"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Royal3DButton(
                                    text = "إعادة المحاولة",
                                    goldPrimary = false,
                                    onClick = { userVm.retryObserveProfile() },
                                    modifier = Modifier.weight(1f)
                                )
                                Royal3DButton(
                                    text = "تسجيل الخروج",
                                    goldPrimary = false,
                                    onClick = { signOutUser(credentialManager, authScope) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        is DataUiState.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                NatureBackdrop(drawableRes = R.drawable.img_nature_mountains_sunrise)
                RoyalCard(modifier = Modifier.padding(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(pState.message, color = IvoryText, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(14.dp))
                        Royal3DButton(
                            text = "المتابعة لإعداد الحساب الآن",
                            onClick = { userVm.continueWithLocalOnboardingFallback() },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "error_fallback_continue_button"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Royal3DButton(
                                text = "إعادة المحاولة",
                                goldPrimary = false,
                                onClick = { userVm.retryObserveProfile() },
                                modifier = Modifier.weight(1f)
                            )
                            Royal3DButton(
                                text = "تغيير الحساب",
                                goldPrimary = false,
                                onClick = { signOutUser(credentialManager, authScope) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        is DataUiState.Success -> {
            val profile = pState.data
            if (profile == null || !profile.onboardingCompleted) {
                // Start gentle ambient nature sound on initial entry
                LaunchedEffect(Unit) {
                    soundEngine.startAmbientNatureSound()
                }
                FirstTimeOnboardingScreen(
                    initialDisplayName = googleDisplayName,
                    googleEmail = googleEmail,
                    onComplete = { name, gender, city, nPrayer, nDaily, nDhikr, ambient ->
                        userVm.saveOnboardingAndProfile(
                            displayName = name,
                            gender = gender,
                            city = city,
                            notifyPrayer = nPrayer,
                            notifyDailyInfo = nDaily,
                            notifyDhikr = nDhikr,
                            ambientSoundEnabled = ambient
                        )
                    }
                )
            } else {
                // Start soothing ambient water/rain/birds sound upon entry if user enabled it
                LaunchedEffect(profile.ambientSoundEnabled) {
                    soundEngine.toggleAmbientNatureSound(profile.ambientSoundEnabled)
                }

                val navController = rememberNavController()
                val prayers = remember(profile.latitude, profile.longitude) {
                    userVm.computePrayersForProfile(profile)
                }
                val gender = UserGender.fromRaw(profile.gender)
                val savedItems = (savedItemsState as? DataUiState.Success)?.data.orEmpty()
                val bookmarks = (bookmarksState as? DataUiState.Success)?.data.orEmpty()
                val schedules = (schedulesState as? DataUiState.Success)?.data.orEmpty()

                var tafsirTargetSurah by remember { mutableIntStateOf(12) } // Surah Yusuf default showcase
                var tafsirTargetAyah by remember { mutableIntStateOf(4) }

                val toggleAmbient = {
                    val next = !isAmbientPlaying
                    soundEngine.toggleAmbientNatureSound(next)
                    userVm.updateProfileSettings { it.copy(ambientSoundEnabled = next) }
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = ObsidianBlack
                ) { _ ->
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_HOME) {
                            HomeDashboardScreen(
                                profile = profile,
                                prayers = prayers,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                                onNavigateSection = { section -> navController.navigate(section.route) }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                profile = profile,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onSaveProfile = { updated ->
                                    userVm.updateProfileSettings { updated }
                                },
                                onSignedOut = { /* authStateFlow switches to GoogleAuthGateScreen */ },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.QURAN.route) {
                            val selectedSurah by userVm.selectedSurahNumber.collectAsStateWithLifecycle()
                            val ayahs by userVm.surahAyahs.collectAsStateWithLifecycle()
                            val isSurahLoading by userVm.isSurahLoading.collectAsStateWithLifecycle()
                            val playingKey by userVm.playingAyahKey.collectAsStateWithLifecycle()

                            QuranScreen(
                                profile = profile,
                                selectedSurahNumber = selectedSurah,
                                ayahs = ayahs,
                                isSurahLoading = isSurahLoading,
                                bookmarks = bookmarks,
                                playingAyahKey = playingKey,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onSelectSurah = { userVm.loadSurah(it) },
                                onUpdateDisplayPrefs = { fontStyle, sizeSp, reciterId ->
                                    userVm.updateQuranDisplayPrefs(fontStyle, sizeSp, reciterId)
                                },
                                onBookmarkAyah = { ayah, color ->
                                    userVm.toggleAyahBookmark(ayah, color)
                                },
                                onPlayAyah = { ayah, reciter, autoCont ->
                                    userVm.playAyahRecitation(ayah, reciter, autoCont)
                                },
                                onStopAudio = { userVm.stopRecitation() },
                                onOpenVisualTafsirForAyah = { ayah ->
                                    tafsirTargetSurah = ayah.surahNumber
                                    tafsirTargetAyah = ayah.ayahNumber
                                    userVm.loadSurah(ayah.surahNumber)
                                    navController.navigate(AppSection.VISUAL_TAFSIR.route)
                                },
                                onSaveAyahToVault = { ayah ->
                                    userVm.saveItemToVault(
                                        category = SavedCategory.QURAN,
                                        title = "سورة ${ayah.surahName} — الآية ${ayah.ayahNumber}",
                                        content = ayah.text,
                                        reference = "القرآن الكريم",
                                        color = HighlightColor.GOLD
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.VISUAL_TAFSIR.route) {
                            val ayahs by userVm.surahAyahs.collectAsStateWithLifecycle()
                            val tafsirState by aiVm.visualTafsirState.collectAsStateWithLifecycle()

                            LaunchedEffect(tafsirTargetSurah) {
                                userVm.loadSurah(tafsirTargetSurah)
                            }

                            VisualTafsirScreen(
                                initialSurahNumber = tafsirTargetSurah,
                                initialAyahNumber = tafsirTargetAyah,
                                ayahsForSurah = ayahs,
                                profile = profile,
                                visualTafsirState = tafsirState,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onSelectSurah = { s ->
                                    tafsirTargetSurah = s
                                    userVm.loadSurah(s)
                                },
                                onRequestVisualTafsir = { name, sNum, aNum, text ->
                                    aiVm.loadVisualTafsir(name, sNum, aNum, text)
                                },
                                onPlayRecitation = { ayah, reciter ->
                                    userVm.playAyahRecitation(ayah, reciter, autoContinue = false)
                                },
                                onSpeakNarrator = { txt -> soundEngine.speakArabic(txt, gender) },
                                onStopAudio = { userVm.stopRecitation() },
                                onSaveTafsir = { title, content, ref ->
                                    userVm.saveItemToVault(SavedCategory.QURAN, title, content, ref)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.RECITATION_TEST.route) {
                            val selectedSurah by userVm.selectedSurahNumber.collectAsStateWithLifecycle()
                            val ayahs by userVm.surahAyahs.collectAsStateWithLifecycle()
                            val isSurahLoading by userVm.isSurahLoading.collectAsStateWithLifecycle()
                            val isRec by soundEngine.isRecording.collectAsStateWithLifecycle()
                            val recAmp by soundEngine.recordingAmplitude.collectAsStateWithLifecycle()
                            val recSecs by soundEngine.recordingSeconds.collectAsStateWithLifecycle()
                            val hasRec by soundEngine.hasRecordedAudio.collectAsStateWithLifecycle()
                            val recState by aiVm.recitationTestState.collectAsStateWithLifecycle()

                            RecitationTestScreen(
                                selectedSurahNumber = selectedSurah,
                                ayahs = ayahs,
                                isSurahLoading = isSurahLoading,
                                isRecording = isRec,
                                recordingAmplitude = recAmp,
                                recordingSeconds = recSecs,
                                hasRecordedAudio = hasRec,
                                recitationState = recState,
                                userName = profile.displayName,
                                gender = gender,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onSelectSurah = { userVm.loadSurah(it) },
                                onStartRecording = { soundEngine.startVoiceRecording() },
                                onStopRecording = { soundEngine.stopVoiceRecording(discard = false) },
                                onPlayRecorded = { soundEngine.playRecordedAudio() },
                                onEvaluateRecitation = { sName, sNum, rLabel, expected, audio, typed ->
                                    aiVm.evaluateRecitation(
                                        surahName = sName,
                                        surahNumber = sNum,
                                        ayahRangeLabel = rLabel,
                                        expectedTextWithNumbers = expected,
                                        audioBytes = audio,
                                        typedText = typed,
                                        userName = profile.displayName,
                                        gender = gender
                                    )
                                },
                                onSpeakText = { txt -> soundEngine.speakArabic(txt, gender) },
                                onSaveResult = { title, content, ref ->
                                    userVm.saveItemToVault(SavedCategory.QURAN, title, content, ref)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.VOICE_QUALITY.route) {
                            val selectedSurah by userVm.selectedSurahNumber.collectAsStateWithLifecycle()
                            val ayahs by userVm.surahAyahs.collectAsStateWithLifecycle()
                            val isSurahLoading by userVm.isSurahLoading.collectAsStateWithLifecycle()
                            val isRec by soundEngine.isRecording.collectAsStateWithLifecycle()
                            val recAmp by soundEngine.recordingAmplitude.collectAsStateWithLifecycle()
                            val recSecs by soundEngine.recordingSeconds.collectAsStateWithLifecycle()
                            val hasRec by soundEngine.hasRecordedAudio.collectAsStateWithLifecycle()
                            val vqState by aiVm.voiceQualityState.collectAsStateWithLifecycle()
                            val reciter = remember(profile.preferredReciterId) {
                                IslamicStaticCatalog.reciters.firstOrNull { it.id == profile.preferredReciterId }
                                    ?: IslamicStaticCatalog.reciters.first()
                            }

                            VoiceQualityScreen(
                                selectedSurahNumber = selectedSurah,
                                ayahs = ayahs,
                                isSurahLoading = isSurahLoading,
                                isRecording = isRec,
                                recordingAmplitude = recAmp,
                                recordingSeconds = recSecs,
                                hasRecordedAudio = hasRec,
                                voiceQualityState = vqState,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onSelectSurah = { userVm.loadSurah(it) },
                                onPlayReferenceAyah = { ayah ->
                                    userVm.playAyahRecitation(ayah, reciter, autoContinue = false)
                                },
                                onStartRecording = { soundEngine.startVoiceRecording() },
                                onStopRecording = { soundEngine.stopVoiceRecording(discard = false) },
                                onPlayRecorded = { soundEngine.playRecordedAudio() },
                                onEvaluateVoiceQuality = { sName, sNum, aNum, aText, mode, audio ->
                                    aiVm.evaluateVoiceQuality(
                                        surahName = sName,
                                        surahNumber = sNum,
                                        ayahNumber = aNum,
                                        ayahText = aText,
                                        mode = mode,
                                        audioBytes = audio,
                                        userName = profile.displayName,
                                        gender = gender
                                    )
                                },
                                onSpeakText = { txt -> soundEngine.speakArabic(txt, gender) },
                                onSaveResult = { title, content, ref ->
                                    userVm.saveItemToVault(SavedCategory.QURAN, title, content, ref)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.CONCEPT_CORRECTION.route) {
                            val checkState by aiVm.conceptCheckState.collectAsStateWithLifecycle()
                            ConceptCorrectionScreen(
                                conceptCheckState = checkState,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onVerifyConcept = { aiVm.verifyDailyConcept(it) },
                                onSaveCorrection = { item ->
                                    userVm.saveItemToVault(
                                        category = SavedCategory.CORRECTION,
                                        title = item.commonMistake,
                                        content = item.correctConcept,
                                        reference = item.evidence
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.DAILY_INFO.route) {
                            val dateKey by aiVm.todayDateKey.collectAsStateWithLifecycle()
                            val facts by aiVm.dailyFacts.collectAsStateWithLifecycle()
                            val refreshState by aiVm.dailyFactsAiState.collectAsStateWithLifecycle()

                            DailyInfoScreen(
                                dateKey = dateKey,
                                facts = facts,
                                aiRefreshState = refreshState,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onCheckMidnightRefresh = { aiVm.checkMidnightRefresh() },
                                onRefreshWithAi = { aiVm.refreshDailyFactsWithAi() },
                                onSaveFact = { fact ->
                                    userVm.saveItemToVault(
                                        category = SavedCategory.DAILY_INFO,
                                        title = fact.title,
                                        content = "${fact.explanation}\n\nالأجر: ${fact.reward}",
                                        reference = fact.evidence
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.SHEIKH.route) {
                            val messages by aiVm.sheikhMessages.collectAsStateWithLifecycle()
                            val isStreaming by aiVm.isSheikhStreaming.collectAsStateWithLifecycle()
                            val errMsg by aiVm.sheikhError.collectAsStateWithLifecycle()

                            SheikhScreen(
                                messages = messages,
                                isStreaming = isStreaming,
                                errorMsg = errMsg,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onSendQuestion = { q ->
                                    aiVm.sendSheikhQuestion(q, profile.displayName, gender)
                                },
                                onSaveAnswer = { answer ->
                                    userVm.saveItemToVault(
                                        category = SavedCategory.SHEIKH,
                                        title = "فتوى وشرح من قسم الشيخ",
                                        content = answer,
                                        reference = "قسم الشيخ — الدين الإسلامي"
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.HADITH.route) {
                            val hadithState by aiVm.hadithAiState.collectAsStateWithLifecycle()
                            HadithScreen(
                                hadithAiState = hadithState,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onQueryHadithAi = { aiVm.queryHadith(it) },
                                onSpeakHadith = { txt -> soundEngine.speakArabic(txt, gender) },
                                onSaveHadith = { title, content, ref ->
                                    userVm.saveItemToVault(SavedCategory.HADITH, title, content, ref)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.DUA.route) {
                            val duaState by aiVm.duaResultState.collectAsStateWithLifecycle()
                            val timingState by aiVm.duaTimingState.collectAsStateWithLifecycle()
                            DuaScreen(
                                duaResultState = duaState,
                                duaTimingState = timingState,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onFindDuas = { need ->
                                    aiVm.findDuasForNeed(need, profile.displayName, gender)
                                },
                                onRequestPreferredTimings = { aiVm.requestDuaPreferredTimings() },
                                onSpeakDua = { txt -> soundEngine.speakArabic(txt, gender) },
                                onSaveDua = { title, content, ref ->
                                    userVm.saveItemToVault(SavedCategory.DUA, title, content, ref)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.DAILY_GROWTH.route) {
                            val qsState by aiVm.clarifyingQuestionsState.collectAsStateWithLifecycle()
                            val schedState by aiVm.generatedScheduleState.collectAsStateWithLifecycle()
                            DailyGrowthScreen(
                                city = profile.locationCity,
                                prayers = prayers,
                                questionsState = qsState,
                                scheduleState = schedState,
                                savedSchedules = schedules,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onStartPlanning = { goals ->
                                    aiVm.startDailyPlanning(goals, profile.displayName, gender)
                                },
                                onBuildSchedule = { qAndA ->
                                    aiVm.submitAnswersAndBuildSchedule(
                                        questionsAndAnswers = qAndA,
                                        prayers = prayers,
                                        city = profile.locationCity,
                                        userName = profile.displayName,
                                        gender = gender
                                    )
                                },
                                onSaveSchedule = { dateKey, summary, tasks ->
                                    userVm.saveSchedule(dateKey, summary, tasks)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.PRAYERS.route) {
                            val benefitState by aiVm.prayerBenefitState.collectAsStateWithLifecycle()
                            PrayersScreen(
                                profile = profile,
                                prayers = prayers,
                                prayerBenefitState = benefitState,
                                isSpeaking = isSpeaking,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onSelectAdhanVoice = { voiceId ->
                                    userVm.updateProfileSettings { it.copy(preferredAdhanVoiceId = voiceId) }
                                },
                                onTriggerPrayerWakeAlert = { p, url ->
                                    userVm.triggerPrayerAlertPreview(p, url)
                                },
                                onRequestSpokenBenefit = { prayerName ->
                                    aiVm.speakPrayerBenefits(profile.displayName, gender, prayerName)
                                },
                                onStopSpeech = { soundEngine.stopSpeaking() },
                                onSaveAdhkar = { title, content ->
                                    userVm.saveItemToVault(SavedCategory.DUA, title, content, "أذكار الصلاة")
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.SAVED.route) {
                            SavedVaultScreen(
                                savedItems = savedItems,
                                bookmarks = bookmarks,
                                isAmbientPlaying = isAmbientPlaying,
                                onToggleAmbient = toggleAmbient,
                                onDeleteSavedItem = { userVm.deleteSavedItem(it) },
                                onDeleteBookmark = { s, a -> userVm.deleteQuranBookmark(s, a) },
                                onOpenSurahAyah = { sNum ->
                                    userVm.loadSurah(sNum)
                                    navController.navigate(AppSection.QURAN.route)
                                },
                                onSpeakText = { txt -> soundEngine.speakArabic(txt, gender) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }

                // "قوم صلي" Prayer Wake Alert Modal
                val activeAlert = prayerWakeAlert
                if (activeAlert != null) {
                    AlertDialog(
                        onDismissRequest = { userVm.dismissPrayerWakeAlert() },
                        containerColor = ObsidianBlack,
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Mosque, contentDescription = null, tint = BrightGold, modifier = Modifier.size(28.dp))
                                Text(
                                    text = "قوم صلي • حان وقت صلاة ${activeAlert.nameAr}",
                                    style = MaterialTheme.typography.titleLarge.copy(color = BrightGold, fontWeight = FontWeight.Bold)
                                )
                            }
                        },
                        text = {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianBlack,
                                border = BorderStroke(1.dp, RoyalGold)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "حيّ على الصلاة، حيّ على الفلاح",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 22.sp,
                                        color = SoftChampagne,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "الموعد: ${activeAlert.timeFormatted}\n${activeAlert.rakaatInfo}",
                                        color = IvoryText
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Royal3DButton(
                                text = "توجهت للصلاة — إيقاف التنبيه",
                                goldPrimary = true,
                                onClick = { userVm.dismissPrayerWakeAlert() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    )
                }
            }
        }
    }
}
