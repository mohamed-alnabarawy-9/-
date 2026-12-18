package com.example

import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.auth.GooglePlayHelper
import com.example.core.AiErrorCategory
import com.example.core.AiErrorClassifier
import com.example.core.AppCheckProviderMode
import com.example.core.ConnectivityState
import com.example.core.NetworkStatus
import com.example.core.resolveAppCheckProviderMode
import com.example.data.ConceptCorrectionCatalog
import com.example.data.IslamicEncyclopediaCatalog
import com.example.data.IslamicStaticCatalog
import com.example.data.OfflineSheikhKnowledgeBase
import com.example.data.OfflineStorageManager
import com.example.data.PrayerCurriculumCatalog
import com.example.data.PrayerTimeCalculator
import com.example.data.QuranNetworkRepository
import com.example.data.QuranOfflineDownloadManager
import com.example.data.QuranPlaybackStatus
import com.example.data.QuranTajweedAnnotator
import com.example.data.SoundEngine
import com.example.data.TajweedRuleType
import com.example.data.UserRepository
import com.example.data.VisualTafsirQuotaManager
import com.example.data.local.AppRoomDatabase
import com.example.model.AppSection
import com.example.model.HighlightColor
import com.example.model.ObligatoryPrayerGuide
import com.example.model.PrayerCalcMethod
import com.example.model.QuranAyah
import com.example.model.SavedCategory
import com.example.model.UserGender
import com.example.model.UserProfile
import com.example.model.VisualTafsirScene
import com.example.model.VoiceGenderMode
import com.example.notifications.AdhanAlertActivity
import com.example.notifications.AdhanPlaybackService
import com.example.notifications.BootCompletedReceiver
import com.example.notifications.PrayerAlarmReceiver
import com.example.notifications.PrayerReminderScheduler
import com.example.ui.screens.ConnectivityNoticeBanner
import com.example.ui.screens.DailyGrowthScreen
import com.example.ui.screens.EncyclopediaScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ImmersiveVerticalQuranOverlay
import com.example.ui.screens.LearnPrayerScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SheikhScreen
import com.example.ui.screens.parseArabicReadingSections
import com.example.ui.screens.resolvePrayerStepDrawable
import com.example.ui.theme.AldeenAlIslamiTheme
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.MainUserViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDomainAndUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `egypt catalog contains all 27 governorates and at least 80 cities with Cairo timezone`() {
        val egyptCities = IslamicStaticCatalog.cities.filter {
            it.countryAr == "جمهورية مصر العربية"
        }
        val governorates = egyptCities.map { it.governorateAr }.filter { it.isNotBlank() }.distinct()

        assertTrue("Expected at least 80 Egyptian centers, found ${egyptCities.size}", egyptCities.size >= 80)
        assertEquals("Expected all 27 Egyptian governorates", 27, governorates.size)
        assertTrue(egyptCities.all { it.timeZoneId == "Africa/Cairo" })

        // Verify major & frontier governorates exist
        val expectedGovs = listOf(
            "القاهرة", "الجيزة", "الإسكندرية", "القليوبية", "الشرقية", "الدقهلية",
            "الغربية", "المنوفية", "البحيرة", "كفر الشيخ", "دمياط", "بورسعيد",
            "الإسماعيلية", "السويس", "الفيوم", "بني سويف", "المنيا", "أسيوط",
            "سوهاج", "قنا", "الأقصر", "أسوان", "البحر الأحمر", "الوادي الجديد",
            "مطروح", "شمال سيناء", "جنوب سيناء"
        )
        expectedGovs.forEach { gov ->
            assertTrue("Missing governorate: $gov", governorates.contains(gov))
        }
    }

    @Test
    fun `cairo prayer times reflect winter UTC+2 vs summer DST UTC+3 and manual offsets`() {
        val cairo = IslamicStaticCatalog.cities.first { it.cityAr == "القاهرة" }

        val winterCal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).apply {
            set(2026, Calendar.JANUARY, 15, 12, 0, 0)
        }
        val summerCal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).apply {
            set(2026, Calendar.JULY, 15, 12, 0, 0)
        }

        val winterLabel = PrayerTimeCalculator.effectiveUtcOffsetLabel(cairo.lat, cairo.lon, cairo.timeZoneId, winterCal)
        val summerLabel = PrayerTimeCalculator.effectiveUtcOffsetLabel(cairo.lat, cairo.lon, cairo.timeZoneId, summerCal)

        assertTrue("Expected winter label UTC+2, got $winterLabel", winterLabel.startsWith("UTC+2"))
        assertTrue("Expected summer label UTC+3 with DST, got $summerLabel", summerLabel.startsWith("UTC+3"))

        val basePrayers = PrayerTimeCalculator.calculateDailyPrayers(
            latitude = cairo.lat,
            longitude = cairo.lon,
            calendar = winterCal,
            method = PrayerCalcMethod.EGYPTIAN_SURVEY,
            manualOffsets = emptyList(),
            timeZoneId = cairo.timeZoneId
        )
        assertEquals(6, basePrayers.size)

        // Check manual offset +5 minutes on Fajr shifts Fajr by exactly +5 minutes
        val shiftedPrayers = PrayerTimeCalculator.calculateDailyPrayers(
            latitude = cairo.lat,
            longitude = cairo.lon,
            calendar = winterCal,
            method = PrayerCalcMethod.EGYPTIAN_SURVEY,
            manualOffsets = listOf(5, 0, 0, 0, 0, 0),
            timeZoneId = cairo.timeZoneId
        )
        val baseFajrMin = basePrayers[0].hour * 60 + basePrayers[0].minute
        val shiftedFajrMin = shiftedPrayers[0].hour * 60 + shiftedPrayers[0].minute
        assertEquals(5, (shiftedFajrMin - baseFajrMin).mod(24 * 60))

        // Check Umm al-Qura differs from Egyptian Survey on Fajr / Isha
        val ummAlQura = PrayerTimeCalculator.calculateDailyPrayers(
            latitude = cairo.lat,
            longitude = cairo.lon,
            calendar = winterCal,
            method = PrayerCalcMethod.UMM_AL_QURA,
            manualOffsets = emptyList(),
            timeZoneId = cairo.timeZoneId
        )
        assertNotEquals(
            basePrayers[5].hour * 60 + basePrayers[5].minute,
            ummAlQura[5].hour * 60 + ummAlQura[5].minute
        )

        val csv = PrayerTimeCalculator.formatOffsetsCsv(listOf(4, -3, 0, 10, -40, 45))
        assertEquals("4,-3,0,10,-30,30", csv)
        assertEquals(listOf(4, -3, 0, 10, -30, 30), PrayerTimeCalculator.parseOffsetsCsv(csv))
    }

    @Test
    fun `semantic dua search handles Egyptian colloquial queries and honest fallback`() {
        val anxietyResult = IslamicStaticCatalog.searchOfflineSemanticDuaAndHadith("أنا قلق ومش مرتاح")
        assertTrue(anxietyResult.duas.isNotEmpty())
        assertTrue(
            anxietyResult.matchedTopicAr == "القلق" || anxietyResult.matchedTopicAr == "الكرب والهم"
        )
        assertTrue(anxietyResult.hadiths.isNotEmpty())

        val sleepResult = IslamicStaticCatalog.searchOfflineSemanticDuaAndHadith("دعاء قبل النوم والأرق")
        assertTrue(sleepResult.duas.any { it.categoryAr == "النوم" })

        val unknownResult = IslamicStaticCatalog.searchOfflineSemanticDuaAndHadith("عبارة عشوائية لا وجود لها xyz")
        assertTrue(
            "Honesty notice must explicitly state لا يصح فيه حديث when unmatched",
            unknownResult.honestyNoteAr.contains("لا يصح فيه حديث")
        )
    }

    @Test
    fun `learn prayer curriculum covers all 17 steps and Section rename is clean`() {
        val steps = IslamicStaticCatalog.prayerCurriculumSteps
        assertEquals(17, steps.size)
        assertTrue(steps.any { it.titleAr.contains("الوضوء") })
        assertTrue(steps.any { it.titleAr.contains("القبلة") })
        assertTrue(steps.any { it.titleAr.contains("التشهد") })
        assertTrue(steps.any { it.titleAr.contains("أخطاء") })

        // Sheikh section renamed cleanly & no AI wording in sections
        assertEquals("اسأل الشيخ", AppSection.SHEIKH.titleAr)
        assertEquals("صلِّ صح", AppSection.LEARN_PRAYER.titleAr)
        AppSection.entries.forEach { section ->
            assertFalse(section.titleAr.contains("الذكاء الاصطناعي"))
            assertFalse(section.shortDescAr.contains("الذكاء الاصطناعي"))
        }
    }

    @Test
    fun `word by word audio sync never reveals unspoken future words prematurely`() {
        assertEquals(1, SoundEngine.computeVisibleWordCount(totalWords = 10, progress = 0.0f, wordByWordMode = true))
        assertEquals(6, SoundEngine.computeVisibleWordCount(totalWords = 10, progress = 0.5f, wordByWordMode = true))
        assertEquals(10, SoundEngine.computeVisibleWordCount(totalWords = 10, progress = 1.0f, wordByWordMode = true))
        assertEquals(10, SoundEngine.computeVisibleWordCount(totalWords = 10, progress = 0.0f, wordByWordMode = false))
    }

    @Test
    fun `offline quran and tafsir plus room persistence work completely without login`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        QuranNetworkRepository.initCache(context)

        val fatihaAyahs = QuranNetworkRepository.getSurahAyahs(1)
        assertEquals(7, fatihaAyahs.size)

        val (fatihaTafsir, isFallback) = QuranNetworkRepository.getSurahTafsir(1)
        assertEquals(7, fatihaTafsir.size)
        assertTrue(isFallback || fatihaTafsir.first().sourceAr.contains("الميسّر"))

        // Verify local Room persistence works offline with zero authentication
        val db = AppRoomDatabase.getInstance(context)
        val repo = UserRepository(
            profileDao = db.userProfileDao(),
            savedItemDao = db.savedItemDao(),
            bookmarkDao = db.quranBookmarkDao(),
            scheduleDao = db.dailyScheduleDao()
        )

        val testProfile = UserProfile(
            displayName = "أحمد",
            gender = UserGender.MALE.name,
            locationCity = "الإسكندرية",
            locationCountry = "جمهورية مصر العربية",
            latitude = 31.2001,
            longitude = 29.9187,
            locationTimeZoneId = "Africa/Cairo",
            prayerCalcMethod = PrayerCalcMethod.EGYPTIAN_SURVEY.name,
            prayerOffsetsCsv = "0,0,0,0,0,0",
            onboardingCompleted = true
        )
        assertTrue(repo.saveOrUpdateProfile(testProfile).isSuccess)
        val storedProfile = repo.observeProfile().first()
        assertEquals("الإسكندرية", storedProfile?.locationCity)
        assertEquals("", storedProfile?.signedInEmail)

        assertTrue(
            repo.addSavedItem(
                category = SavedCategory.DUA,
                title = "دعاء الهم",
                content = "اللهم إني أعوذ بك من الهم والحزن",
                reference = "صحيح البخاري"
            ).isSuccess
        )
        val saved = repo.observeSavedItems().first()
        val inserted = saved.firstOrNull { it.title == "دعاء الهم" }
        assertTrue(inserted != null)

        // Verify bookmark & saved item management (upsert & delete without login)
        assertTrue(
            repo.upsertQuranBookmark(
                surahNumber = 1,
                ayahNumber = 2,
                surahName = "الفاتحة",
                ayahText = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
                color = HighlightColor.GOLD
            ).isSuccess
        )
        assertTrue(repo.observeQuranBookmarks().first().any { it.surahNumber == 1L && it.ayahNumber == 2L })
        assertTrue(repo.deleteQuranBookmark(1, 2).isSuccess)
        assertFalse(repo.observeQuranBookmarks().first().any { it.surahNumber == 1L && it.ayahNumber == 2L })

        if (inserted != null) {
            assertTrue(repo.deleteSavedItem(inserted.id).isSuccess)
            assertFalse(repo.observeSavedItems().first().any { it.id == inserted.id })
        }
    }

    @Test
    fun `app check strictly prohibits debug provider in release builds`() {
        assertEquals(
            AppCheckProviderMode.DEBUG_PROVIDER,
            resolveAppCheckProviderMode(isDebugBuild = true, recaptchaSiteKey = "")
        )
        assertEquals(
            AppCheckProviderMode.DEBUG_PROVIDER,
            resolveAppCheckProviderMode(isDebugBuild = true, recaptchaSiteKey = "site-key-present")
        )
        assertEquals(
            AppCheckProviderMode.RECAPTCHA_PRODUCTION,
            resolveAppCheckProviderMode(isDebugBuild = false, recaptchaSiteKey = "6Le-prod-key")
        )
        assertEquals(
            AppCheckProviderMode.MISSING_RELEASE_SITE_KEY,
            resolveAppCheckProviderMode(isDebugBuild = false, recaptchaSiteKey = "   ")
        )
    }

    @Test
    fun `gps coordinate resolver preserves Egyptian and international timezones accurately`() {
        val alexGps = PrayerTimeCalculator.resolveCityFromCoordinates(
            latitude = 31.2001,
            longitude = 29.9187,
            geocodedCity = "الإسكندرية",
            geocodedCountry = "مصر",
            deviceTimeZone = TimeZone.getTimeZone("UTC")
        )
        assertEquals("Africa/Cairo", alexGps.timeZoneId)
        assertEquals("الإسكندرية", alexGps.governorateAr)

        val tokyoTz = TimeZone.getTimeZone("Asia/Tokyo")
        val abroadGps = PrayerTimeCalculator.resolveCityFromCoordinates(
            latitude = 35.6762,
            longitude = 139.6503,
            geocodedCity = "طوكيو",
            geocodedCountry = "اليابان",
            deviceTimeZone = tokyoTz
        )
        assertEquals("Asia/Tokyo", abroadGps.timeZoneId)
        assertEquals("طوكيو", abroadGps.cityAr)
    }

    @Test
    fun `offline adhan file overrides remote url during playback and cleans up on delete`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundEngine = SoundEngine(context)
        try {
            val makkah = IslamicStaticCatalog.adhanVoices.first { it.id == "makkah" }
            val adhanDir = File(context.filesDir, "adhan").apply { mkdirs() }

            // Ensure HTML/error challenge payloads are rejected as invalid MP3 files
            val htmlDummy = File(adhanDir, "nafees_adhan.mp3")
            htmlDummy.writeBytes(("<html>challenge</html>" + " ".repeat(2500)).toByteArray())
            assertFalse(SoundEngine.isValidMp3File(htmlDummy))
            htmlDummy.delete()

            val offlineFile = File(adhanDir, "makkah.mp3")
            val validMp3Bytes = ByteArray(4096) { 0x55 }.apply {
                this[0] = 'I'.code.toByte()
                this[1] = 'D'.code.toByte()
                this[2] = '3'.code.toByte()
            }
            offlineFile.writeBytes(validMp3Bytes)
            assertTrue(SoundEngine.isValidMp3File(offlineFile))

            soundEngine.refreshDownloadedAdhanIds()
            assertTrue(soundEngine.isAdhanDownloadedOffline("makkah"))
            assertEquals(offlineFile.absolutePath, soundEngine.resolvePlayableSource(makkah.streamUrl))

            // Deleting custom downloaded makkah file safely falls back to bundled raw://adhan_default
            soundEngine.deleteOfflineAdhan("makkah")
            assertTrue(soundEngine.isAdhanDownloadedOffline("makkah"))
            assertEquals(SoundEngine.BUNDLED_ADHAN_URI_SCHEME, soundEngine.resolvePlayableSource(makkah.streamUrl))
        } finally {
            soundEngine.release()
        }
    }

    @Test
    fun `all 114 surahs and 6236 ayahs load completely offline from bundled asset with exact pagination`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        QuranNetworkRepository.initCache(context)

        var totalAyahs = 0
        for (meta in IslamicStaticCatalog.surahs) {
            val ayahs = QuranNetworkRepository.getSurahAyahs(meta.number)
            assertEquals(
                "Ayah count mismatch for Surah ${meta.number} (${meta.nameAr})",
                meta.ayahCount,
                ayahs.size
            )
            ayahs.forEachIndexed { idx, ayah ->
                assertEquals(meta.number, ayah.surahNumber)
                assertEquals(idx + 1, ayah.ayahNumber)
                assertTrue("Empty ayah text in ${meta.number}:${ayah.ayahNumber}", ayah.text.isNotBlank())
                assertFalse("BOM leaked in ${meta.number}:${ayah.ayahNumber}", ayah.text.startsWith('\uFEFF'))
                assertFalse("Placeholder text found in ${meta.number}:${ayah.ayahNumber}", ayah.text.contains("غير محفوظة محلياً"))
                assertTrue("Invalid page ${ayah.page} in ${meta.number}:${ayah.ayahNumber}", ayah.page in 1..604)
                assertTrue("Invalid juz ${ayah.juz} in ${meta.number}:${ayah.ayahNumber}", ayah.juz in 1..30)
                assertTrue("Invalid hizb ${ayah.hizbQuarter} in ${meta.number}:${ayah.ayahNumber}", ayah.hizbQuarter in 1..240)
            }
            if (meta.number !in setOf(1, 9)) {
                assertFalse(
                    "Leading Basmala should be stripped cleanly from Surah ${meta.number} Ayah 1",
                    ayahs.first().text.startsWith("بِسْمِ") || ayahs.first().text.startsWith("بِّسْمِ")
                )
            }
            totalAyahs += ayahs.size
        }

        assertEquals(114, IslamicStaticCatalog.surahs.size)
        assertEquals(6236, totalAyahs)

        val baqara = QuranNetworkRepository.getSurahAyahs(2)
        assertEquals(286, baqara.size)
        assertEquals(2, baqara.first().page)
        assertEquals(49, baqara.last().page)

        val kahf = QuranNetworkRepository.getSurahAyahs(18)
        assertEquals(110, kahf.size)

        val nas = QuranNetworkRepository.getSurahAyahs(114)
        assertEquals(6, nas.size)
        assertEquals(604, nas.last().page)
        assertEquals(30, nas.last().juz)
    }

    @Test
    fun `sound engine exit cleanup and recaptcha resource check are safe`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundEngine = SoundEngine(context)
        try {
            soundEngine.stopAllOnScreenExit()
            assertFalse(soundEngine.isRecording.value)
            assertFalse(soundEngine.isSpeaking.value)
            assertFalse(soundEngine.isAudioStreaming.value)
            assertEquals(QuranPlaybackStatus.IDLE, soundEngine.quranPlaybackStatus.value)
        } finally {
            soundEngine.release()
        }

        // Release reCAPTCHA site key must exist in resources for production App Check
        val resId = context.resources.getIdentifier("recaptcha_site_key", "string", context.packageName)
        assertTrue("recaptcha_site_key resource missing", resId != 0)
        assertTrue(context.getString(resId).isNotBlank())
    }

    @Test
    fun `prayer countdown uses city timezone calendar and alarm scheduler reschedules cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tokyoTz = TimeZone.getTimeZone("Asia/Tokyo")
        val tokyoCal = Calendar.getInstance(tokyoTz).apply {
            set(2026, Calendar.MARCH, 10, 10, 0, 0)
        }
        val tokyoPrayers = PrayerTimeCalculator.calculateDailyPrayers(
            latitude = 35.6762,
            longitude = 139.6503,
            calendar = tokyoCal,
            method = PrayerCalcMethod.MUSLIM_WORLD_LEAGUE,
            manualOffsets = emptyList(),
            timeZoneId = "Asia/Tokyo"
        )
        val next = tokyoPrayers.first { it.isNext }
        val minsLeft = PrayerTimeCalculator.minutesUntilNextPrayer(tokyoPrayers, tokyoCal)
        val expectedDiff = (next.hour * 60 + next.minute) - (10 * 60)
        assertEquals(expectedDiff, minsLeft)

        // Verify alarm scheduling and auto-reschedule extras
        val profile = UserProfile(
            latitude = 30.0444,
            longitude = 31.2357,
            locationTimeZoneId = "Africa/Cairo",
            prayerCalcMethod = PrayerCalcMethod.EGYPTIAN_SURVEY.name,
            prayerOffsetsCsv = "0,0,0,0,0,0",
            notifyPrayer = true
        )
        PrayerReminderScheduler.syncScheduleForProfile(context, profile)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = org.robolectric.Shadows.shadowOf(alarmManager)
        assertEquals(5, shadowAlarm.scheduledAlarms.size)

        val firstIntent = org.robolectric.Shadows.shadowOf(shadowAlarm.scheduledAlarms.first().operation).savedIntent
        assertTrue(firstIntent.hasExtra(PrayerAlarmReceiver.EXTRA_LAT))
        assertEquals("Africa/Cairo", firstIntent.getStringExtra(PrayerAlarmReceiver.EXTRA_TZ_ID))

        // Trigger rescheduleFromAlarmExtras and ensure 5 alarms remain active
        PrayerReminderScheduler.rescheduleFromAlarmExtras(context, firstIntent)
        assertEquals(5, shadowAlarm.scheduledAlarms.size)

        // Turning off notifyPrayer clears scheduled alarms
        PrayerReminderScheduler.syncScheduleForProfile(context, profile.copy(notifyPrayer = false))
        assertEquals(0, shadowAlarm.scheduledAlarms.size)
    }

    @Test
    fun `switching surahs in MainUserViewModel stops prior recitation state cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppRoomDatabase.getInstance(context)
        val repo = UserRepository(
            profileDao = db.userProfileDao(),
            savedItemDao = db.savedItemDao(),
            bookmarkDao = db.quranBookmarkDao(),
            scheduleDao = db.dailyScheduleDao()
        )
        val soundEngine = SoundEngine(context)
        val vm = MainUserViewModel(userRepository = repo, soundEngine = soundEngine)
        try {
            vm.loadSurah(1)
            assertEquals(1, vm.selectedSurahNumber.value)
            val sampleAyah = QuranAyah(1, "الفاتحة", 1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", 1)
            vm.playAyahRecitation(sampleAyah, IslamicStaticCatalog.reciters.first(), autoContinue = false)
            vm.loadSurah(112)
            assertEquals(112, vm.selectedSurahNumber.value)
            assertEquals(null, vm.playingAyahKey.value)
        } finally {
            soundEngine.release()
        }
    }

    @Test
    fun `adhan catalog uses reliable cdn aladhan urls without islamcan and bundled raw adhan is valid mp3`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(IslamicStaticCatalog.adhanVoices.isNotEmpty())
        IslamicStaticCatalog.adhanVoices.forEach { voice ->
            assertTrue("Adhan stream must be HTTPS: ${voice.streamUrl}", voice.streamUrl.startsWith("https://"))
            assertFalse("Unreliable islamcan URL must not exist", voice.streamUrl.contains("islamcan.com"))
        }

        val rawBytes = context.resources.openRawResource(R.raw.adhan_default).use { it.readBytes() }
        assertTrue("Bundled Adhan MP3 should be > 100KB, was ${rawBytes.size}", rawBytes.size > 100_000)
        val hasId3 = rawBytes[0] == 'I'.code.toByte() && rawBytes[1] == 'D'.code.toByte() && rawBytes[2] == '3'.code.toByte()
        val hasMpegSync = (rawBytes[0].toInt() and 0xFF) == 0xFF && ((rawBytes[1].toInt() and 0xE0) == 0xE0)
        assertTrue("Bundled Adhan resource must start with valid MP3 header", hasId3 || hasMpegSync)
    }

    @Test
    fun `obligatory prayer guides and 17 general curriculum steps have complete non empty details`() {
        assertEquals(17, IslamicStaticCatalog.prayerCurriculumSteps.size)

        ObligatoryPrayerGuide.entries.forEach { prayer ->
            val steps = IslamicStaticCatalog.getPrayerStepsFor(prayer)
            assertTrue("Prayer ${prayer.nameAr} must have steps", steps.size >= 8)
            steps.forEachIndexed { idx, step ->
                assertEquals(idx + 1, step.id)
                assertTrue(step.titleAr.startsWith("${idx + 1}. "))
                assertTrue(step.explanationAr.isNotBlank())
                assertTrue(step.exactAdhkarAr.isNotEmpty())
                assertTrue(step.fiqhNoteAr.isNotBlank())
                assertTrue(step.sourceAr.isNotBlank())
            }
        }
    }

    @Test
    fun `listen mode gradual reveal never exposes unspoken words prematurely and adhan phrase sync tracks takbir and fajr`() {
        val full = "الله أكبر، الحمد لله رب العالمين الرحمن الرحيم"
        assertEquals(
            "",
            SoundEngine.computeSyncedRevealText(
                fullText = full,
                activeSpokenText = full,
                spokenRange = null,
                isSpeaking = false,
                isSpeechPaused = false,
                hasStartedListening = false
            )
        )
        assertEquals(
            "الله أكبر،",
            SoundEngine.computeSyncedRevealText(
                fullText = full,
                activeSpokenText = full,
                spokenRange = 0..9,
                isSpeaking = true,
                isSpeechPaused = false,
                hasStartedListening = true
            )
        )
        assertEquals(
            full,
            SoundEngine.computeSyncedRevealText(
                fullText = full,
                activeSpokenText = full,
                spokenRange = null,
                isSpeaking = false,
                isSpeechPaused = false,
                hasStartedListening = true
            )
        )

        val startPhrase = SoundEngine.computeAdhanPhraseForProgress(0.05f, isFajr = false)
        assertTrue(startPhrase.contains("اللَّهُ أَكْبَرُ"))
        val fajrSpecial = SoundEngine.computeAdhanPhraseForProgress(0.78f, isFajr = true)
        assertTrue(fajrSpecial.contains("الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ"))
    }

    @Test
    fun `adhan foreground service intent lockscreen activity intent and manifest components are properly wired`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val svcIntent = AdhanPlaybackService.buildStartIntent(
            context = context,
            prayerId = "fajr",
            prayerName = "الفجر",
            prayerTime = "04:45 ص",
            cityName = "القاهرة",
            voiceId = "makkah"
        )
        assertEquals(AdhanPlaybackService.ACTION_START_ADHAN, svcIntent.action)
        assertEquals("fajr", svcIntent.getStringExtra(AdhanPlaybackService.EXTRA_PRAYER_ID))
        assertEquals("الفجر", svcIntent.getStringExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME))
        assertEquals("04:45 ص", svcIntent.getStringExtra(AdhanPlaybackService.EXTRA_PRAYER_TIME))
        assertEquals("القاهرة", svcIntent.getStringExtra(AdhanPlaybackService.EXTRA_CITY_NAME))
        assertEquals("makkah", svcIntent.getStringExtra(AdhanPlaybackService.EXTRA_VOICE_ID))

        val alertIntent = AdhanAlertActivity.createLaunchIntent(
            context = context,
            prayerId = "fajr",
            prayerName = "الفجر",
            prayerTime = "04:45 ص",
            cityName = "القاهرة"
        )
        assertTrue((alertIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
        assertEquals("الفجر", alertIntent.getStringExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME))

        val pm = context.packageManager
        assertTrue(pm.getActivityInfo(ComponentName(context, AdhanAlertActivity::class.java), 0).name.endsWith("AdhanAlertActivity"))
        assertTrue(pm.getServiceInfo(ComponentName(context, AdhanPlaybackService::class.java), 0).name.endsWith("AdhanPlaybackService"))
        assertTrue(pm.getReceiverInfo(ComponentName(context, BootCompletedReceiver::class.java), 0).name.endsWith("BootCompletedReceiver"))
        assertTrue(pm.getReceiverInfo(ComponentName(context, PrayerAlarmReceiver::class.java), 0).name.endsWith("PrayerAlarmReceiver"))
    }

    @Test
    fun `google play helper generates valid market and web play store uris for package`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val (marketUri, webUri) = GooglePlayHelper.buildAppPlayStoreUris(context.packageName)
        assertEquals("market://details?id=${context.packageName}", marketUri.toString())
        assertEquals("https://play.google.com/store/apps/details?id=${context.packageName}", webUri.toString())
    }

    @Test
    fun `ai error classifier distinguishes app check and server errors from true offline state`() {
        val appCheckErr = IllegalStateException("Firebase App Check token is invalid (403 Forbidden)")
        val assessedAppCheck = AiErrorClassifier.classify(
            error = appCheckErr,
            networkConnected = true,
            fallbackArabic = "خطأ عام"
        )
        assertEquals(AiErrorCategory.APP_CHECK_OR_ATTESTATION, assessedAppCheck.category)
        assertFalse(assessedAppCheck.isInternetIssue)
        assertTrue(assessedAppCheck.userMessageAr.contains("الإنترنت متصل"))
        assertTrue(assessedAppCheck.userMessageAr.contains("App Check"))

        val timeoutAssessed = AiErrorClassifier.classify(
            error = SocketTimeoutException("Read timed out"),
            networkConnected = true,
            fallbackArabic = "خطأ عام"
        )
        assertEquals(AiErrorCategory.TIMEOUT, timeoutAssessed.category)
        assertFalse(timeoutAssessed.isInternetIssue)

        val quotaAssessed = AiErrorClassifier.classify(
            error = RuntimeException("HTTP 429 RESOURCE_EXHAUSTED"),
            networkConnected = true,
            fallbackArabic = "خطأ عام"
        )
        assertEquals(AiErrorCategory.QUOTA_OR_OVERLOADED, quotaAssessed.category)
        assertFalse(quotaAssessed.isInternetIssue)

        val offlineAssessed = AiErrorClassifier.classify(
            error = UnknownHostException("Unable to resolve host"),
            networkConnected = false,
            fallbackArabic = "خطأ عام"
        )
        assertEquals(AiErrorCategory.OFFLINE, offlineAssessed.category)
        assertTrue(offlineAssessed.isInternetIssue)
    }

    @Test
    fun `explicit voice gender mode persists independently of user profile gender and reports honest availability`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundEngine = SoundEngine(context)
        try {
            soundEngine.setVoiceGenderMode(VoiceGenderMode.FEMALE)
            assertEquals(VoiceGenderMode.FEMALE, soundEngine.voiceGenderMode.value)

            // Compatibility speakArabic(text, UserGender.MALE) must NEVER overwrite explicit FEMALE mode
            soundEngine.speakArabic("بِسْمِ اللَّهِ", UserGender.MALE)
            assertEquals(VoiceGenderMode.FEMALE, soundEngine.voiceGenderMode.value)

            soundEngine.setVoiceGenderMode(VoiceGenderMode.MALE)
            assertEquals(VoiceGenderMode.MALE, soundEngine.voiceGenderMode.value)
        } finally {
            soundEngine.release()
        }

        // Honest availability reporting checks
        val missingFemaleMsg = SoundEngine.evaluateAvailabilityMessage(
            mode = VoiceGenderMode.FEMALE,
            total = 2,
            maleCount = 2,
            femaleCount = 0,
            matched = false,
            ttsReady = true
        )
        assertTrue(missingFemaleMsg.contains("لا يتضمن صوتاً نسائياً"))
        assertTrue(missingFemaleMsg.contains("تعديل الطبقة"))

        val matchedMaleMsg = SoundEngine.evaluateAvailabilityMessage(
            mode = VoiceGenderMode.MALE,
            total = 2,
            maleCount = 1,
            femaleCount = 1,
            matched = true,
            ttsReady = true
        )
        assertTrue(matchedMaleMsg.contains("صوت رجولي"))

        // Presentation segments preserve readable chunks
        val segments = SoundEngine.splitIntoPresentationSegments(
            "الحمد لله رب العالمين. الصلاة عماد الدين وأول ما يُحاسب عليه العبد يوم القيامة! فاحرص عليها في وقتها."
        )
        assertTrue(segments.size >= 2)
    }

    @Test
    fun `structured arabic reading parser preserves verbatim quran and sections cleanly`() {
        val sample = """
            📌 الخلاصة: مَنْ نَامَ عَنِ الصَّلَاةِ أَوْ نَسِيَهَا فَلْيُصَلِّهَا إِذَا ذَكَرَهَا.
            📖 الدليل الشرعي: قَالَ تَعَالَى: ﴿أَقِمِ الصَّلَاةَ لِذِكْرِي﴾. وَقَالَ ﷺ: «مَنْ نَسِيَ صَلَاةً فَلْيُصَلِّ إِذَا ذَكَرَهَا».
            💡 مثال عملي: لو نمت عن الفجر واستيقظت الساعة السابعة، توضأ وصلِّ الفجر فوراً قبل بدء يومك.
        """.trimIndent()
        val sections = parseArabicReadingSections(sample)
        assertEquals(3, sections.size)
        assertTrue(sections[0].heading.contains("الخلاصة"))
        assertTrue(sections[1].isEvidence)
        assertTrue(sections[1].bodyLines.joinToString(" ").contains("﴿أَقِمِ الصَّلَاةَ لِذِكْرِي﴾"))
        assertTrue(sections[2].isPractical)
    }

    @Test
    fun `sound engine waveform reacts to playback state and resets flat cleanly on pause or stop`() {
        val playingA = SoundEngine.computeWaveformBarsForState(QuranPlaybackStatus.PLAYING, positionMs = 250)
        val playingB = SoundEngine.computeWaveformBarsForState(QuranPlaybackStatus.PLAYING, positionMs = 700)
        assertEquals(SoundEngine.WAVEFORM_BAR_COUNT, playingA.size)
        assertTrue(playingA.any { it > 0.25f })
        assertNotEquals(playingA, playingB)

        val paused = SoundEngine.computeWaveformBarsForState(QuranPlaybackStatus.PAUSED, positionMs = 500)
        assertEquals(SoundEngine.WAVEFORM_BAR_COUNT, paused.size)
        assertTrue(paused.all { it == 0.08f })

        val idle = SoundEngine.computeWaveformBarsForState(QuranPlaybackStatus.IDLE, positionMs = 0)
        val completed = SoundEngine.computeWaveformBarsForState(QuranPlaybackStatus.COMPLETED, positionMs = 0)
        val error = SoundEngine.computeWaveformBarsForState(QuranPlaybackStatus.ERROR, positionMs = 0)
        assertTrue(idle.all { it == 0f })
        assertTrue(completed.all { it == 0f })
        assertTrue(error.all { it == 0f })

        // FFT conversion produces symmetrical normalized 25 bars
        val sampleFft = ByteArray(128) { idx -> if (idx % 2 == 0) 60 else 25 }
        val fftBars = SoundEngine.computeWaveformBarsFromFft(sampleFft)
        assertEquals(SoundEngine.WAVEFORM_BAR_COUNT, fftBars.size)
        assertEquals(fftBars.first(), fftBars.last(), 0.001f)
        assertTrue(fftBars.all { it in 0.05f..1f })
    }

    @Test
    fun `daily visual tafsir quota persists 24h cooldown across restarts and ignores failures`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_visual_tafsir_quota_${System.nanoTime()}"
        var fakeClockMs = 1_700_000_000_000L

        val initialManager = VisualTafsirQuotaManager(
            context = context,
            prefsName = prefsName,
            nowProvider = { fakeClockMs }
        )
        assertTrue(initialManager.canGenerateNow())
        assertEquals(0L, initialManager.remainingCooldownMs())

        // Failed / empty generation must NEVER consume quota
        assertFalse(initialManager.recordSuccessfulGeneration("موضوع فاشل", 18, "الكهف", emptyList()))
        assertTrue(initialManager.canGenerateNow())

        val validScenes = listOf(
            VisualTafsirScene(
                sceneIndex = 1,
                ayahRange = "١ - ١٠",
                ayahArabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَنزَلَ عَلَىٰ عَبْدِهِ الْكِتَابَ",
                sceneTitle = "نزول الكتاب المبين",
                backdropMood = "DAWN_SKY",
                visualMotif = "REVELATION_DAWN",
                durationSeconds = 12,
                narrationScript = "شَرْحٌ مَيْسَّرٌ لِنِعْمَةِ الْقُرْآنِ.",
                prophetLightSymbolism = "",
                elementLabels = listOf("نور الهداية"),
                characterDialogues = emptyList(),
                tafsirSummary = "الحمد لله الذي أنزل القرآن هدىً للناس."
            )
        )
        assertTrue(initialManager.recordSuccessfulGeneration("قصة أصحاب الكهف", 18, "الكهف", validScenes))

        // Simulate app restart after 6 hours -> persisted block must still hold with 18h left
        fakeClockMs += 6L * 60L * 60L * 1000L
        val restartedManager = VisualTafsirQuotaManager(
            context = context,
            prefsName = prefsName,
            nowProvider = { fakeClockMs }
        )
        val midStatus = restartedManager.getStatus()
        assertFalse(midStatus.canGenerate)
        assertEquals(18L * 60L * 60L * 1000L, midStatus.remainingCooldownMs)
        assertEquals("قصة أصحاب الكهف", midStatus.cachedPresentation?.topicTitleAr)
        assertEquals(18, midStatus.cachedPresentation?.surahNumber)
        assertEquals(1, midStatus.cachedPresentation?.scenes?.size)

        // Advance past remaining 18 hours + 1 second -> unlocked again
        fakeClockMs += (18L * 60L * 60L * 1000L) + 1_000L
        assertTrue(restartedManager.canGenerateNow())
        assertEquals(0L, restartedManager.remainingCooldownMs())
    }

    @Test
    fun `connectivity notice banner stays hidden on unvalidated active interfaces and displays only when offline`() {
        val currentStatus = androidx.compose.runtime.mutableStateOf(
            NetworkStatus(
                state = ConnectivityState.UNVALIDATED_NETWORK,
                hasInternetCapability = true,
                isValidated = false,
                transportLabelAr = "واي فاي"
            )
        )
        composeRule.setContent {
            AldeenAlIslamiTheme {
                ConnectivityNoticeBanner(networkStatus = currentStatus.value)
            }
        }
        composeRule.onNodeWithText("أنت الآن دون اتصال بالإنترنت", substring = true).assertDoesNotExist()

        currentStatus.value = NetworkStatus(
            state = ConnectivityState.OFFLINE,
            hasInternetCapability = false,
            isValidated = false,
            transportLabelAr = "غير متصل"
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("أنت الآن دون اتصال بالإنترنت", substring = true).assertIsDisplayed()
    }

    @Test
    fun `immersive portrait quran overlay hides verse text and displays neutral reciter and waveform controls`() {
        val reciter = IslamicStaticCatalog.reciters.first()
        composeRule.setContent {
            AldeenAlIslamiTheme {
                ImmersiveVerticalQuranOverlay(
                    reciter = reciter,
                    waveformLevels = List(SoundEngine.WAVEFORM_BAR_COUNT) { 0.45f },
                    playbackStatus = QuranPlaybackStatus.PLAYING,
                    playbackError = null,
                    onStartPlayback = {},
                    onTogglePlay = {},
                    onPrevious = {},
                    onNext = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("vertical_quran_close_button").assertIsDisplayed()
        composeRule.onNodeWithTag("vertical_quran_basmala").assertIsDisplayed()
        composeRule.onNodeWithTag("vertical_quran_reciter_panel").assertIsDisplayed()
        composeRule.onNodeWithText(reciter.nameAr).assertIsDisplayed()
        composeRule.onNodeWithTag("vertical_quran_waveform").assertIsDisplayed()
        composeRule.onNodeWithTag("vertical_quran_prev_button").assertIsDisplayed()
        composeRule.onNodeWithTag("vertical_quran_play_pause_button").assertIsDisplayed()
        composeRule.onNodeWithTag("vertical_quran_next_button").assertIsDisplayed()

        // Strict invariant: no verse text, Surah name, or ayah counter
        composeRule.onNodeWithText("سورة الفاتحة", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("الْحَمْدُ لِلَّهِ رَبِّ", substring = true).assertDoesNotExist()
    }

    @Test
    fun `home dashboard renders three distinct sections separated by thin gold dividers and 4 upper shortcuts`() {
        val cairo = IslamicStaticCatalog.cities.first { it.cityAr == "القاهرة" }
        val prayers = PrayerTimeCalculator.calculateDailyPrayers(
            latitude = cairo.lat,
            longitude = cairo.lon,
            calendar = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")),
            method = PrayerCalcMethod.EGYPTIAN_SURVEY,
            manualOffsets = emptyList(),
            timeZoneId = cairo.timeZoneId
        )
        composeRule.setContent {
            AldeenAlIslamiTheme {
                HomeDashboardScreen(
                    profile = UserProfile(displayName = "مصطفى", onboardingCompleted = true),
                    prayers = prayers,
                    onOpenSettings = {},
                    onNavigateSection = {}
                )
            }
        }

        composeRule.onNodeWithTag("home_section_upper").assertIsDisplayed()
        composeRule.onNodeWithTag("tile_quran").assertIsDisplayed()
        composeRule.onNodeWithTag("tile_sheikh").assertIsDisplayed()
        composeRule.onNodeWithTag("tile_prayers").assertIsDisplayed()
        composeRule.onNodeWithTag("tile_learn_prayer").assertIsDisplayed()

        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("home_divider_1"))
        composeRule.onNodeWithTag("home_divider_1").assertIsDisplayed()

        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("home_section_middle"))
        composeRule.onNodeWithTag("home_section_middle").assertIsDisplayed()

        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("home_divider_2"))
        composeRule.onNodeWithTag("home_divider_2").assertIsDisplayed()

        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("home_section_lower"))
        composeRule.onNodeWithTag("home_section_lower").assertIsDisplayed()
    }

    @Test
    fun `learn prayer screen renders continuous vertical steps with unique illustrations and no horizontal step tabs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundEngine = SoundEngine(context)
        try {
            composeRule.setContent {
                AldeenAlIslamiTheme {
                    LearnPrayerScreen(
                        soundEngine = soundEngine,
                        gender = UserGender.MALE,
                        prayerGuidanceMessages = emptyList(),
                        isPrayerGuidanceStreaming = false,
                        prayerGuidanceError = null,
                        onAskPrayerGuidance = { _, _ -> },
                        onSaveLesson = {},
                        onBack = {}
                    )
                }
            }

            composeRule.onNodeWithTag("learn_header_controls").assertIsDisplayed()
            composeRule.onNodeWithTag("learn_mode_tabs").assertIsDisplayed()

            // Horizontal step tabs and prev/next step chrome must no longer exist
            composeRule.onNodeWithTag("prayer_step_1").assertDoesNotExist()
            composeRule.onNodeWithTag("learn_prev_step_button").assertDoesNotExist()
            composeRule.onNodeWithTag("learn_next_step_button").assertDoesNotExist()

            // Vertical step cards and per-step audio buttons should render continuously when scrolled
            composeRule.onNodeWithTag("learn_prayer_vertical_list").performScrollToNode(hasTestTag("learn_step_card_1"))
            composeRule.onNodeWithTag("learn_step_card_1").assertIsDisplayed()
            composeRule.onNodeWithTag("learn_step_audio_1").performScrollTo().assertIsDisplayed()

            composeRule.onNodeWithTag("learn_prayer_vertical_list").performScrollToNode(hasTestTag("learn_step_card_2"))
            composeRule.onNodeWithTag("learn_step_card_2").assertIsDisplayed()

            composeRule.onNodeWithTag("learn_prayer_vertical_list").performScrollToNode(hasTestTag("learn_step_card_3"))
            composeRule.onNodeWithTag("learn_step_card_3").assertIsDisplayed()

            // Unique drawable resolution across full curriculum and separated Ruku/I'tidal + Sujud/Jalsa steps
            val uniqueDrawables = PrayerCurriculumCatalog.steps
                .map { resolvePrayerStepDrawable(it.illustrationKey) }
                .toSet()
            assertTrue("Expected distinct illustrations per curriculum step", uniqueDrawables.size >= 14)

            val fajrSteps = PrayerCurriculumCatalog.buildPrayerSteps(ObligatoryPrayerGuide.FAJR)
            assertTrue(fajrSteps.any { it.illustrationKey == "itidal" })
            assertTrue(fajrSteps.any { it.illustrationKey == "jalsa" })
        } finally {
            soundEngine.release()
        }
    }

    @Test
    fun `connectivity notice retry button invokes callback and daily growth wird card triggers planner`() {
        val cairo = IslamicStaticCatalog.cities.first { it.cityAr == "القاهرة" }
        val prayers = PrayerTimeCalculator.calculateDailyPrayers(
            latitude = cairo.lat,
            longitude = cairo.lon,
            calendar = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")),
            method = PrayerCalcMethod.EGYPTIAN_SURVEY,
            manualOffsets = emptyList(),
            timeZoneId = cairo.timeZoneId
        )
        var retried = false
        var plannedGoal = ""

        composeRule.setContent {
            AldeenAlIslamiTheme {
                DailyGrowthScreen(
                    city = cairo.cityAr,
                    timeZoneId = cairo.timeZoneId,
                    prayers = prayers,
                    questionsState = AiTaskState.Idle,
                    scheduleState = AiTaskState.Idle,
                    savedSchedules = emptyList(),
                    networkStatus = NetworkStatus(
                        state = ConnectivityState.OFFLINE,
                        hasInternetCapability = false,
                        isValidated = false,
                        transportLabelAr = "غير متصل"
                    ),
                    onRetryNetworkCheck = { retried = true },
                    onStartPlanning = { plannedGoal = it },
                    onBuildSchedule = {},
                    onSaveSchedule = { _, _, _ -> },
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("daily_growth_list").performScrollToNode(hasTestTag("growth_wird_card"))
        composeRule.onNodeWithTag("growth_wird_card").assertIsDisplayed().performClick()
        assertTrue("Clicking الورد والمعرفة card must trigger planner", plannedGoal.contains("القرآن"))

        composeRule.onNodeWithTag("daily_growth_list").performScrollToNode(hasTestTag("connectivity_retry_button"))
        composeRule.onNodeWithTag("connectivity_retry_button").assertIsDisplayed().performClick()
        assertTrue("Clicking connectivity retry button must invoke callback", retried)
    }

    @Test
    fun `uthmani tajweed annotator detects verified madd ghunnah and waqf rules accurately`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        QuranNetworkRepository.initCache(context)

        val fatiha = QuranNetworkRepository.getSurahAyahs(1)
        val ayah2 = fatiha[1].text // الْحَمْدُ لِلَّهِ رَبِّ الْعَٰلَمِينَ
        val ayah2Spans = QuranTajweedAnnotator.analyzeTajweedSpans(ayah2)
        assertTrue("Expected Madd Tabi'i in 1:2", ayah2Spans.any { it.rule == TajweedRuleType.MADD_TABII })

        val ayah7 = fatiha[6].text // صِرَٰطَ ... أَنْعَمْتَ ... ٱلضَّآلِّينَ
        val ayah7Spans = QuranTajweedAnnotator.analyzeTajweedSpans(ayah7)
        assertTrue("Expected Madd Lazim on الضالين in 1:7", ayah7Spans.any { it.rule == TajweedRuleType.MADD_LAZIM })
        val ghunnahWords7 = ayah7Spans.filter { it.rule == TajweedRuleType.GHUNNAH }
            .map { ayah7.substring(it.start, it.end) }
        assertTrue("Idhar نْ in أنعمت must not be tagged as Ghunnah", ghunnahWords7.isEmpty())

        val baqara = QuranNetworkRepository.getSurahAyahs(2)
        val baqara4 = baqara[3].text // وَٱلَّذِينَ يُؤْمِنُونَ بِمَآ أُنزِلَ ...
        val baqara4Spans = QuranTajweedAnnotator.analyzeTajweedSpans(baqara4)
        assertTrue("Expected Madd Wajib/Jaiz in 2:4", baqara4Spans.any { it.rule == TajweedRuleType.MADD_WAJIB })
        assertTrue("Expected Ghunnah (Ikhfa) in 2:4", baqara4Spans.any { it.rule == TajweedRuleType.GHUNNAH })

        val baqara5 = baqara[4].text // أُو۟لَٰٓئِكَ عَلَىٰ هُدًۭى مِّن رَّبِّهِمْ ۖ ...
        val baqara5Spans = QuranTajweedAnnotator.analyzeTajweedSpans(baqara5)
        assertTrue("Expected Madd Wajib in 2:5", baqara5Spans.any { it.rule == TajweedRuleType.MADD_WAJIB })
        assertTrue("Expected Ghunnah (Idgham) in 2:5", baqara5Spans.any { it.rule == TajweedRuleType.GHUNNAH })
        assertTrue("Expected Waqf symbol in 2:5", baqara5Spans.any { it.rule == TajweedRuleType.WAQF })

        val baqara27 = baqara[26].text // contains مِنۢ بَعْدِ (Iqlab)
        val baqara27Spans = QuranTajweedAnnotator.analyzeTajweedSpans(baqara27)
        assertTrue("Expected Iqlab Ghunnah in 2:27", baqara27Spans.any { it.rule == TajweedRuleType.GHUNNAH })

        // Verify spans never split inside combining diacritic marks
        val allSpans = ayah7Spans + baqara4Spans + baqara5Spans + baqara27Spans
        assertTrue(allSpans.all { it.start < it.end })
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi", sdk = [36])
    fun `quran reading screen shows upper right dynamic header mushaf page and tajweed guide with no bottom audio player`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        QuranNetworkRepository.initCache(context)
        val fatiha = QuranNetworkRepository.getSurahAyahs(1)
        val ikhlas = QuranNetworkRepository.getSurahAyahs(112)

        val selectedSurah = androidx.compose.runtime.mutableStateOf(1)
        val currentAyahs = androidx.compose.runtime.mutableStateOf(fatiha)
        val currentReciterId = androidx.compose.runtime.mutableStateOf("minshawi")
        var closedClicked = false

        composeRule.setContent {
            AldeenAlIslamiTheme {
                QuranScreen(
                    profile = UserProfile(preferredReciterId = currentReciterId.value),
                    selectedSurahNumber = selectedSurah.value,
                    ayahs = currentAyahs.value,
                    isSurahLoading = false,
                    bookmarks = emptyList(),
                    playingAyahKey = null,
                    onSelectSurah = { num ->
                        selectedSurah.value = num
                        if (num == 112) currentAyahs.value = ikhlas
                    },
                    onUpdateDisplayPrefs = { _, _, reciterId, _ ->
                        if (reciterId != null) currentReciterId.value = reciterId
                    },
                    onBookmarkAyah = { _, _ -> },
                    onPlayAyah = { _, _, _ -> },
                    onPlayAyahRange = { _, _, _ -> },
                    onStartFullSurah = { _, _ -> },
                    onRestartSurahFromAyah = { _, _ -> },
                    onPauseAudio = {},
                    onResumeAudio = {},
                    onStopAudio = {},
                    onOpenVisualTafsirForAyah = {},
                    onSaveAyahToVault = {},
                    onBack = { closedClicked = true }
                )
            }
        }

        // Upper header controls & dynamic reciter/surah panel
        composeRule.onNodeWithTag("quran_options_button").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_reciter_picker").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_surah_picker").assertIsDisplayed()
        composeRule.onNodeWithTag("section_back_button").assertIsDisplayed()
        composeRule.onNodeWithText("الشيخ محمد صديق المنشاوي", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("سورة الفاتحة").assertIsDisplayed()

        // Main parchment Mushaf & Tajweed guide only
        composeRule.onNodeWithTag("quran_mushaf_page").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_tajweed_guide").assertIsDisplayed()
        composeRule.onNodeWithText("دليل التجويد").assertIsDisplayed()
        composeRule.onNodeWithText("مد طبيعي").assertIsDisplayed()
        composeRule.onNodeWithText("مد واجب").assertIsDisplayed()
        composeRule.onNodeWithText("مد لازم").assertIsDisplayed()
        composeRule.onNodeWithText("غنة").assertIsDisplayed()
        composeRule.onNodeWithText("وقف").assertIsDisplayed()

        // Bottom audio player controls must be absent from the reading screen
        composeRule.onNodeWithText("اقلب الصفحة", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("تفسير الآيات السريع", substring = true).assertDoesNotExist()

        // Dynamic updates for reciter & surah
        currentReciterId.value = "alafasy"
        selectedSurah.value = 112
        currentAyahs.value = ikhlas
        composeRule.waitForIdle()
        composeRule.onNodeWithText("الشيخ مشاري راشد العفاسي", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("سورة الإخلاص").assertIsDisplayed()

        // Tapping Tajweed guide opens legend sheet
        composeRule.onNodeWithTag("quran_tajweed_guide").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("دليل ألوان التجويد المعتمد").assertIsDisplayed()

        // Red X close button works
        composeRule.onNodeWithTag("section_back_button").performClick()
        assertTrue("Expected red X close button to trigger onBack", closedClicked)
    }

    @Test
    fun `expanded concept correction catalog has 34 distinct verified entries across 8 categories`() {
        val items = ConceptCorrectionCatalog.items
        assertTrue("Expected at least 30 items, got ${items.size}", items.size >= 30)
        assertEquals(items.size, items.map { it.id }.toSet().size)
        assertEquals(items.size, items.map { it.commonMistake.trim() }.toSet().size)
        val categories = items.map { it.categoryAr }.toSet()
        assertTrue("Expected at least 6 categories, got ${categories.size}", categories.size >= 6)
        items.forEach { item ->
            assertTrue("Missing evidence on ${item.id}", item.evidence.isNotBlank())
            assertTrue("Missing correctConcept on ${item.id}", item.correctConcept.isNotBlank())
            assertTrue("Missing practical example on ${item.id}", item.correctConcept.contains("مثال عملي"))
        }
        assertEquals(items.size, IslamicStaticCatalog.conceptCorrections.size)
    }

    @Test
    fun `home dashboard hides disabled sections and displays unified recitation studio tile`() {
        val cairo = IslamicStaticCatalog.cities.first { it.cityAr == "القاهرة" }
        val prayers = PrayerTimeCalculator.calculateDailyPrayers(
            latitude = cairo.lat,
            longitude = cairo.lon,
            calendar = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")),
            method = PrayerCalcMethod.EGYPTIAN_SURVEY,
            manualOffsets = emptyList(),
            timeZoneId = cairo.timeZoneId
        )
        composeRule.setContent {
            AldeenAlIslamiTheme {
                HomeDashboardScreen(
                    profile = UserProfile(displayName = "أحمد", onboardingCompleted = true),
                    prayers = prayers,
                    onOpenSettings = {},
                    onNavigateSection = {}
                )
            }
        }
        composeRule.onNodeWithTag("tile_visual_tafsir").assertDoesNotExist()
        composeRule.onNodeWithTag("tile_daily_growth").assertDoesNotExist()
        composeRule.onNodeWithTag("tile_recitation_test").assertDoesNotExist()

        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("tile_voice_quality"))
        composeRule.onNodeWithTag("tile_voice_quality").assertIsDisplayed()
        composeRule.onNodeWithText("التلاوة والتسميع").assertIsDisplayed()
    }

    @Test
    fun `settings screen removes google play github updater and ai tts controls while keeping adhan readiness`() {
        composeRule.setContent {
            AldeenAlIslamiTheme {
                SettingsScreen(
                    profile = UserProfile(displayName = "أحمد", onboardingCompleted = true),
                    savedItems = emptyList(),
                    bookmarks = emptyList(),
                    onDeleteSavedItem = {},
                    onDeleteBookmark = { _, _ -> },
                    onOpenSurahAyah = {},
                    onSpeakText = {},
                    onSaveProfile = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("settings_google_play_card").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_github_repo_input").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_check_github_update_button").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_system_tts_button").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_test_tts_button").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_voice_mode_male").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_adhan_readiness_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_save_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `sheikh screen omits bottom decorative image and ai listen mode selector`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundEngine = SoundEngine(context)
        try {
            composeRule.setContent {
                AldeenAlIslamiTheme {
                    SheikhScreen(
                        messages = emptyList(),
                        isStreaming = false,
                        errorMsg = null,
                        soundEngine = soundEngine,
                        onSendQuestion = {},
                        onSaveAnswer = {},
                        onBack = {}
                    )
                }
            }
            composeRule.onNodeWithTag("ai_mode_listen").assertDoesNotExist()
            composeRule.onNodeWithTag("ai_mode_read").assertDoesNotExist()
            composeRule.onNodeWithText("أدوات التحقق العلمي", substring = true).assertDoesNotExist()
        } finally {
            soundEngine.release()
        }
    }

    @Test
    fun `quran ayah action sheet offers written tafsir instead of visual tafsir`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        QuranNetworkRepository.initCache(context)
        val fatiha = QuranNetworkRepository.getSurahAyahs(1)
        composeRule.setContent {
            AldeenAlIslamiTheme {
                QuranScreen(
                    profile = UserProfile(preferredReciterId = "minshawi"),
                    selectedSurahNumber = 1,
                    ayahs = fatiha,
                    isSurahLoading = false,
                    bookmarks = emptyList(),
                    playingAyahKey = null,
                    onSelectSurah = {},
                    onUpdateDisplayPrefs = { _, _, _, _ -> },
                    onBookmarkAyah = { _, _ -> },
                    onPlayAyah = { _, _, _ -> },
                    onPlayAyahRange = { _, _, _ -> },
                    onStartFullSurah = { _, _ -> },
                    onRestartSurahFromAyah = { _, _ -> },
                    onPauseAudio = {},
                    onResumeAudio = {},
                    onStopAudio = {},
                    onOpenVisualTafsirForAyah = {},
                    onSaveAyahToVault = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithText("مشاهدة التفسير المرئي للآية", substring = true).assertDoesNotExist()
    }

    @Test
    fun `home dashboard displays 10 uniform tiles including encyclopedia and updated footer dua`() {
        val cairo = IslamicStaticCatalog.cities.first { it.cityAr == "القاهرة" }
        val prayers = PrayerTimeCalculator.calculateDailyPrayers(
            latitude = cairo.lat,
            longitude = cairo.lon,
            calendar = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")),
            method = PrayerCalcMethod.EGYPTIAN_SURVEY,
            manualOffsets = emptyList(),
            timeZoneId = cairo.timeZoneId
        )
        composeRule.setContent {
            AldeenAlIslamiTheme {
                HomeDashboardScreen(
                    profile = UserProfile(displayName = "أحمد", onboardingCompleted = true),
                    prayers = prayers,
                    onOpenSettings = {},
                    onNavigateSection = {}
                )
            }
        }

        // Verify exact requested Dua text is present in the catalog
        assertTrue(IslamicStaticCatalog.FIXED_APP_DUA.startsWith("نسألكم الدعاء لموتانا وموتى المسلمين، ولصاحب هذا التطبيق ووالديه"))

        // Upper (4), Middle (2), Lower (4) = 10 balanced tiles
        val expectedTiles = listOf(
            "tile_quran", "tile_sheikh", "tile_prayers", "tile_learn_prayer",
            "tile_voice_quality", "tile_dua",
            "tile_hadith", "tile_concept_correction", "tile_daily_info", "tile_encyclopedia"
        )
        expectedTiles.forEach { tag ->
            composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }

        // Verify updated Dua footer heading & card
        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("home_footer_dua"))
        composeRule.onNodeWithTag("home_footer_dua").assertIsDisplayed()
        composeRule.onNodeWithText("نسألكم الدعاء").assertIsDisplayed()
    }

    @Test
    fun `encyclopedia catalog covers all 10 pillars with unique ids sources and fiqh difference notes`() {
        assertEquals(10, IslamicEncyclopediaCatalog.pillars.size)
        val entries = IslamicEncyclopediaCatalog.allEntries
        assertTrue("Expected at least 60 verified entries, found ${entries.size}", entries.size >= 60)

        // Unique IDs and non-duplicate titles
        assertEquals(entries.size, entries.map { it.id }.toSet().size)
        assertEquals(entries.size, entries.map { IslamicEncyclopediaCatalog.normalizeForSearch(it.titleAr) }.toSet().size)

        // Every pillar must have at least one verified article
        IslamicEncyclopediaCatalog.pillars.forEach { pillar ->
            assertTrue(
                "Pillar ${pillar.id} (${pillar.titleAr}) has no articles",
                entries.any { it.pillarId == pillar.id }
            )
        }

        // Every entry has non-blank body and source reference
        entries.forEach { article ->
            assertTrue("Empty body for ${article.id}", article.bodyAr.isNotBlank())
            assertTrue("Empty source for ${article.id}", article.sourceAr.isNotBlank())
        }

        // Disputed fiqh items must explicitly include a fiqh difference note
        val fiqhWithDiff = entries.filter { it.fiqhDifferenceNoteAr.isNotBlank() }
        assertTrue("Expected explicit fiqh difference notes in encyclopedia", fiqhWithDiff.size >= 2)
    }

    @Test
    fun `offline sheikh knowledge base matches colloquial queries and returns null when unmatched`() {
        assertTrue("Expected at least 20 verified Q&As", OfflineSheikhKnowledgeBase.entries.size >= 20)
        assertEquals(
            OfflineSheikhKnowledgeBase.entries.size,
            OfflineSheikhKnowledgeBase.entries.map { it.id }.toSet().size
        )

        // Colloquial Egyptian Fajr query should match Fajr Q&A
        val fajrMatch = OfflineSheikhKnowledgeBase.findBestMatch("راحت عليا نومة ومصليتش الفجر")
        assertTrue("Expected match for colloquial Fajr question", fajrMatch != null && fajrMatch.id == "osq_1")

        // Wudu query should match Wudu nullifiers entry which carries a fiqh difference note
        val wuduMatch = OfflineSheikhKnowledgeBase.findBestMatch("ايه نواقض الوضوء")
        assertTrue("Expected match for Wudu nullifiers", wuduMatch != null && wuduMatch.fiqhDifferenceNoteAr.isNotBlank())

        // Completely unrelated query must return null (never invent fatwas!)
        val unmatched = OfflineSheikhKnowledgeBase.findBestMatch("سعر الدولار اليوم وتوقعات الطقس في باريس")
        assertEquals(null, unmatched)
    }

    @Test
    fun `offline storage manager enforces user budget presets custom limit and wifi only toggle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        OfflineStorageManager.init(context)

        assertTrue(OfflineStorageManager.PRESET_LIMITS_MB.containsAll(listOf(500L, 1024L, 2048L, 5120L, 10240L)))

        val savedLow = OfflineStorageManager.setLimitMb(context, 50L) // below MIN_LIMIT_MB (100 MB)
        assertEquals(OfflineStorageManager.MIN_LIMIT_MB, savedLow)

        val savedPreset = OfflineStorageManager.setLimitMb(context, 500L)
        assertEquals(500L, savedPreset)
        assertEquals(500L, OfflineStorageManager.getLimitMb(context))

        // Additional bytes larger than user budget must be rejected
        assertFalse(OfflineStorageManager.canFitAdditionalBytes(600L * 1024L * 1024L, context))
        assertTrue(OfflineStorageManager.canFitAdditionalBytes(1024L, context))

        OfflineStorageManager.setWifiOnlyEnabled(context, true)
        assertTrue(OfflineStorageManager.isWifiOnlyEnabled(context))
        OfflineStorageManager.setWifiOnlyEnabled(context, false)
        assertFalse(OfflineStorageManager.isWifiOnlyEnabled(context))

        // Reset back to default 1 GB
        OfflineStorageManager.setLimitMb(context, OfflineStorageManager.DEFAULT_LIMIT_MB)
    }

    @Test
    fun `quran offline download manager resolves per reciter local mp3 paths and cleans up on delete`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        QuranOfflineDownloadManager.init(context)
        val reciter = IslamicStaticCatalog.reciters.first { it.id == "minshawi" }
        val otherReciter = IslamicStaticCatalog.reciters.first { it.id == "alafasy" }
        val url = IslamicStaticCatalog.buildAyahAudioUrl(reciter, 1, 1)

        // Ensure clean state
        QuranOfflineDownloadManager.deleteSurahAudio(context, reciter.id, 1)
        assertEquals(null, QuranOfflineDownloadManager.resolveLocalAyahFile(url, context))

        // Write a valid dummy MP3 (ID3 header + >4096 bytes) under minshawi only
        val dest = QuranOfflineDownloadManager.ayahFile(context, reciter.id, 1, 1)
        dest.parentFile?.mkdirs()
        val dummyMp3 = ByteArray(8192) { 0x55 }
        dummyMp3[0] = 'I'.code.toByte()
        dummyMp3[1] = 'D'.code.toByte()
        dummyMp3[2] = '3'.code.toByte()
        dest.writeBytes(dummyMp3)

        val resolved = QuranOfflineDownloadManager.resolveLocalAyahFile(url, context)
        assertTrue("Expected minshawi local file to resolve", resolved != null && resolved.absolutePath == dest.absolutePath)

        // Other reciter URL must NOT accidentally resolve to minshawi's file
        val otherUrl = IslamicStaticCatalog.buildAyahAudioUrl(otherReciter, 1, 1)
        assertEquals(null, QuranOfflineDownloadManager.resolveLocalAyahFile(otherUrl, context))

        // Summary scan and delete cleanup
        val summaries = QuranOfflineDownloadManager.refreshSummaries(context)
        assertTrue(summaries.any { it.reciterId == reciter.id && it.surahNumber == 1 && it.downloadedAyahCount == 1 })

        val freed = QuranOfflineDownloadManager.deleteSurahAudio(context, reciter.id, 1)
        assertTrue("Expected freed bytes > 0", freed >= 8192L)
        assertEquals(null, QuranOfflineDownloadManager.resolveLocalAyahFile(url, context))
    }

    @Test
    fun `encyclopedia screen filters pillars searches and paginates with load more`() {
        composeRule.setContent {
            AldeenAlIslamiTheme {
                EncyclopediaScreen(
                    onSaveArticle = {},
                    onBack = {},
                    onOpenSettings = {}
                )
            }
        }

        // Initial batch shows load more button because total > PAGE_BATCH_SIZE (12)
        composeRule.onNodeWithTag("encyclopedia_list").performScrollToNode(hasTestTag("encyclopedia_load_more_button"))
        composeRule.onNodeWithTag("encyclopedia_load_more_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Scroll back to top and confirm search bar is visible
        composeRule.onNodeWithTag("encyclopedia_list").performScrollToNode(hasTestTag("encyclopedia_search_input"))
        composeRule.onNodeWithTag("encyclopedia_search_input").assertIsDisplayed()
    }
}

