package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed class UpdateCheckResult {
    data class UpToDate(
        val currentVersion: String,
        val checkedAtMillis: Long = System.currentTimeMillis()
    ) : UpdateCheckResult()

    data class UpdateAvailable(
        val latestVersion: String,
        val releaseTitle: String,
        val notes: String,
        val downloadUrl: String,
        val apkFileName: String,
        val apkSizeBytes: Long,
        val publishedAtIso: String,
        val buildKey: String,
        val isApkDirect: Boolean,
        val isSameVersionNewBuild: Boolean
    ) : UpdateCheckResult()

    data class Error(
        val messageAr: String,
        val messageEn: String,
        val fallbackUrl: String? = null
    ) : UpdateCheckResult()
}

object AppUpdateChecker {
    private const val PREFS_NAME = "gl_live_update_prefs"
    private const val KEY_GITHUB_REPO = "github_repo"
    private const val KEY_AUTO_CHECK = "auto_check_enabled"
    private const val KEY_SKIPPED_BUILD = "skipped_build_key"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_LAST_ETAG = "last_etag"
    private const val KEY_CACHED_JSON = "cached_release_json"
    private const val KEY_CACHED_REPO = "cached_release_repo"

    const val DEFAULT_GITHUB_REPO = "hasaneh299-spec/GL-Live-"
    private val LEGACY_GITHUB_REPOS = setOf(
        "hasaneh299-spec/Glspor",
        "hasaneh299-spec/GL-Live"
    )
    private const val AUTO_CHECK_COOLDOWN_MS = 3 * 60 * 1000L // 3 minutes
    private const val INSTALL_CLOCK_BUFFER_MS = 90 * 1000L // 90s tolerance for CI/device clock skew

    private val repoRegex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun getCurrentVersion(): String = BuildConfig.VERSION_NAME

    fun getCurrentVersionCode(): Int = BuildConfig.VERSION_CODE

