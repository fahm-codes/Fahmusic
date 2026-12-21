package com.fahmusic.app.ui

import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.Canvas as AndroidCanvas
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image as PlaylistCoverIcon
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.fahmusic.app.BuildConfig
import com.fahmusic.app.R
import com.fahmusic.app.data.AppRegion
import com.fahmusic.app.data.AppTab
import com.fahmusic.app.data.AppTheme
import com.fahmusic.app.data.HomeFilter
import com.fahmusic.app.data.LibraryFilter
import com.fahmusic.app.data.OverlayPage
import com.fahmusic.app.data.Playlist
import com.fahmusic.app.data.PlaylistKind
import com.fahmusic.app.data.RadioMode
import com.fahmusic.app.data.RadioStation
import com.fahmusic.app.data.RepeatMode
import com.fahmusic.app.data.ReportType
import com.fahmusic.app.data.SheetTab
import com.fahmusic.app.data.SongCredits
import com.fahmusic.app.data.Track
import java.io.File
import java.io.FileOutputStream

@Composable
fun FahmusicRoot(vm: MainViewModel) {
    val state by vm.state.collectAsState()
    val drawerOffset by animateFloatAsState(
        targetValue = if (state.showProfileDrawer) 0.82f else 0f,
        label = "profile drawer push",
    )
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var createDialogKind by remember { mutableStateOf<PlaylistKind?>(null) }
    var trackForPlaylist by remember { mutableStateOf<Track?>(null) }
    var playlistToRename by remember { mutableStateOf<Playlist?>(null) }
    var playlistForCoverChange by remember { mutableStateOf<String?>(null) }
    var playlistForAddingSongs by remember { mutableStateOf<String?>(null) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showImportPlaylistDialog by remember { mutableStateOf(false) }
    var importSubmitted by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(true) }
    var fadeOutSplash by remember { mutableStateOf(false) }
    val splashAlpha by animateFloatAsState(
        targetValue = if (fadeOutSplash) 0f else 1f,
        animationSpec = tween(durationMillis = 420),
        label = "splash fade",
    )
    LaunchedEffect(Unit) {
        delay(450L)
        fadeOutSplash = true
        delay(450L)
        showSplash = false
    }
    val playlistCoverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val playlistId = playlistForCoverChange
        playlistForCoverChange = null
        if (uri != null && playlistId != null) vm.updatePlaylistCover(playlistId, uri)
    }

    val hasBackTarget = showSleepDialog ||
        showImportPlaylistDialog ||
        createDialogKind != null ||
        playlistToRename != null ||
        playlistForAddingSongs != null ||
        trackForPlaylist != null ||
        state.showNowPlayingSheet ||
        state.showCreateSheet ||
        state.showProfileDrawer ||
        state.overlayPage != OverlayPage.NONE ||
        state.openPlaylistId != null ||
        state.activeTab != AppTab.HOME ||
        state.homeFilter != HomeFilter.ALL

    BackHandler(enabled = hasBackTarget) {
        when {
            showSleepDialog -> showSleepDialog = false
            showImportPlaylistDialog -> {
                if (!state.isImportingPlaylist) showImportPlaylistDialog = false
            }
            createDialogKind != null -> createDialogKind = null
            playlistToRename != null -> playlistToRename = null
            playlistForAddingSongs != null -> {
                playlistForAddingSongs = null
                vm.closePlaylistSongSuggestions()
            }
            trackForPlaylist != null -> trackForPlaylist = null
            state.showNowPlayingSheet -> vm.showNowPlaying(false)
            state.showCreateSheet -> vm.setCreateSheet(false)
            state.showProfileDrawer -> vm.setProfileDrawer(false)
            state.overlayPage != OverlayPage.NONE -> vm.openOverlay(OverlayPage.NONE)
            state.openPlaylistId != null -> vm.openPlaylist(null)
            state.activeTab != AppTab.HOME -> vm.setTab(AppTab.HOME)
            state.homeFilter != HomeFilter.ALL -> vm.setHomeFilter(HomeFilter.ALL)
        }
    }

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearMessage()
    }

    LaunchedEffect(state.updateCheckError) {
        val error = state.updateCheckError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(error)
        vm.clearUpdateCheckError()
    }

    LaunchedEffect(state.isImportingPlaylist, importSubmitted) {
        if (importSubmitted && !state.isImportingPlaylist) {
            showImportPlaylistDialog = false
            importSubmitted = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyColors.AuroraBgBrush),
    ) {
        // Ambient luminous theme orbs behind translucent Liquid Glass surfaces
        Box(
            modifier = Modifier
                .size(290.dp)
                .align(Alignment.TopStart)
                .background(
                    Brush.radialGradient(listOf(SpotifyColors.current.orb1, Color.Transparent)),
                ),
        )
        Box(
            modifier = Modifier
                .size(260.dp)
                .align(Alignment.CenterEnd)
                .background(
                    Brush.radialGradient(listOf(SpotifyColors.current.orb2, Color.Transparent)),
                ),
        )
        Box(
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.radialGradient(listOf(SpotifyColors.current.orb3, Color.Transparent)),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = size.width * drawerOffset }
                .statusBarsPadding(),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                when {
                    state.overlayPage == OverlayPage.ARTIST -> ArtistProfileScreen(
                        state = state,
                        onBack = { vm.openOverlay(OverlayPage.NONE) },
                        onPlayList = { list, idx -> vm.playFromList(list, idx) },
                        onStartRadio = { track, mode -> vm.startSongRadio(track, mode) },
                        onSearchRelease = { q -> vm.search(q); vm.openOverlay(OverlayPage.NONE) },
                        onLike = { vm.toggleLike(it) },
                        onDownload = { vm.downloadTrack(it) },
                        onAddToPlaylist = { trackForPlaylist = it },
                    )
                    state.overlayPage == OverlayPage.PROFILE -> ProfileSettingsScreen(
                        state = state,
                        onBack = { vm.openOverlay(OverlayPage.NONE) },
                        onSave = { age, region ->
                            vm.updateSettings { it.copy(userAge = age, regionCode = region.code) }
                            vm.loadHome()
                            vm.showMessage("Profile saved (${region.label})")
                        },
                    )
                    state.overlayPage == OverlayPage.HISTORY -> HistoryScreen(
                        state = state,
                        onBack = { vm.openOverlay(OverlayPage.NONE) },
                        onClear = { vm.clearHistory() },
                        onPlayList = { list, idx -> vm.playFromList(list, idx) },
                        onLike = { vm.toggleLike(it) },
                        onDownload = { vm.downloadTrack(it) },
                        onAddToPlaylist = { trackForPlaylist = it },
                    )
                    state.overlayPage == OverlayPage.STATS -> StatsScreen(
                        state = state,
                        onBack = { vm.openOverlay(OverlayPage.NONE) },
                    )
                    state.overlayPage == OverlayPage.UPDATES -> UpdatesScreen(
                        state = state,
                        onBack = { vm.openOverlay(OverlayPage.NONE) },
                        onCheckForUpdates = { vm.checkForUpdates(showResult = true) },
                        onDownloadAndInstall = { vm.startInAppUpdate(it) },
                        onInstallReady = { vm.installDownloadedApk() },
                    )
                    state.overlayPage == OverlayPage.MESSAGES -> MessagesScreen(
                        state = state,
                        onBack = { vm.openOverlay(OverlayPage.NONE) },
                        onSend = { vm.sendMessage(it) },
                    )
                    state.overlayPage == OverlayPage.SETTINGS -> SettingsScreen(
                        state = state,
                        onBack = { vm.openOverlay(OverlayPage.NONE) },
                        onSelectTheme = { theme -> vm.updateSettings { it.copy(themeId = theme.name) } },
                        onToggleLightMode = { light -> vm.updateSettings { it.copy(lightMode = light) } },
                        onOpenProfileSettings = { vm.openOverlay(OverlayPage.PROFILE) },
                        onOpenFeedback = { vm.openFeedbackDialog(fromShake = false) },
                        onSaveYouTubeApiKey = { key ->
                            vm.updateSettings { it.copy(youtubeApiKey = key.trim()) }
                            vm.loadHome()
                            vm.showMessage(if (key.isBlank()) "Cleared API key" else "YouTube Data API v3 key saved")
                        },
                        onToggleAutoRadio = { checked -> vm.updateSettings { it.copy(autoRadio = checked) } },
                        onToggleKeepRecentOffline = { checked -> vm.updateSettings { it.copy(keepRecentTracksOffline = checked) } },
                        onToggleVolumeNormalization = { checked -> vm.updateSettings { it.copy(volumeNormalization = checked) } },
                        onSetCacheLimit = { vm.setStreamCacheLimit(it) },
                        onClearCache = { vm.clearStreamCache() },
                        onClearHistory = { vm.clearHistory() },
                        onClearOffline = { vm.clearAllOffline() },
                        onOpenSleep = { showSleepDialog = true },
                    )
                    state.activeTab == AppTab.HOME -> HomeScreen(
                        state = state,
                        onOpenProfile = { vm.setProfileDrawer(true) },
                        onFilter = { vm.setHomeFilter(it) },
                        onPlayList = { list, idx -> vm.playFromList(list, idx) },
                        onStartRadio = { track, mode -> vm.startSongRadio(track, mode) },
                        onRefreshAutoRadio = { mode -> vm.loadAutoRadioTab(mode) },
                        onOpenLibraryFilter = { vm.openLibraryFilter(it) },
                        onOpenHistory = { vm.openOverlay(OverlayPage.HISTORY) },
                        onOpenPlaylist = { vm.openPlaylist(it.id) },
                        onOpenArtist = { vm.openArtistProfile(it) },
                        onLike = { vm.toggleLike(it) },
                        onDownload = { vm.downloadTrack(it) },
                        onAddToPlaylist = { trackForPlaylist = it },
                        onRetry = { vm.loadHome() },
                    )
                    state.activeTab == AppTab.SEARCH -> SearchScreen(
                        state = state,
                        categories = vm.repo.browseCategories,
                        onOpenProfile = { vm.setProfileDrawer(true) },
                        onQueryChange = { vm.setSearchQuery(it) },
                        onSearch = { query ->
                            if (query == "Audiobooks") vm.setHomeFilter(HomeFilter.AUDIOBOOKS)
                            else vm.search(query)
                        },
                        onPlayList = { list, idx -> vm.playFromList(list, idx) },
                        onLike = { vm.toggleLike(it) },
                        onDownload = { vm.downloadTrack(it) },
                        onAddToPlaylist = { trackForPlaylist = it },
                    )
                    state.activeTab == AppTab.LIBRARY -> LibraryScreen(
                        state = state,
                        onOpenProfile = { vm.setProfileDrawer(true) },
                        onFilter = { vm.openLibraryFilter(it) },
                        onOpenPlaylist = { vm.openPlaylist(it) },
                        onCreateClick = { vm.setCreateSheet(true) },
                        onRenamePlaylist = { playlistToRename = it },
                        onChangePlaylistCover = { playlistId ->
                            playlistForCoverChange = playlistId
                            playlistCoverPicker.launch("image/*")
                        },
                        onAddSongs = { playlistId ->
                            playlistForAddingSongs = playlistId
                            vm.openPlaylistSongSuggestions(playlistId)
                        },
                        onDeletePlaylist = { vm.deletePlaylist(it) },
                        onRemoveFromPlaylist = { plId, tId -> vm.removeTrackFromPlaylist(plId, tId) },
                        onPlayList = { list, idx -> vm.playFromList(list, idx) },
                        onPlayShuffle = { list ->
                            if (list.isNotEmpty()) {
                                if (!state.shuffle) vm.toggleShuffle()
                                vm.playFromList(list, list.indices.random())
                            }
                        },
                        onLike = { vm.toggleLike(it) },
                        onDownload = { vm.downloadTrack(it) },
                        onRemoveOffline = { vm.removeOffline(it) },
                        onAddToPlaylist = { trackForPlaylist = it },
                    )
                    state.activeTab == AppTab.DOWNLOADS -> DownloadsScreen(
                        state = state,
                        onOpenProfile = { vm.setProfileDrawer(true) },
                        onClear = { vm.clearAllOffline() },
                        onPlayList = { list, idx -> vm.playFromList(list, idx) },
                        onLike = { vm.toggleLike(it) },
                        onRemoveOffline = { vm.removeOffline(it) },
                        onAddToPlaylist = { trackForPlaylist = it },
                    )
                }
            }

            // Floating iOS-style Liquid Glass Mini-Player + Pill Bottom Nav
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.currentTrack?.let { current ->
                    SpotifyMiniPlayer(
                        track = current,
                        isPlaying = state.isPlaying,
                        isBuffering = state.isBuffering,
                        progress = if (current.isLiveRadio) 1f else {
                            val d = state.durationMs.coerceAtLeast(1L)
                            (state.positionMs.toFloat() / d.toFloat()).coerceIn(0f, 1f)
                        },
                        liked = state.liked.any { it.id == current.id },
                        onOpen = { vm.showNowPlaying(true) },
                        onLike = { vm.toggleLike(current) },
                        onTogglePlay = { vm.togglePlayPause() },
                    )
                }
                SpotifyBottomNav(
                    activeTab = state.activeTab,
                    onSelect = { vm.setTab(it) },
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (state.currentTrack != null) 128.dp else 68.dp),
        )

        // Profile Slide-Over Drawer
        if (state.showProfileDrawer) {
            ProfileDrawerOverlay(
                onDismiss = { vm.setProfileDrawer(false) },
                onProfile = { vm.openOverlay(OverlayPage.PROFILE) },
                onStats = { vm.openOverlay(OverlayPage.STATS) },
                onRecents = { vm.openOverlay(OverlayPage.HISTORY) },
                onUpdates = { vm.openOverlay(OverlayPage.UPDATES) },
                onSettings = { vm.openOverlay(OverlayPage.SETTINGS) },
                onFeedback = { vm.openFeedbackDialog(fromShake = false) },
                onInvite = {
                    vm.setProfileDrawer(false)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Join me on Fahmusic — free ad-less music, radio, playlists & offline downloads!",
                        )
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "Invite friend")) }
                },
                onMessages = { vm.openOverlay(OverlayPage.MESSAGES) },
            )
        }

        // Create Bottom Sheet (Playlist / Collaborative Playlist / Blend)
        if (state.showCreateSheet) {
            CreateSheetOverlay(
                onDismiss = { vm.setCreateSheet(false) },
                onImportPlaylist = {
                    vm.setCreateSheet(false)
                    showImportPlaylistDialog = true
                },
                onPick = { kind ->
                    vm.setCreateSheet(false)
                    createDialogKind = kind
                },
            )
        }

        if (state.showNowPlayingSheet && state.currentTrack != null) {
            NowPlayingScreen(
                state = state,
                onClose = { vm.showNowPlaying(false) },
                onTogglePlay = { vm.togglePlayPause() },
                onSeek = { vm.seekTo(it) },
                onNext = { vm.playNext(false) },
                onPrev = { vm.playPrevious() },
                onShuffle = { vm.toggleShuffle() },
                onRepeat = { vm.cycleRepeat() },
                onLike = { vm.toggleLike(it) },
                onToggleAutoRadio = { vm.updateSettings { s -> s.copy(autoRadio = !s.autoRadio) } },
                onDownload = { vm.downloadTrack(it) },
                onAddToPlaylist = { trackForPlaylist = it },
                onSleep = { showSleepDialog = true },
                onRefreshRadio = { vm.refreshRadioQueue() },
                onPlayFromQueue = { idx -> vm.playFromList(state.queue, idx) },
                onOpenArtist = { vm.openArtistProfile(it) },
            )
        }

        // Custom Splash Screen (matte black #000000, Fahmusic logo only, smooth <1s fade-out)
        if (showSplash) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(100f)
                    .graphicsLayer { alpha = splashAlpha }
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = SpotifyColors.current.logoRes),
                    contentDescription = "Fahmusic",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(136.dp),
                )
            }
        }
    }

    if (state.showFeedbackDialog) {
        ReportFeedbackDialog(
            triggeredByShake = state.feedbackSubmittedFromShake,
            submitting = state.isSubmittingFeedback,
            onDismiss = { if (!state.isSubmittingFeedback) vm.closeFeedbackDialog() },
            onSubmit = { type, title, desc -> vm.submitFeedback(type, title, desc) },
        )
    }

    if (showImportPlaylistDialog) {
        ImportPlaylistDialog(
            importing = state.isImportingPlaylist,
            onDismiss = { if (!state.isImportingPlaylist) showImportPlaylistDialog = false },
            onImport = {
                importSubmitted = true
                vm.importSpotifyPlaylist(it)
            },
        )
    }

    state.availableUpdate?.let { update ->
        FrostedDialog(
            title = "Fahmusic v${update.versionName} available",
            onDismiss = { if (!state.isDownloadingUpdate) vm.dismissAvailableUpdate() },
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Updates download and install directly inside Fahmusic. Old APK files are deleted automatically after upgrading.",
                        color = SpotifyColors.Muted,
                    )
                    if (state.isDownloadingUpdate) {
                        val pct = (state.updateDownloadProgress * 100).toInt()
                        Text("Downloading APK… $pct%", color = SpotifyColors.Green, fontWeight = FontWeight.SemiBold)
                    } else if (state.downloadedApkPath != null) {
                        Text("APK ready to install.", color = SpotifyColors.Green, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            actions = {
                TextButton(
                    enabled = !state.isDownloadingUpdate,
                    onClick = { vm.dismissAvailableUpdate() },
                ) {
                    Text("Later", color = SpotifyColors.Muted)
                }
                TextButton(
                    enabled = !state.isDownloadingUpdate,
                    onClick = {
                        if (state.downloadedApkPath != null) {
                            vm.installDownloadedApk()
                        } else {
                            vm.startInAppUpdate(update)
                        }
                    },
                ) {
                    Text(
                        when {
                            state.isDownloadingUpdate -> "Downloading…"
                            state.downloadedApkPath != null -> "Install now"
                            else -> "Download & Install"
                        },
                        color = SpotifyColors.Green,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        )
    }

    createDialogKind?.let { kind ->
        val title = when (kind) {
            PlaylistKind.COLLAB -> "New Collaborative Playlist"
            PlaylistKind.BLEND -> "Create a Blend"
            PlaylistKind.PLAYLIST -> "Give your playlist a name"
        }
        val placeholder = if (kind == PlaylistKind.BLEND) "Friend's name or Blend" else "My Playlist"
        TextInputDialog(
            title = title,
            placeholder = placeholder,
            confirmText = "Create",
            onDismiss = { createDialogKind = null },
            onConfirm = { name ->
                vm.createPlaylist(name, kind = kind, autoAdd = trackForPlaylist)
                trackForPlaylist = null
                createDialogKind = null
            },
        )
    }

    playlistToRename?.let { pl ->
        TextInputDialog(
            title = "Rename playlist",
            initial = pl.name,
            placeholder = "Playlist name",
            confirmText = "Save",
            onDismiss = { playlistToRename = null },
            onConfirm = { name ->
                vm.renamePlaylist(pl.id, name)
                playlistToRename = null
            },
        )
    }

    trackForPlaylist?.takeIf { createDialogKind == null }?.let { track ->
        AddToPlaylistDialog(
            playlists = state.playlists,
            onDismiss = { trackForPlaylist = null },
            onCreateNew = { createDialogKind = PlaylistKind.PLAYLIST },
            onPick = { plId ->
                vm.addTrackToPlaylist(plId, track)
                trackForPlaylist = null
            },
        )
    }

    playlistForAddingSongs?.let { playlistId ->
        val playlist = state.playlists.find { it.id == playlistId }
        if (playlist != null) {
            AddSongsDialog(
                playlistName = playlist.name,
                query = state.playlistSongQuery,
                suggestions = state.playlistSongSuggestions,
                loading = state.isLoadingPlaylistSongSuggestions,
                isOnline = state.isOnline,
                onQueryChange = { vm.updatePlaylistSongQuery(playlistId, it) },
                onAdd = { vm.addSuggestedTrackToPlaylist(playlistId, it) },
                onDismiss = {
                    playlistForAddingSongs = null
                    vm.closePlaylistSongSuggestions()
                },
            )
        }
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            onDismiss = { showSleepDialog = false },
            onPick = { mins ->
                vm.setSleepTimer(mins)
                showSleepDialog = false
            },
        )
    }
}

@Composable
private fun UserAvatar(size: Dp = 34.dp, onClick: (() -> Unit)? = null) {
    Image(
        painter = painterResource(id = SpotifyColors.current.logoRes),
        contentDescription = "Profile",
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .size(size)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
    )
}

@Composable
private fun SpotifyChip(
    label: String,
    selected: Boolean,
    isWrapped: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    val wrappedBrush = Brush.linearGradient(
        if (selected) listOf(Color(0xFFD8B4FE), Color(0xFF93C5FD), Color(0xFF86EFAC), Color(0xFFFDE047))
        else listOf(Color(0xFFC084FC), Color(0xFF60A5FA), Color(0xFF4ADE80), Color(0xFFFACC15)),
    )
    Box(
        modifier = Modifier
            .let {
                when {
                    isWrapped -> it.clip(shape).background(wrappedBrush)
                    selected -> it.clip(shape).background(SpotifyColors.BrandBrush)
                    else -> it.liquidGlass(shape)
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            label,
            fontSize = 12.5.sp,
            fontWeight = if (selected || isWrapped) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = when {
                isWrapped -> Color(0xFF09090B)
                selected -> Color.White
                else -> SpotifyColors.Text
            },
            maxLines = 1,
        )
    }
}

@Composable
private fun HomeScreen(
    state: UiState,
    onOpenProfile: () -> Unit,
    onFilter: (HomeFilter) -> Unit,
    onPlayList: (List<Track>, Int) -> Unit,
    onStartRadio: (Track, RadioMode) -> Unit,
    onRefreshAutoRadio: (RadioMode) -> Unit,
    onOpenLibraryFilter: (LibraryFilter) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenArtist: (String) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onRetry: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Top Header: Profile Avatar + All / Music / Radio / Wrapped (highlighted) / Audiobooks
        item {
            LazyRow(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { UserAvatar(34.dp, onClick = onOpenProfile) }
                items(HomeFilter.entries) { f ->
                    SpotifyChip(
                        label = f.label,
                        selected = state.homeFilter == f,
                        isWrapped = f == HomeFilter.WRAPPED,
                    ) { onFilter(f) }
                }
            }
        }

        when (state.homeFilter) {
            HomeFilter.AUDIOBOOKS -> {
                item {
                    Text("Audiobooks", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                }
                if (state.audiobooksLoading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SpotifyColors.Green)
                        }
                    }
                } else {
                    itemsIndexed(state.audiobooks, key = { _, t -> t.id }) { idx, track ->
                        SpotifyTrackRow(
                            track = track,
                            playing = state.currentTrack?.id == track.id,
                            liked = state.liked.any { it.id == track.id },
                            offline = state.offline.any { it.id == track.id } || state.cached.any { it.id == track.id },
                            downloading = state.downloadingIds.contains(track.id),
                            onPlay = { onPlayList(state.audiobooks, idx) },
                            onLike = { onLike(track) },
                            onDownload = { onDownload(track) },
                            onAdd = { onAddToPlaylist(track) },
                        )
                    }
                }
            }
            HomeFilter.WRAPPED -> {
                item {
                    WrappedContent(
                        state = state,
                        onPlayList = onPlayList,
                        onLike = onLike,
                        onDownload = onDownload,
                        onAddToPlaylist = onAddToPlaylist,
                        onStartRadio = { onStartRadio(it, RadioMode.SONG) },
                    )
                }
            }
            else -> {
                if (state.homeFilter == HomeFilter.ALL) {
                    item {
                        val tiles = mutableListOf<Triple<String, Brush, () -> Unit>>(
                            Triple("Liked Songs", SpotifyColors.current.tile1) { onOpenLibraryFilter(LibraryFilter.LIKED) },
                            Triple("Downloads", SpotifyColors.current.tile2) { onOpenLibraryFilter(LibraryFilter.OFFLINE) },
                            Triple("History", SpotifyColors.current.tile3, onOpenHistory),
                            Triple("Wrapped", SpotifyColors.current.tile4) { onFilter(HomeFilter.WRAPPED) },
                        )
                        state.playlists.take(2).forEach { pl ->
                            tiles.add(Triple(pl.name, Brush.linearGradient(listOf(Color(0xFF282828), Color(0xFF404040)))) { onOpenPlaylist(pl) })
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            tiles.chunked(2).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { (label, brush, action) -> QuickTile(label, brush, action, Modifier.weight(1f)) }
                                    if (row.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Your Library Playlists section directly on Home ("All")
                    if (state.playlists.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Your Library", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { onOpenLibraryFilter(LibraryFilter.PLAYLISTS) }) {
                                        Text("See all", color = SpotifyColors.Green)
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(state.playlists, key = { it.id }) { pl ->
                                        val cover = pl.coverUrl.ifBlank { pl.tracks.firstOrNull()?.thumbnailUrl.orEmpty() }
                                        Column(
                                            modifier = Modifier
                                                .width(136.dp)
                                                .liquidGlass(RoundedCornerShape(16.dp))
                                                .clickable { onOpenPlaylist(pl) }
                                                .padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            if (cover.isNotBlank()) {
                                                AsyncImage(
                                                    model = cover,
                                                    contentDescription = pl.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp)),
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(SpotifyColors.current.tile1),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                                                }
                                            }
                                            Text(pl.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SpotifyColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${pl.tracks.size} songs", fontSize = 11.sp, color = SpotifyColors.Muted)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val localIds = (state.offline + state.cached).map { it.id }.toSet()
                    val recentTracks = if (state.isOnline) state.recent else state.recent.filter { it.id in localIds }
                    if (recentTracks.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Recents", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text, modifier = Modifier.weight(1f))
                                    TextButton(onClick = onOpenHistory) { Text("Show all", color = SpotifyColors.Green) }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    itemsIndexed(recentTracks.take(10)) { index, track ->
                                        SpotifySquareCard(track) { onPlayList(recentTracks, index) }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.homeFilter == HomeFilter.MUSIC) {
                    val favoriteArtists = state.liked.distinctBy { it.artist }.take(12)
                    if (favoriteArtists.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Your favorite artists", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    items(favoriteArtists) { track -> FavoriteArtistAvatar(track) { onOpenArtist(track.artist) } }
                                }
                            }
                        }
                    }
                }

                if (state.isOnline && state.homeFilter == HomeFilter.RADIO) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            SpotifyColors.current.accent.copy(alpha = 0.28f),
                                            Color(0xFF121216),
                                        ),
                                    ),
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("AUTO-GENERATED RADIO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Green)
                            Text(
                                "${state.radioMode.label}: ${state.radioSeedLabel.ifBlank { "Your Mix" }}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SpotifyColors.Text,
                            )
                            Text(
                                "Endless queue of similar single tracks. Covers, live & long mixes excluded.",
                                fontSize = 12.5.sp,
                                color = SpotifyColors.Muted,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                SpotifyChip("Song Radio", state.radioMode == RadioMode.SONG) { onRefreshAutoRadio(RadioMode.SONG) }
                                SpotifyChip("Artist Radio", state.radioMode == RadioMode.ARTIST) { onRefreshAutoRadio(RadioMode.ARTIST) }
                                Spacer(Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        if (state.radioTracks.isNotEmpty()) onPlayList(state.radioTracks, 0)
                                        else onRefreshAutoRadio(state.radioMode)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                ) {
                                    Text("Start", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    if (state.radioTabLoading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = SpotifyColors.Green)
                            }
                        }
                    } else {
                        itemsIndexed(state.radioTracks, key = { i, t -> "rad_${t.id}_$i" }) { idx, track ->
                            SpotifyTrackRow(
                                track = track,
                                playing = state.currentTrack?.id == track.id,
                                liked = state.liked.any { it.id == track.id },
                                offline = state.offline.any { it.id == track.id } || state.cached.any { it.id == track.id },
                                downloading = state.downloadingIds.contains(track.id),
                                onPlay = { onPlayList(state.radioTracks, idx) },
                                onStartRadio = { onStartRadio(track, RadioMode.SONG) },
                                onLike = { onLike(track) },
                                onDownload = { onDownload(track) },
                                onAdd = { onAddToPlaylist(track) },
                            )
                        }
                    }
                }

                if (!state.isOnline) {
                    val localTracks = (state.offline + state.cached).distinctBy { it.id }
                    item {
                        Text(
                            if (localTracks.isEmpty()) "No tracks saved for offline listening yet." else "Available offline",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = SpotifyColors.Text,
                        )
                    }
                    if (localTracks.isNotEmpty()) {
                        itemsIndexed(localTracks, key = { _, track -> track.id }) { index, track ->
                            SpotifyTrackRow(
                                track = track,
                                playing = state.currentTrack?.id == track.id,
                                liked = state.liked.any { it.id == track.id },
                                offline = true,
                                downloading = false,
                                onPlay = { onPlayList(localTracks, index) },
                                onLike = { onLike(track) },
                                onAdd = { onAddToPlaylist(track) },
                            )
                        }
                    }
                }

                if (state.isOnline && (state.homeFilter == HomeFilter.ALL || state.homeFilter == HomeFilter.MUSIC)) {
                    when {
                        state.homeLoading -> item {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = SpotifyColors.Green)
                            }
                        }
                        state.homeError != null && state.homeSections.isEmpty() -> item {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(state.homeError, color = SpotifyColors.Muted)
                                Spacer(Modifier.height(10.dp))
                                Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green)) {
                                    Text("Try again", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        else -> {
                            state.homeSections.forEach { section ->
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                            if (section.headerArtistImageUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = section.headerArtistImageUrl,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(30.dp).clip(CircleShape),
                                                )
                                            }
                                            Text(section.title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                                        }
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            itemsIndexed(section.tracks) { idx, track ->
                                                SpotifySquareCard(
                                                    track,
                                                    typeLabel = if (section.title.equals("Jump back in", ignoreCase = true)) "Single" else null,
                                                    onArtistClick = { onOpenArtist(track.artist) },
                                                ) { onPlayList(section.tracks, idx) }
                                            }
                                        }
                                    }
                                }
                                if (
                                    (section.title.contains("made", ignoreCase = true) ||
                                        section.title.contains("top mixes", ignoreCase = true) ||
                                        section.title.startsWith("For fans of", ignoreCase = true)) &&
                                    section.tracks.isNotEmpty()
                                ) {
                                    item {
                                    FeaturedMixCard(
                                        tracks = section.tracks,
                                        onPreview = { onPlayList(section.tracks, 0) },
                                        onAdd = { onAddToPlaylist(section.tracks.first()) },
                                    )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedContent(
    state: UiState,
    onPlayList: (List<Track>, Int) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onStartRadio: (Track) -> Unit,
) {
    val context = LocalContext.current
    var showStory by remember { mutableStateOf(false) }
    var storyPage by remember { mutableStateOf(0) }
    var storyPaused by remember { mutableStateOf(false) }
    var showPartyDialog by remember { mutableStateOf(false) }
    var openBucket by remember { mutableStateOf<Pair<String, List<Track>>?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "wrappedWave")
    val waveShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = AnimRepeatMode.Reverse,
        ),
        label = "waveShift",
    )

    LaunchedEffect(showStory, storyPage, storyPaused) {
        if (showStory && !storyPaused) {
            delay(5000L)
            if (storyPage < 5) storyPage += 1
        }
    }

    val totalMinutes = state.listeningStats.totalListenedSeconds / 60L
    val artists = wrappedTopArtists(state)
    val songs = wrappedTopSongs(state)
    val playedCount = state.listeningStats.playCountsByTrack.values.sum()
    val genres = remember(state.recent) { inferWrappedGenres(state.recent) }

    val gradPurple = Brush.linearGradient(listOf(Color(0xFFA855F7), Color(0xFF60A5FA)))
    val gradBlue = Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF4ADE80)))
    val gradGreen = Brush.linearGradient(listOf(Color(0xFF4ADE80), Color(0xFFFACC15)))
    val gradYellow = Brush.linearGradient(listOf(Color(0xFFFACC15), Color(0xFFA855F7)))

    val quickItems = listOf(
        Triple("Your Wrapped", gradPurple) { storyPage = 0; showStory = true },
        Triple("Wrapped Party", gradBlue) { showPartyDialog = true },
        Triple("Your Top Songs 2026", gradGreen) { openBucket = "Your Top Songs 2026" to songs },
        Triple("2026 in Music", gradYellow) { storyPage = 2; showStory = true },
        Triple("Top Tracks of 2026 Global", gradBlue) { openBucket = "Top Tracks of 2026 Global" to state.wrappedEditorial.topTracksGlobal },
        Triple("Top Artists of 2026 Global", gradPurple) { openBucket = "Top Artists of 2026 Global" to state.wrappedEditorial.topArtistsGlobal },
        Triple("Best Videos of 2026", gradGreen) { openBucket = "Best Videos of 2026" to state.wrappedEditorial.bestVideos2026 },
    )

    // Exclusive matte black container with subtle neon/pastel wave gradients inside cards only
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Quick-Access 2-Column Grid (Top)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quickItems.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, brush, action) ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF141418))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                .clickable(onClick = action),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(54.dp).background(brush),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label.take(1), fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF09090B))
                            }
                            Text(
                                label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        // Hero Banner: Your 2026 Wrapped (auto-animated gradient wave)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF3B1D5E), Color(0xFF10243E), Color(0xFF113527), Color(0xFF2B240F)),
                        start = Offset(waveShift * 0.4f, 0f),
                        end = Offset(600f - waveShift * 0.3f, 520f),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                .padding(22.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2026 WRAPPED", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFD8B4FE))
                Text("Your 2026 Wrapped", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("Dive into your year in listening.", fontSize = 14.sp, color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { storyPage = 0; showStory = true },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                ) {
                    Text("Let's go", color = Color(0xFF09090B), fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Made for you
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Made for you", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    WrappedMadeCard("Wrapped Party", "Compare listening stats", gradBlue) { showPartyDialog = true }
                }
                item {
                    WrappedMadeCard("Your Top Songs 2026", "${songs.size} local top tracks", gradGreen) {
                        openBucket = "Your Top Songs 2026" to songs
                    }
                }
            }
        }

        // Our Editors on 2026 in Music
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Our Editors on 2026 in Music", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    val list = state.wrappedEditorial.topTracksGlobal
                    WrappedEditorCard(
                        title = "Top Tracks of 2026 Global",
                        sub = if (state.wrappedEditorialLoading) "Loading..." else "${list.size} tracks",
                        brush = Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF10131F))),
                    ) { openBucket = "Top Tracks of 2026 Global" to list }
                }
                item {
                    val list = state.wrappedEditorial.topArtistsGlobal
                    WrappedEditorCard(
                        title = "Top Artists of 2026 Global",
                        sub = if (state.wrappedEditorialLoading) "Loading..." else "${list.size} tracks",
                        brush = Brush.verticalGradient(listOf(Color(0xFFA855F7), Color(0xFF171020))),
                    ) { openBucket = "Top Artists of 2026 Global" to list }
                }
                item {
                    val list = state.wrappedEditorial.bestVideos2026
                    WrappedEditorCard(
                        title = "Best Videos of 2026",
                        sub = if (state.wrappedEditorialLoading) "Loading..." else "${list.size} videos",
                        brush = Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFFFACC15).copy(alpha = 0.45f), Color(0xFF0E1713))),
                    ) { openBucket = "Best Videos of 2026" to list }
                }
            }
        }
    }

    if (showStory) {
        Dialog(onDismissRequest = { showStory = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF3B1D5E), Color(0xFF14315B), Color(0xFF143F2D), Color(0xFF0B0B0E))))
                        .pointerInput(storyPage) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                if (dragAmount > 40f) storyPage = (storyPage - 1).coerceAtLeast(0)
                                if (dragAmount < -40f) storyPage = (storyPage + 1).coerceAtMost(5)
                            }
                        },
                ) {
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxHeight().clickable { storyPage = (storyPage - 1).coerceAtLeast(0) })
                        Box(Modifier.weight(1f).fillMaxHeight().clickable { storyPage = (storyPage + 1).coerceAtMost(5) })
                    }
                    Column(
                        modifier = Modifier.fillMaxSize().padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            repeat(6) { index ->
                                Box(
                                    Modifier.weight(1f).height(3.dp).clip(CircleShape)
                                        .background(Color.White.copy(alpha = if (index <= storyPage) 0.95f else 0.3f)),
                                )
                            }
                            IconButton(onClick = { storyPaused = !storyPaused }, modifier = Modifier.size(28.dp)) {
                                Icon(if (storyPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = "Pause/Resume", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { showStory = false }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            when (storyPage) {
                                0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("FAHMUSIC • 2026 WRAPPED", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD8B4FE))
                                    Text("Your\n2026\nWrapped", fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Black, color = Color.White)
                                    Text("Dive into your year in listening.", fontSize = 15.sp, color = Color.White.copy(alpha = 0.85f))
                                }
                                1 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("TOTAL MINUTES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF93C5FD))
                                    Text("$totalMinutes", fontSize = 66.sp, fontWeight = FontWeight.Black, color = Color.White)
                                    Text("minutes listened", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("$playedCount ${pluralWord(playedCount, "song played", "songs played")}", fontSize = 16.sp, color = Color.White.copy(alpha = 0.85f))
                                }
                                2 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("YOUR TOP SONGS 2026", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF86EFAC))
                                    if (songs.isEmpty()) Text("Play tracks to unlock your Top Songs 2026.", color = Color.White, fontSize = 17.sp)
                                    songs.take(5).forEachIndexed { idx, s ->
                                        Text("${idx + 1}. ${s.title} — ${s.artist}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                3 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("YOUR TOP ARTISTS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD8B4FE))
                                    if (artists.isEmpty()) Text("Your top artists will appear as you listen.", color = Color.White, fontSize = 17.sp)
                                    artists.take(5).forEachIndexed { index, (artist, count) ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${index + 1}. $artist", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("$count", color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
                                        }
                                    }
                                }
                                4 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("TOP GENRES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFDE047))
                                    genres.forEachIndexed { i, g ->
                                        Text("${i + 1}. $g", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("2026 SUMMARY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF86EFAC))
                                    Text("$totalMinutes min • $playedCount plays", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White)
                                    Text("Top genre: ${genres.firstOrNull().orEmpty()}", fontSize = 15.sp, color = Color.White.copy(alpha = 0.85f))
                                    Button(
                                        onClick = { shareWrappedPoster(context, totalMinutes, artists, songs) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                        shape = RoundedCornerShape(50),
                                    ) {
                                        Text("Share Wrapped", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        Text("Tap left or right • ${storyPage + 1}/6", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }

    if (showPartyDialog) {
        val code = "WRAP-${(totalMinutes + playedCount * 7).toString().padStart(3, '0')}-${state.settings.regionCode}"
        FrostedDialog(
            title = "Wrapped Party",
            onDismiss = { showPartyDialog = false },
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Challenge a friend and compare your 2026 minutes & top artists.", color = SpotifyColors.Muted, fontSize = 13.sp)
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(gradBlue).padding(14.dp),
                    ) {
                        Text("$code • $totalMinutes min", color = Color(0xFF09090B), fontWeight = FontWeight.Black)
                    }
                }
            },
            actions = {
                TextButton(onClick = { showPartyDialog = false }) { Text("Close", color = SpotifyColors.Muted) }
                TextButton(onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Join my Fahmusic 2026 Wrapped Party! Code: $code ($totalMinutes min)")
                    }
                    context.startActivity(Intent.createChooser(share, "Share Wrapped Party"))
                }) { Text("Share Code", color = SpotifyColors.Green, fontWeight = FontWeight.Bold) }
            },
        )
    }

    openBucket?.let { (title, list) ->
        FrostedDialog(
            title = title,
            onDismiss = { openBucket = null },
            content = {
                if (list.isEmpty()) {
                    Text("No tracks loaded yet. Connect to the internet or keep listening!", color = SpotifyColors.Muted, fontSize = 13.sp)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(list, key = { i, t -> "wb_${t.id}_$i" }) { idx, track ->
                            SpotifyTrackRow(
                                track = track,
                                playing = state.currentTrack?.id == track.id,
                                liked = state.liked.any { it.id == track.id },
                                offline = state.offline.any { it.id == track.id } || state.cached.any { it.id == track.id },
                                downloading = state.downloadingIds.contains(track.id),
                                onPlay = { onPlayList(list, idx); openBucket = null },
                                onStartRadio = { onStartRadio(track); openBucket = null },
                                onLike = { onLike(track) },
                                onDownload = { onDownload(track) },
                                onAdd = { onAddToPlaylist(track) },
                            )
                        }
                    }
                }
            },
            actions = {
                if (list.isNotEmpty()) {
                    TextButton(onClick = { onPlayList(list, 0); openBucket = null }) {
                        Text("Play All", color = SpotifyColors.Green, fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = { openBucket = null }) { Text("Close", color = SpotifyColors.Muted) }
            },
        )
    }
}

@Composable
private fun WrappedMadeCard(title: String, sub: String, brush: Brush, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF121216))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(brush),
            contentAlignment = Alignment.Center,
        ) {
            Text(title.take(1), fontSize = 30.sp, fontWeight = FontWeight.Black, color = Color(0xFF09090B))
        }
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(sub, fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun WrappedEditorCard(title: String, sub: String, brush: Brush, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(148.dp)
            .height(206.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(brush)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        contentAlignment = Alignment.BottomStart,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, lineHeight = 18.sp)
            Text(sub, fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

private fun inferWrappedGenres(recent: List<Track>): List<String> {
    val corpus = recent.joinToString(" ") { "${it.title} ${it.artist}" }.lowercase()
    val rules = listOf(
        "Bangla Indie & Rock" to listOf("bagdhara", "warfaze", "shironamhin", "odd signature", "shunno", "ashes", "bangla"),
        "Pop & Crossover" to listOf("weeknd", "dua lipa", "bruno", "ariana", "billie", "pop"),
        "Hindi & OSTs" to listOf("arijit", "pritam", "vishal", "anuv", "hindi"),
        "Coke Studio & Fusion" to listOf("coke studio", "jhol", "kaavish", "atif"),
    )
    val matched = rules.map { (name, keys) -> name to keys.count { corpus.contains(it) } }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
        .map { it.first }
    return matched.ifEmpty { listOf("Bangla Indie", "Global Pop", "Melodic Fusion") }
}

@Composable
private fun StatsGrid(state: UiState, totalMin: Long) {
    val songsPlayed = state.listeningStats.playCountsByTrack.values.sum()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(totalMin.toString(), "Minutes listened", Modifier.weight(1f))
            StatCard(songsPlayed.toString(), "Songs played", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(state.liked.size.toString(), "Liked songs", Modifier.weight(1f))
            StatCard(state.offline.size.toString(), "Downloads", Modifier.weight(1f))
        }
    }
}

private fun wrappedTracks(state: UiState): List<Track> =
    (state.recent + state.liked + state.offline + state.cached + state.playlists.flatMap { it.tracks })
        .distinctBy { it.id }

private fun wrappedTopArtists(state: UiState): List<Pair<String, Int>> {
    val tracksById = wrappedTracks(state).associateBy { it.id }
    val counts = state.listeningStats.playCountsByTrack
        .mapNotNull { (id, count) -> tracksById[id]?.let { it.artist to count } }
        .groupingBy { it.first }
        .fold(0) { total, entry -> total + entry.second }
        .entries
        .map { it.key to it.value }
        .sortedByDescending { it.second }
    return counts.ifEmpty { state.recent.groupingBy { it.artist }.eachCount().entries.map { it.key to it.value }.sortedByDescending { it.second } }
        .take(5)
}

private fun wrappedTopSongs(state: UiState): List<Track> {
    val tracksById = wrappedTracks(state).associateBy { it.id }
    val ranked = state.listeningStats.playCountsByTrack.entries
        .sortedByDescending { it.value }
        .mapNotNull { tracksById[it.key] }
    return ranked.ifEmpty { state.recent }.take(5)
}

private fun pluralWord(count: Int, singular: String, plural: String): String =
    if (count == 1) singular else plural

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.liquidGlass(RoundedCornerShape(18.dp)).padding(14.dp),
    ) {
        Text(value, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = SpotifyColors.Green)
        Text(label, fontSize = 12.sp, color = SpotifyColors.Muted)
    }
}

@Composable
private fun QuickTile(label: String, brush: Brush, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(56.dp)
            .liquidGlass(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(54.dp).background(brush), contentAlignment = Alignment.Center) {
            val icon = when (label) {
                "Liked Songs" -> Icons.Rounded.Favorite
                "Downloads" -> Icons.Rounded.DownloadDone
                "History" -> Icons.Rounded.History
                "Wrapped" -> Icons.Rounded.AutoAwesome
                else -> Icons.Rounded.LibraryMusic
            }
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp))
    }
}

