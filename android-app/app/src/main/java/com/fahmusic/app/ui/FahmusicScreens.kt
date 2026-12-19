package com.fahmusic.app.ui

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fahmusic.app.R
import com.fahmusic.app.data.AppTab
import com.fahmusic.app.data.AppTheme
import com.fahmusic.app.data.HomeFilter
import com.fahmusic.app.data.LibraryFilter
import com.fahmusic.app.data.OverlayPage
import com.fahmusic.app.data.Playlist
import com.fahmusic.app.data.PlaylistKind
import com.fahmusic.app.data.RadioStation
import com.fahmusic.app.data.RepeatMode
import com.fahmusic.app.data.SheetTab
import com.fahmusic.app.data.Track

@Composable
fun FahmusicRoot(vm: MainViewModel) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var createDialogKind by remember { mutableStateOf<PlaylistKind?>(null) }
    var trackForPlaylist by remember { mutableStateOf<Track?>(null) }
    var playlistToRename by remember { mutableStateOf<Playlist?>(null) }
    var showSleepDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearMessage()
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
                .statusBarsPadding(),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                when {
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
                        onBack = { vm.openOverlay(OverlayPage.NONE) },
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
                        onToggleAutoRadio = { checked -> vm.updateSettings { it.copy(autoRadio = checked) } },
                        onTogglePublicMusic = { checked -> vm.updateSettings { it.copy(saveToPublicMusic = checked) } },
                        onClearHistory = { vm.clearHistory() },
                        onClearOffline = { vm.clearAllOffline() },
                        onOpenSleep = { showSleepDialog = true },
                    )
                    state.activeTab == AppTab.HOME -> HomeScreen(
                        state = state,
                        stations = vm.repo.radioStations,
                        onOpenProfile = { vm.setProfileDrawer(true) },
                        onFilter = { vm.setHomeFilter(it) },
                        onPlayList = { list, idx -> vm.playFromList(list, idx) },
                        onPlayRadio = { vm.playRadioStation(it) },
                        onOpenLibraryFilter = { vm.openLibraryFilter(it) },
                        onOpenHistory = { vm.openOverlay(OverlayPage.HISTORY) },
                        onOpenPlaylist = { vm.openPlaylist(it.id) },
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
                onStats = { vm.openOverlay(OverlayPage.STATS) },
                onRecents = { vm.openOverlay(OverlayPage.HISTORY) },
                onUpdates = { vm.openOverlay(OverlayPage.UPDATES) },
                onSettings = { vm.openOverlay(OverlayPage.SETTINGS) },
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
            )
        }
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
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.Black)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
    )
}

