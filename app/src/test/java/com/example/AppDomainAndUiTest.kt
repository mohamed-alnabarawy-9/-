package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.auth.GoogleAuthManager
import com.example.core.AppCheckProviderMode
import com.example.core.resolveAppCheckProviderMode
import com.example.data.IslamicStaticCatalog
import com.example.data.PrayerTimeCalculator
import com.example.data.QuranNetworkRepository
import com.example.data.SoundEngine
import com.example.data.UserRepository
import java.io.File
import com.example.data.local.AppRoomDatabase
import com.example.model.AppSection
import com.example.model.CityLocation
import com.example.model.PrayerCalcMethod
import com.example.model.QuranAyah
import com.example.model.QuranBookmark
import com.example.model.HighlightColor
import com.example.model.SavedCategory
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Intent
import com.example.auth.GooglePlayHelper
import com.example.core.AiErrorCategory
import com.example.core.AiErrorClassifier
import com.example.model.ObligatoryPrayerGuide
import com.example.model.VoiceGenderMode
import com.example.notifications.AdhanAlertActivity
import com.example.notifications.AdhanPlaybackService
import com.example.notifications.BootCompletedReceiver
import com.example.notifications.PrayerAlarmReceiver
import com.example.notifications.PrayerReminderScheduler
import com.example.ui.screens.parseArabicReadingSections
import com.example.viewmodel.MainUserViewModel
import com.example.model.UserGender
import com.example.model.UserProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDomainAndUiTest {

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
    fun `sound engine exit cleanup and unauthenticated google session fallback are safe`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundEngine = SoundEngine(context)
        try {
            soundEngine.stopAllOnScreenExit()
            assertFalse(soundEngine.isRecording.value)
            assertFalse(soundEngine.isSpeaking.value)
            assertFalse(soundEngine.isAudioStreaming.value)
        } finally {
            soundEngine.release()
        }

        // GoogleAuthManager must never crash or throw when FirebaseAuth is uninitialized/signed-out in offline tests
        val session = GoogleAuthManager.currentSessionOrNull()
        assertEquals(null, session)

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
}