@Composable
private fun SpotifyRadioCard(station: RadioStation, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(154.dp)
            .liquidGlass(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(station.colorHex), Color(0xFF0B0B15)))).padding(10.dp),
        ) {
            Text("LIVE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.align(Alignment.TopStart).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 6.dp, vertical = 2.dp))
            Icon(Icons.Rounded.Radio, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.align(Alignment.Center).size(52.dp))
        }
        Text(station.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(station.subtitle, fontSize = 12.sp, color = SpotifyColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SpotifySquareCard(
    track: Track,
    typeLabel: String? = null,
    onArtistClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(154.dp)
            .liquidGlass(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        AsyncImage(
            model = track.thumbnailUrl, contentDescription = track.title, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(SpotifyColors.ElevatedSoft),
        )
        typeLabel?.let { Text(it.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Green) }
        Text(track.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SpotifyColors.Text, maxLines = 2, lineHeight = 16.sp, overflow = TextOverflow.Ellipsis)
        Text(
            track.artist,
            fontSize = 12.sp,
            color = SpotifyColors.Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (onArtistClick != null) Modifier.clickable(onClick = onArtistClick) else Modifier,
        )
    }
}

@Composable
private fun FavoriteArtistAvatar(track: Track, onClick: (() -> Unit)? = null) {
    Column(
        modifier = Modifier.width(84.dp).let { if (onClick != null) it.clickable(onClick = onClick) else it },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AsyncImage(
            model = track.thumbnailUrl,
            contentDescription = track.artist,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(72.dp).clip(CircleShape).background(SpotifyColors.Elevated),
        )
        Text(track.artist, fontSize = 12.sp, color = SpotifyColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun FeaturedMixCard(
    tracks: List<Track>,
    onPreview: () -> Unit,
    onAdd: () -> Unit,
) {
    val featured = tracks.firstOrNull() ?: return
    Column(
        modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(22.dp), strong = true).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = featured.thumbnailUrl,
                contentDescription = featured.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(104.dp).aspectRatio(1f).clip(RoundedCornerShape(14.dp)),
            )
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("MADE FOR YOU", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Green)
                Text(featured.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${tracks.size} ${pluralWord(tracks.size, "track", "tracks")}", fontSize = 12.sp, color = SpotifyColors.Muted)
                Text(tracks.take(3).joinToString(" • ") { it.artist }, fontSize = 12.sp, color = SpotifyColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = onPreview) { Text("Preview", color = SpotifyColors.Text) }
            TextButton(onClick = onAdd) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = SpotifyColors.Green)
                Text("Add to Library", color = SpotifyColors.Green)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onPreview, modifier = Modifier.size(48.dp).clip(CircleShape).background(SpotifyColors.Green)) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play mix", tint = Color.Black)
            }
        }
    }
}

@Composable
private fun SearchScreen(
    state: UiState,
    categories: List<Pair<String, Long>>,
    onOpenProfile: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onPlayList: (List<Track>, Int) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            UserAvatar(32.dp, onClick = onOpenProfile)
            Text("Search", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(6.dp)).background(Color.White).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.Black, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (state.searchQuery.isEmpty()) Text("What do you want to listen to?", color = Color(0xFF535353), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                BasicTextField(
                    value = state.searchQuery, onValueChange = onQueryChange, singleLine = true,
                    textStyle = TextStyle(color = Color.Black, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(Color.Black),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(state.searchQuery) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (state.searchQuery.isNotEmpty()) {
                IconButton(onClick = { onQueryChange(""); onSearch("") }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.Black)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        when {
            state.searchLoading -> Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SpotifyColors.Green) }
            state.searchQuery.isBlank() -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                item { Text("Browse all", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text) }
                items(categories.chunked(2)) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { (title, colorHex) ->
                            Box(modifier = Modifier.weight(1f).height(94.dp).clip(RoundedCornerShape(8.dp)).background(Color(colorHex)).clickable { onSearch(title) }.padding(12.dp)) {
                                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                val genreIcon = when {
                                    title.contains("radio", ignoreCase = true) -> Icons.Rounded.Radio
                                    title.contains("book", ignoreCase = true) -> Icons.Rounded.MenuBook
                                    title.contains("rock", ignoreCase = true) -> Icons.Rounded.MusicNote
                                    title.contains("chill", ignoreCase = true) -> Icons.Rounded.Bedtime
                                    title.contains("islam", ignoreCase = true) -> Icons.Rounded.AutoAwesome
                                    else -> Icons.Rounded.MusicNote
                                }
                                Box(
                                    modifier = Modifier.size(56.dp).align(Alignment.BottomEnd).rotate(22f)
                                        .clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(genreIcon, contentDescription = null, tint = Color.White.copy(alpha = 0.82f), modifier = Modifier.size(30.dp))
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            state.searchResults.isEmpty() -> Box(modifier = Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { Text("No results found.", color = SpotifyColors.Muted) }
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(state.searchResults, key = { _, t -> t.id }) { idx, track ->
                    SpotifyTrackRow(track, state.currentTrack?.id == track.id, state.liked.any { it.id == track.id }, state.offline.any { it.id == track.id } || state.cached.any { it.id == track.id }, state.downloadingIds.contains(track.id), { onPlayList(state.searchResults, idx) }, { onLike(track) }, { onDownload(track) }, { onAddToPlaylist(track) })
                }
            }
        }
    }
}

@Composable
private fun DownloadsScreen(
    state: UiState,
    onOpenProfile: () -> Unit,
    onClear: () -> Unit,
    onPlayList: (List<Track>, Int) -> Unit,
    onLike: (Track) -> Unit,
    onRemoveOffline: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(32.dp, onClick = onOpenProfile)
            Spacer(Modifier.width(12.dp))
            Text("Downloads", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text, modifier = Modifier.weight(1f))
            TextButton(onClick = onClear) { Text("Clear", color = SpotifyColors.Muted) }
        }
        Spacer(Modifier.height(10.dp))
        TrackListSection(state.offline, state, "Downloaded songs appear here for offline play.", onPlayList, onLike, null, onRemove = onRemoveOffline, onAdd = onAddToPlaylist)
    }
}

@Composable
private fun HistoryScreen(
    state: UiState,
    onBack: () -> Unit,
    onClear: () -> Unit,
    onPlayList: (List<Track>, Int) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpotifyColors.Text) }
            Text("Recents", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text, modifier = Modifier.weight(1f))
            TextButton(onClick = onClear) { Text("Clear", color = SpotifyColors.Muted) }
        }
        Spacer(Modifier.height(10.dp))
        TrackListSection(state.recent, state, "Your listening history is empty.", onPlayList, onLike, onDownload, onAdd = onAddToPlaylist)
    }
}

