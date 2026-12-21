package com.fahmusic.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

class LocalStore(context: Context) {
    private val gson = Gson()
    private val dir = File(context.filesDir, "fahmusic_store").apply { mkdirs() }
    val offlineDir = File(context.filesDir, "offline_audio").apply { mkdirs() }
    val streamCacheDir = File(context.filesDir, "stream_cache").apply { mkdirs() }

    private val playlistsFile = File(dir, "playlists.json")
    private val likedFile = File(dir, "liked.json")
    private val recentFile = File(dir, "recent.json")
    private val offlineFile = File(dir, "offline.json")
    private val cacheFile = File(dir, "stream_cache.json")
    private val listeningStatsFile = File(dir, "listening_stats.json")
    private val messagesFile = File(dir, "messages.json")
    private val settingsFile = File(dir, "settings.json")
    private val creditsCacheFile = File(dir, "credits_cache.json")
    private val lyricsCacheFile = File(dir, "lyrics_cache.json")

    @Synchronized
    fun loadPlaylists(): List<Playlist> =
        readList(playlistsFile, object : TypeToken<List<Playlist>>() {})

    @Synchronized
    fun savePlaylists(items: List<Playlist>) = writeJson(playlistsFile, items)

    @Synchronized
    fun loadLiked(): List<Track> =
        readList(likedFile, object : TypeToken<List<Track>>() {})

    @Synchronized
    fun saveLiked(items: List<Track>) = writeJson(likedFile, items)

    @Synchronized
    fun loadRecent(): List<Track> =
        readList(recentFile, object : TypeToken<List<Track>>() {})

    @Synchronized
    fun saveRecent(items: List<Track>) = writeJson(recentFile, items.take(60))

    @Synchronized
    fun loadOffline(): List<Track> =
        readList(offlineFile, object : TypeToken<List<Track>>() {})
            .filter { t -> !t.localPath.isNullOrBlank() && File(t.localPath).exists() }

    @Synchronized
    fun saveOffline(items: List<Track>) = writeJson(offlineFile, items)

    @Synchronized
    fun loadCachedTracks(): List<Track> =
        readList(cacheFile, object : TypeToken<List<Track>>() {})
            .filter { t -> !t.localPath.isNullOrBlank() && File(t.localPath).exists() }

    @Synchronized
    fun saveCachedTracks(items: List<Track>) = writeJson(cacheFile, items)

    @Synchronized
    fun cacheFileFor(trackId: String): File {
        val safeId = trackId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(streamCacheDir, "$safeId.audio")
    }

    @Synchronized
    fun removeCachedFile(track: Track) {
        track.localPath?.let { path -> File(path).delete() }
    }

    @Synchronized
    fun clearStreamCache() {
        streamCacheDir.listFiles()?.forEach { file ->
            if (file.isFile) file.delete()
        }
        saveCachedTracks(emptyList())
    }

    @Synchronized
    fun loadListeningStats(): ListeningStats = runCatching {
        if (!listeningStatsFile.exists()) return ListeningStats()
        gson.fromJson(listeningStatsFile.readText(), ListeningStats::class.java) ?: ListeningStats()
    }.getOrDefault(ListeningStats())

    @Synchronized
    fun saveListeningStats(stats: ListeningStats) = writeJson(listeningStatsFile, stats)

    @Synchronized
    fun loadMessages(): List<AppMessage> {
        val loaded = readList(messagesFile, object : TypeToken<List<AppMessage>>() {})
        return loaded.ifEmpty {
            listOf(AppMessage("Fahmusic Team", "Welcome to Fahmusic! Invite friends to try Collaborative Playlists & Blend."))
        }
    }

    @Synchronized
    fun saveMessages(items: List<AppMessage>) = writeJson(messagesFile, items.take(100))

    @Synchronized
    fun loadSettings(): AppSettings = runCatching {
        if (!settingsFile.exists()) return AppSettings()
        val json = com.google.gson.JsonParser.parseString(settingsFile.readText()).asJsonObject
        val raw = gson.fromJson(json, AppSettings::class.java) ?: return AppSettings()
        raw.copy(
            themeId = raw.resolvedTheme().name,
            regionCode = raw.resolvedRegion().code,
            // v1.1.4 enforces private internal storage only for downloaded tracks.
            saveToPublicMusic = false,
            keepRecentTracksOffline = if (json.has("keepRecentTracksOffline")) raw.keepRecentTracksOffline else true,
            streamCacheLimitGb = raw.streamCacheLimitGb.takeIf { it in listOf(1, 2, 5, 10) } ?: 2,
        )
    }.getOrDefault(AppSettings())

    @Synchronized
    fun saveSettings(settings: AppSettings) = writeJson(settingsFile, settings)

    @Synchronized
    fun loadCreditsCache(): Map<String, SongCredits> = runCatching {
        if (!creditsCacheFile.exists()) return emptyMap()
        val type = object : TypeToken<Map<String, SongCredits>>() {}.type
        gson.fromJson<Map<String, SongCredits>>(creditsCacheFile.readText(), type) ?: emptyMap()
    }.getOrDefault(emptyMap())

    @Synchronized
    fun saveCreditsCache(cache: Map<String, SongCredits>) {
        val trimmed = if (cache.size > 200) {
            cache.entries.toList().takeLast(200).associate { it.key to it.value }
        } else {
            cache
        }
        writeJson(creditsCacheFile, trimmed)
    }

    @Synchronized
    fun loadLyricsCache(): Map<String, LyricsResult> = runCatching {
        if (!lyricsCacheFile.exists()) return emptyMap()
        val type = object : TypeToken<Map<String, LyricsResult>>() {}.type
        gson.fromJson<Map<String, LyricsResult>>(lyricsCacheFile.readText(), type) ?: emptyMap()
    }.getOrDefault(emptyMap())

    @Synchronized
    fun saveLyricsCache(cache: Map<String, LyricsResult>) {
        val trimmed = if (cache.size > 150) {
            cache.entries.toList().takeLast(150).associate { it.key to it.value }
        } else {
            cache
        }
        writeJson(lyricsCacheFile, trimmed)
    }

    @Synchronized
    fun removeOfflineFile(track: Track): Boolean {
        var removed = true
        track.localPath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                removed = file.delete()
            }
        }
        val fallback = offlineDir.listFiles { f -> f.nameWithoutExtension == track.id }
        fallback?.forEach { f ->
            if (!f.delete()) removed = false
        }
        return removed
    }

    @Synchronized
    fun clearOfflineFiles() {
        offlineDir.listFiles()?.forEach { runCatching { it.delete() } }
        saveOffline(emptyList())
    }

    private fun <T> readList(file: File, token: TypeToken<List<T>>): List<T> = runCatching {
        if (!file.exists()) return emptyList()
        gson.fromJson<List<T>>(file.readText(), token.type) ?: emptyList()
    }.getOrDefault(emptyList())

    private fun writeJson(file: File, value: Any) {
        runCatching {
            file.writeText(gson.toJson(value))
        }
    }
}
