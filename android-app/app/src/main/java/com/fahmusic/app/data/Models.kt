package com.fahmusic.app.data

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSec: Long = 0L,
    val thumbnailUrl: String = "",
    val sourceUrl: String = "",
    val isLiveRadio: Boolean = false,
    val localPath: String? = null,
    val sizeBytes: Long = 0L,
    val lastPlayedAtMs: Long = 0L,
)

enum class PlaylistKind(val label: String) {
    PLAYLIST("Playlist"),
    COLLAB("Collaborative"),
    BLEND("Blend"),
}

data class Playlist(
    val id: String,
    val name: String,
    val tracks: List<Track> = emptyList(),
    val kind: PlaylistKind = PlaylistKind.PLAYLIST,
    val inviteCode: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val coverUrl: String = "",
)

data class ImportedSpotifyPlaylist(
    val id: String,
    val name: String,
    val coverUrl: String,
    val tracks: List<Track>,
)

data class AppMessage(
    val from: String,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class RadioStation(
    val id: String,
    val title: String,
    val subtitle: String,
    val streamUrl: String,
    val colorHex: Long,
)

data class HomeSection(
    val title: String,
    val query: String,
    val tracks: List<Track>,
    val headerArtistImageUrl: String = "",
)

data class ResolvedStream(
    val track: Track,
    val streamUrl: String,
    val ext: String,
    val mimeType: String,
    val expiresAtMs: Long,
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
)

data class LyricsResult(
    val found: Boolean,
    val synced: List<LyricLine> = emptyList(),
    val plain: String = "",
)

enum class AppTheme(val label: String, val desc: String) {
    CORAL_SUNSET("Coral Sunset", "Warm coral & peach glow"),
    ELECTRIC_INDIGO("Electric Indigo", "Midnight obsidian & indigo"),
    SUNSET_AMBER("Sunset Amber", "Golden amber & espresso"),
    COBALT_TANGERINE("Cobalt Tangerine", "Electric blue & tangerine"),
}

data class AppSettings(
    val autoRadio: Boolean = true,
    val saveToPublicMusic: Boolean = true,
    val themeId: String = AppTheme.CORAL_SUNSET.name,
    val keepRecentTracksOffline: Boolean = true,
    val streamCacheLimitGb: Int = 2,
) {
    fun resolvedTheme(): AppTheme =
        AppTheme.entries.find { it.name == themeId } ?: AppTheme.CORAL_SUNSET
}

data class ListeningStats(
    val totalListenedSeconds: Long = 0L,
    val listenedSecondsByTrack: Map<String, Long> = emptyMap(),
    val playCountsByTrack: Map<String, Int> = emptyMap(),
)

enum class AppTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIBRARY("Your Library"),
    DOWNLOADS("Downloads"),
    CREATE("Create"),
}

enum class OverlayPage {
    NONE, STATS, HISTORY, UPDATES, SETTINGS, MESSAGES
}

enum class HomeFilter(val label: String) {
    ALL("All"),
    MUSIC("Music"),
    RADIO("Radio"),
    AUDIOBOOKS("Audiobooks"),
    WRAPPED("Wrapped"),
}

enum class LibraryFilter(val label: String) {
    PLAYLISTS("Playlists"),
    LIKED("Liked"),
    OFFLINE("Downloads"),
}

enum class SheetTab(val label: String) {
    PLAYER("Song"),
    LYRICS("Lyrics"),
    QUEUE("Queue"),
}

enum class RepeatMode {
    OFF, ALL, ONE
}