@Composable
private fun LibraryScreen(
    state: UiState,
    onOpenProfile: () -> Unit,
    onFilter: (LibraryFilter) -> Unit,
    onOpenPlaylist: (String?) -> Unit,
    onCreateClick: () -> Unit,
    onRenamePlaylist: (Playlist) -> Unit,
    onChangePlaylistCover: (String) -> Unit,
    onAddSongs: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (String, String) -> Unit,
    onPlayList: (List<Track>, Int) -> Unit,
    onPlayShuffle: (List<Track>) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onRemoveOffline: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
) {
    val openedPlaylist = state.playlists.find { it.id == state.openPlaylistId }
    if (openedPlaylist != null) {
        val cachedIds = (state.offline + state.cached).map { it.id }.toSet()
        val visibleTracks = if (state.isOnline) openedPlaylist.tracks else openedPlaylist.tracks.filter { it.id in cachedIds }
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                IconButton(onClick = { onOpenPlaylist(null) }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpotifyColors.Text) }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onRenamePlaylist(openedPlaylist) }) { Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = SpotifyColors.Muted) }
                IconButton(onClick = { onDeletePlaylist(openedPlaylist.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = SpotifyColors.Muted) }
            }
            Box(
                modifier = Modifier.size(180.dp).align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(6.dp)).background(SpotifyColors.Elevated),
            ) {
                AsyncImage(
                    model = openedPlaylist.coverUrl.ifBlank { openedPlaylist.tracks.firstOrNull()?.thumbnailUrl.orEmpty() },
                    contentDescription = openedPlaylist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                IconButton(
                    onClick = { onChangePlaylistCover(openedPlaylist.id) },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                        .clip(CircleShape).background(Color.Black.copy(alpha = 0.72f)),
                ) {
                    Icon(Icons.Rounded.PlaylistCoverIcon, contentDescription = "Change playlist cover", tint = Color.White)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(openedPlaylist.name, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
            val meta = buildString {
                append("${openedPlaylist.kind.label} • ${visibleTracks.size} ${pluralWord(visibleTracks.size, "song", "songs")}")
                if (openedPlaylist.inviteCode.isNotEmpty()) append(" • ${openedPlaylist.inviteCode}")
                if (!state.isOnline && visibleTracks.size < openedPlaylist.tracks.size) {
                    append(" available offline")
                }
            }
            Text(meta, fontSize = 13.sp, color = SpotifyColors.Muted)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = { onAddSongs(openedPlaylist.id) }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = SpotifyColors.Green)
                    Spacer(Modifier.width(4.dp))
                    Text("Add songs", color = SpotifyColors.Green, fontWeight = FontWeight.SemiBold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onPlayShuffle(visibleTracks) }) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (state.shuffle) SpotifyColors.Green else SpotifyColors.Muted, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.size(52.dp).clip(CircleShape).background(SpotifyColors.Green).clickable { if (visibleTracks.isNotEmpty()) onPlayList(visibleTracks, 0) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.Black, modifier = Modifier.size(30.dp)) }
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(visibleTracks, key = { _, t -> t.id }) { idx, track ->
                    SpotifyTrackRow(track, state.currentTrack?.id == track.id, state.liked.any { it.id == track.id }, state.offline.any { it.id == track.id } || state.cached.any { it.id == track.id }, state.downloadingIds.contains(track.id), { onPlayList(visibleTracks, idx) }, { onLike(track) }, { onDownload(track) }, onRemove = { onRemoveFromPlaylist(openedPlaylist.id, track.id) })
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(32.dp, onClick = onOpenProfile)
            Spacer(Modifier.width(12.dp))
            Text("Your Library", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text, modifier = Modifier.weight(1f))
            IconButton(onClick = onCreateClick) { Icon(Icons.Rounded.Add, contentDescription = "Create", tint = SpotifyColors.Text, modifier = Modifier.size(28.dp)) }
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LibraryFilter.entries) { filter -> SpotifyChip(filter.label, state.libraryFilter == filter) { onFilter(filter) } }
        }
        Spacer(Modifier.height(14.dp))
        when (state.libraryFilter) {
            LibraryFilter.PLAYLISTS -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { LibraryPinRow("Liked Songs", "Playlist • ${state.liked.size} ${pluralWord(state.liked.size, "song", "songs")}", SpotifyColors.current.tile1, Icons.Rounded.Favorite) { onFilter(LibraryFilter.LIKED) } }
                val localTracks = (state.offline + state.cached).distinctBy { it.id }
                item { LibraryPinRow("Downloads", "Offline • ${localTracks.size} ${pluralWord(localTracks.size, "song", "songs")}", SpotifyColors.current.tile2, Icons.Rounded.DownloadDone) { onFilter(LibraryFilter.OFFLINE) } }
                items(state.playlists, key = { it.id }) { pl ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { onOpenPlaylist(pl.id) }, verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(model = pl.coverUrl.ifBlank { pl.tracks.firstOrNull()?.thumbnailUrl.orEmpty() }, contentDescription = pl.name, contentScale = ContentScale.Crop, modifier = Modifier.size(62.dp).clip(RoundedCornerShape(4.dp)).background(SpotifyColors.Elevated))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(pl.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = SpotifyColors.Text)
                            Text("${pl.kind.label} • ${pl.tracks.size} ${pluralWord(pl.tracks.size, "song", "songs")}", fontSize = 13.sp, color = SpotifyColors.Muted)
                        }
                    }
                }
            }
            LibraryFilter.LIKED -> {
                val localIds = (state.offline + state.cached).map { it.id }.toSet()
                val tracks = if (state.isOnline) state.liked else state.liked.filter { it.id in localIds }
                TrackListSection(tracks, state, "Songs you like will appear here.", onPlayList, onLike, if (state.isOnline) onDownload else null, onAdd = onAddToPlaylist)
            }
            LibraryFilter.OFFLINE -> TrackListSection(
                (state.offline + state.cached).distinctBy { it.id },
                state,
                "Downloaded and cached songs appear here.",
                onPlayList,
                onLike,
                null,
                onRemove = onRemoveOffline,
                onAdd = onAddToPlaylist,
            )
        }
    }
}

