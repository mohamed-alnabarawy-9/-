package com.example.data

import com.example.model.QuranAyah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object QuranNetworkRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val cache = mutableMapOf<Int, List<QuranAyah>>()

    suspend fun getSurahAyahs(surahNumber: Int): List<QuranAyah> {
        cache[surahNumber]?.let { return it }

        val localBundle = IslamicStaticCatalog.bundledSurahAyahs[surahNumber]
        val remote = withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("https://api.alquran.cloud/v1/surah/$surahNumber/quran-uthmani")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body?.string() ?: return@withContext null
                    val root = JSONObject(body)
                    val data = root.optJSONObject("data") ?: return@withContext null
                    val surahName = data.optString("name", "سورة $surahNumber")
                        .removePrefix("سُورَةُ ").removePrefix("سورة ")
                    val ayahsArray = data.optJSONArray("ayahs") ?: return@withContext null
                    val list = ArrayList<QuranAyah>(ayahsArray.length())
                    for (i in 0 until ayahsArray.length()) {
                        val item = ayahsArray.getJSONObject(i)
                        list.add(
                            QuranAyah(
                                surahNumber = surahNumber,
                                surahName = surahName,
                                ayahNumber = item.optInt("numberInSurah", i + 1),
                                text = item.optString("text", ""),
                                page = item.optInt("page", 1)
                            )
                        )
                    }
                    list
                }
            } catch (_: Exception) {
                null
            }
        }

        if (!remote.isNullOrEmpty()) {
            cache[surahNumber] = remote
            return remote
        }
        if (!localBundle.isNullOrEmpty()) {
            cache[surahNumber] = localBundle
            return localBundle
        }
        val meta = IslamicStaticCatalog.surahs.firstOrNull { it.number == surahNumber }
        return listOf(
            QuranAyah(
                surahNumber = surahNumber,
                surahName = meta?.nameAr ?: "سورة $surahNumber",
                ayahNumber = 1,
                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ — تعذّر تحميل نص السورة بالكامل دون اتصال بالإنترنت، يُرجى التحقق من الشبكة لتحميل الـ ${meta?.ayahCount ?: ""} آية.",
                page = meta?.startPage ?: 1
            )
        )
    }
}
