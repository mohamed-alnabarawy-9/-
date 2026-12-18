package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.QuranAyah
import com.example.model.TafsirEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private const val QURAN_REPO_TAG = "QuranNetworkRepo"
private const val FULL_QURAN_ASSET_NAME = "quran_uthmani_full.json"
private const val BASMALA_STANDARD = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
private const val BASMALA_SHADDA = "بِّسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

object QuranNetworkRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val surahCache = ConcurrentHashMap<Int, List<QuranAyah>>()
    private val assetSurahs = ConcurrentHashMap<Int, List<QuranAyah>>()
    private val tafsirCache = ConcurrentHashMap<Int, List<TafsirEntry>>()
    private val assetLoadMutex = Mutex()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var cacheDir: File? = null

    @Volatile
    private var assetSurahsLoaded = false

    fun initCache(context: Context) {
        val app = context.applicationContext
        appContext = app
    }

    private fun resolveCacheDir(): File? {
        cacheDir?.let { return it }
        val app = appContext ?: return null
        val dir = File(app.filesDir, "quran_cache")
        if (!dir.exists()) dir.mkdirs()
        cacheDir = dir
        return dir
    }

    private fun cleanLeadingBasmala(surahNumber: Int, ayahNumber: Int, rawText: String): String {
        val noBom = rawText.trimStart('\uFEFF').trim()
        if (ayahNumber != 1 || surahNumber == 1 || surahNumber == 9) return noBom
        return when {
            noBom.startsWith(BASMALA_STANDARD) -> noBom.removePrefix(BASMALA_STANDARD).trim()
            noBom.startsWith(BASMALA_SHADDA) -> noBom.removePrefix(BASMALA_SHADDA).trim()
            else -> noBom
        }.ifBlank { noBom }
    }

    private suspend fun ensureFullQuranAssetLoaded() {
        if (assetSurahsLoaded) return
        withContext(Dispatchers.IO) {
            assetLoadMutex.withLock {
                if (assetSurahsLoaded) return@withLock
                val ctx = appContext ?: return@withLock
                try {
                    val rawJson = ctx.assets.open(FULL_QURAN_ASSET_NAME).bufferedReader(Charsets.UTF_8).use {
                        it.readText()
                    }
                    val root = JSONObject(rawJson)
                    val surahsArr = root.optJSONArray("surahs") ?: return@withLock
                    val catalogNames = IslamicStaticCatalog.surahs.associate { it.number to it.nameAr }
                    for (sIdx in 0 until surahsArr.length()) {
                        val sObj = surahsArr.getJSONObject(sIdx)
                        val surahNumber = sObj.optInt("n")
                        val surahName = catalogNames[surahNumber]
                            ?: sObj.optString("name", "سورة $surahNumber")
                                .removePrefix("سُورَةُ ")
                                .removePrefix("سورة ")
                        val ayahsArr = sObj.optJSONArray("ayahs") ?: continue
                        val list = buildList(ayahsArr.length()) {
                            for (aIdx in 0 until ayahsArr.length()) {
                                val aObj = ayahsArr.getJSONObject(aIdx)
                                val ayahNumber = aObj.optInt("a", aIdx + 1)
                                val text = cleanLeadingBasmala(
                                    surahNumber = surahNumber,
                                    ayahNumber = ayahNumber,
                                    rawText = aObj.optString("t", "")
                                )
                                add(
                                    QuranAyah(
                                        surahNumber = surahNumber,
                                        surahName = surahName,
                                        ayahNumber = ayahNumber,
                                        text = text,
                                        page = aObj.optInt("p", 1),
                                        juz = aObj.optInt("j", 1),
                                        hizbQuarter = aObj.optInt("h", 1)
                                    )
                                )
                            }
                        }
                        if (list.isNotEmpty()) {
                            assetSurahs[surahNumber] = list
                            surahCache.putIfAbsent(surahNumber, list)
                        }
                    }
                    assetSurahsLoaded = assetSurahs.size == 114
                } catch (e: Exception) {
                    Log.e(QURAN_REPO_TAG, "Failed to load bundled 114-surah Quran asset", e)
                }
            }
        }
    }

    suspend fun getSurahAyahs(surahNumber: Int): List<QuranAyah> {
        surahCache[surahNumber]?.let { return it }

        ensureFullQuranAssetLoaded()
        assetSurahs[surahNumber]?.let { bundledFull ->
            surahCache[surahNumber] = bundledFull
            return bundledFull
        }

        val diskCached = readSurahFromDisk(surahNumber)
        if (!diskCached.isNullOrEmpty()) {
            surahCache[surahNumber] = diskCached
            return diskCached
        }

        val remote = withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("https://api.alquran.cloud/v1/surah/$surahNumber/quran-uthmani")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body?.string() ?: return@withContext null
                    val list = parseSurahJson(surahNumber, body) ?: return@withContext null
                    writeCacheFile("surah_$surahNumber.json", body)
                    list
                }
            } catch (_: Exception) {
                null
            }
        }

        if (!remote.isNullOrEmpty()) {
            surahCache[surahNumber] = remote
            return remote
        }
        val localFallback = IslamicStaticCatalog.bundledSurahAyahs[surahNumber]
        if (!localFallback.isNullOrEmpty()) {
            surahCache[surahNumber] = localFallback
            return localFallback
        }
        val meta = IslamicStaticCatalog.surahs.firstOrNull { it.number == surahNumber }
        return listOf(
            QuranAyah(
                surahNumber = surahNumber,
                surahName = meta?.nameAr ?: "سورة $surahNumber",
                ayahNumber = 1,
                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ (${meta?.nameAr ?: ""})",
                page = meta?.startPage ?: 1,
                juz = 1,
                hizbQuarter = 1
            )
        )
    }

    suspend fun getSurahTafsir(surahNumber: Int): Pair<List<TafsirEntry>, Boolean> {
        ensureFullQuranAssetLoaded()
        tafsirCache[surahNumber]?.let { cached ->
            val isOfflineFallback = IslamicStaticCatalog.bundledSurahTafsir.containsKey(surahNumber) &&
                readCacheFile("tafsir_muyassar_$surahNumber.json") == null
            return cached to isOfflineFallback
        }

        val diskBody = readCacheFile("tafsir_muyassar_$surahNumber.json")
        if (!diskBody.isNullOrBlank()) {
            val parsed = parseTafsirJson(surahNumber, diskBody)
            if (!parsed.isNullOrEmpty()) {
                tafsirCache[surahNumber] = parsed
                return parsed to false
            }
        }

        val remote = withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("https://api.alquran.cloud/v1/surah/$surahNumber/ar.muyassar")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body?.string() ?: return@withContext null
                    val parsed = parseTafsirJson(surahNumber, body) ?: return@withContext null
                    writeCacheFile("tafsir_muyassar_$surahNumber.json", body)
                    parsed
                }
            } catch (_: Exception) {
                null
            }
        }

        if (!remote.isNullOrEmpty()) {
            tafsirCache[surahNumber] = remote
            return remote to false
        }

        val bundled = IslamicStaticCatalog.bundledSurahTafsir[surahNumber]
        if (!bundled.isNullOrEmpty()) {
            tafsirCache[surahNumber] = bundled
            return bundled to true
        }

        val fallback = listOf(
            TafsirEntry(
                surahNumber = surahNumber,
                ayahNumber = 1,
                ayahText = assetSurahs[surahNumber]?.firstOrNull()?.text
                    ?: IslamicStaticCatalog.surahs.firstOrNull { it.number == surahNumber }?.nameAr
                    ?: "سورة $surahNumber",
                tafsirText = "تعذر تحميل التفسير الميسّر لهذه السورة دون اتصال بالإنترنت حالياً. يمكنك قراءة السورة كاملة دون إنترنت أو استخدام التفسير التأملي المدمج، أو الاتصال بالإنترنت مرة واحدة لحفظ تفسير السورة.",
                sourceAr = "التفسير الميسّر — مجمع الملك فهد لطباعة المصحف الشريف"
            )
        )
        return fallback to true
    }

    private fun parseSurahJson(surahNumber: Int, rawJson: String): List<QuranAyah>? {
        return try {
            val root = JSONObject(rawJson)
            val data = root.optJSONObject("data") ?: return null
            val surahName = IslamicStaticCatalog.surahs.firstOrNull { it.number == surahNumber }?.nameAr
                ?: data.optString("name", "سورة $surahNumber")
                    .removePrefix("سُورَةُ ").removePrefix("سورة ")
            val ayahsArray = data.optJSONArray("ayahs") ?: return null
            buildList(ayahsArray.length()) {
                for (i in 0 until ayahsArray.length()) {
                    val item = ayahsArray.getJSONObject(i)
                    val ayahNumber = item.optInt("numberInSurah", i + 1)
                    add(
                        QuranAyah(
                            surahNumber = surahNumber,
                            surahName = surahName,
                            ayahNumber = ayahNumber,
                            text = cleanLeadingBasmala(surahNumber, ayahNumber, item.optString("text", "")),
                            page = item.optInt("page", 1),
                            juz = item.optInt("juz", 1),
                            hizbQuarter = item.optInt("hizbQuarter", 1)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseTafsirJson(surahNumber: Int, rawJson: String): List<TafsirEntry>? {
        return try {
            val root = JSONObject(rawJson)
            val data = root.optJSONObject("data") ?: return null
            val ayahsArray: JSONArray = data.optJSONArray("ayahs") ?: return null
            val resolvedAyahs = assetSurahs[surahNumber]
                ?: surahCache[surahNumber]
                ?: readSurahFromDisk(surahNumber)
                ?: IslamicStaticCatalog.bundledSurahAyahs[surahNumber].orEmpty()
            val ayahTextMap = resolvedAyahs.associate { it.ayahNumber to it.text }
            buildList(ayahsArray.length()) {
                for (i in 0 until ayahsArray.length()) {
                    val item = ayahsArray.getJSONObject(i)
                    val num = item.optInt("numberInSurah", i + 1)
                    add(
                        TafsirEntry(
                            surahNumber = surahNumber,
                            ayahNumber = num,
                            ayahText = ayahTextMap[num] ?: "الآية رقم $num",
                            tafsirText = item.optString("text", ""),
                            sourceAr = "التفسير الميسّر — مجمع الملك فهد لطباعة المصحف الشريف"
                        )
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readSurahFromDisk(surahNumber: Int): List<QuranAyah>? {
        val raw = readCacheFile("surah_$surahNumber.json") ?: return null
        return parseSurahJson(surahNumber, raw)
    }

    private fun readCacheFile(fileName: String): String? {
        val dir = resolveCacheDir() ?: return null
        val file = File(dir, fileName)
        if (!file.exists() || !file.canRead()) return null
        return try {
            file.readText()
        } catch (_: Exception) {
            null
        }
    }

    private fun writeCacheFile(fileName: String, content: String) {
        val dir = resolveCacheDir() ?: return
        try {
            File(dir, fileName).writeText(content)
        } catch (_: Exception) {
        }
    }
}
