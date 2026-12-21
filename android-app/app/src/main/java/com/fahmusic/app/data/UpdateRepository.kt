package com.fahmusic.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String = "",
)

data class FeedbackResult(
    val submittedDirectly: Boolean,
    val issueUrl: String,
)

class UpdateRepository {
    private val client = OkHttpClient.Builder()
        .callTimeout(15, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun findUpdate(currentVersion: String): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Fahmusic-Android/$currentVersion")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("GitHub update check failed (${response.code}).")
            }
            val release = JsonParser.parseString(response.body?.string().orEmpty()).asJsonObject
            val tag = release.string("tag_name")
                ?: throw IOException("GitHub release is missing its version tag.")
            val latestVersion = tag.removePrefix("v")
            if (!isNewerVersion(latestVersion, currentVersion)) return@withContext null

            val apkUrl = release.getAsJsonArray("assets")
                ?.mapNotNull { it.takeIf { item -> item.isJsonObject }?.asJsonObject }
                ?.firstOrNull { it.string("name")?.endsWith(".apk", ignoreCase = true) == true }
                ?.string("browser_download_url")
                ?: throw IOException("The latest release does not include an APK.")
            AppUpdateInfo(
                versionName = latestVersion,
                apkUrl = apkUrl,
                releaseNotes = release.string("body").orEmpty(),
            )
        }
    }

    /** Downloads the release APK strictly inside private app storage for in-app installation. */
    suspend fun downloadApk(
        context: Context,
        update: AppUpdateInfo,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.filesDir, UPDATES_DIR).apply { mkdirs() }
        val safeVer = update.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(updatesDir, "Fahmusic-$safeVer.apk")
        val temp = File(updatesDir, "Fahmusic-$safeVer.apk.part")

        val req = Request.Builder()
            .url(update.apkUrl)
            .header("User-Agent", "Fahmusic-Android")
            .build()

        try {
            downloadClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("APK download failed (${resp.code}).")
                }
                val body = resp.body ?: throw IOException("Empty APK response.")
                val total = body.contentLength()
                var readTotal = 0L
                val buffer = ByteArray(16 * 1024)
                body.byteStream().use { input ->
                    temp.outputStream().use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            readTotal += read
                            if (total > 0L) {
                                onProgress((readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                throw IOException("Could not finalize downloaded APK.")
            }
            onProgress(1f)
            target
        } finally {
            if (temp.exists()) temp.delete()
        }
    }

    /**
     * Triggers Android's native in-app package installer via FileProvider (no browser redirect).
     * Returns true if installer opened, or false if the user first needs to enable unknown sources.
     */
    fun installApk(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) throw IOException("Downloaded APK file is missing.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }

    /** Removes any downloaded APK whose version is <= the currently installed version (plus temp files). */
    fun cleanupOldApks(context: Context, currentVersion: String): Int {
        val updatesDir = File(context.filesDir, UPDATES_DIR)
        if (!updatesDir.exists()) return 0
        var deleted = 0
        updatesDir.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            if (file.name.endsWith(".part", ignoreCase = true)) {
                if (file.delete()) deleted += 1
                return@forEach
            }
            if (file.name.endsWith(".apk", ignoreCase = true)) {
                val ver = APK_VERSION_REGEX.find(file.name)?.groupValues?.getOrNull(1)
                val isOldOrSame = ver == null || !isNewerVersion(ver, currentVersion)
                if (isOldOrSame && file.delete()) {
                    deleted += 1
                }
            }
        }
        return deleted
    }

    /**
     * Submits Report & Feedback directly to GitHub Issues API when a token is configured.
     * Falls back cleanly to a pre-filled GitHub new-issue URL (never embeds secret tokens in APK).
     */
    suspend fun submitFeedback(
        type: ReportType,
        title: String,
        description: String,
        diagnostics: String,
        githubToken: String,
    ): FeedbackResult = withContext(Dispatchers.IO) {
        val fullTitle = "[${type.label}] ${title.trim()}"
        val fullBody = buildString {
            appendLine(description.trim())
            appendLine()
            appendLine("---")
            appendLine("**Diagnostics**")
            appendLine(diagnostics)
        }
        val prefilledUrl = "https://github.com/fahm-codes/Fahmusic/issues/new" +
            "?title=${URLEncoder.encode(fullTitle, "UTF-8")}" +
            "&body=${URLEncoder.encode(fullBody, "UTF-8")}" +
            "&labels=${URLEncoder.encode(type.githubLabel, "UTF-8")}"

        val token = githubToken.trim()
        if (token.isBlank()) {
            return@withContext FeedbackResult(submittedDirectly = false, issueUrl = prefilledUrl)
        }

        val payload = JsonObject().apply {
            addProperty("title", fullTitle)
            addProperty("body", fullBody)
            add("labels", JsonArray().apply { add(type.githubLabel) })
        }
        val req = Request.Builder()
            .url(ISSUES_API_URL)
            .header("Accept", "application/vnd.github+json")
            .header("Authorization", "Bearer $token")
            .header("User-Agent", "Fahmusic-Android")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("GitHub issue submit failed (${resp.code}).")
            }
            val json = JsonParser.parseString(resp.body?.string().orEmpty()).asJsonObject
            val htmlUrl = json.string("html_url") ?: prefilledUrl
            FeedbackResult(submittedDirectly = true, issueUrl = htmlUrl)
        }
    }

    private fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = VERSION_PART_REGEX.findAll(latest).map { it.value.toLong() }.toList()
        val currentParts = VERSION_PART_REGEX.findAll(current).map { it.value.toLong() }.toList()
        if (latestParts.isEmpty() || currentParts.isEmpty()) {
            return false
        }
        for (index in 0 until maxOf(latestParts.size, currentParts.size)) {
            val latestPart = latestParts.getOrElse(index) { 0L }
            val currentPart = currentParts.getOrElse(index) { 0L }
            if (latestPart != currentPart) return latestPart > currentPart
        }
        return false
    }

    private fun JsonObject.string(name: String): String? =
        get(name)?.takeUnless { it.isJsonNull }?.asString

    private companion object {
        const val UPDATES_DIR = "updates"
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/fahm-codes/Fahmusic/releases/latest"
        const val ISSUES_API_URL =
            "https://api.github.com/repos/fahm-codes/Fahmusic/issues"
        val VERSION_PART_REGEX = Regex("""\d+""")
        val APK_VERSION_REGEX = Regex("""Fahmusic-([0-9][0-9A-Za-z._-]*)\.apk""", RegexOption.IGNORE_CASE)
    }
}
