package com.example.musicclient.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.musicclient.data.AppPreferences
import com.example.musicclient.data.InnerTubeClient
import com.example.musicclient.model.AppearanceState
import com.example.musicclient.model.LyricLine
import com.example.musicclient.model.NavTab
import com.example.musicclient.model.Track
import com.example.musicclient.model.accentSwatches
import com.example.musicclient.model.fallbackTracks
import com.example.musicclient.player.PlayerController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val moods = listOf("All", "Liked", "Focus", "Chill", "Late Night", "Workout")

@Composable
fun MusicClientApp(
    prefs: AppPreferences,
    innerTube: InnerTubeClient,
    player: PlayerController
) {
    val scope = rememberCoroutineScope()
    val appearance by prefs.appearanceFlow.collectAsState(initial = AppearanceState())
    val likedTracks by prefs.likedTracksFlow.collectAsState(initial = emptyList())

    val currentTrackState by player.currentTrack.collectAsState()
    val isPlaying by player.isPlaying.collectAsState()
    val isBuffering by player.isBuffering.collectAsState()
    val positionMs by player.positionMs.collectAsState()
    val durationMs by player.durationMs.collectAsState()
    val streamQuality by player.streamQuality.collectAsState()
    val statusMsg by player.statusMessage.collectAsState()

    val systemDark = isSystemInDarkTheme()
    val useDark = if (appearance.followPhoneTheme) systemDark else appearance.darkTheme
    val colors = remember(useDark, appearance.plainSurfaces, appearance.accentHex) {
        buildTonalColors(useDark, appearance.plainSurfaces, Color(appearance.accentHex))
    }

    var feedTracks by remember { mutableStateOf(fallbackTracks) }
    var searchResults by remember { mutableStateOf<List<Track>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }

    var selectedMood by remember { mutableStateOf("All") }
    var selectedTab by remember { mutableStateOf(NavTab.HOME) }
    var shuffleOn by remember { mutableStateOf(false) }
    var repeatOn by remember { mutableStateOf(false) }
    var videoMode by remember { mutableStateOf(false) }

    var showPlayer by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var lyricsLines by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    var loadingLyrics by remember { mutableStateOf(false) }

    val currentTrack = currentTrackState ?: feedTracks.firstOrNull() ?: fallbackTracks.first()
    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }
    val progress = remember(positionMs, durationMs) {
        if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    }

    // Fetch live YouTube Music tracks when mood changes (falls back gracefully offline)
    LaunchedEffect(selectedMood) {
        if (selectedMood == "Liked") return@LaunchedEffect
        val q = if (selectedMood == "All") "top chill hits official audio" else "$selectedMood music playlist audio"
        innerTube.searchSongs(q).onSuccess { list ->
            if (list.isNotEmpty()) feedTracks = list
        }
    }

    // Debounced live YouTube Music search
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            searchResults = emptyList()
            return@LaunchedEffect
        }
        delay(350)
        isSearching = true
        innerTube.searchSongs(q).onSuccess { searchResults = it }
        isSearching = false
    }

    // Auto-clear status toast
    LaunchedEffect(statusMsg) {
        if (statusMsg != null) {
            delay(2600)
            player.clearStatus()
        }
    }

    fun toggleLike(track: Track) {
        val updated = if (track.id in likedIds) {
            likedTracks.filterNot { it.id == track.id }
        } else {
            listOf(track) + likedTracks
        }
        scope.launch { prefs.saveLikedTracks(updated) }
    }

    fun playFromList(track: Track) {
        if (currentTrackState?.id == track.id) player.togglePlayPause()
        else player.playTrack(track)
    }

    val activeList = if (selectedMood == "Liked") likedTracks else feedTracks
    val nextTrack = remember(currentTrack, activeList) {
        val list = if (activeList.isNotEmpty()) activeList else fallbackTracks
        val idx = list.indexOfFirst { it.id == currentTrack.id }
        if (idx == -1) list.first() else list[(idx + 1) % list.size]
    }

    fun skip(dir: Int) {
        val list = if (activeList.isNotEmpty()) activeList else fallbackTracks
        val idx = list.indexOfFirst { it.id == currentTrack.id }.coerceAtLeast(0)
        val target = if (shuffleOn && list.size > 1) list.filterNot { it.id == currentTrack.id }.random()
        else list[(idx + dir + list.size) % list.size]
        player.playTrack(target)
    }

    CompositionLocalProvider(LocalTonalColors provides colors) {
        MaterialTheme(
            colorScheme = if (useDark) {
                darkColorScheme(background = colors.bgBase, surface = colors.surface1, primary = colors.accent, onBackground = colors.textPrimary, onSurface = colors.textPrimary)
            } else {
                lightColorScheme(background = colors.bgBase, surface = colors.surface1, primary = colors.accent, onBackground = colors.textPrimary, onSurface = colors.textPrimary)
            },
            typography = AppTypography
        ) {
            Box(modifier = Modifier.fillMaxSize().background(colors.bgBase)) {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    TopHeaderBar(
                        onSettingsClick = { showSettings = true },
                        onCastClick = { /* Future Cast hook */ },
                        onSearchClick = { showSearch = true }
                    )

                    when (selectedTab) {
                        NavTab.HOME -> HomeFeed(
                            moods = moods,
                            selectedMood = selectedMood,
                            bwPills = appearance.bwPills,
                            tracks = activeList,
                            currentTrack = currentTrack,
                            isPlaying = isPlaying,
                            onMoodSelected = { selectedMood = it },
                            onTrackClick = { playFromList(it) },
                            onMoreClick = { toggleLike(it) },
                            modifier = Modifier.weight(1f)
                        )
                        NavTab.EXPLORE -> ExploreFeed(
                            onMoodClick = { mood ->
                                selectedMood = mood
                                selectedTab = NavTab.HOME
                            },
                            tracks = feedTracks.take(6),
                            currentTrack = currentTrack,
                            isPlaying = isPlaying,
                            onTrackClick = { playFromList(it) },
                            onMoreClick = { toggleLike(it) },
                            modifier = Modifier.weight(1f)
                        )
                        NavTab.LIBRARY -> LibraryFeed(
                            likedTracks = likedTracks,
                            queueCount = activeList.size,
                            currentTrack = currentTrack,
                            isPlaying = isPlaying,
                            onTrackClick = { playFromList(it) },
                            onMoreClick = { toggleLike(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Bottom Dock
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, colors.bgBase.copy(alpha = 0.94f), colors.bgBase)))
                        .navigationBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MiniPlayerBar(
                        track = currentTrack,
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        progress = progress,
                        onTogglePlay = { playFromList(currentTrack) },
                        onNext = { skip(1) },
                        onExpand = { showPlayer = true }
                    )
                    MinimalBottomBar(
                        selectedTab = selectedTab,
                        floating = appearance.floatingTabBar,
                        showLabels = appearance.showNavLabels,
                        onTabSelected = { selectedTab = it }
                    )
                }

                // Search Sheet (Live YouTube Music Search)
                AnimatedVisibility(
                    visible = showSearch,
                    enter = slideInVertically(animationSpec = tween(240), initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(animationSpec = tween(200), targetOffsetY = { it }) + fadeOut()
                ) {
                    SearchSheet(
                        query = searchQuery,
                        isSearching = isSearching,
                        results = searchResults,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        onQueryChange = { searchQuery = it },
                        onTrackClick = { track ->
                            player.playTrack(track)
                            showSearch = false
                            showPlayer = true
                        },
                        onMoreClick = { toggleLike(it) },
                        onDismiss = { showSearch = false }
                    )
                }

                // Now Playing Sheet
                AnimatedVisibility(
                    visible = showPlayer,
                    enter = slideInVertically(animationSpec = tween(260), initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(animationSpec = tween(220), targetOffsetY = { it }) + fadeOut()
                ) {
                    NowPlayingScreen(
                        track = currentTrack,
                        nextTrack = nextTrack,
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        isLiked = currentTrack.id in likedIds,
                        shuffleOn = shuffleOn,
                        repeatOn = repeatOn,
                        videoMode = videoMode,
                        progress = progress,
                        positionMs = positionMs,
                        durationMs = durationMs.takeIf { it > 0L } ?: (currentTrack.durationSec * 1000L),
                        streamQuality = streamQuality,
                        onProgressChange = { player.seekToFraction(it) },
                        onTogglePlay = { playFromList(currentTrack) },
                        onToggleLike = { toggleLike(currentTrack) },
                        onToggleShuffle = { shuffleOn = !shuffleOn },
                        onToggleRepeat = { repeatOn = !repeatOn },
                        onVideoModeChange = { videoMode = it },
                        onPrevious = { skip(-1) },
                        onNext = { skip(1) },
                        onOpenQueue = { showQueue = true },
                        onOpenLyrics = {
                            showLyrics = true
                            loadingLyrics = true
                            scope.launch {
                                lyricsLines = innerTube.fetchSyncedLyrics(currentTrack.title, currentTrack.artist).getOrDefault(emptyList())
                                loadingLyrics = false
                            }
                        },
                        onDismiss = { showPlayer = false }
                    )
                }

                // Lyrics Sheet
                AnimatedVisibility(
                    visible = showLyrics,
                    enter = slideInVertically(animationSpec = tween(240), initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(animationSpec = tween(200), targetOffsetY = { it }) + fadeOut()
                ) {
                    LyricsSheet(
                        lines = lyricsLines,
                        positionMs = positionMs,
                        isLoading = loadingLyrics,
                        onDismiss = { showLyrics = false }
                    )
                }

                // Queue Sheet
                AnimatedVisibility(
                    visible = showQueue,
                    enter = slideInVertically(animationSpec = tween(240), initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(animationSpec = tween(200), targetOffsetY = { it }) + fadeOut()
                ) {
                    QueueSheet(
                        tracks = activeList,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        onTrackClick = { playFromList(it) },
                        onMoreClick = { toggleLike(it) },
                        onDismiss = { showQueue = false }
                    )
                }

                // Appearance Sheet
                AnimatedVisibility(
                    visible = showSettings,
                    enter = slideInVertically(animationSpec = tween(260), initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(animationSpec = tween(220), targetOffsetY = { it }) + fadeOut()
                ) {
                    AppearanceSheet(
                        state = appearance,
                        onStateChange = { updated -> scope.launch { prefs.saveAppearance(updated) } },
                        onDismiss = { showSettings = false }
                    )
                }

                // Subtle status pill
                AnimatedVisibility(
                    visible = statusMsg != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 54.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.surface3)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(statusMsg.orEmpty(), color = colors.textPrimary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopHeaderBar(onSettingsClick: () -> Unit, onCastClick: () -> Unit, onSearchClick: () -> Unit) {
    val c = LocalTonalColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(c.surface2),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.GraphicEq, null, tint = c.textPrimary, modifier = Modifier.size(20.dp)) }
        Spacer(modifier = Modifier.width(8.dp))
        Text("Music", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
        Spacer(modifier = Modifier.weight(1f))
        TonalIconButton(Icons.Outlined.Settings, "Appearance", onSettingsClick)
        Spacer(modifier = Modifier.width(6.dp))
        TonalIconButton(Icons.Outlined.Cast, "Cast", onCastClick)
        Spacer(modifier = Modifier.width(6.dp))
        TonalIconButton(Icons.Outlined.Search, "Search", onSearchClick)
    }
}

@Composable
private fun HomeFeed(
    moods: List<String>,
    selectedMood: String,
    bwPills: Boolean,
    tracks: List<Track>,
    currentTrack: Track,
    isPlaying: Boolean,
    onMoodSelected: (String) -> Unit,
    onTrackClick: (Track) -> Unit,
    onMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalTonalColors.current
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(bottom = 148.dp)) {
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                items(moods) { mood ->
                    val selected = mood == selectedMood
                    val bg by animateColorAsState(
                        when {
                            selected && bwPills -> c.activePill
                            selected -> c.accent
                            else -> c.surface1
                        }, label = "chipBg"
                    )
                    val txt by animateColorAsState(
                        when {
                            selected && bwPills -> c.activePillContent
                            selected -> c.accentContent
                            else -> c.textSecondary
                        }, label = "chipTxt"
                    )
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).clickable { onMoodSelected(mood) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(mood, style = MaterialTheme.typography.bodyMedium, fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal, color = txt)
                    }
                }
            }
        }
        if (tracks.isEmpty()) {
            item {
                Text("No saved songs yet. Tap the heart on any track.", color = c.textSecondary, fontSize = 13.5.sp, modifier = Modifier.padding(24.dp))
            }
        } else {
            item {
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    tracks.take(6).chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            pair.forEach { track ->
                                val isCur = track.id == currentTrack.id
                                Row(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (isCur) c.surface2 else c.surface1).clickable { onTrackClick(track) }.padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SquircleCover(track.artworkUrl, track.coverColors, 11.dp, Modifier.size(42.dp), isCur, isPlaying)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(track.title, color = c.textPrimary, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(track.artist, color = c.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                SectionHeader("Made for you", tracks.size.toString())
                LazyRow(contentPadding = PaddingValues(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(tracks, key = { "shelf_${it.id}" }) { track ->
                        Column(modifier = Modifier.width(118.dp).clip(RoundedCornerShape(22.dp)).clickable { onTrackClick(track) }) {
                            SquircleCover(track.artworkUrl, track.coverColors, 22.dp, Modifier.fillMaxWidth().aspectRatio(1f))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(track.title, color = c.textPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, color = c.textSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(8.dp)); SectionHeader("Listen again") }
            items(tracks, key = { "row_${it.id}" }) { track ->
                TrackListRow(track, track.id == currentTrack.id, isPlaying, { onTrackClick(track) }, { onMoreClick(track) })
            }
        }
    }
}

@Composable
private fun ExploreFeed(
    onMoodClick: (String) -> Unit,
    tracks: List<Track>,
    currentTrack: Track,
    isPlaying: Boolean,
    onTrackClick: (Track) -> Unit,
    onMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalTonalColors.current
    val cats = listOf("Focus" to "Deep focus", "Chill" to "Soft textures", "Late Night" to "After hours", "Workout" to "High energy")
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(bottom = 148.dp)) {
        item { SectionHeader("Moods & genres") }
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                cats.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        pair.forEach { (t, s) ->
                            Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(c.surface1).clickable { onMoodClick(t) }.padding(15.dp)) {
                                Text(t, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(s, color = c.textSecondary, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(8.dp)); SectionHeader("Trending") }
        items(tracks, key = { "exp_${it.id}" }) { track ->
            TrackListRow(track, track.id == currentTrack.id, isPlaying, { onTrackClick(track) }, { onMoreClick(track) })
        }
    }
}

@Composable
private fun LibraryFeed(
    likedTracks: List<Track>,
    queueCount: Int,
    currentTrack: Track,
    isPlaying: Boolean,
    onTrackClick: (Track) -> Unit,
    onMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalTonalColors.current
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(bottom = 148.dp)) {
        item { SectionHeader("Library") }
        item {
            Row(modifier = Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.surface1).padding(14.dp)) {
                    Text(likedTracks.size.toString(), color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    Text("Liked songs", color = c.textSecondary, fontSize = 12.sp)
                }
                Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.surface1).padding(14.dp)) {
                    Text(queueCount.toString(), color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    Text("In queue", color = c.textSecondary, fontSize = 12.sp)
                }
            }
        }
        item { SectionHeader("Liked songs") }
        if (likedTracks.isEmpty()) {
            item { Text("No liked songs saved yet.", color = c.textSecondary, fontSize = 13.5.sp, modifier = Modifier.padding(24.dp)) }
        } else {
            items(likedTracks, key = { "lib_${it.id}" }) { track ->
                TrackListRow(track, track.id == currentTrack.id, isPlaying, { onTrackClick(track) }, { onMoreClick(track) })
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, badge: String? = null) {
    val c = LocalTonalColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
        if (badge != null) {
            Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(c.surface1).padding(horizontal = 12.dp, vertical = 5.dp)) {
                Text(badge, color = c.textSecondary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun TrackListRow(track: Track, isCurrent: Boolean, isPlaying: Boolean, onClick: () -> Unit, onMoreClick: () -> Unit) {
    val c = LocalTonalColors.current
    val bg by animateColorAsState(if (isCurrent) c.surface1 else Color.Transparent, label = "rowBg")
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 1.dp).clip(RoundedCornerShape(16.dp)).background(bg).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SquircleCover(track.artworkUrl, track.coverColors, 12.dp, Modifier.size(44.dp), isCurrent, isPlaying)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.bodyLarge, fontWeight = if (isCurrent) FontWeight.Medium else FontWeight.Normal, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.artist} • ${track.duration}", color = c.textSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(modifier = Modifier.width(8.dp))
        TonalIconButton(Icons.Outlined.MoreVert, "Like or options", onMoreClick, 36.dp, 21.dp, if (isCurrent) c.surface2 else c.surface1, c.textSecondary)
    }
}

@Composable
private fun MiniPlayerBar(track: Track, isPlaying: Boolean, isBuffering: Boolean, progress: Float, onTogglePlay: () -> Unit, onNext: () -> Unit, onExpand: () -> Unit) {
    val c = LocalTonalColors.current
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface2).clickable(onClick = onExpand)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SquircleCover(track.artworkUrl, track.coverColors, 10.dp, Modifier.size(38.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = c.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, color = c.textSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(c.surface3).clickable(onClick = onTogglePlay), contentAlignment = Alignment.Center) {
                if (isBuffering) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = c.textPrimary)
                else if (isPlaying) RoundedPauseIcon(c.textPrimary, 20.dp)
                else RoundedPlayIcon(c.textPrimary, 20.dp)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(modifier = Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onNext), contentAlignment = Alignment.Center) {
                RoundedSkipIcon(c.textSecondary, 22.dp, true)
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(c.trackSubtle)) {
            Box(modifier = Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(2.dp).background(c.activePill))
        }
    }
}

@Composable
private fun MinimalBottomBar(selectedTab: NavTab, floating: Boolean, showLabels: Boolean, onTabSelected: (NavTab) -> Unit) {
    val c = LocalTonalColors.current
    Row(
        modifier = Modifier.fillMaxWidth().then(
            if (floating) Modifier.padding(horizontal = 4.dp).clip(RoundedCornerShape(50)).background(c.surface1).padding(4.dp)
            else Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val bg by animateColorAsState(if (selected) c.surface2 else Color.Transparent, label = "navBg")
            val tint by animateColorAsState(if (selected) c.textPrimary else c.textTertiary, label = "navTint")
            Row(
                modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).clickable { onTabSelected(tab) }.padding(horizontal = 18.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(tab.icon, tab.label, tint = tint, modifier = Modifier.size(24.dp))
                if (showLabels && selected) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tab.label, color = c.textPrimary, fontSize = 13.5.sp)
                }
            }
        }
    }
}

@Composable
private fun SearchSheet(
    query: String,
    isSearching: Boolean,
    results: List<Track>,
    currentTrack: Track,
    isPlaying: Boolean,
    onQueryChange: (String) -> Unit,
    onTrackClick: (Track) -> Unit,
    onMoreClick: (Track) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalTonalColors.current
    Column(modifier = Modifier.fillMaxSize().background(c.bgBase).statusBarsPadding().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TonalIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Back", onDismiss, iconSize = 23.dp)
            Row(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(c.surface1).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Search, null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search YouTube Music...", color = c.textTertiary, fontSize = 14.sp)
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = c.textPrimary, fontSize = 14.sp, fontFamily = AppFontFamily),
                        cursorBrush = SolidColor(c.activePill),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (isSearching) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = c.textSecondary)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn {
            items(results, key = { "srch_${it.id}" }) { track ->
                TrackListRow(track, track.id == currentTrack.id, isPlaying, { onTrackClick(track) }, { onMoreClick(track) })
            }
        }
    }
}

@Composable
private fun NowPlayingScreen(
    track: Track,
    nextTrack: Track,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    shuffleOn: Boolean,
    repeatOn: Boolean,
    videoMode: Boolean,
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    streamQuality: String,
    onProgressChange: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onVideoModeChange: (Boolean) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalTonalColors.current
    Column(
        modifier = Modifier.fillMaxSize().background(c.bgBase).statusBarsPadding().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TonalIconButton(Icons.Rounded.KeyboardArrowDown, "Minimize", onDismiss, iconSize = 25.dp)
            Row(modifier = Modifier.clip(RoundedCornerShape(50)).background(c.surface1).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(false to "Song", true to "Video").forEach { (isVid, label) ->
                    val active = videoMode == isVid
                    Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(if (active) c.surface3 else Color.Transparent).clickable { onVideoModeChange(isVid) }.padding(horizontal = 15.dp, vertical = 6.dp)) {
                        Text(label, color = if (active) c.textPrimary else c.textSecondary, fontSize = 11.5.sp, fontWeight = if (active) FontWeight.Medium else FontWeight.Normal)
                    }
                }
            }
            TonalIconButton(Icons.Outlined.MoreVert, "More", {}, iconSize = 22.dp)
        }

        Spacer(modifier = Modifier.weight(1f))
        SquircleCover(track.artworkUrl, track.coverColors, if (videoMode) 22.dp else 34.dp, Modifier.fillMaxWidth(0.92f).aspectRatio(if (videoMode) 16f / 10f else 1f))
        Spacer(modifier = Modifier.weight(0.7f))

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = c.textPrimary, fontSize = 23.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${track.artist} • ${track.album}", color = c.textSecondary, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TonalIconButton(if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder, "Like", onToggleLike, 44.dp, 22.dp, iconTint = if (isLiked) c.textPrimary else c.textSecondary)
        }

        Spacer(modifier = Modifier.height(10.dp))
        Slider(
            value = progress,
            onValueChange = onProgressChange,
            colors = SliderDefaults.colors(thumbColor = c.activePill, activeTrackColor = c.activePill, inactiveTrackColor = c.surface2),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        )
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(positionMs), color = c.textTertiary, fontSize = 11.sp)
            Text(formatMs(durationMs), color = c.textTertiary, fontSize = 11.sp)
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TonalIconButton(Icons.Outlined.Shuffle, "Shuffle", onToggleShuffle, containerColor = if (shuffleOn) c.surface2 else Color.Transparent, iconTint = if (shuffleOn) c.textPrimary else c.textTertiary, iconSize = 22.dp)
            Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(c.surface1).clickable(onClick = onPrevious), contentAlignment = Alignment.Center) { RoundedSkipIcon(c.textPrimary, 26.dp, false) }
            Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(c.activePill).clickable(onClick = onTogglePlay), contentAlignment = Alignment.Center) {
                if (isBuffering) CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp, color = c.activePillContent)
                else if (isPlaying) RoundedPauseIcon(c.activePillContent, 28.dp)
                else RoundedPlayIcon(c.activePillContent, 28.dp)
            }
            Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(c.surface1).clickable(onClick = onNext), contentAlignment = Alignment.Center) { RoundedSkipIcon(c.textPrimary, 26.dp, true) }
            TonalIconButton(Icons.Outlined.Repeat, "Repeat", onToggleRepeat, containerColor = if (repeatOn) c.surface2 else Color.Transparent, iconTint = if (repeatOn) c.textPrimary else c.textTertiary, iconSize = 22.dp)
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Lyrics" to onOpenLyrics, "Queue" to onOpenQueue, streamQuality to {}).forEach { (label, action) ->
                Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(c.surface1).clickable(onClick = action).padding(10.dp), contentAlignment = Alignment.Center) {
                    Text(label, color = c.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface1).clickable(onClick = onOpenQueue).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SquircleCover(nextTrack.artworkUrl, nextTrack.coverColors, 9.dp, Modifier.size(34.dp))
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("UP NEXT", color = c.textTertiary, fontSize = 10.sp, letterSpacing = 0.6.sp)
                Text("${nextTrack.title} • ${nextTrack.artist}", color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun LyricsSheet(lines: List<LyricLine>, positionMs: Long, isLoading: Boolean, onDismiss: () -> Unit) {
    val c = LocalTonalColors.current
    val activeIdx = remember(lines, positionMs) { lines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0) }
    Column(modifier = Modifier.fillMaxSize().background(c.bgBase).statusBarsPadding().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TonalIconButton(Icons.Rounded.KeyboardArrowDown, "Close", onDismiss, iconSize = 24.dp)
            Text("LYRICS", color = c.textTertiary, fontSize = 11.sp, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.size(38.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.textSecondary) }
        } else if (lines.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No synced lyrics found for this track.", color = c.textSecondary, fontSize = 14.sp) }
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)) {
                items(lines.size) { i ->
                    val active = i == activeIdx
                    Text(
                        text = lines[i].text,
                        color = if (active) c.textPrimary else c.textTertiary,
                        fontSize = if (active) 22.sp else 19.sp,
                        fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceSheet(state: AppearanceState, onStateChange: (AppearanceState) -> Unit, onDismiss: () -> Unit) {
    val c = LocalTonalColors.current
    Column(modifier = Modifier.fillMaxSize().background(c.bgBase).statusBarsPadding().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TonalIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Back", onDismiss, iconSize = 23.dp)
            Text("Appearance", color = c.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.size(38.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface1).padding(horizontal = 14.dp, vertical = 6.dp)) {
            item { SwitchRow("Follow phone theme", "Light or dark as your phone is set.", state.followPhoneTheme) { onStateChange(state.copy(followPhoneTheme = !state.followPhoneTheme)) } }
            item { SwitchRow("Dark theme", "Deep charcoal pages; off for warm paper.", state.darkTheme) { onStateChange(state.copy(darkTheme = !state.darkTheme)) } }
            item { SwitchRow("Plain surfaces", "Uniform grey shades across cards and sheets.", state.plainSurfaces) { onStateChange(state.copy(plainSurfaces = !state.plainSurfaces)) } }
            item {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp)) {
                    Text("Button colour", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text("Switches and highlights: ${state.accentName}.", color = c.textSecondary, fontSize = 12.5.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    accentSwatches.chunked(6).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { sw ->
                                Box(
                                    modifier = Modifier.size(40.dp).clip(CircleShape).background(sw.color).clickable { onStateChange(state.copy(accentName = sw.name, accentHex = sw.hex)) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (sw.name == state.accentName) {
                                        Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { SwitchRow("Black and white pills", "Filter pills in plain monochrome instead of accent tint.", state.bwPills) { onStateChange(state.copy(bwPills = !state.bwPills)) } }
            item { SwitchRow("Floating tab bar", "Rounded pill bar tucked above the bottom edge.", state.floatingTabBar) { onStateChange(state.copy(floatingTabBar = !state.floatingTabBar)) } }
            item { SwitchRow("Show nav labels", "Show text beside the active bottom nav icon.", state.showNavLabels) { onStateChange(state.copy(showNavLabels = !state.showNavLabels)) } }
        }
    }
}

@Composable
private fun SwitchRow(title: String, desc: String, checked: Boolean, onToggle: () -> Unit) {
    val c = LocalTonalColors.current
    val bg by animateColorAsState(if (checked) c.accent else c.switchOff, label = "swBg")
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(desc, color = c.textSecondary, fontSize = 12.5.sp)
        }
        Box(
            modifier = Modifier.width(46.dp).height(26.dp).clip(RoundedCornerShape(50)).background(bg).padding(3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) { Box(modifier = Modifier.size(20.dp).clip(CircleShape).background(Color(0xFFF7F7F9))) }
    }
}

@Composable
private fun QueueSheet(tracks: List<Track>, currentTrack: Track, isPlaying: Boolean, onTrackClick: (Track) -> Unit, onMoreClick: (Track) -> Unit, onDismiss: () -> Unit) {
    val c = LocalTonalColors.current
    Column(modifier = Modifier.fillMaxSize().background(c.bgBase).statusBarsPadding().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TonalIconButton(Icons.Rounded.KeyboardArrowDown, "Close", onDismiss, iconSize = 24.dp)
            Text("QUEUE", color = c.textTertiary, fontSize = 11.sp, letterSpacing = 1.sp)
            Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = c.textSecondary, modifier = Modifier.padding(end = 8.dp).size(22.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn {
            items(tracks, key = { "q_${it.id}" }) { track ->
                TrackListRow(track, track.id == currentTrack.id, isPlaying, { onTrackClick(track) }, { onMoreClick(track) })
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "$m:${s.toString().padStart(2, '0')}"
}
