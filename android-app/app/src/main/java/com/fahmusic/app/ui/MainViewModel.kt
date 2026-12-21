package com.fahmusic.app.ui

import android.app.Application
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import com.fahmusic.app.BuildConfig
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
import com.fahmusic.app.data.AppUpdateInfo
import com.fahmusic.app.data.DownloadHelper
import com.fahmusic.app.data.FeedbackResult
import com.fahmusic.app.data.HomeFilter
import com.fahmusic.app.data.HomeSection
import com.fahmusic.app.data.LibraryFilter
import com.fahmusic.app.data.ListeningStats
import com.fahmusic.app.data.LocalStore
import com.fahmusic.app.data.LyricsResult
import com.fahmusic.app.data.OverlayPage
import com.fahmusic.app.data.SongCredits
import com.fahmusic.app.data.Playlist
import com.fahmusic.app.data.PlaylistKind
import com.fahmusic.app.data.RadioMode
import com.fahmusic.app.data.RadioStation
import com.fahmusic.app.data.RepeatMode
import com.fahmusic.app.data.ReportType
import com.fahmusic.app.data.Track
import com.fahmusic.app.data.UpdateRepository
import com.fahmusic.app.data.WrappedEditorial2026
import com.fahmusic.app.data.YouTubeRepository
import com.fahmusic.app.player.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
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
    val radioMode: RadioMode = RadioMode.SONG,
    val radioSeedLabel: String = "",
    val radioTracks: List<Track> = emptyList(),
    val radioTabLoading: Boolean = false,
    val wrappedEditorial: WrappedEditorial2026 = WrappedEditorial2026(),
    val wrappedEditorialLoading: Boolean = false,
    val artistProfileName: String = "",
    val artistProfileThumb: String = "",
    val artistSections: List<HomeSection> = emptyList(),
    val artistProfileLoading: Boolean = false,
    val homeLoading: Boolean = true,
    val homeError: String? = null,
    val searchQuery: String = "",
    val searchResults: List<Track> = emptyList(),
    val searchLoading: Boolean = false,
    val playlists: List<Playlist> = emptyList(),
    val liked: List<Track> = emptyList(),
    val recent: List<Track> = emptyList(),
    val offline: List<Track> = emptyList(),
    val cached: List<Track> = emptyList(),
    val listeningStats: ListeningStats = ListeningStats(),
    val isOnline: Boolean = true,
    val messages: List<AppMessage> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val availableUpdate: AppUpdateInfo? = null,
    val updateCheckError: String? = null,
    val isCheckingForUpdates: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float = 0f,
    val downloadedApkPath: String? = null,
    val showFeedbackDialog: Boolean = false,
    val isSubmittingFeedback: Boolean = false,
    val feedbackSubmittedFromShake: Boolean = false,
    val playlistSongQuery: String = "",
    val playlistSongSuggestions: List<Track> = emptyList(),
    val isLoadingPlaylistSongSuggestions: Boolean = false,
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
    val songCredits: SongCredits? = null,
    val creditsLoading: Boolean = false,
    val currentAudioQualityLabel: String = "",
    val downloadingIds: Set<String> = emptySet(),
    val isImportingPlaylist: Boolean = false,
    val sleepEndsAtMs: Long = 0L,
    val message: String? = null,
    val showNowPlayingSheet: Boolean = false,
    val showProfileDrawer: Boolean = false,
    val showCreateSheet: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val repo = YouTubeRepository()
    private val store = LocalStore(application)
    private val updateRepository = UpdateRepository()
    private val connectivityManager =
        application.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val cachingIds = mutableSetOf<String>()
    private val cacheJobs = mutableMapOf<String, Job>()
    private val cacheThresholdHandledIds = mutableSetOf<String>()
    private val playedCacheHandledIds = mutableSetOf<String>()
    private var cacheGeneration = 0
    private var lastProgressTickMs = 0L
    private var lastListeningPersistMs = 0L
    private var seekSuspendedUntilMs = 0L
    private var listeningTrack: Track? = null
    private var sessionListenedMillis = 0L
    private var persistedSessionMillis = 0L
    private var playCountRecorded = false

    private val _state = MutableStateFlow(
        UiState(
            playlists = store.loadPlaylists(),
            liked = store.loadLiked(),
            recent = store.loadRecent(),
            offline = store.loadOffline(),
            cached = store.loadCachedTracks(),
            listeningStats = store.loadListeningStats(),
            isOnline = isNetworkAvailable(),
            messages = store.loadMessages(),
            settings = store.loadSettings(),
        ),
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var homeLoadJob: Job? = null
    private var homeTasteRefreshJob: Job? = null
    private var lastHomeTasteRefreshMs: Long? = null
    private var updateCheckJob: Job? = null
    private var playlistSuggestionJob: Job? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var sleepJob: Job? = null
    private var radioLoading = false
    private var activeRadioStation: RadioStation? = null
    private var radioFallbackIndex = 0
    private var retriedTrackId: String? = null
    private val creditsCache: MutableMap<String, SongCredits> = mutableMapOf()
    private val lyricsCache: MutableMap<String, LyricsResult> = mutableMapOf()
    private val connectivityCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _state.update { it.copy(isOnline = true) }
            loadHome()
            checkForUpdates()
        }

        override fun onLost(network: Network) {
            val online = isNetworkAvailable()
            _state.update {
                it.copy(
                    isOnline = online,
                    homeSections = if (online) it.homeSections else emptyList(),
                    homeLoading = false,
                    homeError = null,
                )
            }
            if (online) loadHome()
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (!isPlaying) persistListeningSession()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update { it.copy(isBuffering = buffering) }
            if (buffering) persistListeningSession()
            if (playbackState == Player.STATE_ENDED) {
                playNext(auto = true)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val current = _state.value.currentTrack
            val station = activeRadioStation
            if (station != null && current?.isLiveRadio == true) {
                val nextFallback = station.fallbackUrls.getOrNull(radioFallbackIndex)
                if (nextFallback != null) {
                    radioFallbackIndex += 1
                    startExoPlayer(Uri.parse(nextFallback), current)
                    return
                }
            } else if (current != null && !current.isLiveRadio && retriedTrackId != current.id && _state.value.isOnline) {
                retriedTrackId = current.id
                viewModelScope.launch {
                    runCatching { repo.resolveStream(current, forceRefresh = true, skipInnerTube = true) }
                        .onSuccess { resolved ->
                            _state.update {
                                it.copy(
                                    currentTrack = resolved.track,
                                    currentAudioQualityLabel = resolved.codecLabel,
                                )
                            }
                            startExoPlayer(Uri.parse(resolved.streamUrl), resolved.track)
                        }
                        .onFailure {
                            showMessage("Could not play this track (${error.errorCodeName}).")
                            _state.update { it.copy(isBuffering = false, isPlaying = false) }
                        }
                }
                return
            }
            showMessage("Could not play this track (${error.errorCodeName}).")
            _state.update { it.copy(isBuffering = false, isPlaying = false) }
        }
    }

    init {
        creditsCache.putAll(store.loadCreditsCache())
        lyricsCache.putAll(store.loadLyricsCache())
        PlaybackService.setVolumeNormalization(_state.value.settings.volumeNormalization)
        runCatching { updateRepository.cleanupOldApks(application, BuildConfig.VERSION_NAME) }
        runCatching { connectivityManager.registerDefaultNetworkCallback(connectivityCallback) }
        connectMediaController()
        loadHome()
        startProgressLoop()
        checkForUpdates()
    }

    fun checkForUpdates(showResult: Boolean = false) {
        if (!isNetworkAvailable()) {
            if (showResult) showMessage("Connect to the internet to check for updates.")
            return
        }
        if (updateCheckJob?.isActive == true) return
        updateCheckJob = viewModelScope.launch {
            _state.update { it.copy(updateCheckError = null, isCheckingForUpdates = true) }
            try {
                val update = updateRepository.findUpdate(BuildConfig.VERSION_NAME)
                _state.update { it.copy(availableUpdate = update, updateCheckError = null) }
                if (showResult && update == null) showMessage("You're using the latest version.")
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.update {
                    it.copy(updateCheckError = error.message ?: "Could not check for updates.")
                }
            } finally {
                _state.update { it.copy(isCheckingForUpdates = false) }
            }
        }
    }

    fun dismissAvailableUpdate() {
        _state.update { it.copy(availableUpdate = null) }
    }

    fun clearUpdateCheckError() {
        _state.update { it.copy(updateCheckError = null) }
    }

    fun startInAppUpdate(update: AppUpdateInfo) {
        if (_state.value.isDownloadingUpdate) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isDownloadingUpdate = true,
                    updateDownloadProgress = 0f,
                    updateCheckError = null,
                )
            }
            showMessage("Downloading Fahmusic v${update.versionName}...")
            runCatching {
                updateRepository.downloadApk(getApplication(), update) { progress ->
                    _state.update { it.copy(updateDownloadProgress = progress) }
                }
            }.onSuccess { apkFile ->
                _state.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateDownloadProgress = 1f,
                        downloadedApkPath = apkFile.absolutePath,
                    )
                }
                installDownloadedApk()
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateCheckError = err.message ?: "APK download failed.",
                    )
                }
                showMessage("Update download failed.")
            }
        }
    }

    fun installDownloadedApk() {
        val path = _state.value.downloadedApkPath ?: return
        runCatching {
            val started = updateRepository.installApk(getApplication(), File(path))
            if (!started) {
                showMessage("Allow 'Install unknown apps' for Fahmusic, then tap Install again.")
            }
        }.onFailure { err ->
            showMessage("Install failed: ${err.message ?: "Error"}")
        }
    }

    fun openFeedbackDialog(fromShake: Boolean = false) {
        _state.update {
            it.copy(
                showFeedbackDialog = true,
                feedbackSubmittedFromShake = fromShake,
                showProfileDrawer = false,
            )
        }
    }

    fun closeFeedbackDialog() {
        _state.update { it.copy(showFeedbackDialog = false, feedbackSubmittedFromShake = false) }
    }

    fun submitFeedback(type: ReportType, title: String, description: String) {
        if (title.isBlank() || description.isBlank()) {
            showMessage("Please enter a title and description.")
            return
        }
        val st = _state.value
        val diagnostics = buildString {
            appendLine("- App: Fahmusic v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("- Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("- Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("- Region: ${st.settings.resolvedRegion().label} • Theme: ${st.settings.resolvedTheme().label} (${if (st.settings.lightMode) "Light" else "Dark"})")
            if (st.feedbackSubmittedFromShake) appendLine("- Triggered by: 3x Shake-to-Report")
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmittingFeedback = true) }
            runCatching {
                updateRepository.submitFeedback(
                    type = type,
                    title = title,
                    description = description,
                    diagnostics = diagnostics,
                    githubToken = st.settings.githubFeedbackToken,
                )
            }.onSuccess { result: FeedbackResult ->
                _state.update { it.copy(isSubmittingFeedback = false, showFeedbackDialog = false) }
                if (result.submittedDirectly) {
                    showMessage("Report submitted to GitHub Issues!")
                } else {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(result.issueUrl))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { getApplication<Application>().startActivity(intent) }
                    showMessage("Opening pre-filled GitHub issue...")
                }
            }.onFailure { err ->
                _state.update { it.copy(isSubmittingFeedback = false) }
                showMessage("Could not submit report: ${err.message ?: "Error"}")
            }
        }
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
                val now = SystemClock.elapsedRealtime()
                accumulateListeningTime(p, now)
                if (p != null && _state.value.currentTrack != null) {
                    val dur = p.duration.takeIf { it > 0 }
                        ?: ((_state.value.currentTrack?.durationSec ?: 0L) * 1000L)
                    _state.update {
                        it.copy(
                            positionMs = p.currentPosition.coerceAtLeast(0L),
                            durationMs = dur.coerceAtLeast(0L),
                        )
                    }
                    maybeCacheAndPrefetch(p.currentPosition, dur)
                }
                if (now - lastListeningPersistMs >= 10_000L) persistListeningSession()
                val pollMs = if (_state.value.showNowPlayingSheet && p?.isPlaying == true) 250L else 600L
                delay(pollMs)
            }
        }
    }

    fun loadHome() {
        homeLoadJob?.cancel()
        if (!isNetworkAvailable()) {
            _state.update {
                it.copy(isOnline = false, homeSections = emptyList(), homeLoading = false, homeError = null)
            }
            return
        }
        homeLoadJob = viewModelScope.launch {
            _state.update { it.copy(homeLoading = true, homeError = null, isOnline = true) }
            val taste = _state.value
            val importedTracks = taste.playlists
                .filter { it.id.startsWith("spotify_") }
                .flatMap { it.tracks }
            try {
                val recommendedSections = repo.loadHomeSections(
                    recentTracks = taste.recent,
                    likedTracks = taste.liked,
                    importedTracks = importedTracks,
                    playCountsByTrack = taste.listeningStats.playCountsByTrack,
                    region = taste.settings.resolvedRegion(),
                    apiKey = taste.settings.youtubeApiKey,
                )
                val personalTracks = (taste.recent + taste.liked + importedTracks)
                    .distinctBy { it.id }
                    .take(10)
                val sections = buildList {
                    if (personalTracks.isNotEmpty()) {
                        add(HomeSection("Your top mixes", "based on your listening", personalTracks))
                    }
                    if (taste.recent.isNotEmpty()) {
                        add(HomeSection("Jump back in", "recently played", taste.recent.take(10)))
                    }
                    addAll(recommendedSections)
                }
                _state.update {
                    it.copy(
                        homeSections = sections,
                        homeLoading = false,
                        homeError = if (sections.isEmpty()) "No songs loaded. Check your connection and retry." else null,
                    )
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.update {
                    it.copy(homeLoading = false, homeError = "Connection error. Please try again.")
                }
            }
        }
    }

    private fun scheduleHomeTasteRefresh(force: Boolean = false) {
        if (!isNetworkAvailable()) return
        val now = SystemClock.elapsedRealtime()
        val lastRefresh = lastHomeTasteRefreshMs
        if (!force && lastRefresh != null && now - lastRefresh < 2 * 60_000L) return

        homeTasteRefreshJob?.cancel()
        homeTasteRefreshJob = viewModelScope.launch {
            delay(1_000L)
            if (!isNetworkAvailable()) return@launch
            lastHomeTasteRefreshMs = SystemClock.elapsedRealtime()
            loadHome()
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun accumulateListeningTime(player: Player?, nowMs: Long) {
        val previous = lastProgressTickMs
        lastProgressTickMs = nowMs
        val track = listeningTrack ?: return
        if (
            player?.isPlaying == true &&
            player.playbackState == Player.STATE_READY &&
            !track.isLiveRadio &&
            nowMs >= seekSuspendedUntilMs &&
            previous > 0L
        ) {
            sessionListenedMillis += (nowMs - maxOf(previous, seekSuspendedUntilMs)).coerceAtMost(1_000L)
        }
    }

    private fun persistListeningSession() {
        lastListeningPersistMs = SystemClock.elapsedRealtime()
        val track = listeningTrack ?: return
        val listenedSeconds = sessionListenedMillis / 1_000L
        val newlyListenedSeconds = listenedSeconds - persistedSessionMillis / 1_000L
        val thresholdSeconds = if (track.durationSec in 1L..59L) (track.durationSec + 1L) / 2L else 30L
        val shouldCountPlay = !playCountRecorded && listenedSeconds >= thresholdSeconds
        if (newlyListenedSeconds <= 0L && !shouldCountPlay) return

        val current = _state.value.listeningStats
        val updated = current.copy(
            totalListenedSeconds = current.totalListenedSeconds + newlyListenedSeconds.coerceAtLeast(0L),
            listenedSecondsByTrack = if (newlyListenedSeconds > 0L) {
                current.listenedSecondsByTrack +
                    (track.id to ((current.listenedSecondsByTrack[track.id] ?: 0L) + newlyListenedSeconds))
            } else {
                current.listenedSecondsByTrack
            },
            playCountsByTrack = if (shouldCountPlay) {
                current.playCountsByTrack + (track.id to ((current.playCountsByTrack[track.id] ?: 0) + 1))
            } else {
                current.playCountsByTrack
            },
        )
        persistedSessionMillis = listenedSeconds * 1_000L
        if (shouldCountPlay) playCountRecorded = true
        store.saveListeningStats(updated)
        _state.update { it.copy(listeningStats = updated) }
    }

    private fun finishListeningSession() {
        persistListeningSession()
        listeningTrack = null
        sessionListenedMillis = 0L
        persistedSessionMillis = 0L
        playCountRecorded = false
    }

    private fun beginListeningSession(track: Track) {
        listeningTrack = track
        sessionListenedMillis = 0L
        persistedSessionMillis = 0L
        playCountRecorded = false
        lastProgressTickMs = SystemClock.elapsedRealtime()
    }

    private fun maybeCacheAndPrefetch(positionMs: Long, durationMs: Long) {
        val state = _state.value
        val track = state.currentTrack ?: return
        if (!state.isOnline || !state.settings.keepRecentTracksOffline || track.isLiveRadio) return
        if (state.isPlaying && playedCacheHandledIds.add(track.id)) {
            cacheTrackInBackground(track)
        }
        if (durationMs <= 0L || positionMs * 5L < durationMs) return
        if (cacheThresholdHandledIds.add(track.id)) {
            state.queue.getOrNull(state.queueIndex + 1)?.let { cacheTrackInBackground(it) }
        }
    }

    private fun cacheTrackInBackground(track: Track) {
        if (track.isLiveRadio || !cachingIds.add(track.id)) return
        if (_state.value.cached.any { it.id == track.id && !it.localPath.isNullOrBlank() && File(it.localPath).exists() }) {
            cachingIds.remove(track.id)
            return
        }
        val generation = cacheGeneration
        cacheJobs[track.id] = viewModelScope.launch {
            runCatching {
                DownloadHelper.cacheTrack(store, repo.resolveStream(track))
            }.onSuccess { cachedTrack ->
                if (generation != cacheGeneration) {
                    store.removeCachedFile(cachedTrack)
                } else {
                    val updated = listOf(
                        cachedTrack.copy(
                            lastPlayedAtMs = if (track.id == _state.value.currentTrack?.id) System.currentTimeMillis() else 0L,
                        ),
                    ) + _state.value.cached.filterNot { it.id == cachedTrack.id }
                    val trimmed = trimCache(updated)
                    store.saveCachedTracks(trimmed)
                    _state.update { it.copy(cached = trimmed) }
                }
            }.onFailure {
                cacheThresholdHandledIds.remove(track.id)
                playedCacheHandledIds.remove(track.id)
            }
            cachingIds.remove(track.id)
            cacheJobs.remove(track.id)
        }
    }

    private fun trimCache(items: List<Track>): List<Track> {
        val maxBytes = _state.value.settings.streamCacheLimitGb.toLong() * 1024L * 1024L * 1024L
        var totalBytes = items.sumOf { it.sizeBytes }
        val kept = items.sortedByDescending { it.lastPlayedAtMs }.toMutableList()
        val evict = kept.sortedBy { it.lastPlayedAtMs }.iterator()
        while ((totalBytes > maxBytes || kept.size > 200) && evict.hasNext()) {
            val oldest = evict.next()
            kept.remove(oldest)
            totalBytes -= oldest.sizeBytes
            store.removeCachedFile(oldest)
        }
        return kept
    }

    fun clearStreamCache() {
        cacheGeneration += 1
        cacheJobs.values.forEach { it.cancel() }
        cacheJobs.clear()
        cachingIds.clear()
        store.clearStreamCache()
        _state.update { it.copy(cached = emptyList()) }
        showMessage("Stream cache cleared; downloads are unchanged")
    }

    fun setStreamCacheLimit(gigabytes: Int) {
        if (gigabytes !in listOf(1, 2, 5, 10)) return
        updateSettings { it.copy(streamCacheLimitGb = gigabytes) }
        val trimmed = trimCache(_state.value.cached)
        store.saveCachedTracks(trimmed)
        _state.update { it.copy(cached = trimmed) }
    }

    fun persistListeningNow() {
        accumulateListeningTime(controller, SystemClock.elapsedRealtime())
        persistListeningSession()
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

    fun openArtistProfile(artistName: String) {
        val clean = artistName.split(",", "•", "|").firstOrNull()?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("Unknown Artist", ignoreCase = true)) return
        _state.update {
            it.copy(
                overlayPage = OverlayPage.ARTIST,
                showNowPlayingSheet = false,
                showProfileDrawer = false,
                artistProfileName = clean,
                artistProfileThumb = "",
                artistSections = emptyList(),
                artistProfileLoading = true,
            )
        }
        viewModelScope.launch {
            val sections = repo.getArtistDiscography(clean, _state.value.settings.resolvedRegion())
            val firstSec = sections.firstOrNull()
            _state.update {
                it.copy(
                    artistProfileName = firstSec?.query?.ifBlank { clean } ?: clean,
                    artistProfileThumb = firstSec?.headerArtistImageUrl.orEmpty(),
                    artistSections = sections,
                    artistProfileLoading = false,
                )
            }
        }
    }

    fun setProfileDrawer(show: Boolean) = _state.update { it.copy(showProfileDrawer = show) }
    fun setCreateSheet(show: Boolean) = _state.update { it.copy(showCreateSheet = show) }

    fun setHomeFilter(filter: HomeFilter) {
        _state.update { it.copy(homeFilter = filter, activeTab = AppTab.HOME, overlayPage = OverlayPage.NONE) }
        when (filter) {
            HomeFilter.AUDIOBOOKS -> if (_state.value.audiobooks.isEmpty()) {
                if (!isNetworkAvailable()) {
                    _state.update { it.copy(audiobooks = (it.offline + it.cached).distinctBy(Track::id), audiobooksLoading = false) }
                    return
                }
                viewModelScope.launch {
                    _state.update { it.copy(audiobooksLoading = true) }
                    val books = repo.loadAudiobooks(16, region = _state.value.settings.resolvedRegion())
                    _state.update { it.copy(audiobooks = books, audiobooksLoading = false) }
                }
            }
            HomeFilter.RADIO -> if (_state.value.radioTracks.isEmpty()) {
                loadAutoRadioTab(_state.value.radioMode)
            }
            HomeFilter.WRAPPED -> loadWrappedEditorial()
            else -> Unit
        }
    }

    fun loadAutoRadioTab(mode: RadioMode = _state.value.radioMode, seedTrack: Track? = null) {
        val st = _state.value
        val seed = seedTrack
            ?: st.currentTrack?.takeIf { !it.isLiveRadio }
            ?: st.recent.firstOrNull()
            ?: st.homeSections.firstOrNull()?.tracks?.firstOrNull()
            ?: return
        val label = if (mode == RadioMode.ARTIST) seed.artist else seed.title
        _state.update { it.copy(radioMode = mode, radioSeedLabel = label, radioTabLoading = true) }
        viewModelScope.launch {
            val items = repo.getRadioTracks(
                seed = seed,
                limit = 35,
                region = st.settings.resolvedRegion(),
                apiKey = st.settings.youtubeApiKey,
                mode = mode,
            )
            _state.update { it.copy(radioTracks = items, radioTabLoading = false) }
        }
    }

    fun startSongRadio(seed: Track, mode: RadioMode = RadioMode.SONG) {
        val label = if (mode == RadioMode.ARTIST) seed.artist else seed.title
        _state.update {
            it.copy(
                radioMode = mode,
                radioSeedLabel = label,
                queue = listOf(seed),
                queueIndex = 0,
            )
        }
        playTrack(seed)
        viewModelScope.launch {
            loadRadioQueue(seed, replace = true, mode = mode)
        }
        showMessage("Started ${mode.label}: $label")
    }

    fun loadWrappedEditorial(force: Boolean = false) {
        val st = _state.value
        if (!force && st.wrappedEditorial.topTracksGlobal.isNotEmpty()) return
        if (!isNetworkAvailable()) return
        viewModelScope.launch {
            _state.update { it.copy(wrappedEditorialLoading = true) }
            val editorial = repo.loadWrappedEditorial2026(
                region = _state.value.settings.resolvedRegion(),
                apiKey = _state.value.settings.youtubeApiKey,
            )
            _state.update { it.copy(wrappedEditorial = editorial, wrappedEditorialLoading = false) }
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
        if (!isNetworkAvailable()) {
            val localTracks = (_state.value.offline + _state.value.cached + _state.value.liked)
                .distinctBy { it.id }
                .filter { "${it.title} ${it.artist}".contains(clean, ignoreCase = true) }
            _state.update { it.copy(isOnline = false, searchResults = localTracks, searchLoading = false) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(searchLoading = true) }
            runCatching {
                repo.searchTracks(
                    query = clean,
                    limit = 20,
                    region = _state.value.settings.resolvedRegion(),
                    apiKey = _state.value.settings.youtubeApiKey,
                    musicOnly = true,
                )
            }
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
        activeRadioStation = null
        radioFallbackIndex = 0
        retriedTrackId = null
        controller?.pause()
        finishListeningSession()
        if (!track.isLiveRadio) beginListeningSession(track)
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
            val cachedCopy = _state.value.cached.find { it.id == track.id }
                ?.takeIf { !it.localPath.isNullOrBlank() && File(it.localPath).exists() }

            if (offlineCopy != null && !offlineCopy.localPath.isNullOrBlank()) {
                _state.update { it.copy(currentAudioQualityLabel = "Offline • Local Audio") }
                startExoPlayer(Uri.fromFile(File(offlineCopy.localPath)), offlineCopy)
                showMessage("Playing from Downloads")
            } else if (cachedCopy != null && !cachedCopy.localPath.isNullOrBlank()) {
                val touched = cachedCopy.copy(lastPlayedAtMs = System.currentTimeMillis())
                val updated = _state.value.cached.map { if (it.id == touched.id) touched else it }
                store.saveCachedTracks(updated)
                _state.update { it.copy(cached = updated, currentAudioQualityLabel = "Cached • Local Audio") }
                startExoPlayer(Uri.fromFile(File(touched.localPath!!)), touched)
                showMessage("Playing from stream cache")
            } else if (!_state.value.isOnline || !isNetworkAvailable()) {
                _state.update { it.copy(isOnline = false, isBuffering = false, isPlaying = false) }
                showMessage("This track is not available offline.")
            } else {
                runCatching { repo.resolveStream(track) }
                    .onSuccess { resolved ->
                        _state.update {
                            it.copy(
                                currentTrack = resolved.track,
                                currentAudioQualityLabel = resolved.codecLabel,
                            )
                        }
                        startExoPlayer(Uri.parse(resolved.streamUrl), resolved.track)
                    }
                    .onFailure { err ->
                        _state.update { it.copy(isBuffering = false, isPlaying = false) }
                        showMessage("Failed to load: ${err.message ?: "Error"}")
                    }
            }

            if (!track.isLiveRadio) loadCreditsForTrack(track)
            if (_state.value.isOnline) fetchLyrics(track)
            if (_state.value.isOnline && _state.value.settings.autoRadio && !track.isLiveRadio) {
                val st = _state.value
                if (st.queue.size - st.queueIndex <= 3) {
                    loadRadioQueue(track, replace = false)
                }
            }
        }
    }

    fun playRadioStation(station: RadioStation) {
        activeRadioStation = station
        radioFallbackIndex = 0
        controller?.pause()
        finishListeningSession()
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
        seekSuspendedUntilMs = SystemClock.elapsedRealtime() + 1_000L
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

    private suspend fun loadRadioQueue(
        seed: Track,
        replace: Boolean,
        mode: RadioMode = _state.value.radioMode,
    ) {
        if (radioLoading) return
        radioLoading = true
        val existingIds = if (replace) emptySet() else _state.value.queue.map { it.id }.toSet()
        runCatching {
            repo.getRadioTracks(
                seed = seed,
                limit = 30,
                region = _state.value.settings.resolvedRegion(),
                apiKey = _state.value.settings.youtubeApiKey,
                mode = mode,
                excludeIds = existingIds,
            )
        }
            .onSuccess { fresh ->
                if (fresh.isNotEmpty()) {
                    _state.update { st ->
                        if (replace) {
                            st.copy(queue = listOf(seed) + fresh, queueIndex = 0, radioTracks = fresh)
                        } else {
                            val existing = st.queue.map { it.id }.toSet()
                            val unique = fresh.filter { it.id !in existing }
                            st.copy(queue = st.queue + unique)
                        }
                    }
                    if (replace) showMessage("${mode.label} queue ready")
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
        scheduleHomeTasteRefresh(force = true)
    }

    private fun addRecent(track: Track) {
        if (track.isLiveRadio) return
        _state.update { st ->
            val updated = (listOf(track) + st.recent.filterNot { it.id == track.id }).take(60)
            store.saveRecent(updated)
            st.copy(recent = updated)
        }
        scheduleHomeTasteRefresh()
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
                    saveToPublicMusic = false,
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
        val cachedMatch = _state.value.cached.find { it.id == track.id }
        if (cachedMatch != null) {
            store.removeCachedFile(cachedMatch)
        }
        _state.update { st ->
            val updatedOffline = st.offline.filterNot { it.id == track.id }
            val updatedCached = st.cached.filterNot { it.id == track.id }
            store.saveOffline(updatedOffline)
            store.saveCachedTracks(updatedCached)
            st.copy(offline = updatedOffline, cached = updatedCached)
        }
        showMessage("Permanently deleted from private storage")
    }

    fun clearAllOffline() {
        store.clearOfflineFiles()
        _state.update { it.copy(offline = emptyList()) }
        showMessage("All downloads cleared")
    }

    fun clearHistory() {
        store.saveRecent(emptyList())
        _state.update { it.copy(recent = emptyList()) }
        scheduleHomeTasteRefresh(force = true)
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

    fun importSpotifyPlaylist(link: String) {
        if (!isNetworkAvailable()) {
            showMessage("Connect to the internet to import a Spotify playlist.")
            return
        }
        _state.update { it.copy(isImportingPlaylist = true) }
        viewModelScope.launch {
            val result = runCatching { repo.importSpotifyPlaylist(link) }
            result.onSuccess { imported ->
                val playlist = Playlist(
                    id = "spotify_${imported.id}",
                    name = imported.name,
                    tracks = imported.tracks,
                    coverUrl = imported.coverUrl,
                )
                _state.update { state ->
                    val updated = listOf(playlist) + state.playlists.filterNot { it.id == playlist.id }
                    store.savePlaylists(updated)
                    state.copy(
                        playlists = updated,
                        activeTab = AppTab.LIBRARY,
                        libraryFilter = LibraryFilter.PLAYLISTS,
                        openPlaylistId = playlist.id,
                    )
                }
                scheduleHomeTasteRefresh(force = true)
                showMessage("Added ${playlist.name} with ${playlist.tracks.size} ${if (playlist.tracks.size == 1) "song" else "songs"} to Your Library")
            }.onFailure { error ->
                showMessage("Playlist import failed: ${error.message ?: "Unknown error"}")
            }
            _state.update { it.copy(isImportingPlaylist = false) }
        }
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

    fun updatePlaylistCover(playlistId: String, imageUri: Uri) {
        viewModelScope.launch {
            try {
                val coverUrl = withContext(Dispatchers.IO) {
                    val context = getApplication<Application>()
                    val directory = File(context.filesDir, "fahmusic_store/playlist_covers")
                    if (!directory.exists() && !directory.mkdirs()) {
                        throw IOException("Could not create playlist cover storage.")
                    }
                    val safeId = playlistId.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val extension = when (context.contentResolver.getType(imageUri)) {
                        "image/png" -> "png"
                        "image/webp" -> "webp"
                        "image/gif" -> "gif"
                        else -> "jpg"
                    }
                    val fileName = "${safeId}_${System.currentTimeMillis()}.$extension"
                    val destination = File(directory, fileName)
                    val temporary = File(directory, "$fileName.tmp")
                    val source = context.contentResolver.openInputStream(imageUri)
                        ?: throw IOException("Could not read the selected image.")
                    try {
                        source.use { input -> temporary.outputStream().use { output -> input.copyTo(output) } }
                        if (!temporary.renameTo(destination)) {
                            throw IOException("Could not save the selected playlist cover.")
                        }
                    } finally {
                        if (temporary.exists()) temporary.delete()
                    }
                    Uri.fromFile(destination).toString()
                }

                var found = false
                _state.update { current ->
                    val updated = current.playlists.map { playlist ->
                        if (playlist.id == playlistId) playlist.copy(coverUrl = coverUrl) else playlist
                    }
                    found = updated.any { it.id == playlistId }
                    if (found) {
                        store.savePlaylists(updated)
                        current.copy(playlists = updated)
                    } else {
                        current
                    }
                }
                showMessage(if (found) "Playlist cover updated." else "This playlist no longer exists.")
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                showMessage("Could not update playlist cover. Try another image.")
            }
        }
    }

    fun openPlaylistSongSuggestions(playlistId: String) {
        playlistSuggestionJob?.cancel()
        val suggestions = localPlaylistSongSuggestions(playlistId, "")
        _state.update {
            it.copy(
                playlistSongQuery = "",
                playlistSongSuggestions = suggestions,
                isLoadingPlaylistSongSuggestions = false,
            )
        }
    }

    fun updatePlaylistSongQuery(playlistId: String, query: String) {
        playlistSuggestionJob?.cancel()
        val clean = query.trim()
        val online = isNetworkAvailable()
        val localSuggestions = localPlaylistSongSuggestions(playlistId, clean)
        _state.update {
            it.copy(
                playlistSongQuery = query,
                playlistSongSuggestions = localSuggestions,
                isLoadingPlaylistSongSuggestions = clean.length >= 2 && online,
            )
        }
        if (clean.length < 2 || !online) return

        playlistSuggestionJob = viewModelScope.launch {
            delay(350)
            try {
                val tracks = repo.searchTracks(clean, 20)
                if (_state.value.playlistSongQuery != query) return@launch
                val existingIds = _state.value.playlists
                    .find { it.id == playlistId }
                    ?.tracks
                    ?.map { it.id }
                    ?.toSet()
                    .orEmpty()
                _state.update {
                    it.copy(
                        playlistSongSuggestions = tracks
                            .filterNot { track -> track.isLiveRadio || track.id in existingIds }
                            .distinctBy { track -> track.id },
                        isLoadingPlaylistSongSuggestions = false,
                    )
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                if (_state.value.playlistSongQuery == query) {
                    _state.update { it.copy(isLoadingPlaylistSongSuggestions = false) }
                    showMessage("Could not load song suggestions. Check your connection.")
                }
            }
        }
    }

    fun addSuggestedTrackToPlaylist(playlistId: String, track: Track) {
        addTrackToPlaylist(playlistId, track)
        _state.update {
            it.copy(playlistSongSuggestions = it.playlistSongSuggestions.filterNot { suggestion -> suggestion.id == track.id })
        }
    }

    fun closePlaylistSongSuggestions() {
        playlistSuggestionJob?.cancel()
        playlistSuggestionJob = null
        _state.update {
            it.copy(
                playlistSongQuery = "",
                playlistSongSuggestions = emptyList(),
                isLoadingPlaylistSongSuggestions = false,
            )
        }
    }

    private fun localPlaylistSongSuggestions(playlistId: String, query: String): List<Track> {
        val current = _state.value
        val existingIds = current.playlists
            .find { it.id == playlistId }
            ?.tracks
            ?.map { it.id }
            ?.toSet()
            .orEmpty()
        return (current.recent + current.liked + current.offline + current.cached + current.homeSections.flatMap { it.tracks })
            .distinctBy { it.id }
            .filterNot { it.isLiveRadio || it.id in existingIds }
            .filter { query.isBlank() || "${it.title} ${it.artist}".contains(query, ignoreCase = true) }
            .take(12)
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
            PlaybackService.setVolumeNormalization(next.volumeNormalization)
            st.copy(settings = next)
        }
    }

    private fun loadCreditsForTrack(track: Track) {
        val cached = creditsCache[track.id]
        if (cached != null) {
            _state.update { it.copy(songCredits = cached, creditsLoading = false) }
            return
        }
        if (!_state.value.isOnline) {
            _state.update {
                it.copy(
                    songCredits = SongCredits(
                        performedBy = track.artist
                            .takeIf { a -> a.isNotBlank() && !a.equals("Unknown Artist", ignoreCase = true) }
                            ?.let { a -> listOf(a) } ?: emptyList(),
                        album = track.album,
                    ),
                    creditsLoading = false,
                )
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(creditsLoading = true, songCredits = null) }
            val result = runCatching {
                repo.fetchSongCredits(track, _state.value.settings.resolvedRegion())
            }.getOrNull()
            if (result != null && result.hasAny()) {
                creditsCache[track.id] = result
                store.saveCreditsCache(creditsCache.toMap())
            }
            if (_state.value.currentTrack?.id == track.id) {
                _state.update { it.copy(songCredits = result, creditsLoading = false) }
            }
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
        val cached = lyricsCache[track.id]
        if (cached != null) {
            _state.update { it.copy(lyrics = cached, lyricsLoading = false) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(lyricsLoading = true, lyrics = LyricsResult(found = false)) }
            val result = runCatching { repo.fetchLyrics(track) }.getOrDefault(LyricsResult(found = false))
            if (result.found) {
                lyricsCache[track.id] = result
                store.saveLyricsCache(lyricsCache.toMap())
            }
            if (_state.value.currentTrack?.id == track.id) {
                _state.update { it.copy(lyrics = result, lyricsLoading = false) }
            }
        }
    }

    fun showNowPlaying(show: Boolean) = _state.update { it.copy(showNowPlayingSheet = show) }

    fun showMessage(msg: String) = _state.update { it.copy(message = msg) }
    fun clearMessage() = _state.update { it.copy(message = null) }

    override fun onCleared() {
        persistListeningNow()
        progressJob?.cancel()
        sleepJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        runCatching { connectivityManager.unregisterNetworkCallback(connectivityCallback) }
        super.onCleared()
    }
}