@Composable
private fun ArtistProfileScreen(
    state: UiState,
    onBack: () -> Unit,
    onPlayList: (List<Track>, Int) -> Unit,
    onStartRadio: (Track, RadioMode) -> Unit,
    onSearchRelease: (String) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
) {
    val allSongs = state.artistSections.firstOrNull { it.title == "All Songs" }?.tracks.orEmpty()
    val albums = state.artistSections.firstOrNull { it.title == "Albums" }?.tracks.orEmpty()
    val singles = state.artistSections.firstOrNull { it.title == "Singles" }?.tracks.orEmpty()
    val thumb = state.artistProfileThumb.ifBlank { allSongs.firstOrNull()?.thumbnailUrl.orEmpty() }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpotifyColors.Text)
                }
                Text(state.artistProfileName.ifBlank { "Artist" }, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (thumb.isNotBlank()) {
                    AsyncImage(model = thumb, contentDescription = state.artistProfileName, contentScale = ContentScale.Crop, modifier = Modifier.size(132.dp).clip(CircleShape))
                } else {
                    UserAvatar(96.dp)
                }
                Text(state.artistProfileName, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = SpotifyColors.Text)
                if (!state.artistProfileLoading) {
                    val summary = buildString {
                        append("${allSongs.size} official songs")
                        if (albums.isNotEmpty()) append(" • ${albums.size} albums")
                        if (singles.isNotEmpty()) append(" • ${singles.size} singles")
                    }
                    Text(summary, fontSize = 12.5.sp, color = SpotifyColors.Muted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        enabled = allSongs.isNotEmpty(),
                        onClick = { onPlayList(allSongs, 0) },
                        colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green),
                    ) { Text("Play All", color = Color.White, fontWeight = FontWeight.Bold) }
                    Button(
                        enabled = allSongs.isNotEmpty(),
                        onClick = { allSongs.firstOrNull()?.let { onStartRadio(it, RadioMode.ARTIST) } },
                        colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.ElevatedSoft),
                    ) { Text("Start Radio", color = SpotifyColors.Text, fontWeight = FontWeight.Bold) }
                }
            }
        }
        if (state.artistProfileLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SpotifyColors.Green)
                }
            }
        } else {
            if (allSongs.isNotEmpty()) {
                item { Text("All Songs", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text) }
                itemsIndexed(allSongs, key = { i, t -> "art_${t.id}_$i" }) { idx, track ->
                    SpotifyTrackRow(
                        track = track,
                        playing = state.currentTrack?.id == track.id,
                        liked = state.liked.any { it.id == track.id },
                        offline = state.offline.any { it.id == track.id } || state.cached.any { it.id == track.id },
                        downloading = state.downloadingIds.contains(track.id),
                        onPlay = { onPlayList(allSongs, idx) },
                        onStartRadio = { onStartRadio(track, RadioMode.SONG) },
                        onLike = { onLike(track) },
                        onDownload = { onDownload(track) },
                        onAdd = { onAddToPlaylist(track) },
                    )
                }
            }
            if (albums.isNotEmpty()) {
                item { Text("Albums", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(albums, key = { it.id }) { alb ->
                            SpotifySquareCard(alb) { onSearchRelease("${state.artistProfileName} ${alb.title}") }
                        }
                    }
                }
            }
            if (singles.isNotEmpty()) {
                item { Text("Singles", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(singles, key = { it.id }) { sg ->
                            SpotifySquareCard(sg) { onSearchRelease("${state.artistProfileName} ${sg.title}") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsScreen(state: UiState, onBack: () -> Unit) {
    val totalMin = state.listeningStats.totalListenedSeconds / 60L
    val topArtists = wrappedTopArtists(state)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpotifyColors.Text) }
                Text("Listening stats", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
            }
        }
        item { StatsGrid(state, totalMin) }
        item { Text("Top Artists", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text) }
        itemsIndexed(topArtists) { idx, (artist, count) ->
            Row(modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(14.dp)).padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${idx + 1}. $artist", color = SpotifyColors.Text, fontWeight = FontWeight.Medium)
                Text("$count ${pluralWord(count, "play", "plays")}", color = SpotifyColors.Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun UpdatesScreen(
    state: UiState,
    onBack: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstall: (com.fahmusic.app.data.AppUpdateInfo) -> Unit,
    onInstallReady: () -> Unit,
) {
    val notes = listOf(
        Triple("v1.1.4", "Global Regions, Dark/Light & Liquid Glass", "Age & Region profile settings, Dark/Light mode toggle, distinct All/Music/Radio tabs, Your Library on Home, and matte black splash screen."),
        Triple("AUDIO", "Music-Only Filtering & Fixed Live Radio", "YouTube Data API v3 music category (10) filtering, negative keywords (cover/live/acoustic), single-track cap, and updated Dhaka FM & Bangladesh Betar streams."),
        Triple("UPDATES", "In-App Updater & Shake-to-Report", "In-app APK download/install with automatic old APK cleanup, private internal downloads, and 3x Shake-to-Report feedback."),
    )
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpotifyColors.Text) }
                    Text("Your updates", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                }
                Text("Installed version v${BuildConfig.VERSION_NAME}", color = SpotifyColors.Muted, fontSize = 13.sp)
                state.availableUpdate?.let { update ->
                    Column(
                        modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(16.dp), strong = true).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Update available: v${update.versionName}", fontWeight = FontWeight.Bold, color = SpotifyColors.Green)
                        if (state.isDownloadingUpdate) {
                            Text("Downloading… ${(state.updateDownloadProgress * 100).toInt()}%", color = SpotifyColors.Text, fontSize = 13.sp)
                        }
                        Button(
                            enabled = !state.isDownloadingUpdate,
                            onClick = { if (state.downloadedApkPath != null) onInstallReady() else onDownloadAndInstall(update) },
                            colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green),
                        ) {
                            Text(
                                when {
                                    state.isDownloadingUpdate -> "Downloading…"
                                    state.downloadedApkPath != null -> "Install APK"
                                    else -> "Download & Install"
                                },
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Button(
                    onClick = onCheckForUpdates,
                    enabled = !state.isCheckingForUpdates,
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green),
                ) {
                    if (state.isCheckingForUpdates) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Checking…", color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("Check for updates", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                if (!state.isOnline) {
                    Text("Connect to the internet to check for a newer release.", color = SpotifyColors.Muted, fontSize = 13.sp)
                }
            }
        }
        items(notes) { (tag, title, body) ->
            Column(modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(16.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tag, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(SpotifyColors.Green).padding(horizontal = 7.dp, vertical = 2.dp))
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                Text(body, fontSize = 13.sp, color = SpotifyColors.Muted)
            }
        }
    }
}

@Composable
private fun ProfileSettingsScreen(
    state: UiState,
    onBack: () -> Unit,
    onSave: (Int, AppRegion) -> Unit,
) {
    var ageText by remember(state.settings.userAge) {
        mutableStateOf(if (state.settings.userAge > 0) state.settings.userAge.toString() else "")
    }
    var selectedRegion by remember(state.settings.regionCode) {
        mutableStateOf(state.settings.resolvedRegion())
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpotifyColors.Text) }
                Text("Profile", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(20.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                UserAvatar(56.dp)
                Column {
                    Text("Fahmusic Listener", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                    Text("Global Access • ${selectedRegion.label}", fontSize = 12.5.sp, color = SpotifyColors.Muted)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Age", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { value -> ageText = value.filter { it.isDigit() }.take(3) },
                    placeholder = { Text("Enter your age (optional)", color = SpotifyColors.Muted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpotifyColors.Green,
                        unfocusedBorderColor = SpotifyColors.Border,
                        focusedTextColor = SpotifyColors.Text,
                        unfocusedTextColor = SpotifyColors.Text,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = SpotifyColors.Green, modifier = Modifier.size(18.dp))
                    Text("Region", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                }
                Text("Prioritizes regional trends on Home while keeping worldwide music unlocked.", fontSize = 12.sp, color = SpotifyColors.Muted)
                AppRegion.entries.forEach { region ->
                    val selected = region == selectedRegion
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(RoundedCornerShape(14.dp), strong = selected)
                            .border(if (selected) 1.5.dp else 0.dp, if (selected) SpotifyColors.Green else Color.Transparent, RoundedCornerShape(14.dp))
                            .clickable { selectedRegion = region }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(region.label, color = SpotifyColors.Text, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        Text(region.code, color = if (selected) SpotifyColors.Green else SpotifyColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Button(
                onClick = { onSave(ageText.toIntOrNull()?.coerceIn(0, 120) ?: 0, selectedRegion) },
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save Profile", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ReportFeedbackDialog(
    triggeredByShake: Boolean,
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (ReportType, String, String) -> Unit,
) {
    var type by remember { mutableStateOf(ReportType.BUG) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    FrostedDialog(
        title = if (triggeredByShake) "Shake detected — Report & Feedback" else "Report & Feedback",
        onDismiss = onDismiss,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Submits directly as a GitHub issue to fahm-codes/Fahmusic. Shake your phone 3x anytime to open this.", fontSize = 12.sp, color = SpotifyColors.Muted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ReportType.entries) { item ->
                        SpotifyChip(item.label, type == item) { type = item }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    placeholder = { Text("Short title", color = SpotifyColors.Muted) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SpotifyColors.Green, unfocusedBorderColor = SpotifyColors.Border, focusedTextColor = SpotifyColors.Text, unfocusedTextColor = SpotifyColors.Text),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    minLines = 3,
                    maxLines = 5,
                    placeholder = { Text("Describe the issue or idea…", color = SpotifyColors.Muted) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SpotifyColors.Green, unfocusedBorderColor = SpotifyColors.Border, focusedTextColor = SpotifyColors.Text, unfocusedTextColor = SpotifyColors.Text),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        actions = {
            TextButton(enabled = !submitting, onClick = onDismiss) {
                Text("Cancel", color = SpotifyColors.Muted)
            }
            TextButton(
                enabled = !submitting && title.isNotBlank() && description.isNotBlank(),
                onClick = { onSubmit(type, title, description) },
            ) {
                Text(if (submitting) "Sending…" else "Submit Issue", color = SpotifyColors.Green, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun MessagesScreen(state: UiState, onBack: () -> Unit, onSend: (String) -> Unit) {
    var draft by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpotifyColors.Text) }
            Text("Messages", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft, onValueChange = { draft = it }, singleLine = true,
                placeholder = { Text("Write a note or invite code...", color = SpotifyColors.Muted) },
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SpotifyColors.Green, unfocusedBorderColor = SpotifyColors.Border, focusedTextColor = SpotifyColors.Text, unfocusedTextColor = SpotifyColors.Text),
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { if (draft.isNotBlank()) { onSend(draft); draft = "" } },
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green),
            ) { Text("Send", color = Color.Black, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(14.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.messages) { m ->
                Column(modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(14.dp)).padding(14.dp)) {
                    Text(m.from, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Green)
                    Spacer(Modifier.height(3.dp))
                    Text(m.text, fontSize = 14.sp, color = SpotifyColors.Text)
                }
            }
        }
    }
}

@Composable
private fun ProfileDrawerOverlay(
    onDismiss: () -> Unit,
    onProfile: () -> Unit,
    onStats: () -> Unit,
    onRecents: () -> Unit,
    onUpdates: () -> Unit,
    onSettings: () -> Unit,
    onFeedback: () -> Unit,
    onInvite: () -> Unit,
    onMessages: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(40f)
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(onClick = onDismiss)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    if (dragAmount < -36f) onDismiss()
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(296.dp)
                .padding(8.dp)
                .liquidGlass(RoundedCornerShape(28.dp), strong = true)
                .clickable(onClick = {})
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.clickable(onClick = onProfile),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                UserAvatar(48.dp)
                Column {
                    Text("Fahmusic User", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                    Text("Free • Age & Region", fontSize = 12.sp, color = SpotifyColors.Muted)
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = SpotifyColors.Border)
            Spacer(Modifier.height(8.dp))
            listOf(
                Triple("Profile (Age & Region)", Icons.Rounded.Person, onProfile),
                Triple("Listening stats", Icons.Rounded.TrendingUp, onStats),
                Triple("Recents", Icons.Rounded.History, onRecents),
                Triple("Your updates", Icons.Rounded.Notifications, onUpdates),
                Triple("Settings and privacy", Icons.Rounded.Settings, onSettings),
                Triple("Report & Feedback", Icons.Rounded.BugReport, onFeedback),
                Triple("Invite friend", Icons.Rounded.PersonAdd, onInvite),
                Triple("Messages", Icons.Rounded.Message, onMessages),
            ).forEach { (label, icon, action) ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = action).padding(vertical = 11.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(icon, contentDescription = null, tint = SpotifyColors.Text.copy(alpha = 0.85f), modifier = Modifier.size(21.dp))
                    Text(label, fontSize = 15.5.sp, fontWeight = FontWeight.Medium, color = SpotifyColors.Text)
                }
            }
        }
    }
}

@Composable
private fun CreateSheetOverlay(
    onDismiss: () -> Unit,
    onImportPlaylist: () -> Unit,
    onPick: (PlaylistKind) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().zIndex(40f).background(Color.Black.copy(alpha = 0.65f)).clickable(onClick = onDismiss)) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(10.dp)
                .liquidGlass(RoundedCornerShape(28.dp), strong = true)
                .clickable(onClick = {})
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CreateOptionRow(Icons.Rounded.MusicNote, "Playlist", "Build a playlist with songs") { onPick(PlaylistKind.PLAYLIST) }
            CreateOptionRow(Icons.Rounded.GroupAdd, "Collaborative Playlist", "Share a code & build with friends") { onPick(PlaylistKind.COLLAB) }
            CreateOptionRow(Icons.Rounded.AutoAwesome, "Blend", "Mix your music taste with a friend") { onPick(PlaylistKind.BLEND) }
            CreateOptionRow(Icons.Rounded.Download, "Import Playlist", "Paste a Spotify playlist link to add it", onImportPlaylist)
        }
    }
}

@Composable
private fun CreateOptionRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(SpotifyColors.ElevatedSoft), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = SpotifyColors.Text)
        }
        Column {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
            Text(subtitle, fontSize = 12.5.sp, color = SpotifyColors.Muted)
        }
    }
}

@Composable
private fun LibraryPinRow(title: String, subtitle: String, brush: Brush, icon: ImageVector, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(62.dp).clip(RoundedCornerShape(4.dp)).background(brush), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = SpotifyColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 13.sp, color = SpotifyColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TrackListSection(
    tracks: List<Track>,
    state: UiState,
    emptyText: String,
    onPlayList: (List<Track>, Int) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: ((Track) -> Unit)?,
    onRemove: ((Track) -> Unit)? = null,
    onAdd: ((Track) -> Unit)? = null,
) {
    if (tracks.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { Text(emptyText, color = SpotifyColors.Muted) }
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(tracks, key = { i, t -> "${t.id}_$i" }) { idx, track ->
            SpotifyTrackRow(
                track = track,
                playing = state.currentTrack?.id == track.id,
                liked = state.liked.any { it.id == track.id },
                offline = state.offline.any { it.id == track.id } || state.cached.any { it.id == track.id },
                downloading = state.downloadingIds.contains(track.id),
                onPlay = { onPlayList(tracks, idx) },
                onLike = { onLike(track) },
                onDownload = onDownload?.let { fn -> { fn(track) } },
                onAdd = onAdd?.let { fn -> { fn(track) } },
                onRemove = onRemove?.let { fn -> { fn(track) } },
            )
        }
    }
}

@Composable
private fun SpotifyTrackRow(
    track: Track,
    playing: Boolean,
    liked: Boolean,
    offline: Boolean,
    downloading: Boolean,
    onPlay: () -> Unit,
    onStartRadio: (() -> Unit)? = null,
    onLike: (() -> Unit)? = null,
    onDownload: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(model = track.thumbnailUrl, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.size(50.dp).clip(RoundedCornerShape(4.dp)).background(SpotifyColors.Elevated))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = if (playing) SpotifyColors.Green else SpotifyColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = buildString { append(track.artist); if (offline) append(" • Offline"); if (track.durationSec > 0) append(" • ${formatTime(track.durationSec * 1000L)}") }
            Text(sub, fontSize = 13.sp, color = SpotifyColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        onStartRadio?.let { IconButton(onClick = it, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Radio, contentDescription = "Start Radio", tint = SpotifyColors.Muted, modifier = Modifier.size(18.dp)) } }
        onLike?.let { IconButton(onClick = it, modifier = Modifier.size(34.dp)) { Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = if (liked) SpotifyColors.Green else SpotifyColors.Muted, modifier = Modifier.size(19.dp)) } }
        onDownload?.let {
            IconButton(onClick = it, modifier = Modifier.size(34.dp)) {
                if (downloading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SpotifyColors.Green)
                else Icon(if (offline) Icons.Rounded.DownloadDone else Icons.Rounded.Download, contentDescription = "Download", tint = if (offline) SpotifyColors.Green else SpotifyColors.Muted, modifier = Modifier.size(19.dp))
            }
        }
        onAdd?.let { IconButton(onClick = it, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Add, contentDescription = "Add", tint = SpotifyColors.Muted, modifier = Modifier.size(20.dp)) } }
        onRemove?.let { IconButton(onClick = it, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = SpotifyColors.Muted, modifier = Modifier.size(18.dp)) } }
    }
}

