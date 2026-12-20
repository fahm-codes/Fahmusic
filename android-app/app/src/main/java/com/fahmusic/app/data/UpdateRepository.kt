package com.fahmusic.app.data

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val versionName: String,
    val apkUrl: String,
)

class UpdateRepository {
    private val client = OkHttpClient.Builder()
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun findUpdate(currentVersion: String): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Fahmusic-Android")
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
            )
        }
    }

    private fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = VERSION_PART_REGEX.findAll(latest).map { it.value.toLong() }.toList()
        val currentParts = VERSION_PART_REGEX.findAll(current).map { it.value.toLong() }.toList()
        if (latestParts.isEmpty() || currentParts.isEmpty()) {
            throw IOException("Could not compare app versions.")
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
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/fahm-codes/Fahmusic/releases/latest"
        val VERSION_PART_REGEX = Regex("""\d+""")
    }
}
