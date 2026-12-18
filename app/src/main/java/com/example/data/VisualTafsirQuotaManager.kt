package com.example.data

import android.content.Context
import com.example.model.DialogueBubble
import com.example.model.VisualTafsirScene
import org.json.JSONArray
import org.json.JSONObject

data class DailyVisualTafsirCache(
    val generatedAtMs: Long,
    val topicTitleAr: String,
    val surahNumber: Int,
    val surahNameAr: String,
    val scenes: List<VisualTafsirScene>
)

data class VisualTafsirQuotaStatus(
    val canGenerate: Boolean,
    val remainingCooldownMs: Long,
    val cachedPresentation: DailyVisualTafsirCache?
) {
    fun formatRemainingCooldownAr(): String {
        if (remainingCooldownMs <= 0L) return "متاح الآن"
        val totalMinutes = ((remainingCooldownMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "$hours س و $minutes د"
            hours > 0L -> "$hours ساعة"
            else -> "$minutes دقيقة"
        }
    }
}

/**
 * Persistent SharedPreferences store enforcing a single successful Daily Visual Tafsir
 * generation per 24 hours. Failed API requests never consume the quota.
 */
class VisualTafsirQuotaManager(
    context: Context,
    prefsName: String = PREFS_NAME,
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    companion object {
        const val PREFS_NAME = "aldeen_visual_tafsir_quota"
        const val COOLDOWN_MS = 24L * 60L * 60L * 1000L // 24 hours

        private const val KEY_LAST_SUCCESS_MS = "last_success_timestamp_ms"
        private const val KEY_TOPIC_TITLE = "cached_topic_title_ar"
        private const val KEY_SURAH_NUMBER = "cached_surah_number"
        private const val KEY_SURAH_NAME = "cached_surah_name_ar"
        private const val KEY_SCENES_JSON = "cached_scenes_json"
    }

    fun getStatus(): VisualTafsirQuotaStatus {
        val lastSuccessMs = prefs.getLong(KEY_LAST_SUCCESS_MS, 0L)
        val now = nowProvider()
        val elapsed = if (lastSuccessMs > 0L) now - lastSuccessMs else COOLDOWN_MS
        val canGen = lastSuccessMs <= 0L || elapsed < 0L || elapsed >= COOLDOWN_MS
        val remaining = if (canGen) 0L else (COOLDOWN_MS - elapsed).coerceAtLeast(0L)
        val cached = loadCachedPresentation()
        return VisualTafsirQuotaStatus(
            canGenerate = canGen,
            remainingCooldownMs = remaining,
            cachedPresentation = cached
        )
    }

    fun canGenerateNow(): Boolean = getStatus().canGenerate

    fun remainingCooldownMs(): Long = getStatus().remainingCooldownMs

    /**
     * Records a successful Daily Visual Tafsir generation and caches its scenes locally.
     * Ignored when [scenes] is empty so incomplete/failed outputs never consume the 24h quota.
     */
    fun recordSuccessfulGeneration(
        topicTitleAr: String,
        surahNumber: Int,
        surahNameAr: String,
        scenes: List<VisualTafsirScene>
    ): Boolean {
        if (scenes.isEmpty()) return false
        val now = nowProvider()
        val encodedScenes = encodeScenes(scenes)
        return prefs.edit()
            .putLong(KEY_LAST_SUCCESS_MS, now)
            .putString(KEY_TOPIC_TITLE, topicTitleAr.ifBlank { "موضوع قرآني يومي" })
            .putInt(KEY_SURAH_NUMBER, surahNumber.coerceIn(1, 114))
            .putString(KEY_SURAH_NAME, surahNameAr)
            .putString(KEY_SCENES_JSON, encodedScenes)
            .commit()
    }

    fun loadCachedPresentation(): DailyVisualTafsirCache? {
        val rawJson = prefs.getString(KEY_SCENES_JSON, null).orEmpty()
        if (rawJson.isBlank()) return null
        val generatedAt = prefs.getLong(KEY_LAST_SUCCESS_MS, 0L)
        if (generatedAt <= 0L) return null
        val scenes = decodeScenes(rawJson)
        if (scenes.isEmpty()) return null
        return DailyVisualTafsirCache(
            generatedAtMs = generatedAt,
            topicTitleAr = prefs.getString(KEY_TOPIC_TITLE, "عرض التفسير المرئي اليومي").orEmpty(),
            surahNumber = prefs.getInt(KEY_SURAH_NUMBER, 1).coerceIn(1, 114),
            surahNameAr = prefs.getString(KEY_SURAH_NAME, "").orEmpty(),
            scenes = scenes
        )
    }

    private fun encodeScenes(scenes: List<VisualTafsirScene>): String {
        val arr = JSONArray()
        scenes.forEach { s ->
            val obj = JSONObject()
                .put("sceneIndex", s.sceneIndex)
                .put("ayahRange", s.ayahRange)
                .put("ayahArabicText", s.ayahArabicText)
                .put("sceneTitle", s.sceneTitle)
                .put("backdropMood", s.backdropMood)
                .put("visualMotif", s.visualMotif)
                .put("durationSeconds", s.durationSeconds)
                .put("narrationScript", s.narrationScript)
                .put("prophetLightSymbolism", s.prophetLightSymbolism)
                .put("tafsirSummary", s.tafsirSummary)

            val labelsArr = JSONArray()
            s.elementLabels.forEach { labelsArr.put(it) }
            obj.put("elementLabels", labelsArr)

            val dlgArr = JSONArray()
            s.characterDialogues.forEach { d ->
                dlgArr.put(
                    JSONObject()
                        .put("speakerLabel", d.speakerLabel)
                        .put("line", d.line)
                        .put("isPropheticLight", d.isPropheticLight)
                )
            }
            obj.put("characterDialogues", dlgArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeScenes(raw: String): List<VisualTafsirScene> = try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { idx ->
            val o = arr.getJSONObject(idx)
            val labelsArr = o.optJSONArray("elementLabels")
            val labels = if (labelsArr != null) {
                (0 until labelsArr.length()).map { labelsArr.optString(it, "") }.filter { it.isNotBlank() }
            } else emptyList()

            val dlgArr = o.optJSONArray("characterDialogues")
            val dialogues = if (dlgArr != null) {
                (0 until dlgArr.length()).map { d ->
                    val dObj = dlgArr.getJSONObject(d)
                    DialogueBubble(
                        speakerLabel = dObj.optString("speakerLabel", ""),
                        line = dObj.optString("line", ""),
                        isPropheticLight = dObj.optBoolean("isPropheticLight", false)
                    )
                }
            } else emptyList()

            VisualTafsirScene(
                sceneIndex = o.optInt("sceneIndex", idx + 1),
                ayahRange = o.optString("ayahRange", ""),
                ayahArabicText = o.optString("ayahArabicText", ""),
                sceneTitle = o.optString("sceneTitle", ""),
                backdropMood = o.optString("backdropMood", "COSMOS"),
                visualMotif = o.optString("visualMotif", "CREATION_COSMOS"),
                durationSeconds = o.optInt("durationSeconds", 12).coerceIn(8, 22),
                narrationScript = o.optString("narrationScript", ""),
                prophetLightSymbolism = o.optString("prophetLightSymbolism", ""),
                elementLabels = labels,
                characterDialogues = dialogues,
                tafsirSummary = o.optString("tafsirSummary", "")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