@Composable
private fun SpotifyChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .let {
                if (selected) {
                    it.clip(shape).background(SpotifyColors.BrandBrush)
                } else {
                    it.liquidGlass(shape)
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun HomeScreen(
    state: UiState,
    stations: List<RadioStation>,
    onOpenProfile: () -> Unit,
    onFilter: (HomeFilter) -> Unit,
    onPlayList: (List<Track>, Int) -> Unit,
    onPlayRadio: (RadioStation) -> Unit,
    onOpenLibraryFilter: (LibraryFilter) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onRetry: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Top Header: Profile Avatar + All / Music / Radio / Audiobooks / Wrapped
        item {
            LazyRow(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { UserAvatar(34.dp, onClick = onOpenProfile) }
                items(HomeFilter.entries) { f ->
                    SpotifyChip(f.label, state.homeFilter == f) { onFilter(f) }
                }
            }
        }

        when (state.homeFilter) {
            HomeFilter.AUDIOBOOKS -> {
                item {
                    Text("Audiobooks", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
                            offline = state.offline.any { it.id == track.id },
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
                    )
                }
            }
            else -> {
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

                if (state.homeFilter == HomeFilter.ALL || state.homeFilter == HomeFilter.RADIO) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Live Radio", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(stations) { station -> SpotifyRadioCard(station) { onPlayRadio(station) } }
                            }
                        }
                    }
                }

                if (state.homeFilter == HomeFilter.ALL || state.homeFilter == HomeFilter.MUSIC) {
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
                        else -> items(state.homeSections) { section ->
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(section.title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    itemsIndexed(section.tracks) { idx, track ->
                                        SpotifySquareCard(track) { onPlayList(section.tracks, idx) }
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
) {
    val totalMin = state.recent.sumOf { if (it.durationSec > 0) it.durationSec else 180L } / 60L
    val topArtists = state.recent.groupingBy { it.artist }.eachCount().entries.sortedByDescending { it.value }.take(5)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SpotifyColors.BrandBrush)
                .padding(20.dp),
        ) {
            Text("FAHMUSIC WRAPPED", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(4.dp))
            Text("Your Listening Story", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("${state.recent.size} songs played • ~$totalMin min listened", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }
        StatsGrid(state, totalMin)
        if (topArtists.isNotEmpty()) {
            Text("Top Artists", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            topArtists.forEachIndexed { idx, (artist, count) ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF1F1F1F)).padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("#${idx + 1}  $artist", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("$count plays", color = SpotifyColors.Muted, fontSize = 12.sp)
                }
            }
        }
        if (state.recent.isNotEmpty()) {
            Text("Top Songs", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            state.recent.take(5).forEachIndexed { idx, track ->
                SpotifyTrackRow(
                    track = track,
                    playing = state.currentTrack?.id == track.id,
                    liked = state.liked.any { it.id == track.id },
                    offline = state.offline.any { it.id == track.id },
                    downloading = state.downloadingIds.contains(track.id),
                    onPlay = { onPlayList(state.recent.take(5), idx) },
                    onLike = { onLike(track) },
                    onDownload = { onDownload(track) },
                    onAdd = { onAddToPlaylist(track) },
                )
            }
        }
    }
}

@Composable
private fun StatsGrid(state: UiState, totalMin: Long) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(totalMin.toString(), "Minutes listened", Modifier.weight(1f))
            StatCard(state.recent.size.toString(), "Songs played", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(state.liked.size.toString(), "Liked songs", Modifier.weight(1f))
            StatCard(state.offline.size.toString(), "Downloads", Modifier.weight(1f))
        }
    }
}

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
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp))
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
private fun SpotifySquareCard(track: Track, onClick: () -> Unit) {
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
        Text(track.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 2, lineHeight = 16.sp, overflow = TextOverflow.Ellipsis)
        Text(track.artist, fontSize = 12.sp, color = SpotifyColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            Text("Search", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
                item { Text("Browse all", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                items(categories.chunked(2)) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { (title, colorHex) ->
                            Box(modifier = Modifier.weight(1f).height(94.dp).clip(RoundedCornerShape(8.dp)).background(Color(colorHex)).clickable { onSearch(title) }.padding(12.dp)) {
                                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Box(modifier = Modifier.size(56.dp).align(Alignment.BottomEnd).rotate(22f).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.25f)))
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            state.searchResults.isEmpty() -> Box(modifier = Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { Text("No results found.", color = SpotifyColors.Muted) }
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(state.searchResults, key = { _, t -> t.id }) { idx, track ->
                    SpotifyTrackRow(track, state.currentTrack?.id == track.id, state.liked.any { it.id == track.id }, state.offline.any { it.id == track.id }, state.downloadingIds.contains(track.id), { onPlayList(state.searchResults, idx) }, { onLike(track) }, { onDownload(track) }, { onAddToPlaylist(track) })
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
            Text("Downloads", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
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
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Text("Recents", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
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
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                IconButton(onClick = { onOpenPlaylist(null) }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White) }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onRenamePlaylist(openedPlaylist) }) { Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = SpotifyColors.Muted) }
                IconButton(onClick = { onDeletePlaylist(openedPlaylist.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = SpotifyColors.Muted) }
            }
            Box(modifier = Modifier.size(180.dp).align(Alignment.CenterHorizontally).clip(RoundedCornerShape(6.dp)).background(SpotifyColors.Elevated)) {
                AsyncImage(model = openedPlaylist.tracks.firstOrNull()?.thumbnailUrl, contentDescription = openedPlaylist.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.height(14.dp))
            Text(openedPlaylist.name, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
            val meta = buildString {
                append("${openedPlaylist.kind.label} • ${openedPlaylist.tracks.size} songs")
                if (openedPlaylist.inviteCode.isNotEmpty()) append(" • ${openedPlaylist.inviteCode}")
            }
            Text(meta, fontSize = 13.sp, color = SpotifyColors.Muted)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { onPlayShuffle(openedPlaylist.tracks) }) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (state.shuffle) SpotifyColors.Green else SpotifyColors.Muted, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier.size(52.dp).clip(CircleShape).background(SpotifyColors.Green).clickable { if (openedPlaylist.tracks.isNotEmpty()) onPlayList(openedPlaylist.tracks, 0) },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.Black, modifier = Modifier.size(30.dp)) }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(openedPlaylist.tracks, key = { _, t -> t.id }) { idx, track ->
                    SpotifyTrackRow(track, state.currentTrack?.id == track.id, state.liked.any { it.id == track.id }, state.offline.any { it.id == track.id }, state.downloadingIds.contains(track.id), { onPlayList(openedPlaylist.tracks, idx) }, { onLike(track) }, { onDownload(track) }, onRemove = { onRemoveFromPlaylist(openedPlaylist.id, track.id) })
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
            Text("Your Library", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
            IconButton(onClick = onCreateClick) { Icon(Icons.Rounded.Add, contentDescription = "Create", tint = Color.White, modifier = Modifier.size(28.dp)) }
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LibraryFilter.entries) { filter -> SpotifyChip(filter.label, state.libraryFilter == filter) { onFilter(filter) } }
        }
        Spacer(Modifier.height(14.dp))
        when (state.libraryFilter) {
            LibraryFilter.PLAYLISTS -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { LibraryPinRow("Liked Songs", "Playlist • ${state.liked.size} songs", SpotifyColors.current.tile1, Icons.Rounded.Favorite) { onFilter(LibraryFilter.LIKED) } }
                item { LibraryPinRow("Downloads", "Offline • ${state.offline.size} songs", SpotifyColors.current.tile2, Icons.Rounded.DownloadDone) { onFilter(LibraryFilter.OFFLINE) } }
                items(state.playlists, key = { it.id }) { pl ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { onOpenPlaylist(pl.id) }, verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(model = pl.tracks.firstOrNull()?.thumbnailUrl, contentDescription = pl.name, contentScale = ContentScale.Crop, modifier = Modifier.size(62.dp).clip(RoundedCornerShape(4.dp)).background(SpotifyColors.Elevated))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(pl.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Text("${pl.kind.label} • ${pl.tracks.size} songs", fontSize = 13.sp, color = SpotifyColors.Muted)
                        }
                    }
                }
            }
            LibraryFilter.LIKED -> TrackListSection(state.liked, state, "Songs you like will appear here.", onPlayList, onLike, onDownload, onAdd = onAddToPlaylist)
            LibraryFilter.OFFLINE -> TrackListSection(state.offline, state, "Downloaded songs appear here.", onPlayList, onLike, null, onRemove = onRemoveOffline, onAdd = onAddToPlaylist)
        }
    }
}

