package com.example.data

import android.content.Context
import com.example.data.local.AppRoomDatabase
import com.example.data.local.DailyScheduleDao
import com.example.data.local.QuranBookmarkDao
import com.example.data.local.SavedItemDao
import com.example.data.local.UserProfileDao
import com.example.model.DailySchedule
import com.example.model.HighlightColor
import com.example.model.QuranBookmark
import com.example.model.SavedCategory
import com.example.model.SavedItem
import com.example.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class UserRepository(
    private val profileDao: UserProfileDao,
    private val savedItemDao: SavedItemDao,
    private val bookmarkDao: QuranBookmarkDao,
    private val scheduleDao: DailyScheduleDao
) {
    constructor(context: Context) : this(AppRoomDatabase.getInstance(context))

    private constructor(db: AppRoomDatabase) : this(
        profileDao = db.userProfileDao(),
        savedItemDao = db.savedItemDao(),
        bookmarkDao = db.quranBookmarkDao(),
        scheduleDao = db.dailyScheduleDao()
    )

    fun observeProfile(): Flow<UserProfile?> = profileDao.observeProfile()

    suspend fun saveOrUpdateProfile(profile: UserProfile): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val existing = profileDao.getProfileOnce()
            val safeName = profile.displayName.trim().take(80).ifEmpty { "مسلم كريم" }
            val safeCity = profile.locationCity.trim().take(100).ifEmpty { "القاهرة" }
            val safeCountry = profile.locationCountry.trim().take(100).ifEmpty { "جمهورية مصر العربية" }
            val safeFontSize = profile.quranFontSizeSp.coerceIn(14L, 40L)

            val entity = profile.copy(
                id = "local_user",
                displayName = safeName,
                locationCity = safeCity,
                locationCountry = safeCountry,
                latitude = profile.latitude.coerceIn(-90.0, 90.0),
                longitude = profile.longitude.coerceIn(-180.0, 180.0),
                preferredReciterId = profile.preferredReciterId.take(60),
                preferredAdhanVoiceId = profile.preferredAdhanVoiceId.take(60),
                quranFontSizeSp = safeFontSize,
                locationTimeZoneId = profile.locationTimeZoneId.take(60).ifBlank { "Africa/Cairo" },
                prayerCalcMethod = profile.prayerCalcMethod.take(40).ifBlank { "EGYPTIAN_SURVEY" },
                prayerOffsetsCsv = profile.prayerOffsetsCsv.take(60).ifBlank { "0,0,0,0,0,0" },
                signedInEmail = profile.signedInEmail.trim().take(160),
                signedInName = profile.signedInName.trim().take(120),
                quranReadMode = profile.quranReadMode.take(40).ifBlank { "FLEXIBLE_TEXT" },
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            profileDao.upsertProfile(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeSavedItems(): Flow<List<SavedItem>> = savedItemDao.observeAll()

    suspend fun addSavedItem(
        category: SavedCategory,
        title: String,
        content: String,
        reference: String = "",
        highlightColor: HighlightColor = HighlightColor.GOLD
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val safeId = "item_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val cleanTitle = title.trim().take(200).ifEmpty { category.labelAr }
            val cleanContent = content.trim().take(4000).ifEmpty { "-" }
            val cleanRef = reference.trim().take(300)
            val mappedColor = when (highlightColor) {
                HighlightColor.BLUE, HighlightColor.GOLD, HighlightColor.GREEN, HighlightColor.NONE -> highlightColor.name
                HighlightColor.RUBY -> HighlightColor.GOLD.name
            }
            savedItemDao.insert(
                SavedItem(
                    id = safeId,
                    category = category.name,
                    title = cleanTitle,
                    content = cleanContent,
                    reference = cleanRef,
                    highlightColor = mappedColor,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSavedItem(itemId: String): Result<Unit> {
        return try {
            require(itemId.isNotBlank())
            savedItemDao.deleteById(itemId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeQuranBookmarks(): Flow<List<QuranBookmark>> = bookmarkDao.observeAll()

    suspend fun upsertQuranBookmark(
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        ayahText: String,
        color: HighlightColor
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val docId = "s${surahNumber}_a${ayahNumber}"
            val safeColor = if (color == HighlightColor.NONE) HighlightColor.BLUE.name else color.name
            val existing = bookmarkDao.getByIdOnce(docId)
            val entity = if (existing != null) {
                existing.copy(
                    highlightColor = safeColor,
                    updatedAt = now
                )
            } else {
                QuranBookmark(
                    id = docId,
                    surahNumber = surahNumber.coerceIn(1, 114).toLong(),
                    ayahNumber = ayahNumber.coerceIn(1, 286).toLong(),
                    surahName = surahName.trim().take(100).ifEmpty { "سورة" },
                    ayahText = ayahText.trim().take(2000).ifEmpty { "آية كريمة" },
                    highlightColor = safeColor,
                    createdAt = now,
                    updatedAt = now
                )
            }
            bookmarkDao.upsert(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteQuranBookmark(surahNumber: Int, ayahNumber: Int): Result<Unit> {
        return try {
            val docId = "s${surahNumber}_a${ayahNumber}"
            bookmarkDao.deleteById(docId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeDailySchedules(): Flow<List<DailySchedule>> = scheduleDao.observeAll()

    suspend fun saveDailySchedule(
        dateKey: String,
        summary: String,
        tasks: List<String>
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val cleanDocId = dateKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(20).ifEmpty { "today" }
            val safeTasks = tasks.take(30).map { it.take(300) }
            val safeSummary = summary.trim().take(2000).ifEmpty { "جدول اليوم المنظم حول الصلوات" }
            val existing = scheduleDao.getByIdOnce(cleanDocId)
            scheduleDao.upsert(
                DailySchedule(
                    id = cleanDocId,
                    dateKey = cleanDocId,
                    summary = safeSummary,
                    tasks = safeTasks,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
