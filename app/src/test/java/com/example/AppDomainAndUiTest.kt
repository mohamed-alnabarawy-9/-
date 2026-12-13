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
            val offlineFile = File(adhanDir, "makkah.mp3")
            offlineFile.writeBytes(ByteArray(4096) { 0x1A })

            soundEngine.refreshDownloadedAdhanIds()
            assertTrue(soundEngine.isAdhanDownloadedOffline("makkah"))
            assertEquals(offlineFile.absolutePath, soundEngine.resolvePlayableSource(makkah.streamUrl))

            soundEngine.deleteOfflineAdhan("makkah")
            assertFalse(soundEngine.isAdhanDownloadedOffline("makkah"))
            assertEquals(makkah.streamUrl, soundEngine.resolvePlayableSource(makkah.streamUrl))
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
}