@Composable
private fun SettingsScreen(
    state: UiState,
    onBack: () -> Unit,
    onSelectTheme: (AppTheme) -> Unit,
    onToggleLightMode: (Boolean) -> Unit,
    onOpenProfileSettings: () -> Unit,
    onOpenFeedback: () -> Unit,
    onSaveYouTubeApiKey: (String) -> Unit,
    onToggleAutoRadio: (Boolean) -> Unit,
    onToggleKeepRecentOffline: (Boolean) -> Unit,
    onToggleVolumeNormalization: (Boolean) -> Unit,
    onSetCacheLimit: (Int) -> Unit,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    onClearOffline: () -> Unit,
    onOpenSleep: () -> Unit,
) {
    val context = LocalContext.current
    val totalMb = state.offline.sumOf { it.sizeBytes } / (1024.0 * 1024.0)
    val cacheMb = state.cached.sumOf { it.sizeBytes } / (1024.0 * 1024.0)
    val activeTheme = state.settings.resolvedTheme()
    var ytKeyDraft by remember(state.settings.youtubeApiKey) { mutableStateOf(state.settings.youtubeApiKey) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpotifyColors.Text) }
                Text("Settings and privacy", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(16.dp)).clickable(onClick = onOpenProfileSettings).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = SpotifyColors.Green)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Profile & Region", fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                    Text(
                        "${state.settings.resolvedRegion().label}" + if (state.settings.userAge > 0) " • Age ${state.settings.userAge}" else "",
                        fontSize = 12.5.sp,
                        color = SpotifyColors.Muted,
                    )
                }
                Text("Edit", color = SpotifyColors.Green, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Appearance", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                Row(
                    modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (state.settings.lightMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = SpotifyColors.Green,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (state.settings.lightMode) "Light Mode" else "Dark Mode", fontWeight = FontWeight.SemiBold, color = SpotifyColors.Text)
                        Text("Switch between Dark and Light Liquid Glass", fontSize = 12.sp, color = SpotifyColors.Muted)
                    }
                    Switch(
                        checked = state.settings.lightMode,
                        onCheckedChange = onToggleLightMode,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SpotifyColors.Green),
                    )
                }
                Text("Theme", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                Text("Choose your Liquid Glass appearance", fontSize = 12.5.sp, color = SpotifyColors.Muted)
                AppTheme.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { theme ->
                            val selected = theme == activeTheme
                            val p = paletteFor(theme, state.settings.lightMode)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .liquidGlass(RoundedCornerShape(16.dp))
                                    .border(
                                        width = if (selected) 1.5.dp else 0.dp,
                                        color = if (selected) p.accentSoft else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    .clickable { onSelectTheme(theme) }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Image(
                                        painter = painterResource(id = p.logoRes),
                                        contentDescription = theme.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(38.dp),
                                    )
                                    Box(
                                        modifier = Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(10.dp)).background(p.brandBrush),
                                    )
                                }
                                Text(
                                    if (theme == AppTheme.CORAL_SUNSET) "${theme.label} (Default)" else theme.label,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SpotifyColors.Text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(theme.desc, fontSize = 11.sp, color = SpotifyColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Playback & Source Filtering", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                SettingToggleRow("Autoplay (Song Radio)", "Keep playing similar single tracks when queue ends", state.settings.autoRadio, onToggleAutoRadio)
                SettingToggleRow("Keep Recent Tracks Offline", "Automatically cache played tracks privately", state.settings.keepRecentTracksOffline, onToggleKeepRecentOffline)
                SettingToggleRow("Volume Normalization", "Off by default to keep crisp, unaltered vocal dynamics", state.settings.volumeNormalization, onToggleVolumeNormalization)
                if (state.currentAudioQualityLabel.isNotBlank()) {
                    Text(
                        "Active Output: ${state.currentAudioQualityLabel}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SpotifyColors.Green,
                    )
                }
                Text("YouTube Data API v3 Key (optional)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SpotifyColors.Text)
                Text("Enables strict videoCategoryId=10 (Music only) server-side filtering.", fontSize = 11.5.sp, color = SpotifyColors.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = ytKeyDraft,
                        onValueChange = { ytKeyDraft = it },
                        singleLine = true,
                        placeholder = { Text("AIza…", color = SpotifyColors.Muted) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SpotifyColors.Green, unfocusedBorderColor = SpotifyColors.Border, focusedTextColor = SpotifyColors.Text, unfocusedTextColor = SpotifyColors.Text),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onSaveYouTubeApiKey(ytKeyDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green),
                    ) { Text("Save", color = Color.White, fontWeight = FontWeight.Bold) }
                }
                Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSleep).padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column { Text("Sleep Timer", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = SpotifyColors.Text); Text(if (state.sleepEndsAtMs > 0L) "Active" else "Off", fontSize = 13.sp, color = SpotifyColors.Muted) }
                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = SpotifyColors.Muted)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Privacy & Private Storage", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                Text("Downloads are stored strictly inside private app storage and never appear in your device file manager.", fontSize = 12.sp, color = SpotifyColors.Muted)
                Text(
                    "Playlists: ${state.playlists.size} • Liked: ${state.liked.size} • Downloads: ${state.offline.size} (${String.format("%.1f", totalMb)} MB)",
                    fontSize = 13.sp,
                    color = SpotifyColors.Muted,
                )
                Text("Stream cache • ${String.format("%.1f", cacheMb)} MB", fontSize = 13.sp, color = SpotifyColors.Muted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cache limit", fontSize = 14.sp, color = SpotifyColors.Text, modifier = Modifier.weight(1f))
                    listOf(1, 2, 5, 10).forEach { gb ->
                        TextButton(onClick = { onSetCacheLimit(gb) }) {
                            Text("${gb}G", color = if (state.settings.streamCacheLimitGb == gb) SpotifyColors.Green else SpotifyColors.Muted)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = onClearHistory) { Text("Clear history", color = SpotifyColors.Text) }
                    TextButton(onClick = onClearOffline) { Text("Clear downloads", color = SpotifyColors.Danger) }
                }
                TextButton(onClick = onClearCache) { Text("Clear Stream Cache", color = SpotifyColors.Danger) }
            }
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(18.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Support & About", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                Button(
                    onClick = onOpenFeedback,
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.BugReport, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("Report & Feedback (or Shake 3x)", color = Color.White, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(color = SpotifyColors.Border)
                Text("Fahmusic v${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                Text("Built by FahmCodes / Md Fahmid Hasan Sunny", fontSize = 13.sp, color = SpotifyColors.Muted)
                Text(
                    "github.com/fahm-codes/Fahmusic",
                    fontSize = 12.5.sp,
                    color = SpotifyColors.Green,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/fahm-codes/Fahmusic"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    },
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = SpotifyColors.Text)
            Text(subtitle, fontSize = 12.5.sp, color = SpotifyColors.Muted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SpotifyColors.Green))
    }
}

@Composable
private fun SpotifyMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: Float,
    liked: Boolean,
    onOpen: () -> Unit,
    onLike: () -> Unit,
    onTogglePlay: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(22.dp), strong = true)
            .clickable(onClick = onOpen),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            if (track.thumbnailUrl.isNotBlank()) {
                AsyncImage(model = track.thumbnailUrl, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(4.dp)).background(SpotifyColors.Elevated))
            } else {
                Image(painter = painterResource(id = SpotifyColors.current.logoRes), contentDescription = track.title, contentScale = ContentScale.Fit, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SpotifyColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, fontSize = 12.sp, color = SpotifyColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!track.isLiveRadio) {
                IconButton(onClick = onLike, modifier = Modifier.size(34.dp)) {
                    Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = if (liked) SpotifyColors.Green else SpotifyColors.Text, modifier = Modifier.size(21.dp))
                }
            }
            IconButton(onClick = onTogglePlay, modifier = Modifier.size(36.dp)) {
                if (isBuffering) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SpotifyColors.Text)
                else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play", tint = SpotifyColors.Text, modifier = Modifier.size(28.dp))
            }
        }
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 5.dp).height(2.5.dp).clip(RoundedCornerShape(50)).background(SpotifyColors.Text.copy(alpha = 0.18f))) {
            Box(modifier = Modifier.fillMaxWidth(progress).height(2.5.dp).background(SpotifyColors.BrandBrush))
        }
    }
}

