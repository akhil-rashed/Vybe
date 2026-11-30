package com.vybe.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.vybe.app.data.fmtTime
import com.vybe.app.ui.theme.Brand

@Composable
fun MiniPlayer(vm: MainViewModel) {
    val s = vm.currentSong ?: return
    Column(Modifier.fillMaxWidth().background(Brand.Surface).clickable { vm.showNow = true }) {
        LinearProgressIndicator(
            progress = { if (vm.durationMs > 0) (vm.positionMs.toFloat() / vm.durationMs).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = Brand.Lime,
            trackColor = Brand.Deep.copy(alpha = 0.5f)
        )
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(s, Modifier.size(44.dp), px = 128, corner = 8.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.title, color = Brand.Mint, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.artist, color = Brand.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { vm.togglePlay() }) {
                Icon(if (vm.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/Pause", tint = Brand.Lime, modifier = Modifier.size(30.dp))
            }
            IconButton(onClick = { vm.next() }) { Icon(Icons.Rounded.SkipNext, "Next", tint = Brand.Mint) }
        }
    }
}

@Composable
fun VybeNavBar(vm: MainViewModel) {
    val items = listOf(
        "Home" to Icons.Rounded.Home,
        "Library" to Icons.Rounded.LibraryMusic,
        "Search" to Icons.Rounded.Search,
        "Settings" to Icons.Rounded.Settings
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
        items.forEachIndexed { i, (label, icon) ->
            NavigationBarItem(
                selected = vm.tab == i,
                onClick = { vm.detail = null; vm.selectTab(i) },
                icon = { Icon(icon, label) },
                label = { Text(label, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Brand.Lime, selectedTextColor = Brand.Lime,
                    indicatorColor = Brand.Deep,
                    unselectedIconColor = Brand.Muted, unselectedTextColor = Brand.Muted
                )
            )
        }
    }
}

@Composable
fun LyricsPanel(vm: MainViewModel, onPick: () -> Unit) {
    val lines = vm.lyrics
    if (lines.isEmpty()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("No lyrics found", color = Brand.Mint, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Put a .lrc file with the same name next to the song, or load one manually.",
                color = Brand.Muted, fontSize = 13.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onPick) { Text("Load .lrc file", color = Brand.Lime) }
        }
        return
    }
    val state = rememberLazyListState()
    val idx = lines.indexOfLast { it.timeMs in 0..vm.positionMs }
    LaunchedEffect(idx) { if (idx >= 0) state.animateScrollToItem((idx - 2).coerceAtLeast(0)) }
    LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(vertical = 24.dp)) {
        itemsIndexed(lines) { i, l ->
            Text(
                l.text,
                color = if (i == idx) Brand.Lime else Brand.Muted,
                fontSize = if (i == idx) 20.sp else 17.sp,
                fontWeight = if (i == idx) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.fillMaxWidth().clickable(enabled = l.timeMs >= 0) { vm.seekTo(l.timeMs) }.padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
fun NowPlayingScreen(vm: MainViewModel) {
    val song = vm.currentSong
    var lyricsMode by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importLyrics(uri)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { detectTapGestures(onTap = {}) }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.showNow = false }) {
                Icon(Icons.Rounded.KeyboardArrowDown, "Close", tint = Brand.Mint, modifier = Modifier.size(30.dp))
            }
            Text("NOW PLAYING", color = Brand.Muted, fontSize = 12.sp, letterSpacing = 2.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "More", tint = Brand.Mint) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Sleep timer") }, onClick = { menu = false; vm.showSleep = true })
                    DropdownMenuItem(text = { Text("Playback speed (${vm.speed}x)") }, onClick = { menu = false; vm.showSpeed = true })
                    DropdownMenuItem(text = { Text("Equalizer") }, onClick = { menu = false; vm.showEq = true })
                    if (song != null) {
                        DropdownMenuItem(text = { Text("Add to playlist") }, onClick = { menu = false; vm.playlistTarget = song })
                        DropdownMenuItem(text = { Text("Song info") }, onClick = { menu = false; vm.infoSong = song })
                    }
                }
            }
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            if (lyricsMode) {
                LyricsPanel(vm) { picker.launch(arrayOf("*/*")) }
            } else {
                val side = minOf(maxWidth, maxHeight)
                Art(song, Modifier.size(side), px = 900, corner = 24.dp)
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(song?.title ?: "", color = Brand.Mint, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song?.artist ?: "", color = Brand.Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (song != null) {
                val fav = vm.isFav(song)
                IconButton(onClick = { vm.toggleFav(song) }) {
                    Icon(
                        if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favorite",
                        tint = if (fav) Brand.Lime else Brand.Mint, modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        val dur = vm.durationMs.coerceAtLeast(1)
        val shown = dragging ?: (vm.positionMs.toFloat() / dur).coerceIn(0f, 1f)
        Slider(
            value = shown,
            onValueChange = { dragging = it },
            onValueChangeFinished = { dragging?.let { vm.seekTo((it * dur).toLong()) }; dragging = null },
            colors = SliderDefaults.colors(
                thumbColor = Brand.Lime, activeTrackColor = Brand.Lime, inactiveTrackColor = Brand.Surface
            )
        )
        Row(Modifier.fillMaxWidth()) {
            Text(fmtTime(((dragging ?: shown) * dur).toLong()), color = Brand.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(fmtTime(vm.durationMs), color = Brand.Muted, fontSize = 12.sp)
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.toggleShuffle() }) {
                Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (vm.shuffle) Brand.Lime else Brand.Muted)
            }
            IconButton(onClick = { vm.prev() }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Brand.Mint, modifier = Modifier.size(36.dp))
            }
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(Brand.Lime).clickable { vm.togglePlay() },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (vm.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/Pause", tint = Brand.Bg, modifier = Modifier.size(40.dp))
            }
            IconButton(onClick = { vm.next() }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Rounded.SkipNext, "Next", tint = Brand.Mint, modifier = Modifier.size(36.dp))
            }
            IconButton(onClick = { vm.cycleRepeat() }) {
                Icon(
                    if (vm.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    "Repeat",
                    tint = if (vm.repeat == Player.REPEAT_MODE_OFF) Brand.Muted else Brand.Lime
                )
            }
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            IconButton(onClick = { vm.showQueue = true }) { Icon(Icons.Rounded.QueueMusic, "Queue", tint = Brand.Muted) }
            IconButton(onClick = { lyricsMode = !lyricsMode }) {
                Icon(Icons.Rounded.Notes, "Lyrics", tint = if (lyricsMode) Brand.Lime else Brand.Muted)
            }
            IconButton(onClick = { vm.showEq = true }) { Icon(Icons.Rounded.Equalizer, "Equalizer", tint = Brand.Muted) }
        }
    }
}
