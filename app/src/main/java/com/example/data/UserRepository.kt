package com.example.data

import android.content.Context
import com.example.R
import com.example.model.DailySchedule
import com.example.model.HighlightColor
import com.example.model.QuranBookmark
import com.example.model.SavedCategory
import com.example.model.SavedItem
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب جوجل أولاً.")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank())
        val docRef = db.collection("users").document(userId)
        try {
            val cached = docRef.get(com.google.firebase.firestore.Source.CACHE).await()
            if (cached.exists()) {
                emit(
                    cached.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                )
            }
        } catch (_: Exception) {
            // Cache miss is expected on first login; fall through to real-time snapshot listener
        }
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveOrUpdateProfile(profile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "users/$uid"
        return try {
            require(uid == profile.userId || profile.userId.isBlank()) { "تطابق غير صالح للمستخدم" }
            val safeName = profile.displayName.trim().take(80).ifEmpty { "مستخدم كريم" }
            val safeCity = profile.locationCity.trim().take(100).ifEmpty { "مكة المكرمة" }
            val safeCountry = profile.locationCountry.trim().take(100).ifEmpty { "المملكة العربية السعودية" }
            val safeFontSize = profile.quranFontSizeSp.coerceIn(14L, 40L)

            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf<String, Any>(
                    "displayName" to safeName,
                    "gender" to profile.gender,
                    "locationCity" to safeCity,
                    "locationCountry" to safeCountry,
                    "latitude" to profile.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to profile.longitude.coerceIn(-180.0, 180.0),
                    "notifyPrayer" to profile.notifyPrayer,
                    "notifyDailyInfo" to profile.notifyDailyInfo,
                    "notifyDhikr" to profile.notifyDhikr,
                    "ambientSoundEnabled" to profile.ambientSoundEnabled,
                    "preferredReciterId" to profile.preferredReciterId.take(60),
                    "preferredAdhanVoiceId" to profile.preferredAdhanVoiceId.take(60),
                    "quranFontStyle" to profile.quranFontStyle,
                    "quranFontSizeSp" to safeFontSize,
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "gender" to profile.gender,
                    "locationCity" to safeCity,
                    "locationCountry" to safeCountry,
                    "latitude" to profile.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to profile.longitude.coerceIn(-180.0, 180.0),
                    "notifyPrayer" to profile.notifyPrayer,
                    "notifyDailyInfo" to profile.notifyDailyInfo,
                    "notifyDhikr" to profile.notifyDhikr,
                    "ambientSoundEnabled" to profile.ambientSoundEnabled,
                    "preferredReciterId" to profile.preferredReciterId.take(60),
                    "preferredAdhanVoiceId" to profile.preferredAdhanVoiceId.take(60),
                    "quranFontStyle" to profile.quranFontStyle,
                    "quranFontSizeSp" to safeFontSize,
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeSavedItems(userId: String): Flow<List<SavedItem>> = flow {
        require(userId.isNotBlank())
        val colRef = db.collection("users").document(userId).collection("savedItems")
            .orderBy("createdAt", Query.Direction.DESCENDING)
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(
                        SavedItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, "users/$userId/savedItems")
                    }
                    throw error
                }
        )
    }

    suspend fun addSavedItem(
        category: SavedCategory,
        title: String,
        content: String,
        reference: String = "",
        highlightColor: HighlightColor = HighlightColor.GOLD
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val safeId = "item_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/savedItems/$safeId"
        return try {
            val cleanTitle = title.trim().take(200).ifEmpty { category.labelAr }
            val cleanContent = content.trim().take(4000).ifEmpty { "-" }
            val cleanRef = reference.trim().take(300)
            val mappedColor = when (highlightColor) {
                HighlightColor.BLUE, HighlightColor.GOLD, HighlightColor.GREEN, HighlightColor.NONE -> highlightColor.name
                HighlightColor.RUBY -> HighlightColor.GOLD.name
            }
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "category" to category.name,
                "title" to cleanTitle,
                "content" to cleanContent,
                "highlightColor" to mappedColor,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanRef.isNotEmpty()) {
                payload["reference"] = cleanRef
            }
            db.collection("users").document(uid).collection("savedItems").document(safeId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedItem(itemId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "users/$uid/savedItems/$itemId"
        return try {
            require(itemId.isNotBlank())
            db.collection("users").document(uid).collection("savedItems").document(itemId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeQuranBookmarks(userId: String): Flow<List<QuranBookmark>> = flow {
        require(userId.isNotBlank())
        val colRef = db.collection("users").document(userId).collection("quranBookmarks")
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(
                        QuranBookmark::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, "users/$userId/quranBookmarks")
                    }
                    throw error
                }
        )
    }

    suspend fun upsertQuranBookmark(
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        ayahText: String,
        color: HighlightColor
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val docId = "s${surahNumber}_a${ayahNumber}"
        val path = "users/$uid/quranBookmarks/$docId"
        return try {
            val safeColor = if (color == HighlightColor.NONE) HighlightColor.BLUE.name else color.name
            val docRef = db.collection("users").document(uid).collection("quranBookmarks").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "highlightColor" to safeColor,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "surahNumber" to surahNumber.coerceIn(1, 114).toLong(),
                    "ayahNumber" to ayahNumber.coerceIn(1, 286).toLong(),
                    "surahName" to surahName.trim().take(100).ifEmpty { "سورة" },
                    "ayahText" to ayahText.trim().take(2000).ifEmpty { "آية كريمة" },
                    "highlightColor" to safeColor,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuranBookmark(surahNumber: Int, ayahNumber: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val docId = "s${surahNumber}_a${ayahNumber}"
        val path = "users/$uid/quranBookmarks/$docId"
        return try {
            db.collection("users").document(uid).collection("quranBookmarks").document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeDailySchedules(userId: String): Flow<List<DailySchedule>> = flow {
        require(userId.isNotBlank())
        val colRef = db.collection("users").document(userId).collection("dailySchedules")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(
                        DailySchedule::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, "users/$userId/dailySchedules")
                    }
                    throw error
                }
        )
    }

    suspend fun saveDailySchedule(
        dateKey: String,
        summary: String,
        tasks: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val cleanDocId = dateKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(20).ifEmpty { "today" }
        val path = "users/$uid/dailySchedules/$cleanDocId"
        return try {
            val safeTasks = tasks.take(30).map { it.take(300) }
            val safeSummary = summary.trim().take(2000).ifEmpty { "جدول اليوم المنظم حول الصلوات" }
            val docRef = db.collection("users").document(uid).collection("dailySchedules").document(cleanDocId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "summary" to safeSummary,
                        "tasks" to safeTasks,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to cleanDocId,
                        "summary" to safeSummary,
                        "tasks" to safeTasks,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