@Composable
private fun StatsScreen(state: UiState, onBack: () -> Unit) {
    val totalMin = state.recent.sumOf { if (it.durationSec > 0) it.durationSec else 180L } / 60L
    val topArtists = state.recent.groupingBy { it.artist }.eachCount().entries.sortedByDescending { it.value }.take(5)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White) }
                Text("Listening stats", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        item { StatsGrid(state, totalMin) }
        item { Text("Top Artists", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        itemsIndexed(topArtists) { idx, (artist, count) ->
            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF1F1F1F)).padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${idx + 1}. $artist", color = Color.White, fontWeight = FontWeight.Medium)
                Text("$count plays", color = SpotifyColors.Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun UpdatesScreen(onBack: () -> Unit) {
    val notes = listOf(
        Triple("NEW", "Fahmusic v1.0 is live", "Free ad-less YouTube streaming, Live Radio, Audiobooks, Wrapped, Collaborative Playlists, Blend, lyrics & offline downloads."),
        Triple("AUDIOBOOKS", "Audiobooks tab added", "Open Home → Audiobooks for Bangla & English audio stories."),
        Triple("WRAPPED", "Your Wrapped is ready", "See your top tracks, top artists and total minutes inside Home → Wrapped."),
    )
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White) }
                Text("Your updates", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        items(notes) { (tag, title, body) ->
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF1F1F1F)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tag, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black, modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(SpotifyColors.Green).padding(horizontal = 7.dp, vertical = 2.dp))
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(body, fontSize = 13.sp, color = SpotifyColors.Muted)
            }
        }
    }
}

