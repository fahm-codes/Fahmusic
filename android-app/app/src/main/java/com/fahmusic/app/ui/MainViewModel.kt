package com.fahmusic.app.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.fahmusic.app.data.AppMessage
import com.fahmusic.app.data.AppSettings
import com.fahmusic.app.data.AppTab
import com.fahmusic.app.data.DownloadHelper
import com.fahmusic.app.data.HomeFilter
import com.fahmusic.app.data.HomeSection
import com.fahmusic.app.data.LibraryFilter
import com.fahmusic.app.data.LocalStore
import com.fahmusic.app.data.LyricsResult
import com.fahmusic.app.data.OverlayPage
import com.fahmusic.app.data.Playlist
import com.fahmusic.app.data.PlaylistKind
import com.fahmusic.app.data.RadioStation
import com.fahmusic.app.data.RepeatMode
import com.fahmusic.app.data.Track
import com.fahmusic.app.data.YouTubeRepository
import com.fahmusic.app.player.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

data class UiState(
    val activeTab: AppTab = AppTab.HOME,
    val overlayPage: OverlayPage = OverlayPage.NONE,
    val homeFilter: HomeFilter = HomeFilter.ALL,
    val libraryFilter: LibraryFilter = LibraryFilter.PLAYLISTS,
    val openPlaylistId: String? = null,
    val homeSections: List<HomeSection> = emptyList(),
    val audiobooks: List<Track> = emptyList(),
    val audiobooksLoading: Boolean = false,
    val homeLoading: Boolean = true,
    val homeError: String? = null,
    val searchQuery: String = "",
    val searchResults: List<Track> = emptyList(),
    val searchLoading: Boolean = false,
    val playlists: List<Playlist> = emptyList(),
    val liked: List<Track> = emptyList(),
    val recent: List<Track> = emptyList(),
    val offline: List<Track> = emptyList(),
    val messages: List<AppMessage> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val queue: List<Track> = emptyList(),
    val queueIndex: Int = -1,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.OFF,
    val lyrics: LyricsResult = LyricsResult(found = false),
    val lyricsLoading: Boolean = false,
    val downloadingIds: Set<String> = emptySet(),
    val sleepEndsAtMs: Long = 0L,
    val message: String? = null,
    val showNowPlayingSheet: Boolean = false,
    val showProfileDrawer: Boolean = false,
    val showCreateSheet: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val repo = YouTubeRepository()
    private val store = LocalStore(application)

    private val _state = MutableStateFlow(
        UiState(
            playlists = store.loadPlaylists(),
            liked = store.loadLiked(),
            recent = store.loadRecent(),
            offline = store.loadOffline(),
            messages = store.loadMessages(),
            settings = store.loadSettings(),
        ),
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var sleepJob: Job? = null
    private var radioLoading = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update { it.copy(isBuffering = buffering) }
            if (playbackState == Player.STATE_ENDED) {
                playNext(auto = true)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            showMessage("Could not play this track.")
            _state.update { it.copy(isBuffering = false, isPlaying = false) }
        }
    }

    init {
        connectMediaController()
        loadHome()
        startProgressLoop()
    }

    private fun connectMediaController() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(ctx, token).buildAsync().also { future ->
            future.addListener(
                {
                    runCatching {
                        controller = future.get().also { it.addListener(playerListener) }
                    }
                },
                ContextCompat.getMainExecutor(ctx),
            )
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (true) {
                val p = controller
                if (p != null && _state.value.currentTrack != null) {
                    val dur = p.duration.takeIf { it > 0 }
                        ?: ((_state.value.currentTrack?.durationSec ?: 0L) * 1000L)
                    _state.update {
                        it.copy(
                            positionMs = p.currentPosition.coerceAtLeast(0L),
                            durationMs = dur.coerceAtLeast(0L),
                        )
                    }
                }
                delay(500)
            }
        }
    }

    fun loadHome() {
        viewModelScope.launch {
            _state.update { it.copy(homeLoading = true, homeError = null) }
            runCatching { repo.loadHomeSections() }
                .onSuccess { sections ->
                    _state.update {
                        it.copy(
                            homeSections = sections,
                            homeLoading = false,
                            homeError = if (sections.isEmpty()) "No songs loaded. Check your connection and retry." else null,
                        )
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(
                            homeLoading = false,
                            homeError = "Connection error. Please try again.",
                        )
                    }
                }
        }
    }

    fun setTab(tab: AppTab) {
        if (tab == AppTab.CREATE) {
            _state.update { it.copy(showCreateSheet = true) }
            return
        }
        _state.update {
            it.copy(
                activeTab = tab,
                overlayPage = OverlayPage.NONE,
                openPlaylistId = if (tab == AppTab.LIBRARY) it.openPlaylistId else null,
            )
        }
    }

    fun openOverlay(page: OverlayPage) {
        _state.update { it.copy(overlayPage = page, showProfileDrawer = false) }
    }

    fun setProfileDrawer(show: Boolean) = _state.update { it.copy(showProfileDrawer = show) }
    fun setCreateSheet(show: Boolean) = _state.update { it.copy(showCreateSheet = show) }

    fun setHomeFilter(filter: HomeFilter) {
        _state.update { it.copy(homeFilter = filter, activeTab = AppTab.HOME, overlayPage = OverlayPage.NONE) }
        if (filter == HomeFilter.AUDIOBOOKS && _state.value.audiobooks.isEmpty()) {
            viewModelScope.launch {
                _state.update { it.copy(audiobooksLoading = true) }
                val books = repo.loadAudiobooks(16)
                _state.update { it.copy(audiobooks = books, audiobooksLoading = false) }
            }
        }
    }

    fun sendMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        _state.update { st ->
            val updated = listOf(AppMessage("You", clean)) + st.messages
            store.saveMessages(updated)
            st.copy(messages = updated)
        }
        showMessage("Message saved")
    }

    fun openLibraryFilter(filter: LibraryFilter) {
        _state.update { it.copy(activeTab = AppTab.LIBRARY, libraryFilter = filter, openPlaylistId = null) }
    }

    fun openPlaylist(playlistId: String?) {
        _state.update { it.copy(activeTab = AppTab.LIBRARY, openPlaylistId = playlistId) }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun search(query: String = _state.value.searchQuery) {
        val clean = query.trim()
        _state.update { it.copy(searchQuery = query, activeTab = AppTab.SEARCH) }
        if (clean.isEmpty()) {
            _state.update { it.copy(searchResults = emptyList(), searchLoading = false) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(searchLoading = true) }
            runCatching { repo.searchTracks(clean, 20) }
                .onSuccess { items -> _state.update { it.copy(searchResults = items, searchLoading = false) } }
                .onFailure {
                    _state.update { it.copy(searchLoading = false) }
                    showMessage("Search failed. Check your internet connection.")
                }
        }
    }

    fun playFromList(list: List<Track>, index: Int) {
        if (list.isEmpty() || index !in list.indices) return
        _state.update { it.copy(queue = list, queueIndex = index) }
        playTrack(list[index])
    }

    fun playTrack(track: Track) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    currentTrack = track,
                    isBuffering = true,
                    positionMs = 0L,
                    durationMs = track.durationSec * 1000L,
                )
            }
            addRecent(track)

            val offlineCopy = _state.value.offline.find { it.id == track.id }
                ?.takeIf { !it.localPath.isNullOrBlank() && File(it.localPath).exists() }

            if (offlineCopy != null && !offlineCopy.localPath.isNullOrBlank()) {
                startExoPlayer(Uri.fromFile(File(offlineCopy.localPath)), offlineCopy)
                showMessage("Playing from Downloads")
            } else {
                runCatching { repo.resolveStream(track) }
                    .onSuccess { resolved ->
                        _state.update { it.copy(currentTrack = resolved.track) }
                        startExoPlayer(Uri.parse(resolved.streamUrl), resolved.track)
                    }
                    .onFailure { err ->
                        _state.update { it.copy(isBuffering = false, isPlaying = false) }
                        showMessage("Failed to load: ${err.message ?: "Error"}")
                    }
            }

            fetchLyrics(track)
            if (_state.value.settings.autoRadio && !track.isLiveRadio) {
                val st = _state.value
                if (st.queue.size - st.queueIndex <= 2) {
                    loadRadioQueue(track, replace = false)
                }
            }
        }
    }

    fun playRadioStation(station: RadioStation) {
        val radioTrack = Track(
            id = station.id,
            title = station.title,
            artist = station.subtitle,
            durationSec = 0L,
            isLiveRadio = true,
        )
        _state.update {
            it.copy(
                currentTrack = radioTrack,
                queue = listOf(radioTrack),
                queueIndex = 0,
                isBuffering = true,
                lyrics = LyricsResult(found = false),
            )
        }
        startExoPlayer(Uri.parse(station.streamUrl), radioTrack)
        showMessage("Live Radio: ${station.title}")
    }

    private fun startExoPlayer(uri: Uri, track: Track) {
        val p = controller ?: return
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle("Fahmusic")
            .apply {
                if (track.thumbnailUrl.isNotBlank()) {
                    setArtworkUri(Uri.parse(track.thumbnailUrl))
                }
            }
            .build()
        val item = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
        p.setMediaItem(item)
        p.prepare()
        p.playWhenReady = true
    }

    fun togglePlayPause() {
        val p = controller ?: return
        if (_state.value.currentTrack == null) return
        if (p.isPlaying) p.pause() else p.play()
    }

    fun seekTo(positionMs: Long) {
        if (_state.value.currentTrack?.isLiveRadio == true) return
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun playNext(auto: Boolean = false) {
        val st = _state.value
        val cur = st.currentTrack ?: return
        if (cur.isLiveRadio) return
        if (auto && st.repeat == RepeatMode.ONE) {
            seekTo(0L)
            controller?.play()
            return
        }
        if (st.queue.isEmpty()) return

        if (st.shuffle && st.queue.size > 1) {
            var nextIdx = st.queueIndex
            while (nextIdx == st.queueIndex) nextIdx = Random.nextInt(st.queue.size)
            _state.update { it.copy(queueIndex = nextIdx) }
            playTrack(st.queue[nextIdx])
            return
        }

        if (st.queueIndex + 1 < st.queue.size) {
            val nextIdx = st.queueIndex + 1
            _state.update { it.copy(queueIndex = nextIdx) }
            playTrack(st.queue[nextIdx])
        } else if (st.repeat == RepeatMode.ALL) {
            _state.update { it.copy(queueIndex = 0) }
            playTrack(st.queue[0])
        } else if (st.settings.autoRadio) {
            viewModelScope.launch {
                loadRadioQueue(cur, replace = false)
                val updated = _state.value
                if (updated.queueIndex + 1 < updated.queue.size) {
                    val nextIdx = updated.queueIndex + 1
                    _state.update { it.copy(queueIndex = nextIdx) }
                    playTrack(updated.queue[nextIdx])
                }
            }
        }
    }

    fun playPrevious() {
        val st = _state.value
        if (st.positionMs > 4000L) {
            seekTo(0L)
            return
        }
        if (st.queueIndex > 0) {
            val prevIdx = st.queueIndex - 1
            _state.update { it.copy(queueIndex = prevIdx) }
            playTrack(st.queue[prevIdx])
        }
    }

    fun refreshRadioQueue() {
        val cur = _state.value.currentTrack ?: return
        if (cur.isLiveRadio) return
        viewModelScope.launch { loadRadioQueue(cur, replace = true) }
    }

    private suspend fun loadRadioQueue(seed: Track, replace: Boolean) {
        if (radioLoading) return
        radioLoading = true
        runCatching { repo.getRadioTracks(seed, 15) }
            .onSuccess { fresh ->
                if (fresh.isNotEmpty()) {
                    _state.update { st ->
                        if (replace) {
                            st.copy(queue = listOf(seed) + fresh, queueIndex = 0)
                        } else {
                            val existing = st.queue.map { it.id }.toSet()
                            val unique = fresh.filter { it.id !in existing }
                            st.copy(queue = st.queue + unique)
                        }
                    }
                    if (replace) showMessage("Song Radio queue refreshed")
                }
            }
        radioLoading = false
    }

    fun toggleShuffle() = _state.update { it.copy(shuffle = !it.shuffle) }

    fun cycleRepeat() = _state.update {
        val next = when (it.repeat) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        it.copy(repeat = next)
    }

    fun toggleLike(track: Track) {
        if (track.isLiveRadio) return
        _state.update { st ->
            val exists = st.liked.any { it.id == track.id }
            val updated = if (exists) st.liked.filterNot { it.id == track.id } else listOf(track) + st.liked
            store.saveLiked(updated)
            st.copy(liked = updated)
        }
    }

    private fun addRecent(track: Track) {
        if (track.isLiveRadio) return
        _state.update { st ->
            val updated = (listOf(track) + st.recent.filterNot { it.id == track.id }).take(60)
            store.saveRecent(updated)
            st.copy(recent = updated)
        }
    }

    fun downloadTrack(track: Track) {
        if (track.isLiveRadio) {
            showMessage("Live radio cannot be downloaded.")
            return
        }
        if (_state.value.downloadingIds.contains(track.id)) return
        viewModelScope.launch {
            _state.update { it.copy(downloadingIds = it.downloadingIds + track.id) }
            showMessage("Downloading: ${track.title}")
            runCatching {
                val resolved = repo.resolveStream(track)
                DownloadHelper.downloadTrack(
                    context = getApplication(),
                    store = store,
                    resolved = resolved,
                    saveToPublicMusic = _state.value.settings.saveToPublicMusic,
                )
            }.onSuccess { saved ->
                _state.update { st ->
                    val updated = listOf(saved) + st.offline.filterNot { it.id == saved.id }
                    store.saveOffline(updated)
                    st.copy(offline = updated, downloadingIds = st.downloadingIds - track.id)
                }
                showMessage("Saved for offline playback")
            }.onFailure { err ->
                _state.update { it.copy(downloadingIds = it.downloadingIds - track.id) }
                showMessage("Download failed: ${err.message ?: "Error"}")
            }
        }
    }

    fun removeOffline(track: Track) {
        store.removeOfflineFile(track)
        _state.update { st ->
            val updated = st.offline.filterNot { it.id == track.id }
            store.saveOffline(updated)
            st.copy(offline = updated)
        }
        showMessage("Removed from Downloads")
    }

    fun clearAllOffline() {
        store.clearOfflineFiles()
        _state.update { it.copy(offline = emptyList()) }
        showMessage("All downloads cleared")
    }

    fun clearHistory() {
        store.saveRecent(emptyList())
        _state.update { it.copy(recent = emptyList()) }
        showMessage("Listening history cleared")
    }

    fun createPlaylist(name: String, kind: PlaylistKind = PlaylistKind.PLAYLIST, autoAdd: Track? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val code = if (kind != PlaylistKind.PLAYLIST) {
            "FAH-${Random.nextInt(10000, 99999)}"
        } else ""
        val seedTracks = when {
            autoAdd != null && !autoAdd.isLiveRadio -> listOf(autoAdd)
            kind == PlaylistKind.BLEND -> (_state.value.liked.take(5) + _state.value.recent.take(5)).distinctBy { it.id }
            else -> emptyList()
        }
        val pl = Playlist(
            id = "pl_${System.currentTimeMillis()}",
            name = clean,
            tracks = seedTracks,
            kind = kind,
            inviteCode = code,
        )
        _state.update { st ->
            val updated = listOf(pl) + st.playlists
            store.savePlaylists(updated)
            st.copy(
                playlists = updated,
                activeTab = if (kind != PlaylistKind.PLAYLIST) AppTab.LIBRARY else st.activeTab,
                openPlaylistId = if (kind != PlaylistKind.PLAYLIST) pl.id else st.openPlaylistId,
            )
        }
        showMessage(if (code.isNotEmpty()) "Created ${kind.label} • Code: $code" else "Created playlist “$clean”")
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        _state.update { st ->
            val updated = st.playlists.map { if (it.id == playlistId) it.copy(name = clean) else it }
            store.savePlaylists(updated)
            st.copy(playlists = updated)
        }
    }

    fun deletePlaylist(playlistId: String) {
        _state.update { st ->
            val updated = st.playlists.filterNot { it.id == playlistId }
            store.savePlaylists(updated)
            st.copy(playlists = updated, openPlaylistId = if (st.openPlaylistId == playlistId) null else st.openPlaylistId)
        }
        showMessage("Playlist deleted")
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        if (track.isLiveRadio) return
        _state.update { st ->
            val updated = st.playlists.map { pl ->
                if (pl.id == playlistId && pl.tracks.none { it.id == track.id }) {
                    pl.copy(tracks = pl.tracks + track)
                } else pl
            }
            store.savePlaylists(updated)
            st.copy(playlists = updated)
        }
        showMessage("Added to playlist")
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        _state.update { st ->
            val updated = st.playlists.map { pl ->
                if (pl.id == playlistId) pl.copy(tracks = pl.tracks.filterNot { it.id == trackId }) else pl
            }
            store.savePlaylists(updated)
            st.copy(playlists = updated)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _state.update { st ->
            val next = transform(st.settings)
            store.saveSettings(next)
            st.copy(settings = next)
        }
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepEndsAtMs = 0L) }
            showMessage("Sleep timer turned off")
            return
        }
        val endsAt = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepEndsAtMs = endsAt) }
        showMessage("Sleep timer set for $minutes min")
        sleepJob = viewModelScope.launch {
            delay(minutes * 60_000L)
            controller?.pause()
            _state.update { it.copy(sleepEndsAtMs = 0L) }
            showMessage("Sleep timer ended — paused")
        }
    }

    private fun fetchLyrics(track: Track) {
        viewModelScope.launch {
            _state.update { it.copy(lyricsLoading = true, lyrics = LyricsResult(found = false)) }
            val result = runCatching { repo.fetchLyrics(track) }.getOrDefault(LyricsResult(found = false))
            _state.update { it.copy(lyrics = result, lyricsLoading = false) }
        }
    }

    fun showNowPlaying(show: Boolean) = _state.update { it.copy(showNowPlayingSheet = show) }

    fun showMessage(msg: String) = _state.update { it.copy(message = msg) }
    fun clearMessage() = _state.update { it.copy(message = null) }

    override fun onCleared() {
        progressJob?.cancel()
        sleepJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