@Composable
private fun SpotifyBottomNav(activeTab: AppTab, onSelect: (AppTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .liquidGlass(RoundedCornerShape(50), strong = true)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == activeTab && tab != AppTab.CREATE
            val icon = when (tab) {
                AppTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                AppTab.SEARCH -> if (selected) Icons.Rounded.Search else Icons.Outlined.Search
                AppTab.LIBRARY -> if (selected) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
                AppTab.DOWNLOADS -> Icons.Rounded.Download
                AppTab.CREATE -> Icons.Rounded.Add
            }
            Column(
                modifier = Modifier
                    .let { if (selected) it.liquidGlass(RoundedCornerShape(50)) else it.clip(RoundedCornerShape(50)) }
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icon, contentDescription = tab.label, tint = if (selected) SpotifyColors.Text else SpotifyColors.Muted, modifier = Modifier.size(21.dp))
                Spacer(Modifier.height(1.dp))
                Text(tab.label, fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) SpotifyColors.Text else SpotifyColors.Muted, maxLines = 1)
            }
        }
    }
}

@Composable
private fun NowPlayingScreen(
    state: UiState,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onLike: (Track) -> Unit,
    onToggleAutoRadio: () -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onSleep: () -> Unit,
    onRefreshRadio: () -> Unit,
    onPlayFromQueue: (Int) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val track = state.currentTrack ?: return
    val context = LocalContext.current
    var sheetTab by remember { mutableStateOf(SheetTab.PLAYER) }
    var showCreditsDialog by remember { mutableStateOf(false) }
    var lyricOffsetMs by remember(track.id) { mutableStateOf(0L) }
    val liked = state.liked.any { it.id == track.id }
    val offline = state.offline.any { it.id == track.id }
    val downloading = state.downloadingIds.contains(track.id)
    val isDark = !state.settings.lightMode
    val solidBase = if (isDark) Color(0xFF070709) else Color(0xFFF8FAFC)
    val surfaceBg = if (isDark) {
        Brush.verticalGradient(listOf(SpotifyColors.current.accent.copy(alpha = 0.24f), Color(0xFF0A0A0C), Color(0xFF050507)))
    } else {
        Brush.verticalGradient(listOf(SpotifyColors.current.accent.copy(alpha = 0.16f), Color(0xFFFFFFFF), Color(0xFFF1F5F9)))
    }
    val adjustedPosMs = (state.positionMs + lyricOffsetMs).coerceAtLeast(0L)
    val activeLyricIdx = state.lyrics.synced.indexOfLast { adjustedPosMs >= it.timeMs }
    val lyricsListState = rememberLazyListState()
    LaunchedEffect(activeLyricIdx, sheetTab) {
        if (activeLyricIdx >= 0 && state.lyrics.synced.isNotEmpty()) {
            runCatching { lyricsListState.animateScrollToItem((activeLyricIdx - 1).coerceAtLeast(0)) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f)
            .background(solidBase)
            .background(surfaceBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {}
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = SpotifyColors.Text, modifier = Modifier.size(30.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("PLAYING FROM", fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Muted)
                Text(if (track.isLiveRadio) "Auto Radio" else "Fahmusic", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
            }
            IconButton(onClick = onSleep) {
                Icon(Icons.Rounded.Bedtime, contentDescription = "Sleep", tint = if (state.sleepEndsAtMs > 0L) SpotifyColors.Green else SpotifyColors.Text)
            }
        }
        Spacer(Modifier.height(10.dp))
        when (sheetTab) {
            SheetTab.PLAYER -> {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Clean centered 1:1 artwork — no grey border/card wrapper
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val artMod = Modifier
                            .fillMaxWidth(0.90f)
                            .aspectRatio(1f)
                            .shadow(24.dp, RoundedCornerShape(20.dp), clip = false)
                            .clip(RoundedCornerShape(20.dp))
                        if (track.thumbnailUrl.isNotBlank()) {
                            AsyncImage(model = track.thumbnailUrl, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = artMod)
                        } else {
                            Image(painter = painterResource(id = SpotifyColors.current.logoRes), contentDescription = track.title, contentScale = ContentScale.Crop, modifier = artMod)
                        }
                    }

                    // Live 1-line synced lyric snippet (fixed height so layout never jumps; LTR + RTL safe)
                    val activeLineText = if (!track.isLiveRadio && state.lyrics.synced.isNotEmpty() && activeLyricIdx >= 0) {
                        state.lyrics.synced[activeLyricIdx].text.trim()
                    } else {
                        ""
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = activeLineText.isNotEmpty()) { sheetTab = SheetTab.LYRICS },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        AnimatedContent(
                            targetState = activeLineText,
                            transitionSpec = {
                                (fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 2 })
                                    .togetherWith(fadeOut(tween(180)) + slideOutVertically(tween(220)) { -it / 2 })
                            },
                            label = "live1LineLyric",
                        ) { line ->
                            if (line.isNotEmpty()) {
                                Text(
                                    text = line,
                                    style = TextStyle(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SpotifyColors.Text.copy(alpha = 0.88f),
                                        textDirection = TextDirection.Content,
                                        textAlign = TextAlign.Start,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = SpotifyColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                track.artist,
                                fontSize = 15.sp,
                                color = SpotifyColors.Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { onOpenArtist(track.artist) },
                            )
                        }
                        IconButton(onClick = { shareNowPlayingStory(context, track, activeLineText) }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share to Instagram Story", tint = SpotifyColors.Text, modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = { onLike(track) }) {
                            Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = if (liked) SpotifyColors.Green else SpotifyColors.Text, modifier = Modifier.size(28.dp))
                        }
                    }

                    Column {
                        val dur = state.durationMs.coerceAtLeast(1L)
                        Slider(
                            value = (state.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { onSeek((it * dur).toLong()) },
                            colors = SliderDefaults.colors(
                                thumbColor = SpotifyColors.Green,
                                activeTrackColor = SpotifyColors.Green,
                                inactiveTrackColor = SpotifyColors.Text.copy(alpha = 0.22f),
                            ),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatTime(state.positionMs), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SpotifyColors.Muted)
                            Text(formatTime(state.durationMs), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SpotifyColors.Muted)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onShuffle) { Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (state.shuffle) SpotifyColors.Green else SpotifyColors.Text) }
                        IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Prev", tint = SpotifyColors.Text, modifier = Modifier.size(38.dp)) }
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .shadow(12.dp, CircleShape)
                                .clip(CircleShape)
                                .background(if (isDark) Color.White else Color(0xFF0F172A))
                                .clickable(onClick = onTogglePlay),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.isBuffering) CircularProgressIndicator(modifier = Modifier.size(26.dp), color = if (isDark) Color.Black else Color.White)
                            else Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play", tint = if (isDark) Color.Black else Color.White, modifier = Modifier.size(38.dp))
                        }
                        IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = SpotifyColors.Text, modifier = Modifier.size(38.dp)) }
                        IconButton(onClick = onRepeat) { Icon(if (state.repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, contentDescription = "Repeat", tint = if (state.repeat != RepeatMode.OFF) SpotifyColors.Green else SpotifyColors.Text) }
                    }

                    // Clean single-row icon bar (no 2-line wrapping)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        NpIconAction(Icons.Rounded.Radio, "Radio", state.settings.autoRadio, onToggleAutoRadio)
                        NpIconAction(
                            if (offline) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                            "Save",
                            offline,
                            { onDownload(track) },
                            loading = downloading,
                        )
                        NpIconAction(Icons.Rounded.Add, "Add", false, { onAddToPlaylist(track) })
                        NpIconAction(Icons.Rounded.MenuBook, "Lyrics", state.lyrics.found, { sheetTab = SheetTab.LYRICS })
                        NpIconAction(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", false, { sheetTab = SheetTab.QUEUE })
                    }

                    // Sleek Inline Synced Lyrics Card directly below player controls
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(SpotifyColors.current.accent.copy(alpha = if (isDark) 0.22f else 0.14f))
                            .border(1.dp, SpotifyColors.Text.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Lyrics", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = SpotifyColors.Text)
                            Text("Expand", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Green, modifier = Modifier.clickable { sheetTab = SheetTab.LYRICS })
                        }
                        when {
                            state.lyricsLoading -> Text("Loading lyrics...", color = SpotifyColors.Muted, fontSize = 13.sp)
                            !state.lyrics.found -> Text("Lyrics not available for this track", color = SpotifyColors.Muted, fontSize = 13.sp)
                            state.lyrics.synced.isNotEmpty() -> {
                                val start = (activeLyricIdx - 1).coerceAtLeast(0)
                                val slice = state.lyrics.synced.subList(start, (start + 5).coerceAtMost(state.lyrics.synced.size))
                                slice.forEachIndexed { offset, line ->
                                    val isCur = (start + offset) == activeLyricIdx
                                    Text(
                                        line.text,
                                        fontSize = if (isCur) 16.sp else 14.sp,
                                        fontWeight = if (isCur) FontWeight.Black else FontWeight.SemiBold,
                                        color = if (isCur) SpotifyColors.Text else SpotifyColors.Text.copy(alpha = 0.45f),
                                        modifier = Modifier.clickable { onSeek(line.timeMs) },
                                    )
                                }
                            }
                            else -> Text(state.lyrics.plain.lineSequence().take(5).joinToString("\n"), fontSize = 14.sp, color = SpotifyColors.Text, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Spotify-style Song Credits Card (dark glassmorphic, hides empty fields)
                    if (!track.isLiveRadio) {
                        val credits = state.songCredits
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(SpotifyColors.Elevated.copy(alpha = if (isDark) 0.72f else 0.90f))
                                .border(1.dp, SpotifyColors.Text.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
                                .clickable { showCreditsDialog = true }
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Credits", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = SpotifyColors.Text)
                                Text("Show all", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Green)
                            }
                            if (state.currentAudioQualityLabel.isNotBlank()) {
                                Text(
                                    state.currentAudioQualityLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SpotifyColors.GreenBright,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(SpotifyColors.Green.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            when {
                                state.creditsLoading -> Text("Loading credits...", fontSize = 12.5.sp, color = SpotifyColors.Muted)
                                credits != null && credits.hasAny() -> {
                                    if (credits.performedBy.isNotEmpty()) {
                                        CreditRow("Performed by", credits.performedBy.joinToString(", "))
                                    }
                                    if (credits.writtenBy.isNotEmpty()) {
                                        CreditRow("Written by", credits.writtenBy.joinToString(", "))
                                    }
                                    if (credits.producedBy.isNotEmpty()) {
                                        CreditRow("Produced by", credits.producedBy.joinToString(", "))
                                    }
                                    val sourceText = listOf(credits.album, credits.releaseDate.take(4), credits.label)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • ")
                                    if (sourceText.isNotBlank()) {
                                        CreditRow("Source / Label", sourceText)
                                    }
                                }
                                else -> {
                                    if (track.artist.isNotBlank() && !track.artist.equals("Unknown Artist", ignoreCase = true)) {
                                        CreditRow("Performed by", track.artist)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            SheetTab.LYRICS -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Lyrics", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.lyrics.synced.isNotEmpty()) {
                            TextButton(onClick = { lyricOffsetMs -= 500L }) { Text("-0.5s", fontSize = 11.5.sp, color = SpotifyColors.Muted) }
                            Text("${if (lyricOffsetMs > 0) "+" else ""}${String.format("%.1f", lyricOffsetMs / 1000.0)}s", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Green)
                            TextButton(onClick = { lyricOffsetMs += 500L }) { Text("+0.5s", fontSize = 11.5.sp, color = SpotifyColors.Muted) }
                        }
                        TextButton(onClick = { sheetTab = SheetTab.PLAYER }) { Text("Back", color = SpotifyColors.Green) }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(SpotifyColors.current.accent.copy(alpha = if (isDark) 0.22f else 0.14f))
                        .border(1.dp, SpotifyColors.Text.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                        .padding(18.dp),
                ) {
                    when {
                        state.lyricsLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SpotifyColors.Green) }
                        !state.lyrics.found -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Lyrics not available for this track", color = SpotifyColors.Muted) }
                        state.lyrics.synced.isNotEmpty() -> {
                            LazyColumn(state = lyricsListState, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                itemsIndexed(state.lyrics.synced) { idx, line ->
                                    Text(
                                        line.text,
                                        fontSize = if (idx == activeLyricIdx) 22.sp else 19.sp,
                                        fontWeight = if (idx == activeLyricIdx) FontWeight.Black else FontWeight.Bold,
                                        color = if (idx == activeLyricIdx) SpotifyColors.Text else SpotifyColors.Text.copy(alpha = 0.42f),
                                        modifier = Modifier.clickable { onSeek(line.timeMs) },
                                    )
                                }
                            }
                        }
                        else -> LazyColumn { item { Text(state.lyrics.plain, fontSize = 18.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, color = SpotifyColors.Text) } }
                    }
                }
            }
            SheetTab.QUEUE -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Queue (${state.queue.size})", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text)
                    Row {
                        TextButton(onClick = onRefreshRadio) { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = SpotifyColors.Green, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Radio", color = SpotifyColors.Green) }
                        TextButton(onClick = { sheetTab = SheetTab.PLAYER }) { Text("Back", color = SpotifyColors.Text) }
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(state.queue, key = { i, t -> "${t.id}_$i" }) { idx, item ->
                        SpotifyTrackRow(item, idx == state.queueIndex, state.liked.any { it.id == item.id }, state.offline.any { it.id == item.id } || state.cached.any { it.id == item.id }, false, { onPlayFromQueue(idx) })
                    }
                }
            }
        }
    }

    if (showCreditsDialog) {
        SongCreditsDialog(
            track = track,
            credits = state.songCredits,
            loading = state.creditsLoading,
            audioQuality = state.currentAudioQualityLabel,
            onDismiss = { showCreditsDialog = false },
            onOpenArtist = { artist ->
                showCreditsDialog = false
                onOpenArtist(artist)
            },
        )
    }
}

@Composable
private fun CreditRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SpotifyColors.Muted)
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Text, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SongCreditsDialog(
    track: Track,
    credits: SongCredits?,
    loading: Boolean,
    audioQuality: String,
    onDismiss: () -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    FrostedDialog(
        title = "Song Credits",
        onDismiss = onDismiss,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(track.title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = SpotifyColors.Text)
                if (loading) {
                    Text("Loading credits from YouTube Music & MusicBrainz...", fontSize = 12.5.sp, color = SpotifyColors.Muted)
                }
                val performed = credits?.performedBy.orEmpty().ifEmpty {
                    track.artist.takeIf { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) }?.let { listOf(it) }.orEmpty()
                }
                if (performed.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Performed by", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SpotifyColors.Muted)
                        Text(
                            performed.joinToString(", "),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = SpotifyColors.Green,
                            modifier = Modifier.clickable { onOpenArtist(performed.first()) },
                        )
                    }
                }
                if (!credits?.writtenBy.isNullOrEmpty()) {
                    CreditRow("Written by", credits!!.writtenBy.joinToString(", "))
                }
                if (!credits?.producedBy.isNullOrEmpty()) {
                    CreditRow("Produced by", credits!!.producedBy.joinToString(", "))
                }
                val sourceLines = listOfNotNull(
                    credits?.album?.takeIf { it.isNotBlank() }?.let { "Album: $it" },
                    credits?.releaseDate?.takeIf { it.isNotBlank() }?.let { "Released: $it" },
                    credits?.label?.takeIf { it.isNotBlank() },
                    credits?.source?.takeIf { it.isNotBlank() }?.let { "Source: $it" },
                )
                if (sourceLines.isNotEmpty()) {
                    CreditRow("Source / Label", sourceLines.joinToString("\n"))
                }
                if (audioQuality.isNotBlank()) {
                    CreditRow("Audio Output Quality", audioQuality)
                }
            }
        },
        actions = {
            TextButton(onClick = onDismiss) { Text("Close", color = SpotifyColors.Green, fontWeight = FontWeight.Bold) }
        },
    )
}

