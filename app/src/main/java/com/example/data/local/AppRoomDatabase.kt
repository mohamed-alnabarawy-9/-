package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.DailySchedule
import com.example.model.QuranBookmark
import com.example.model.SavedItem
import com.example.model.UserProfile
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

class RoomConverters {
    @TypeConverter
    fun fromStringList(list: List<String>?): String {
        val arr = JSONArray()
        list?.forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    add(arr.optString(i, ""))
                }
            }.filter { it.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    fun observeProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    suspend fun getProfileOnce(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfile)
}

@Dao
interface SavedItemDao {
    @Query("SELECT * FROM saved_items ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SavedItem)

    @Query("DELETE FROM saved_items WHERE id = :itemId")
    suspend fun deleteById(itemId: String)
}

@Dao
interface QuranBookmarkDao {
    @Query("SELECT * FROM quran_bookmarks ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<QuranBookmark>>

    @Query("SELECT * FROM quran_bookmarks WHERE id = :docId LIMIT 1")
    suspend fun getByIdOnce(docId: String): QuranBookmark?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bookmark: QuranBookmark)

    @Query("DELETE FROM quran_bookmarks WHERE id = :docId")
    suspend fun deleteById(docId: String)
}

@Dao
interface DailyScheduleDao {
    @Query("SELECT * FROM daily_schedules ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DailySchedule>>

    @Query("SELECT * FROM daily_schedules WHERE id = :docId LIMIT 1")
    suspend fun getByIdOnce(docId: String): DailySchedule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: DailySchedule)
}

@Database(
    entities = [
        UserProfile::class,
        SavedItem::class,
        QuranBookmark::class,
        DailySchedule::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AppRoomDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun savedItemDao(): SavedItemDao
    abstract fun quranBookmarkDao(): QuranBookmarkDao
    abstract fun dailyScheduleDao(): DailyScheduleDao

    companion object {
        @Volatile
        private var INSTANCE: AppRoomDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN locationTimeZoneId TEXT NOT NULL DEFAULT 'Africa/Cairo'")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN prayerCalcMethod TEXT NOT NULL DEFAULT 'EGYPTIAN_SURVEY'")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN prayerOffsetsCsv TEXT NOT NULL DEFAULT '0,0,0,0,0,0'")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN signedInEmail TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN signedInName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN quranReadMode TEXT NOT NULL DEFAULT 'FLEXIBLE_TEXT'")
            }
        }

        fun getInstance(context: Context): AppRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppRoomDatabase::class.java,
                    "aldeen_alislami.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
