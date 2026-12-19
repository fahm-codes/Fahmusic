package com.fahmusic.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

class LocalStore(context: Context) {
    private val gson = Gson()
    private val dir = File(context.filesDir, "fahmusic_store").apply { mkdirs() }
    val offlineDir = File(context.filesDir, "offline_audio").apply { mkdirs() }

    private val playlistsFile = File(dir, "playlists.json")
    private val likedFile = File(dir, "liked.json")
    private val recentFile = File(dir, "recent.json")
    private val offlineFile = File(dir, "offline.json")
    private val messagesFile = File(dir, "messages.json")
    private val settingsFile = File(dir, "settings.json")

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
        val raw = gson.fromJson(settingsFile.readText(), AppSettings::class.java) ?: return AppSettings()
        raw.copy(themeId = raw.resolvedTheme().name)
    }.getOrDefault(AppSettings())

    @Synchronized
    fun saveSettings(settings: AppSettings) = writeJson(settingsFile, settings)

    @Synchronized
    fun removeOfflineFile(track: Track) {
        track.localPath?.let { path ->
            runCatching { File(path).delete() }
        }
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