@Composable
private fun NpIconAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    loading: Boolean = false,
) {
    val tint = if (active) SpotifyColors.Green else SpotifyColors.Muted
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (loading) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = SpotifyColors.Green)
        else Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = tint, maxLines = 1)
    }
}

@Composable
private fun TextInputDialog(title: String, initial: String = "", placeholder: String, confirmText: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    FrostedDialog(
        title = title,
        onDismiss = onDismiss,
        content = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(placeholder, color = SpotifyColors.Muted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SpotifyColors.Green,
                    unfocusedBorderColor = SpotifyColors.Muted,
                    focusedTextColor = SpotifyColors.Text,
                    unfocusedTextColor = SpotifyColors.Text,
                ),
            )
        },
        actions = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SpotifyColors.Muted) }
            Button(
                onClick = { if (text.isNotBlank()) onConfirm(text) },
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green),
            ) {
                Text(confirmText, color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun ImportPlaylistDialog(
    importing: Boolean,
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
) {
    var url by remember { mutableStateOf("") }
    FrostedDialog(
        title = "Import Playlist",
        onDismiss = onDismiss,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Paste a public Spotify playlist link.", color = SpotifyColors.Muted, fontSize = 13.sp)
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    placeholder = { Text("https://open.spotify.com/playlist/…", color = SpotifyColors.Muted) },
                    singleLine = true,
                    enabled = !importing,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpotifyColors.Green,
                        unfocusedBorderColor = SpotifyColors.Muted,
                        focusedTextColor = SpotifyColors.Text,
                        unfocusedTextColor = SpotifyColors.Text,
                    ),
                )
                if (importing) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = SpotifyColors.Green)
                        Text("Reading playlist and track details…", color = SpotifyColors.Muted, fontSize = 13.sp)
                    }
                }
            }
        },
        actions = {
            TextButton(onClick = onDismiss, enabled = !importing) { Text("Close", color = SpotifyColors.Muted) }
            Button(
                onClick = { onImport(url.trim()) },
                enabled = url.isNotBlank() && !importing,
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green),
            ) {
                Text(if (importing) "Importing…" else "Import", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun AddToPlaylistDialog(playlists: List<Playlist>, onDismiss: () -> Unit, onCreateNew: () -> Unit, onPick: (String) -> Unit) {
    FrostedDialog(
        title = "Add to playlist",
        onDismiss = onDismiss,
        content = {
            Column(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onCreateNew) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = SpotifyColors.Green)
                    Spacer(Modifier.width(6.dp))
                    Text("New playlist", color = SpotifyColors.Green, fontWeight = FontWeight.Bold)
                }
                if (playlists.isEmpty()) Text("No playlists yet.", color = SpotifyColors.Muted, fontSize = 13.sp)
                else playlists.forEach { pl ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(SpotifyColors.ElevatedSoft)
                            .clickable { onPick(pl.id) }.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(pl.name, color = SpotifyColors.Text, fontWeight = FontWeight.Medium)
                        Text(pl.tracks.size.toString(), color = SpotifyColors.Muted, fontSize = 12.sp)
                    }
                }
            }
        },
        actions = { TextButton(onClick = onDismiss) { Text("Close", color = SpotifyColors.Muted) } },
    )
}