@Composable
private fun MessagesScreen(state: UiState, onBack: () -> Unit, onSend: (String) -> Unit) {
    var draft by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Text("Messages", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft, onValueChange = { draft = it }, singleLine = true,
                placeholder = { Text("Write a note or invite code...", color = SpotifyColors.Muted) },
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SpotifyColors.Green, unfocusedBorderColor = SpotifyColors.Border, focusedTextColor = Color.White, unfocusedTextColor = Color.White),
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
                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF1F1F1F)).padding(14.dp)) {
                    Text(m.from, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SpotifyColors.Green)
                    Spacer(Modifier.height(3.dp))
                    Text(m.text, fontSize = 14.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ProfileDrawerOverlay(
    onDismiss: () -> Unit,
    onStats: () -> Unit,
    onRecents: () -> Unit,
    onUpdates: () -> Unit,
    onSettings: () -> Unit,
    onInvite: () -> Unit,
    onMessages: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)).clickable(onClick = onDismiss)) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(296.dp)
                .padding(8.dp)
                .liquidGlass(RoundedCornerShape(28.dp), strong = true)
                .clickable(enabled = false) {}
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                UserAvatar(48.dp)
                Column {
                    Text("Fahmusic User", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Free • No Ads", fontSize = 12.sp, color = SpotifyColors.Muted)
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFF2E2E2E))
            Spacer(Modifier.height(8.dp))
            listOf(
                "Listening stats" to onStats,
                "Recents" to onRecents,
                "Your updates" to onUpdates,
                "Settings and privacy" to onSettings,
                "Invite friend" to onInvite,
                "Messages" to onMessages,
            ).forEach { (label, action) ->
                Text(
                    label, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = Color.White,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable(onClick = action).padding(vertical = 12.dp, horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun CreateSheetOverlay(
    onDismiss: () -> Unit,
    onPick: (PlaylistKind) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)).clickable(onClick = onDismiss)) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(10.dp)
                .liquidGlass(RoundedCornerShape(28.dp), strong = true)
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CreateOptionRow(Icons.Rounded.MusicNote, "Playlist", "Build a playlist with songs") { onPick(PlaylistKind.PLAYLIST) }
            CreateOptionRow(Icons.Rounded.GroupAdd, "Collaborative Playlist", "Share a code & build with friends") { onPick(PlaylistKind.COLLAB) }
            CreateOptionRow(Icons.Rounded.AutoAwesome, "Blend", "Mix your music taste with a friend") { onPick(PlaylistKind.BLEND) }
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
        Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF2F2F2F)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White)
        }
        Column {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
        Column {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(subtitle, fontSize = 13.sp, color = SpotifyColors.Muted)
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
                offline = state.offline.any { it.id == track.id },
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
            Text(track.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = if (playing) SpotifyColors.Green else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = buildString { append(track.artist); if (offline) append(" • Offline"); if (track.durationSec > 0) append(" • ${formatTime(track.durationSec * 1000L)}") }
            Text(sub, fontSize = 13.sp, color = SpotifyColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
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
    onToggleAutoRadio: (Boolean) -> Unit,
    onTogglePublicMusic: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onClearOffline: () -> Unit,
    onOpenSleep: () -> Unit,
) {
    val totalMb = state.offline.sumOf { it.sizeBytes } / (1024.0 * 1024.0)
    val activeTheme = state.settings.resolvedTheme()
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White) }
                Text("Settings and privacy", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Theme", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Choose your Liquid Glass appearance", fontSize = 12.5.sp, color = SpotifyColors.Muted)
                AppTheme.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { theme ->
                            val selected = theme == activeTheme
                            val p = paletteFor(theme)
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
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.Black),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(p.brandBrush),
                                    )
                                }
                                Text(
                                    if (theme == AppTheme.CORAL_SUNSET) "${theme.label} (Default)" else theme.label,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    theme.desc,
                                    fontSize = 11.sp,
                                    color = SpotifyColors.Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Playback", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                SettingToggleRow("Autoplay (Song Radio)", "Keep playing similar songs when queue ends", state.settings.autoRadio, onToggleAutoRadio)
                SettingToggleRow("Save copy to Music folder", "Also save downloads in Music/Fahmusic", state.settings.saveToPublicMusic, onTogglePublicMusic)
                Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSleep).padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column { Text("Sleep Timer", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White); Text(if (state.sleepEndsAtMs > 0L) "Active" else "Off", fontSize = 13.sp, color = SpotifyColors.Muted) }
                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = SpotifyColors.Muted)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Privacy & Storage", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Playlists: ${state.playlists.size} • Liked: ${state.liked.size} • Downloads: ${state.offline.size} (${String.format("%.1f", totalMb)} MB)", fontSize = 13.sp, color = SpotifyColors.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = onClearHistory) { Text("Clear history", color = Color.White) }
                    TextButton(onClick = onClearOffline) { Text("Clear downloads", color = SpotifyColors.Danger) }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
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
                Image(painter = painterResource(id = SpotifyColors.current.logoRes), contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, fontSize = 12.sp, color = SpotifyColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!track.isLiveRadio) {
                IconButton(onClick = onLike, modifier = Modifier.size(34.dp)) {
                    Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = if (liked) SpotifyColors.Green else Color.White, modifier = Modifier.size(21.dp))
                }
            }
            IconButton(onClick = onTogglePlay, modifier = Modifier.size(36.dp)) {
                if (isBuffering) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 5.dp).height(2.5.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.2f))) {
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
                Icon(icon, contentDescription = tab.label, tint = if (selected) Color.White else SpotifyColors.Muted, modifier = Modifier.size(21.dp))
                Spacer(Modifier.height(1.dp))
                Text(tab.label, fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) Color.White else SpotifyColors.Muted, maxLines = 1)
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
) {
    val track = state.currentTrack ?: return
    var sheetTab by remember { mutableStateOf(SheetTab.PLAYER) }
    val liked = state.liked.any { it.id == track.id }
    val offline = state.offline.any { it.id == track.id }
    val downloading = state.downloadingIds.contains(track.id)

    Column(
        modifier = Modifier.fillMaxSize().background(SpotifyColors.AuroraBgBrush).statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(30.dp)) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("PLAYING FROM", fontSize = 10.sp, letterSpacing = 1.sp, color = Color.White.copy(alpha = 0.75f))
                Text(if (track.isLiveRadio) "Live Radio" else "Fahmusic", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            IconButton(onClick = onSleep) { Icon(Icons.Rounded.Bedtime, contentDescription = "Sleep", tint = if (state.sleepEndsAtMs > 0L) SpotifyColors.Green else Color.White) }
        }
        Spacer(Modifier.height(10.dp))
        when (sheetTab) {
            SheetTab.PLAYER -> {
                Spacer(Modifier.weight(0.5f))
                if (track.thumbnailUrl.isNotBlank()) {
                    AsyncImage(model = track.thumbnailUrl, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(SpotifyColors.Elevated))
                } else {
                    Image(painter = painterResource(id = SpotifyColors.current.logoRes), contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(22.dp)).background(Color.Black))
                }
                Spacer(Modifier.weight(0.5f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, fontSize = 15.sp, color = SpotifyColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!track.isLiveRadio) IconButton(onClick = { onLike(track) }) { Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = if (liked) SpotifyColors.Green else Color.White, modifier = Modifier.size(28.dp)) }
                }
                Spacer(Modifier.height(8.dp))
                val dur = state.durationMs.coerceAtLeast(1L)
                Slider(value = if (track.isLiveRadio) 1f else (state.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f), onValueChange = { if (!track.isLiveRadio) onSeek((it * dur).toLong()) }, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = 0.25f)))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (track.isLiveRadio) "LIVE" else formatTime(state.positionMs), fontSize = 12.sp, color = SpotifyColors.Muted)
                    Text(if (track.isLiveRadio) "" else formatTime(state.durationMs), fontSize = 12.sp, color = SpotifyColors.Muted)
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onShuffle) { Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (state.shuffle) SpotifyColors.Green else Color.White) }
                    IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Prev", tint = Color.White, modifier = Modifier.size(38.dp)) }
                    Box(modifier = Modifier.size(66.dp).clip(CircleShape).background(Color.White).clickable(onClick = onTogglePlay), contentAlignment = Alignment.Center) {
                        if (state.isBuffering) CircularProgressIndicator(modifier = Modifier.size(26.dp), color = Color.Black)
                        else Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.Black, modifier = Modifier.size(38.dp))
                    }
                    IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(38.dp)) }
                    IconButton(onClick = onRepeat) { Icon(if (state.repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, contentDescription = "Repeat", tint = if (state.repeat != RepeatMode.OFF) SpotifyColors.Green else Color.White) }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleAutoRadio) { Icon(Icons.Rounded.Radio, contentDescription = "Radio", tint = if (state.settings.autoRadio) SpotifyColors.Green else SpotifyColors.Muted) }
                    if (!track.isLiveRadio) {
                        IconButton(onClick = { onDownload(track) }) {
                            if (downloading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SpotifyColors.Green)
                            else Icon(if (offline) Icons.Rounded.DownloadDone else Icons.Rounded.Download, contentDescription = "Download", tint = if (offline) SpotifyColors.Green else Color.White)
                        }
                        IconButton(onClick = { onAddToPlaylist(track) }) { Icon(Icons.Rounded.Add, contentDescription = "Add", tint = Color.White) }
                    }
                    TextButton(onClick = { sheetTab = SheetTab.LYRICS }) { Text("LYRICS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                    IconButton(onClick = { sheetTab = SheetTab.QUEUE }) { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue", tint = Color.White) }
                }
            }
            SheetTab.LYRICS -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Lyrics", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    TextButton(onClick = { sheetTab = SheetTab.PLAYER }) { Text("Back", color = SpotifyColors.Green) }
                }
                Box(modifier = Modifier.fillMaxSize().liquidGlass(RoundedCornerShape(22.dp)).padding(16.dp)) {
                    when {
                        state.lyricsLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SpotifyColors.Green) }
                        !state.lyrics.found -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No lyrics found.", color = SpotifyColors.Muted) }
                        state.lyrics.synced.isNotEmpty() -> {
                            val activeIdx = state.lyrics.synced.indexOfLast { state.positionMs >= it.timeMs }
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                itemsIndexed(state.lyrics.synced) { idx, line ->
                                    Text(line.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = if (idx == activeIdx) Color.White else Color.White.copy(alpha = 0.45f), modifier = Modifier.clickable { onSeek(line.timeMs) })
                                }
                            }
                        }
                        else -> LazyColumn { item { Text(state.lyrics.plain, fontSize = 18.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, color = Color.White) } }
                    }
                }
            }
            SheetTab.QUEUE -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Queue (${state.queue.size})", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Row {
                        TextButton(onClick = onRefreshRadio) { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = SpotifyColors.Green, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Radio", color = SpotifyColors.Green) }
                        TextButton(onClick = { sheetTab = SheetTab.PLAYER }) { Text("Back", color = Color.White) }
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(state.queue, key = { i, t -> "${t.id}_$i" }) { idx, item ->
                        SpotifyTrackRow(item, idx == state.queueIndex, state.liked.any { it.id == item.id }, state.offline.any { it.id == item.id }, false, { onPlayFromQueue(idx) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TextInputDialog(title: String, initial: String = "", placeholder: String, confirmText: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = SpotifyColors.Elevated,
        title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }, placeholder = { Text(placeholder, color = SpotifyColors.Muted) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SpotifyColors.Green, unfocusedBorderColor = SpotifyColors.Muted, focusedTextColor = Color.White, unfocusedTextColor = Color.White)) },
        confirmButton = { Button(onClick = { if (text.isNotBlank()) onConfirm(text) }, colors = ButtonDefaults.buttonColors(containerColor = SpotifyColors.Green)) { Text(confirmText, color = Color.Black, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SpotifyColors.Muted) } },
    )
}