    fun isInstalledFromPlayStore(context: Context): Boolean {
        return runCatching {
            val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(context.packageName)
            }
            installer == "com.android.vending"
        }.getOrDefault(false)
    }

    fun getInstalledUpdateTimeMs(context: Context): Long {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.lastUpdateTime
        }.getOrDefault(0L)
    }

    fun getSavedRepo(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_GITHUB_REPO, DEFAULT_GITHUB_REPO)?.trim()
        if (LEGACY_GITHUB_REPOS.any { saved.equals(it, ignoreCase = true) }) {
            prefs.edit()
                .putString(KEY_GITHUB_REPO, DEFAULT_GITHUB_REPO)
                .remove(KEY_LAST_ETAG)
                .remove(KEY_CACHED_JSON)
                .remove(KEY_CACHED_REPO)
                .remove(KEY_SKIPPED_BUILD)
                .apply()
            return DEFAULT_GITHUB_REPO
        }
        return if (!saved.isNullOrBlank() && repoRegex.matches(saved)) saved else DEFAULT_GITHUB_REPO
    }

    fun saveRepo(context: Context, rawRepo: String): Boolean {
        val normalized = normalizeRepoInput(rawRepo)
        if (!repoRegex.matches(normalized)) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val oldRepo = prefs.getString(KEY_GITHUB_REPO, "")
        prefs.edit()
            .putString(KEY_GITHUB_REPO, normalized)
            .apply {
                if (oldRepo != normalized) {
                    remove(KEY_LAST_ETAG)
                    remove(KEY_CACHED_JSON)
                    remove(KEY_CACHED_REPO)
                    remove(KEY_SKIPPED_BUILD)
                }
            }
            .apply()
        return true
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

    fun skipBuild(context: Context, buildKey: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SKIPPED_BUILD, buildKey)
            .apply()
    }

    fun clearSkippedBuild(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SKIPPED_BUILD)
            .apply()
    }

    fun getLastCheckedMillis(context: Context): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_CHECK_MS, 0L)
    }

    fun shouldAutoCheckNow(context: Context): Boolean {
        if (isInstalledFromPlayStore(context)) return false
        if (!isAutoCheckEnabled(context)) return false
        val last = getLastCheckedMillis(context)
        return (System.currentTimeMillis() - last) >= AUTO_CHECK_COOLDOWN_MS
    }

    fun normalizeRepoInput(raw: String): String {
        return raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .trim('/')
            .removeSuffix(".git")
    }

    fun isNewerVersion(remoteRaw: String, localRaw: String): Boolean {
        val remoteParts = parseVersionParts(remoteRaw)
        val localParts = parseVersionParts(localRaw)
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split('.').map { it.toIntOrNull() ?: 0 }
    }

    private fun parseIsoToMillis(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }.parse(iso.trim())?.time ?: 0L
            }.getOrDefault(0L)
            if (parsed > 0L) return parsed
        }
        return 0L
    }

    fun formatBytes(bytes: Long, isAr: Boolean): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f %s", mb, if (isAr) "ميجابايت" else "MB")
        } else {
            val kb = bytes / 1024.0
            String.format(Locale.US, "%.0f %s", kb, if (isAr) "كيلوبايت" else "KB")
        }
    }

    fun formatRelativeTime(epochMs: Long, isAr: Boolean): String {
        if (epochMs <= 0L) return if (isAr) "لم يتم الفحص بعد" else "Never checked"
        val diffMin = ((System.currentTimeMillis() - epochMs) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1L -> if (isAr) "الآن" else "Just now"
            diffMin < 60L -> if (isAr) "منذ $diffMin د" else "${diffMin}m ago"
            diffMin < 1440L -> {
                val hrs = diffMin / 60L
                if (isAr) "منذ $hrs س" else "${hrs}h ago"
            }
            else -> {
                val days = diffMin / 1440L
                if (isAr) "منذ $days ي" else "${days}d ago"
            }
        }
    }

    suspend fun checkForUpdate(
        context: Context,
        repoOverride: String? = null,
        isManualCheck: Boolean = false
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repo = repoOverride?.let(::normalizeRepoInput) ?: getSavedRepo(context)
        if (!repoRegex.matches(repo)) {
            return@withContext UpdateCheckResult.Error(
                messageAr = "اسم المستودع غير صحيح. استخدم الصيغة: owner/repo",
                messageEn = "Invalid repository format. Use: owner/repo"
            )
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cachedRepo = prefs.getString(KEY_CACHED_REPO, null)
        val cachedJson = if (cachedRepo == repo) prefs.getString(KEY_CACHED_JSON, null) else null
        val savedEtag = if (cachedRepo == repo && !isManualCheck) prefs.getString(KEY_LAST_ETAG, null) else null

        val releasesPageUrl = "https://github.com/$repo/releases"
        val primaryUrl = "https://api.github.com/repos/$repo/releases/latest"

        fun fetchReleaseJson(url: String, etag: String?): Pair<Int, Pair<String?, String?>> {
            val builder = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "GL-Live-Android/${BuildConfig.VERSION_NAME}")
            if (!etag.isNullOrBlank()) {
                builder.header("If-None-Match", etag)
            }
            client.newCall(builder.build()).execute().use { response ->
                val newEtag = response.header("ETag")
                val body = if (response.code == 200) response.body?.string() else null
                return response.code to (body to newEtag)
            }
        }

        runCatching {
            var (code, payload) = fetchReleaseJson(primaryUrl, savedEtag)
            var (bodyStr, newEtag) = payload

            // 304 Not Modified: reuse cached JSON without consuming GitHub API rate limit
            if (code == 304 && !cachedJson.isNullOrBlank()) {
                bodyStr = cachedJson
                code = 200
            }

            // Fallback to /releases?per_page=1 if /releases/latest returns 404
            if (code == 404) {
                val (fbCode, fbPayload) = fetchReleaseJson(
                    "https://api.github.com/repos/$repo/releases?per_page=1",
                    null
                )
                if (fbCode == 200 && !fbPayload.first.isNullOrBlank()) {
                    val arr = JSONArray(fbPayload.first)
                    if (arr.length() > 0) {
                        bodyStr = arr.optJSONObject(0)?.toString()
                        newEtag = null
                        code = 200
                    }
                }
            }

            prefs.edit().putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()).apply()

            when (code) {
                200 -> {
                    val raw = bodyStr.orEmpty()
                    if (raw.isBlank()) {
                        return@withContext UpdateCheckResult.Error(
                            messageAr = "استجابة فارغة من مستودع التحديثات.",
                            messageEn = "Empty response from update repository.",
                            fallbackUrl = releasesPageUrl
                        )
                    }
                    // Persist cache + ETag for fast future checks
                    prefs.edit()
                        .putString(KEY_CACHED_JSON, raw)
                        .putString(KEY_CACHED_REPO, repo)
                        .apply {
                            if (!newEtag.isNullOrBlank()) putString(KEY_LAST_ETAG, newEtag)
                        }
                        .apply()

                    val json = JSONObject(raw)
                    val tagName = json.optString("tag_name").trim()
                    val cleanVersion = tagName.removePrefix("v").removePrefix("V").ifBlank { tagName }
                    val currentVersion = getCurrentVersion()

                    if (cleanVersion.isBlank()) {
                        return@withContext UpdateCheckResult.Error(
                            messageAr = "تعذر قراءة رقم الإصدار من المستودع.",
                            messageEn = "Could not read release version from repository.",
                            fallbackUrl = releasesPageUrl
                        )
                    }

                    val htmlUrl = json.optString("html_url").trim()
                    var apkUrl = ""
                    var apkName = "GL-Live-v$cleanVersion.apk"
                    var apkSize = 0L
                    var assetUpdatedIso = ""
                    var assetId = 0L

                    val assets = json.optJSONArray("assets")
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.optJSONObject(i) ?: continue
                            val name = asset.optString("name")
                            val dlUrl = asset.optString("browser_download_url").trim()
                            if (name.endsWith(".apk", ignoreCase = true) && dlUrl.startsWith("https://")) {
                                apkUrl = dlUrl
                                apkName = name.ifBlank { apkName }
                                apkSize = asset.optLong("size", 0L)
                                assetUpdatedIso = asset.optString("updated_at").trim()
                                assetId = asset.optLong("id", 0L)
                                break
                            }
                        }
                    }

                    val publishedIso = assetUpdatedIso.ifBlank { json.optString("published_at").trim() }
                    val remoteBuildMs = parseIsoToMillis(publishedIso)
                    val installedUpdateMs = getInstalledUpdateTimeMs(context)

                    val isHigherVersion = isNewerVersion(cleanVersion, currentVersion)
                    val isSameVersionNewerBuild = !isHigherVersion &&
                        cleanVersion.equals(currentVersion, ignoreCase = true) &&
                        apkUrl.isNotBlank() &&
                        remoteBuildMs > 0L &&
                        installedUpdateMs > 0L &&
                        remoteBuildMs > (installedUpdateMs + INSTALL_CLOCK_BUFFER_MS)

                    val buildKey = "${cleanVersion}_${assetId}_${publishedIso}"
                    val skippedKey = prefs.getString(KEY_SKIPPED_BUILD, null)

                    if (!isHigherVersion && !isSameVersionNewerBuild) {
                        return@withContext UpdateCheckResult.UpToDate(currentVersion)
                    }

                    if (!isManualCheck && skippedKey == buildKey) {
                        return@withContext UpdateCheckResult.UpToDate(currentVersion)
                    }

                    val finalUrl = when {
                        apkUrl.isNotBlank() -> apkUrl
                        htmlUrl.startsWith("https://") -> htmlUrl
                        else -> "$releasesPageUrl/latest"
                    }

                    val releaseTitle = json.optString("name").trim().ifBlank { "GL Live v$cleanVersion" }
                    val notes = json.optString("body").trim()

                    UpdateCheckResult.UpdateAvailable(
                        latestVersion = cleanVersion,
                        releaseTitle = releaseTitle,
                        notes = notes,
                        downloadUrl = finalUrl,
                        apkFileName = apkName,
                        apkSizeBytes = apkSize,
                        publishedAtIso = publishedIso,
                        buildKey = buildKey,
                        isApkDirect = apkUrl.isNotBlank(),
                        isSameVersionNewBuild = isSameVersionNewerBuild
                    )
                }
                404 -> UpdateCheckResult.Error(
                    messageAr = "لا يوجد إصدار (Release) منشور بعد في $repo. تأكد من رفع الكود وتشغيل بناء GitHub.",
                    messageEn = "No published Release found in $repo yet. Push your code and let GitHub Actions finish.",
                    fallbackUrl = releasesPageUrl
                )
                403 -> {
                    // Gracefully fall back to cached release JSON if available
                    if (!cachedJson.isNullOrBlank()) {
                        UpdateCheckResult.Error(
                            messageAr = "تم تجاوز حد طلبات GitHub مؤقتاً. حاول بعد دقائق قليلة.",
                            messageEn = "GitHub rate limit reached temporarily. Try again in a few minutes.",
                            fallbackUrl = releasesPageUrl
                        )
                    } else {
                        UpdateCheckResult.Error(
                            messageAr = "تم تجاوز حد طلبات GitHub مؤقتاً. يمكنك فتح صفحة الإصدارات مباشرة.",
                            messageEn = "GitHub rate limit reached. You can open the Releases page directly.",
                            fallbackUrl = releasesPageUrl
                        )
                    }
                }
                else -> UpdateCheckResult.Error(
                    messageAr = "فشل التحقق من التحديث (HTTP $code).",
                    messageEn = "Update check failed (HTTP $code).",
                    fallbackUrl = releasesPageUrl
                )
            }
        }.getOrElse {
            UpdateCheckResult.Error(
                messageAr = "تعذر الاتصال بخادم التحديثات. تحقق من الإنترنت.",
                messageEn = "Could not reach update server. Check your internet connection.",
                fallbackUrl = releasesPageUrl
            )
        }
    }

    /**
     * Downloads direct APK releases cleanly using Android's zero-permission DownloadManager
     * with a live progress notification bar, falling back to browser if unavailable.
     */
    fun downloadUpdate(
        context: Context,
        update: UpdateCheckResult.UpdateAvailable
    ): Boolean {
        if (!update.isApkDirect || !update.downloadUrl.startsWith("https://")) {
            return openDownload(context, update.downloadUrl)
        }
        return runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                ?: return openDownload(context, update.downloadUrl)
            val safeName = update.apkFileName
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "GL-Live-update.apk" }
                .let { base ->
                    if (base.endsWith(".apk", ignoreCase = true)) {
                        base.dropLast(4) + ".apk"
                    } else {
                        "$base.apk"
                    }
                }

            val request = DownloadManager.Request(Uri.parse(update.downloadUrl)).apply {
                setTitle(update.releaseTitle.ifBlank { "GL Live v${update.latestVersion}" })
                setDescription(safeName)
                setMimeType("application/vnd.android.package-archive")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(false)
            }
            dm.enqueue(request)
            true
        }.getOrElse {
            openDownload(context, update.downloadUrl)
        }
    }

    fun openDownload(context: Context, url: String): Boolean {
        if (!url.startsWith("https://")) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