@Composable
private fun AddSongsDialog(
    playlistName: String,
    query: String,
    suggestions: List<Track>,
    loading: Boolean,
    isOnline: Boolean,
    onQueryChange: (String) -> Unit,
    onAdd: (Track) -> Unit,
    onDismiss: () -> Unit,
) {
    FrostedDialog(
        title = "Add songs",
        onDismiss = onDismiss,
        content = {
            Column(
                modifier = Modifier.heightIn(max = 470.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Add tracks to $playlistName. Suggestions update as you type.", color = SpotifyColors.Muted, fontSize = 13.sp)
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Type a song or artist…", color = SpotifyColors.Muted) },
                    singleLine = true,
                    trailingIcon = {
                        if (loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SpotifyColors.Green)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpotifyColors.Green,
                        unfocusedBorderColor = SpotifyColors.Muted,
                        focusedTextColor = SpotifyColors.Text,
                        unfocusedTextColor = SpotifyColors.Text,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (suggestions.isEmpty() && !loading) {
                    val emptyMessage = when {
                        query.isBlank() -> "Play or like a few songs to get personal suggestions, or start typing."
                        !isOnline -> "No matching local songs. Connect to the internet for more suggestions."
                        query.trim().length < 2 -> "Type at least two characters to get suggestions."
                        else -> "No song suggestions found."
                    }
                    Text(emptyMessage, color = SpotifyColors.Muted, fontSize = 13.sp)
                }
                LazyColumn(
                    modifier = Modifier.heightIn(min = 80.dp, max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(suggestions, key = { it.id }) { track ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(SpotifyColors.ElevatedSoft).padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsyncImage(
                                model = track.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(6.dp)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, color = SpotifyColors.Text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, color = SpotifyColors.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onAdd(track) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add ${track.title}", tint = SpotifyColors.Green)
                            }
                        }
                    }
                }
            }
        },
        actions = {
            TextButton(onClick = onDismiss) { Text("Done", color = SpotifyColors.Green) }
        },
    )
}

@Composable
private fun SleepTimerDialog(onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val options = listOf(0, 10, 15, 30, 45, 60)
    FrostedDialog(
        title = "Sleep timer",
        onDismiss = onDismiss,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { mins ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(SpotifyColors.ElevatedSoft)
                            .clickable { onPick(mins) }.padding(12.dp),
                    ) {
                        Text(if (mins == 0) "Turn off timer" else "$mins minutes", color = SpotifyColors.Text)
                    }
                }
            }
        },
        actions = { TextButton(onClick = onDismiss) { Text("Close", color = SpotifyColors.Muted) } },
    )
}

@Composable
private fun FrostedDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                    .liquidGlass(RoundedCornerShape(24.dp), strong = true)
                    .clickable(onClick = {})
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(title, color = SpotifyColors.Text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                content()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    return "${totalSec / 60L}:${(totalSec % 60L).toString().padStart(2, '0')}"
}

private fun shareNowPlayingStory(
    context: android.content.Context,
    track: Track,
    lyricLine: String,
) {
    val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
    try {
        val canvas = AndroidCanvas(bitmap)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 1080f, 1920f,
                intArrayOf(SpotifyColors.current.accent.toArgb(), SpotifyColors.current.accentDeep.toArgb(), 0xFF0A080C.toInt()),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, 1080f, 1920f, bgPaint)

        fun tp(size: Float, bold: Boolean = false, alpha: Int = 255) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(alpha, 255, 255, 255)
            textSize = size
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

        // Translucent card container centered for Instagram Story safe zone
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(58, 0, 0, 0)
        }
        canvas.drawRoundRect(88f, 460f, 992f, 1460f, 48f, 48f, cardPaint)

        canvas.drawText("NOW PLAYING", 148f, 560f, tp(30f, true, 190))
        canvas.drawText(track.title.take(30), 148f, 700f, tp(58f, true))
        canvas.drawText(track.artist.take(40), 148f, 770f, tp(38f, false, 210))

        if (lyricLine.isNotBlank()) {
            val words = lyricLine.split(" ")
            val lines = mutableListOf<String>()
            var cur = ""
            for (w in words) {
                val cand = if (cur.isEmpty()) w else "$cur $w"
                if (cand.length > 26 && cur.isNotEmpty()) {
                    lines.add(cur)
                    cur = w
                } else {
                    cur = cand
                }
            }
            if (cur.isNotEmpty()) lines.add(cur)
            lines.take(4).forEachIndexed { idx, ln ->
                canvas.drawText(ln, 148f, 960f + idx * 78f, tp(52f, true))
            }
        }
        canvas.drawText("Listening on Fahmusic", 148f, 1380f, tp(30f, true, 200))

        val exportDir = File(context.cacheDir, "story_share").apply { mkdirs() }
        val image = File(exportDir, "fahmusic_story.png")
        FileOutputStream(image).use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) error("Could not create Story card.")
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", image)
        val igIntent = Intent("com.instagram.share.ADD_TO_STORY").apply {
            setDataAndType(uri, "image/png")
            setPackage("com.instagram.android")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra("top_background_color", String.format("#%06X", 0xFFFFFF and SpotifyColors.current.accent.toArgb()))
            putExtra("bottom_background_color", "#0A080C")
        }
        val launchedIg = runCatching {
            context.startActivity(igIntent)
            true
        }.getOrDefault(false)
        if (!launchedIg) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "${track.title} — ${track.artist}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Share Song Story"))
        }
    } catch (error: Exception) {
        Toast.makeText(context, "Could not share: ${error.message ?: "Error"}", Toast.LENGTH_LONG).show()
    } finally {
        bitmap.recycle()
    }
}

private fun shareWrappedPoster(
    context: android.content.Context,
    totalMinutes: Long,
    artists: List<Pair<String, Int>>,
    songs: List<Track>,
) {
    val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
    try {
        val canvas = AndroidCanvas(bitmap)
        val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                1080f,
                1920f,
                intArrayOf(SpotifyColors.current.accent.toArgb(), SpotifyColors.current.accentDeep.toArgb(), 0xFF100A12.toInt()),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, 1080f, 1920f, backgroundPaint)

        fun textPaint(size: Float, bold: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = size
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

        canvas.drawText("FAHMUSIC WRAPPED", 86f, 150f, textPaint(34f, true))
        canvas.drawText("Your year in sound", 86f, 218f, textPaint(28f))
        canvas.drawText("$totalMinutes", 86f, 450f, textPaint(138f, true))
        canvas.drawText("MINUTES LISTENED", 92f, 510f, textPaint(28f, true))

        canvas.drawText("TOP ARTISTS", 86f, 650f, textPaint(30f, true))
        artists.take(5).forEachIndexed { index, (artist, count) ->
            val label = "${index + 1}. ${artist.take(34)}"
            canvas.drawText(label, 90f, 720f + index * 64f, textPaint(32f, true))
            canvas.drawText("$count ${pluralWord(count, "play", "plays")}", 780f, 720f + index * 64f, textPaint(24f))
        }

        canvas.drawText("TOP SONGS", 86f, 1160f, textPaint(30f, true))
        songs.take(5).forEachIndexed { index, song ->
            canvas.drawText("${index + 1}. ${song.title.take(32)}", 90f, 1230f + index * 66f, textPaint(30f, true))
            canvas.drawText(song.artist.take(36), 130f, 1262f + index * 66f, textPaint(20f))
        }
        canvas.drawText("Made with Fahmusic", 86f, 1810f, textPaint(25f))

        val exportDir = File(context.cacheDir, "wrapped_share").apply { mkdirs() }
        val image = File(exportDir, "fahmusic_wrapped.png")
        FileOutputStream(image).use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) error("Could not encode Wrapped image.")
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", image)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share your Fahmusic Wrapped"))
    } catch (error: Exception) {
        Toast.makeText(context, "Could not share Wrapped: ${error.message ?: "Unknown error"}", Toast.LENGTH_LONG).show()
    } finally {
        bitmap.recycle()
    }
}
