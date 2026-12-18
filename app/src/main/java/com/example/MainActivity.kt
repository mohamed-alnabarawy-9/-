package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.NetworkMonitor
import com.example.core.configureAppCheck
import com.example.data.AiIslamicRepository
import com.example.data.GitHubReleaseUpdate
import com.example.data.GitHubUpdateManager
import com.example.data.IslamicStaticCatalog
import com.example.data.QuranNetworkRepository
import com.example.data.SoundEngine
import com.example.data.UpdateCheckResult
import com.example.data.UserRepository
import com.example.data.VisualTafsirQuotaManager
import com.example.model.AppSection
import com.example.model.HighlightColor
import com.example.model.SavedCategory
import com.example.model.TafsirEntry
import com.example.model.UserGender
import com.example.ui.screens.ConceptCorrectionScreen
import com.example.ui.screens.DailyGrowthScreen
import com.example.ui.screens.DailyInfoScreen
import com.example.ui.screens.DuaScreen
import com.example.ui.screens.EmeraldIslamicBackdrop
import com.example.ui.screens.FirstTimeOnboardingScreen
import com.example.ui.screens.HadithScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LearnPrayerScreen
import com.example.ui.screens.PrayersScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.RecitationTestScreen
import com.example.ui.screens.Royal3DButton
import com.example.ui.screens.RoyalCard
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SheikhScreen
import com.example.ui.screens.VisualTafsirScreen
import com.example.ui.screens.VoiceQualityScreen
import com.example.ui.theme.AldeenAlIslamiTheme
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.DataUiState
import com.example.viewmodel.IslamicAiViewModel
import com.example.viewmodel.MainUserViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ROUTE_HOME = "home"
private const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        QuranNetworkRepository.initCache(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) {
            configureAppCheck(applicationContext, intent)
        }

        setContent {
            AldeenAlIslamiTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val soundEngine = remember { SoundEngine(context.applicationContext) }
    val networkMonitor = remember { NetworkMonitor(context.applicationContext) }
    val coroutineScope = rememberCoroutineScope()
    DisposableEffect(lifecycleOwner, networkMonitor) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                coroutineScope.launch(Dispatchers.IO) {
                    networkMonitor.isNetworkInterfaceConnected()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    DisposableEffect(soundEngine, networkMonitor) {
        onDispose {
            soundEngine.release()
            networkMonitor.unregister()
        }
    }

    val userVm: MainUserViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                MainUserViewModel(
                    userRepository = UserRepository(app),
                    soundEngine = soundEngine
                )
            }
        }
    )

    val aiVm: IslamicAiViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                IslamicAiViewModel(
                    aiRepository = AiIslamicRepository(),
                    soundEngine = soundEngine,
                    networkMonitor = networkMonitor,
                    visualTafsirQuotaManager = VisualTafsirQuotaManager(app)
                )
            }
        }
    )

    val profileState by userVm.profileState.collectAsStateWithLifecycle()
    val savedItemsState by userVm.savedItemsState.collectAsStateWithLifecycle()
    val bookmarksState by userVm.quranBookmarksState.collectAsStateWithLifecycle()
    val schedulesState by userVm.schedulesState.collectAsStateWithLifecycle()
    val networkStatus by aiVm.networkStatus.collectAsStateWithLifecycle()
    val isSpeaking by soundEngine.isSpeaking.collectAsStateWithLifecycle()
    val statusFeedback by userVm.statusFeedback.collectAsStateWithLifecycle()
    val prayerWakeAlert by userVm.showPrayerWakeAlert.collectAsStateWithLifecycle()
    val downloadedAdhanIds by userVm.downloadedAdhanIds.collectAsStateWithLifecycle()
    val downloadingAdhanId by userVm.downloadingAdhanId.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var pendingGitHubUpdate by remember { mutableStateOf<GitHubReleaseUpdate?>(null) }

    LaunchedEffect(statusFeedback) {
        val msg = statusFeedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            userVm.clearStatusFeedback()
        }
    }

    LaunchedEffect(Unit) {
        val release = withContext(Dispatchers.IO) {
            if (!GitHubUpdateManager.isAutoCheckEnabled(context)) return@withContext null
            val check = GitHubUpdateManager.checkLatestRelease(context)
            if (check is UpdateCheckResult.UpdateAvailable &&
                !GitHubUpdateManager.wasTagSkipped(context, check.release.tagName)
            ) {
                check.release
            } else {
                null
            }
        }
        if (release != null) {
            pendingGitHubUpdate = release
        }
    }

    when (val pState = profileState) {
        DataUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmeraldIslamicBackdrop()
                RoyalCard(modifier = Modifier.padding(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = RoyalGold)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "جارٍ تهيئة تطبيق الدين الإسلامي...",
                            color = BrightGold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        is DataUiState.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmeraldIslamicBackdrop()
                RoyalCard(modifier = Modifier.padding(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(pState.message, color = IvoryText, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(12.dp))
                        Royal3DButton(
                            text = "الدخول إلى التطبيق",
                            onClick = {
                                userVm.saveOnboardingAndProfile(
                                    displayName = "مسلم كريم",
                                    gender = UserGender.MALE,
                                    city = IslamicStaticCatalog.cities.first(),
                                    notifyPrayer = true,
                                    notifyDailyInfo = true,
                                    notifyDhikr = true,
                                    contextForAlarms = context
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        is DataUiState.Success -> {
            val profile = pState.data
            if (profile == null || !profile.onboardingCompleted) {
                FirstTimeOnboardingScreen(
                    onComplete = { name, gender, city, nPrayer, nDaily, nDhikr ->
                        userVm.saveOnboardingAndProfile(
                            displayName = name,
                            gender = gender,
                            city = city,
                            notifyPrayer = nPrayer,
                            notifyDailyInfo = nDaily,
                            notifyDhikr = nDhikr,
                            contextForAlarms = context
                        )
                    }
                )
            } else {
                val navController = rememberNavController()
                val currentBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = currentBackStackEntry?.destination?.route
                DisposableEffect(currentRoute) {
                    onDispose {
                        soundEngine.stopAllOnScreenExit()
                    }
                }
                val prayers = remember(
                    profile.latitude,
                    profile.longitude,
                    profile.prayerCalcMethod,
                    profile.prayerOffsetsCsv,
                    profile.locationTimeZoneId
                ) {
                    userVm.computePrayersForProfile(profile)
                }
                val gender = UserGender.fromRaw(profile.gender)
                val savedItems = (savedItemsState as? DataUiState.Success)?.data.orEmpty()
                val bookmarks = (bookmarksState as? DataUiState.Success)?.data.orEmpty()
                val schedules = (schedulesState as? DataUiState.Success)?.data.orEmpty()

                var tafsirTargetSurah by remember { mutableIntStateOf(12) } // Surah Yusuf default showcase
                var tafsirTargetAyah by remember { mutableIntStateOf(4) }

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
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                                onNavigateSection = { section -> navController.navigate(section.route) }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                profile = profile,
                                savedItems = savedItems,
                                bookmarks = bookmarks,
                                soundEngine = soundEngine,
                                onDeleteSavedItem = { userVm.deleteSavedItem(it) },
                                onDeleteBookmark = { s, a -> userVm.deleteQuranBookmark(s, a) },
                                onOpenSurahAyah = { sNum ->
                                    userVm.loadSurah(sNum)
                                    navController.navigate(AppSection.QURAN.route)
                                },
                                onSpeakText = { txt -> soundEngine.speakArabic(txt, gender) },
                                onPromptGitHubUpdate = { rel -> pendingGitHubUpdate = rel },
                                onSaveProfile = { updated ->
                                    userVm.updateProfileSettings(contextForAlarms = context) { updated }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppSection.LEARN_PRAYER.route) {
                            val prayerGuidanceMsgs by aiVm.prayerGuidanceMessages.collectAsStateWithLifecycle()
                            val isGuidanceStreaming by aiVm.isPrayerGuidanceStreaming.collectAsStateWithLifecycle()
                            val guidanceErr by aiVm.prayerGuidanceError.collectAsStateWithLifecycle()
                            LearnPrayerScreen(
                                soundEngine = soundEngine,
                                gender = gender,
                                prayerGuidanceMessages = prayerGuidanceMsgs,
                                isPrayerGuidanceStreaming = isGuidanceStreaming,
                                prayerGuidanceError = guidanceErr,
                                networkStatus = networkStatus,
                                onRetryNetworkCheck = { networkMonitor.isNetworkInterfaceConnected() },
                                onAskPrayerGuidance = { q, ctx ->
                                    aiVm.askPrayerGuidance(q, ctx, profile.displayName, gender)
                                },
                                onSaveLesson = { step ->
                                    userVm.saveItemToVault(
                                        category = SavedCategory.CORRECTION,
                                        title = step.titleAr,
                                        content = "${step.explanationAr}\n\n${step.exactAdhkarAr.joinToString(" • ")}",
                                        reference = step.sourceAr
                                    )
                                },
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
                            )
                        }

                        composable(AppSection.QURAN.route) {
                            val selectedSurah by userVm.selectedSurahNumber.collectAsStateWithLifecycle()
                            val ayahs by userVm.surahAyahs.collectAsStateWithLifecycle()
                            val isSurahLoading by userVm.isSurahLoading.collectAsStateWithLifecycle()
                            val playingKey by userVm.playingAyahKey.collectAsStateWithLifecycle()
                            val audioProgress by userVm.audioProgress.collectAsStateWithLifecycle()
                            val isAudioStreaming by userVm.isAudioStreaming.collectAsStateWithLifecycle()
                            val playbackStatus by userVm.quranPlaybackStatus.collectAsStateWithLifecycle()
                            val playbackError by userVm.playbackError.collectAsStateWithLifecycle()
                            val waveformLevels by userVm.waveformLevels.collectAsStateWithLifecycle()

                            QuranScreen(
                                profile = profile,
                                selectedSurahNumber = selectedSurah,
                                ayahs = ayahs,
                                isSurahLoading = isSurahLoading,
                                bookmarks = bookmarks,
                                playingAyahKey = playingKey,
                                audioProgress = audioProgress,
                                isAudioStreaming = isAudioStreaming,
                                playbackStatus = playbackStatus,
                                playbackError = playbackError,
                                waveformLevels = waveformLevels,
                                onSelectSurah = { userVm.loadSurah(it) },
                                onUpdateDisplayPrefs = { fontStyle, sizeSp, reciterId, readMode ->
                                    userVm.updateQuranDisplayPrefs(fontStyle, sizeSp, reciterId, readMode)
                                },
                                onBookmarkAyah = { ayah, color ->
                                    userVm.toggleAyahBookmark(ayah, color)
                                },
                                onPlayAyah = { ayah, reciter, autoCont ->
                                    userVm.playAyahRecitation(ayah, reciter, autoCont)
                                },
                                onPlayAyahRange = { startA, endA, reciter ->
                                    userVm.playAyahRange(startA, endA, reciter)
                                },
                                onStartFullSurah = { reciter, startAyah ->
                                    userVm.startFullSurahRecitation(reciter, startAyah)
                                },
                                onRestartSurahFromAyah = { reciter, ayahNum ->
                                    userVm.restartSurahFromAyah(reciter, ayahNum)
                                },
                                onPauseAudio = { userVm.pauseRecitation() },
                                onResumeAudio = { userVm.resumeRecitation() },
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
                            val quotaStatus by aiVm.visualTafsirQuotaStatus.collectAsStateWithLifecycle()
                            val rawSurahTafsirState by aiVm.surahTafsirState.collectAsStateWithLifecycle()
                            val mappedSurahTafsirState: AiTaskState<List<TafsirEntry>> = remember(rawSurahTafsirState) {
                                when (val st = rawSurahTafsirState) {
                                    AiTaskState.Idle -> AiTaskState.Idle
                                    AiTaskState.Loading -> AiTaskState.Loading
                                    is AiTaskState.Error -> st
                                    is AiTaskState.Success -> AiTaskState.Success(st.data.first)
                                }
                            }

                            LaunchedEffect(tafsirTargetSurah) {
                                userVm.loadSurah(tafsirTargetSurah)
                                aiVm.loadRealSurahTafsir(tafsirTargetSurah)
                            }

                            VisualTafsirScreen(
                                initialSurahNumber = tafsirTargetSurah,
                                initialAyahNumber = tafsirTargetAyah,
                                ayahsForSurah = ayahs,
                                profile = profile,
                                visualTafsirState = tafsirState,
                                visualTafsirQuotaStatus = quotaStatus,
                                surahTafsirState = mappedSurahTafsirState,
                                soundEngine = soundEngine,
                                gender = gender,
                                onSelectSurah = { s ->
                                    tafsirTargetSurah = s
                                    userVm.loadSurah(s)
                                },
                                onLoadRealTafsir = { sNum -> aiVm.loadRealSurahTafsir(sNum) },
                                onGenerateDailyVisualTafsir = { aiVm.generateDailyVisualTafsir() },
                                onRefreshQuota = { aiVm.refreshVisualTafsirQuota() },
                                onRequestVisualTafsir = { mode, name, sNum, aNum, ayahsList ->
                                    aiVm.loadVisualTafsir(mode, name, sNum, aNum, ayahsList)
                                },
                                onPlayRecitation = { ayah, reciter ->
                                    userVm.playAyahRecitation(ayah, reciter, autoContinue = false)
                                },
                                onSpeakNarrator = { txt -> soundEngine.speakArabic(txt, gender) },
                                onStopAudio = {
                                    userVm.stopRecitation()
                                    soundEngine.stopSpeaking()
                                },
                                onSaveTafsir = { title, content, ref ->
                                    userVm.saveItemToVault(SavedCategory.QURAN, title, content, ref)
                                },
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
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
                                soundEngine = soundEngine,
                                networkStatus = networkStatus,
                                onRetryNetworkCheck = { networkMonitor.isNetworkInterfaceConnected() },
                                userName = profile.displayName,
                                gender = gender,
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
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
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
                            val vCoachState by aiVm.voiceCoachState.collectAsStateWithLifecycle()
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
                                soundEngine = soundEngine,
                                gender = gender,
                                voiceCoachState = vCoachState,
                                networkStatus = networkStatus,
                                onRetryNetworkCheck = { networkMonitor.isNetworkInterfaceConnected() },
                                onAskVoiceCoach = { q, sName, aNum, lastFb ->
                                    aiVm.askVoiceCoach(q, sName, aNum, lastFb, profile.displayName, gender)
                                },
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
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
                            )
                        }

                        composable(AppSection.CONCEPT_CORRECTION.route) {
                            val checkState by aiVm.conceptCheckState.collectAsStateWithLifecycle()
                            ConceptCorrectionScreen(
                                conceptCheckState = checkState,
                                soundEngine = soundEngine,
                                gender = gender,
                                onVerifyConcept = { aiVm.verifyDailyConcept(it) },
                                onSaveCorrection = { item ->
                                    userVm.saveItemToVault(
                                        category = SavedCategory.CORRECTION,
                                        title = item.commonMistake,
                                        content = item.correctConcept,
                                        reference = item.evidence
                                    )
                                },
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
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
                                soundEngine = soundEngine,
                                gender = gender,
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
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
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
                                soundEngine = soundEngine,
                                gender = gender,
                                networkStatus = networkStatus,
                                onRetryNetworkCheck = { networkMonitor.isNetworkInterfaceConnected() },
                                onSendQuestion = { q ->
                                    aiVm.sendSheikhQuestion(q, profile.displayName, gender)
                                },
                                onSaveAnswer = { answer ->
                                    userVm.saveItemToVault(
                                        category = SavedCategory.SHEIKH,
                                        title = "فتوى وشرح من قسم اسأل الشيخ",
                                        content = answer,
                                        reference = "قسم اسأل الشيخ — الدين الإسلامي"
                                    )
                                },
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
                            )
                        }

                        composable(AppSection.HADITH.route) {
                            val hadithState by aiVm.hadithAiState.collectAsStateWithLifecycle()
                            HadithScreen(
                                hadithAiState = hadithState,
                                soundEngine = soundEngine,
                                gender = gender,
                                networkStatus = networkStatus,
                                onRetryNetworkCheck = { networkMonitor.isNetworkInterfaceConnected() },
                                onQueryHadithAi = { aiVm.queryHadith(it) },
                                onSpeakHadith = { txt -> soundEngine.speakArabic(txt, gender) },
                                onSaveHadith = { title, content, ref ->
                                    userVm.saveItemToVault(SavedCategory.HADITH, title, content, ref)
                                },
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
                            )
                        }

                        composable(AppSection.DUA.route) {
                            val duaState by aiVm.duaResultState.collectAsStateWithLifecycle()
                            val timingState by aiVm.duaTimingState.collectAsStateWithLifecycle()
                            val offlineSemanticDua by aiVm.offlineSemanticDuaResult.collectAsStateWithLifecycle()
                            DuaScreen(
                                duaResultState = duaState,
                                duaTimingState = timingState,
                                soundEngine = soundEngine,
                                offlineSemanticResult = offlineSemanticDua,
                                gender = gender,
                                networkStatus = networkStatus,
                                onRetryNetworkCheck = { networkMonitor.isNetworkInterfaceConnected() },
                                onFindDuas = { need ->
                                    aiVm.findDuasForNeed(need, profile.displayName, gender)
                                },
                                onRequestPreferredTimings = { aiVm.requestDuaPreferredTimings() },
                                onSpeakDua = { txt -> soundEngine.speakArabic(txt, gender) },
                                onSaveDua = { title, content, ref ->
                                    userVm.saveItemToVault(SavedCategory.DUA, title, content, ref)
                                },
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
                            )
                        }

                        composable(AppSection.DAILY_GROWTH.route) {
                            val qsState by aiVm.clarifyingQuestionsState.collectAsStateWithLifecycle()
                            val schedState by aiVm.generatedScheduleState.collectAsStateWithLifecycle()
                            val coachState by aiVm.growthCoachState.collectAsStateWithLifecycle()
                            DailyGrowthScreen(
                                city = profile.locationCity,
                                timeZoneId = profile.locationTimeZoneId.ifBlank { "Africa/Cairo" },
                                prayers = prayers,
                                questionsState = qsState,
                                scheduleState = schedState,
                                savedSchedules = schedules,
                                soundEngine = soundEngine,
                                gender = gender,
                                growthCoachState = coachState,
                                networkStatus = networkStatus,
                                onRetryNetworkCheck = { networkMonitor.isNetworkInterfaceConnected() },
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
                                onAskGrowthCoach = { q, g ->
                                    aiVm.askGrowthCoach(q, g, prayers, profile.displayName, gender)
                                },
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
                            )
                        }

                        composable(AppSection.PRAYERS.route) {
                            val benefitState by aiVm.prayerBenefitState.collectAsStateWithLifecycle()
                            PrayersScreen(
                                profile = profile,
                                prayers = prayers,
                                prayerBenefitState = benefitState,
                                isSpeaking = isSpeaking,
                                soundEngine = soundEngine,
                                downloadedAdhanIds = downloadedAdhanIds,
                                downloadingAdhanId = downloadingAdhanId,
                                onSelectAdhanVoice = { voiceId ->
                                    userVm.updateProfileSettings(contextForAlarms = context) {
                                        it.copy(preferredAdhanVoiceId = voiceId)
                                    }
                                },
                                onDownloadAdhan = { voice -> userVm.downloadAdhanOffline(voice) },
                                onDeleteOfflineAdhan = { voiceId -> userVm.deleteOfflineAdhan(voiceId) },
                                onTriggerPrayerWakeAlert = { p, url, voiceId ->
                                    userVm.triggerPrayerAlertPreview(p, url, voiceId)
                                },
                                onRequestSpokenBenefit = { prayerName ->
                                    aiVm.speakPrayerBenefits(profile.displayName, gender, prayerName)
                                },
                                onStopSpeech = { soundEngine.stopSpeaking() },
                                onSaveAdhkar = { title, content ->
                                    userVm.saveItemToVault(SavedCategory.DUA, title, content, "أذكار الصلاة")
                                },
                                onBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
                            )
                        }
                    }
                }

                // Fullscreen "قوم صلي" Ornate Mosque Prayer Wake Alert Overlay (matching d6a2b190.jpeg)
                val activeAlert = prayerWakeAlert
                if (activeAlert != null) {
                    val alertProgress by userVm.audioProgress.collectAsStateWithLifecycle()
                    val syncedPhrase = SoundEngine.computeAdhanPhraseForProgress(
                        fraction = alertProgress,
                        isFajr = activeAlert.id == "fajr"
                    )
                    Dialog(
                        onDismissRequest = { userVm.dismissPrayerWakeAlert() },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(EmeraldDeep)
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures { _, dragAmount ->
                                        if (dragAmount > 28f || dragAmount < -28f) {
                                            userVm.dismissPrayerWakeAlert()
                                        }
                                    }
                                }
                        ) {
                            com.example.ui.screens.AsyncDrawableImage(
                                drawableRes = R.drawable.img_bg_prayer_mihrab,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                targetMaxDimPx = 1080,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                EmeraldDeep.copy(alpha = 0.72f),
                                                Color(0xFF3E2D0F).copy(alpha = 0.38f),
                                                EmeraldDeep.copy(alpha = 0.90f)
                                            )
                                        )
                                    )
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 20.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "تنبيه الصلاة",
                                        tint = BrightGold,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ",
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontFamily = AmiriFontFamily,
                                            color = BrightGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 38.sp
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = EmeraldDeep.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, RoyalGold)
                                    ) {
                                        Text(
                                            text = syncedPhrase,
                                            fontFamily = AmiriFontFamily,
                                            color = SoftChampagne,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Ornate Golden Filigree Center Frame
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = EmeraldDeep.copy(alpha = 0.78f),
                                    border = BorderStroke(1.8.dp, BrightGold),
                                    shadowElevation = 14.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Canvas(modifier = Modifier.matchParentSize()) {
                                            val inset = 7.dp.toPx()
                                            drawRoundRect(
                                                color = RoyalGold.copy(alpha = 0.55f),
                                                topLeft = Offset(inset, inset),
                                                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                                style = Stroke(width = 1.dp.toPx())
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 22.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Mosque,
                                                contentDescription = null,
                                                tint = BrightGold,
                                                modifier = Modifier.size(34.dp)
                                            )
                                            Text(
                                                text = "قوم صلي • حان وقت صلاة ${activeAlert.nameAr}",
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontFamily = AmiriFontFamily,
                                                    color = BrightGold,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 25.sp
                                                ),
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "حيّ على الصلاة، حيّ على الفلاح",
                                                fontFamily = AmiriFontFamily,
                                                fontSize = 21.sp,
                                                color = SoftChampagne,
                                                textAlign = TextAlign.Center
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = EmeraldVelvet,
                                                border = BorderStroke(1.dp, RoyalGold)
                                            ) {
                                                Text(
                                                    text = "${activeAlert.timeFormatted} • ${profile.locationCity}",
                                                    color = BrightGold,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                                )
                                            }
                                            Text(
                                                text = activeAlert.rakaatInfo,
                                                color = IvoryText,
                                                fontSize = 13.sp,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Royal3DButton(
                                        text = "توجهت للصلاة — إيقاف التنبيه",
                                        goldPrimary = true,
                                        testTag = "dismiss_prayer_wake_alert",
                                        onClick = { userVm.dismissPrayerWakeAlert() },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "اسحب للإغلاق • Swipe to dismiss",
                                        color = SoftChampagne.copy(alpha = 0.85f),
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "الدين الإسلامي",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = AmiriFontFamily,
                                            color = RoyalGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Direct GitHub Release Update Confirmation Dialog
                val releaseToPrompt = pendingGitHubUpdate
                if (releaseToPrompt != null) {
                    AlertDialog(
                        onDismissRequest = { pendingGitHubUpdate = null },
                        containerColor = EmeraldDeep,
                        titleContentColor = BrightGold,
                        textContentColor = IvoryText,
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.CloudDownload,
                                contentDescription = null,
                                tint = BrightGold,
                                modifier = Modifier.size(30.dp)
                            )
                        },
                        title = {
                            Text(
                                text = "هل تريد تحديث هذا الملف من جيت هوب؟",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold
                                ),
                                textAlign = TextAlign.Center
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "الإصدار المتاح: ${releaseToPrompt.releaseTitle} (${releaseToPrompt.tagName})",
                                    color = SoftChampagne,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                if (releaseToPrompt.notes.isNotBlank()) {
                                    Text(
                                        text = releaseToPrompt.notes.take(260),
                                        color = MutedSandText,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp
                                    )
                                }
                                Text(
                                    text = "سيتم تنزيل ملف التحديث لتثبيته مباشرة فوق التطبيق دون حذف أي من بياناتك أو محفوظاتك.",
                                    color = IvoryText,
                                    fontSize = 12.5.sp
                                )
                            }
                        },
                        confirmButton = {
                            Royal3DButton(
                                text = "تحديث الآن",
                                icon = Icons.Filled.CloudDownload,
                                goldPrimary = true,
                                testTag = "github_update_confirm_button",
                                onClick = {
                                    val started = GitHubUpdateManager.startUpdateDownload(context, releaseToPrompt)
                                    pendingGitHubUpdate = null
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (started) {
                                                "بدأ تنزيل التحديث (${releaseToPrompt.tagName}) من جيت هوب. افتحه من التنزيلات للتثبيت."
                                            } else {
                                                "تعذّر بدء تنزيل التحديث، تأكد من رابط المستودع والاتصال."
                                            }
                                        )
                                    }
                                }
                            )
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    GitHubUpdateManager.markTagSkipped(context, releaseToPrompt.tagName)
                                    pendingGitHubUpdate = null
                                },
                                modifier = Modifier.testTag("github_update_dismiss_button")
                            ) {
                                Text("لاحقاً", color = MutedSandText, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                }
            }
        }
    }
}
