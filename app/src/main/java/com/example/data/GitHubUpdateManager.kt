package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "GitHubUpdateMgr"
private const val PREFS_NAME = "aldeen_updater_prefs"
private const val KEY_REPO_SLUG = "github_repo_slug"
private const val KEY_AUTO_CHECK = "github_auto_check"
private const val KEY_SKIPPED_TAG = "github_skipped_tag"

data class GitHubReleaseUpdate(
    val tagName: String,
    val releaseTitle: String,
    val notes: String,
    val apkDownloadUrl: String,
    val releaseHtmlUrl: String,
    val isNewerThanCurrent: Boolean
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: GitHubReleaseUpdate) : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val latestTag: String?) : UpdateCheckResult
    data object RepoNotConfigured : UpdateCheckResult
    data class Error(val messageAr: String) : UpdateCheckResult
}

object GitHubUpdateManager {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun getRepoSlug(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_REPO_SLUG, "").orEmpty().trim()
    }

    fun setRepoSlug(context: Context, rawInput: String): String {
        val normalized = normalizeRepoSlug(rawInput)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REPO_SLUG, normalized)
            .apply()
        return normalized
    }

    fun isAutoCheckEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_CHECK, true)
    }

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_CHECK, enabled)
            .apply()
    }

    fun markTagSkipped(context: Context, tagName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SKIPPED_TAG, tagName)
            .apply()
    }

    fun wasTagSkipped(context: Context, tagName: String): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SKIPPED_TAG, null) == tagName
    }

    fun normalizeRepoSlug(input: String): String {
        var clean = input.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        val parts = clean.split("/").filter { it.isNotBlank() }
        return if (parts.size >= 2) "${parts[0]}/${parts[1]}" else clean
    }

    suspend fun checkLatestRelease(
        context: Context,
        explicitSlug: String? = null
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val slug = normalizeRepoSlug(explicitSlug ?: getRepoSlug(context))
        if (!slug.contains("/")) {
            return@withContext UpdateCheckResult.RepoNotConfigured
        }

        try {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$slug/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AldeenAlIslami-Android")
                .build()

            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@withContext UpdateCheckResult.UpToDate(
                        currentVersion = BuildConfig.VERSION_NAME,
                        latestTag = null
                    )
                }
                if (!resp.isSuccessful) {
                    return@withContext UpdateCheckResult.Error(
                        "تعذّر الاتصال بجيت هوب (رمز ${resp.code})."
                    )
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext UpdateCheckResult.Error("استجابة غير مكتملة من جيت هوب.")
                }

                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").trim()
                val title = json.optString("name", tag).ifBlank { tag }
                val notes = json.optString("body", "").trim()
                val htmlUrl = json.optString("html_url", "https://github.com/$slug/releases")

                var apkUrl = ""
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    val urls = mutableListOf<Pair<String, String>>()
                    for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        val name = a.optString("name", "")
                        val dl = a.optString("browser_download_url", "")
                        if (name.endsWith(".apk", ignoreCase = true) && dl.isNotBlank()) {
                            urls.add(name to dl)
                        }
                    }
                    // Prefer release APK if present, else debug/any APK
                    apkUrl = urls.firstOrNull { it.first.contains("release", ignoreCase = true) }?.second
                        ?: urls.firstOrNull()?.second
                        ?: ""
                }

                val newer = isRemoteNewer(remoteTag = tag, localVersion = BuildConfig.VERSION_NAME)
                if (!newer || (apkUrl.isBlank() && htmlUrl.isBlank())) {
                    UpdateCheckResult.UpToDate(
                        currentVersion = BuildConfig.VERSION_NAME,
                        latestTag = tag.ifBlank { null }
                    )
                } else {
                    UpdateCheckResult.UpdateAvailable(
                        GitHubReleaseUpdate(
                            tagName = tag,
                            releaseTitle = title,
                            notes = notes,
                            apkDownloadUrl = apkUrl.ifBlank { htmlUrl },
                            releaseHtmlUrl = htmlUrl,
                            isNewerThanCurrent = true
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "GitHub update check failed", e)
            UpdateCheckResult.Error("تأكد من اتصال الإنترنت واسم مستودع جيت هوب ثم أعد المحاولة.")
        }
    }

    fun startUpdateDownload(context: Context, release: GitHubReleaseUpdate): Boolean {
        return try {
            if (release.apkDownloadUrl.endsWith(".apk", ignoreCase = true)) {
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                if (dm != null) {
                    val fileName = "AldeenAlIslami-${release.tagName.ifBlank { "update" }}.apk"
                    val request = DownloadManager.Request(Uri.parse(release.apkDownloadUrl))
                        .setTitle("تحديث تطبيق الدين الإسلامي ${release.tagName}")
                        .setDescription("جارٍ تنزيل ملف التحديث من جيت هوب...")
                        .setMimeType("application/vnd.android.package-archive")
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                        .setAllowedOverMetered(true)
                        .setAllowedOverRoaming(true)
                    dm.enqueue(request)
                    return true
                }
            }
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(release.apkDownloadUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(viewIntent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed launching update download", e)
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(release.releaseHtmlUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun isRemoteNewer(remoteTag: String, localVersion: String): Boolean {
        val remoteParts = parseNumericParts(remoteTag)
        val localParts = parseNumericParts(localVersion)
        if (remoteParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun parseNumericParts(raw: String): List<Int> {
        return Regex("\\d+").findAll(raw).mapNotNull { it.value.toIntOrNull() }.toList()
    }
}
