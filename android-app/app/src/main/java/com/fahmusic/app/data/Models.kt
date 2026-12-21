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

enum class RadioMode(val label: String) {
    SONG("Song Radio"),
    ARTIST("Artist Radio"),
    MIX("For You Mix"),
}

data class WrappedEditorial2026(
    val topTracksGlobal: List<Track> = emptyList(),
    val topArtistsGlobal: List<Track> = emptyList(),
    val bestVideos2026: List<Track> = emptyList(),
)

data class RadioStation(
    val id: String,
    val title: String,
    val subtitle: String,
    val streamUrl: String,
    val colorHex: Long,
    val fallbackUrls: List<String> = emptyList(),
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
    val bitrateKbps: Int = 0,
    val codecLabel: String = "",
)

data class SongCredits(
    val performedBy: List<String> = emptyList(),
    val writtenBy: List<String> = emptyList(),
    val producedBy: List<String> = emptyList(),
    val album: String = "",
    val releaseDate: String = "",
    val label: String = "",
    val source: String = "",
) {
    fun hasAny(): Boolean =
        performedBy.isNotEmpty() || writtenBy.isNotEmpty() || producedBy.isNotEmpty() ||
            album.isNotBlank() || releaseDate.isNotBlank() || label.isNotBlank() || source.isNotBlank()
}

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

enum class AppRegion(val code: String, val label: String, val lang: String) {
    GLOBAL("GLOBAL", "Global (Worldwide)", "en"),
    BD("BD", "Bangladesh", "bn"),
    IN("IN", "India", "hi"),
    PK("PK", "Pakistan", "ur"),
    GB("GB", "United Kingdom", "en"),
    US("US", "United States", "en"),
    CA("CA", "Canada", "en"),
    AU("AU", "Australia", "en"),
    AE("AE", "United Arab Emirates", "ar"),
    JP("JP", "Japan", "ja"),
    KR("KR", "South Korea", "ko");

    companion object {
        fun fromCode(code: String?): AppRegion =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: BD
    }
}

enum class ReportType(val label: String, val githubLabel: String) {
    BUG("Bug Report", "bug"),
    AUDIO("Audio / Radio Issue", "audio"),
    FEATURE("Feature Request", "enhancement"),
}

data class AppSettings(
    val autoRadio: Boolean = true,
    val saveToPublicMusic: Boolean = false,
    val themeId: String = AppTheme.CORAL_SUNSET.name,
    val lightMode: Boolean = false,
    val userAge: Int = 0,
    val regionCode: String = AppRegion.BD.code,
    val youtubeApiKey: String = "",
    val githubFeedbackToken: String = "",
    val keepRecentTracksOffline: Boolean = true,
    val streamCacheLimitGb: Int = 2,
    val volumeNormalization: Boolean = false,
) {
    fun resolvedTheme(): AppTheme =
        AppTheme.entries.find { it.name == themeId } ?: AppTheme.CORAL_SUNSET

    fun resolvedRegion(): AppRegion = AppRegion.fromCode(regionCode)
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
    NONE, PROFILE, ARTIST, STATS, HISTORY, UPDATES, SETTINGS, MESSAGES
}

enum class HomeFilter(val label: String) {
    ALL("All"),
    MUSIC("Music"),
    RADIO("Radio"),
    WRAPPED("Wrapped"),
    AUDIOBOOKS("Audiobooks"),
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