@Composable
private fun AddToPlaylistDialog(playlists: List<Playlist>, onDismiss: () -> Unit, onCreateNew: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = SpotifyColors.Elevated,
        title = { Text("Add to playlist", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onCreateNew) { Icon(Icons.Rounded.Add, contentDescription = null, tint = SpotifyColors.Green); Spacer(Modifier.width(6.dp)); Text("New playlist", color = SpotifyColors.Green, fontWeight = FontWeight.Bold) }
                if (playlists.isEmpty()) Text("No playlists yet.", color = SpotifyColors.Muted, fontSize = 13.sp)
                else playlists.forEach { pl ->
                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFF181818)).clickable { onPick(pl.id) }.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(pl.name, color = Color.White, fontWeight = FontWeight.Medium)
                        Text("${pl.tracks.size}", color = SpotifyColors.Muted, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = SpotifyColors.Muted) } },
    )
}

@Composable
private fun SleepTimerDialog(onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val options = listOf(0, 10, 15, 30, 45, 60)
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = SpotifyColors.Elevated,
        title = { Text("Sleep timer", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { mins ->
                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFF181818)).clickable { onPick(mins) }.padding(12.dp)) {
                        Text(if (mins == 0) "Turn off timer" else "$mins minutes", color = Color.White)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = SpotifyColors.Muted) } },
    )
}

private fun formatTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    return "${totalSec / 60L}:${(totalSec % 60L).toString().padStart(2, '0')}"
}
