package com.vybe.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vybe.app.data.Album
import com.vybe.app.data.Detail
import com.vybe.app.data.DetailKind
import com.vybe.app.data.Song
import com.vybe.app.data.SortKey
import com.vybe.app.playback.Fx
import com.vybe.app.playback.SleepTimer
import com.vybe.app.ui.theme.Brand
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------- shared bits

@Composable
fun ListRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(Brand.Surface),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = Brand.Emerald) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Brand.Mint, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Brand.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

@Composable
fun ScreenTitle(text: String) {
    Text(
        text, color = Brand.Mint, fontSize = 28.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
fun PlayShuffleRow(vm: MainViewModel, songs: List<Song>) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { vm.shuffleAll(songs) },
            colors = ButtonDefaults.buttonColors(containerColor = Brand.Lime, contentColor = Brand.Bg),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Shuffle")
        }
        OutlinedButton(
            onClick = { vm.play(songs, 0) },
            border = BorderStroke(1.dp, Brand.Deep),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Brand.Mint),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Play all")
        }
    }
}

@Composable
fun EmptyState(text: String) {
    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Brand.Muted, textAlign = TextAlign.Center, fontSize = 14.sp)
    }
}

@Composable
fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Brand.Lime, cursorColor = Brand.Lime,
                    unfocusedBorderColor = Brand.Deep
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) { Text("OK", color = Brand.Lime) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Brand.Muted) } }
    )
}

// ---------------------------------------------------------------- home

@Composable
fun SongCard(song: Song, onClick: () -> Unit) {
    Column(Modifier.width(132.dp).clickable(onClick = onClick)) {
        Art(song, Modifier.size(132.dp), px = 320, corner = 12.dp)
        Spacer(Modifier.height(6.dp))
        Text(song.title, color = Brand.Mint, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song.artist, color = Brand.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun HomeSection(vm: MainViewModel, title: String, list: List<Song>, onAll: () -> Unit) {
    if (list.isEmpty()) return
    Column(Modifier.padding(top = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Brand.Mint, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(onClick = onAll) { Text("See all", color = Brand.Emerald) }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(list.take(15)) { i, s -> SongCard(s) { vm.play(list, i) } }
        }
    }
}

@Composable
fun HomeScreen(vm: MainViewModel) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp)) {
                Text("Vybe", color = Brand.Mint, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("${vm.songs.size} songs on this device", color = Brand.Muted, fontSize = 13.sp)
            }
        }
        if (vm.loading) {
            item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Brand.Lime) } }
        } else if (vm.songs.isEmpty()) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    EmptyState("No music found.\nAdd audio files to your device and Vybe will pick them up automatically.")
                    OutlinedButton(onClick = { vm.refresh() }, border = BorderStroke(1.dp, Brand.Deep)) { Text("Rescan", color = Brand.Mint) }
                }
            }
        } else {
            item { PlayShuffleRow(vm, vm.sorted) }
            item { HomeSection(vm, "Recently played", vm.recentPlayed) { vm.detail = Detail(DetailKind.RECENT_PLAYED, "", "Recently played") } }
            item { HomeSection(vm, "Recently added", vm.recentAdded) { vm.detail = Detail(DetailKind.RECENT_ADDED, "", "Recently added") } }
            item { HomeSection(vm, "Favorites", vm.favSongs) { vm.detail = Detail(DetailKind.FAVORITES, "", "Favorites") } }
        }
    }
}

// ---------------------------------------------------------------- library

@Composable
fun SortBar(vm: MainViewModel) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("${vm.sorted.size} songs", color = Brand.Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Box {
            TextButton(onClick = { open = true }) {
                Icon(Icons.Rounded.Sort, null, Modifier.size(18.dp), tint = Brand.Emerald)
                Spacer(Modifier.width(6.dp))
                Text(vm.sortKey.label, color = Brand.Emerald)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                SortKey.values().forEach { k ->
                    DropdownMenuItem(
                        text = { Text(k.label, color = if (k == vm.sortKey) Brand.Lime else Brand.Mint) },
                        onClick = { vm.setSort(k); open = false }
                    )
                }
            }
        }
        IconButton(onClick = { vm.toggleSortDir() }) {
            Icon(if (vm.sortAsc) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward, "Direction", tint = Brand.Emerald)
        }
    }
}

@Composable
fun LibraryScreen(vm: MainViewModel) {
    val tabs = listOf("Songs", "Albums", "Artists", "Folders", "Playlists", "Favorites")
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Library")
        ScrollableTabRow(
            selectedTabIndex = vm.libTab,
            containerColor = Color.Transparent,
            contentColor = Brand.Lime,
            edgePadding = 8.dp,
            indicator = { pos ->
                TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(pos[vm.libTab]), color = Brand.Lime)
            },
            divider = {}
        ) {
            tabs.forEachIndexed { i, t ->
                Tab(
                    selected = vm.libTab == i, onClick = { vm.selectLibTab(i) },
                    selectedContentColor = Brand.Lime, unselectedContentColor = Brand.Muted,
                    text = { Text(t, fontWeight = if (vm.libTab == i) FontWeight.SemiBold else FontWeight.Normal) }
                )
            }
        }
        when (vm.libTab) {
            0 -> {
                SortBar(vm)
                if (vm.songs.isEmpty()) EmptyState("No songs found") else SongList(vm, vm.sorted, rail = vm.sortKey == SortKey.TITLE)
            }
            1 -> AlbumsTab(vm)
            2 -> ArtistsTab(vm)
            3 -> FoldersTab(vm)
            4 -> PlaylistsTab(vm)
            else -> {
                val fav = vm.favSongs
                if (fav.isEmpty()) EmptyState("Tap the heart on a song to add it to Favorites") else SongList(vm, fav)
            }
        }
    }
}

@Composable
fun AlbumsTab(vm: MainViewModel) {
    if (vm.albums.isEmpty()) { EmptyState("No albums"); return }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(vm.albums, key = { it.id }) { a: Album ->
            Column(Modifier.clickable { vm.detail = Detail(DetailKind.ALBUM, a.id.toString(), a.name) }) {
                Art(a.songs.first(), Modifier.fillMaxWidth().aspectRatio(1f), px = 320, corner = 12.dp)
                Spacer(Modifier.height(6.dp))
                Text(a.name, color = Brand.Mint, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${a.artist} · ${a.songs.size}", color = Brand.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun ArtistsTab(vm: MainViewModel) {
    if (vm.artists.isEmpty()) { EmptyState("No artists"); return }
    LazyColumn(Modifier.fillMaxSize()) {
        items(vm.artists, key = { it.name }) { a ->
            ListRow(Icons.Rounded.Person, a.name, "${a.songs.size} songs · ${a.albumCount} albums", {
                vm.detail = Detail(DetailKind.ARTIST, a.name, a.name)
            })
        }
    }
}

@Composable
fun FoldersTab(vm: MainViewModel) {
    if (vm.folders.isEmpty()) { EmptyState("No folders"); return }
    LazyColumn(Modifier.fillMaxSize()) {
        items(vm.folders, key = { it.path }) { f ->
            ListRow(Icons.Rounded.Folder, f.name, "${f.songs.size} songs · ${f.path}", {
                vm.detail = Detail(DetailKind.FOLDER, f.path, f.name)
            })
        }
    }
}

@Composable
fun PlaylistsTab(vm: MainViewModel) {
    var rename by remember { mutableStateOf<com.vybe.app.data.PlaylistEntity?>(null) }
    var delete by remember { mutableStateOf<com.vybe.app.data.PlaylistEntity?>(null) }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ListRow(Icons.Rounded.Add, "New playlist", "Create a custom playlist", {
                vm.newPlaylistFor = null; vm.showNewPlaylist = true
            })
        }
        items(vm.playlists, key = { it.id }) { p ->
            var menu by remember { mutableStateOf(false) }
            ListRow(Icons.Rounded.QueueMusic, p.name, "${vm.playlistMap[p.id]?.size ?: 0} songs", {
                vm.detail = Detail(DetailKind.PLAYLIST, p.id.toString(), p.name)
            }, trailing = {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "More", tint = Brand.Muted) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; rename = p })
                        DropdownMenuItem(text = { Text("Delete playlist") }, onClick = { menu = false; delete = p })
                    }
                }
            })
        }
    }
    rename?.let { p ->
        NameDialog("Rename playlist", p.name, { rename = null }) { vm.renamePlaylist(p.id, it); rename = null }
    }
    delete?.let { p ->
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text("Delete \"${p.name}\"?") },
            text = { Text("Only the playlist is removed. Your music files are not touched.") },
            confirmButton = { TextButton(onClick = { vm.deletePlaylist(p.id); delete = null }) { Text("Delete", color = Brand.Lime) } },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel", color = Brand.Muted) } }
        )
    }
}

// ---------------------------------------------------------------- detail

@Composable
fun DetailScreen(vm: MainViewModel, d: Detail) {
    val songs = vm.detailSongs(d)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.detail = null }) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Brand.Mint) }
            Column(Modifier.weight(1f)) {
                Text(d.title, color = Brand.Mint, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${songs.size} songs", color = Brand.Muted, fontSize = 12.sp)
            }
        }
        if (songs.isEmpty()) EmptyState("Nothing here yet")
        else SongList(vm, songs, header = { PlayShuffleRow(vm, songs) })
    }
}

// ---------------------------------------------------------------- search

@Composable
fun SearchScreen(vm: MainViewModel) {
    val q = vm.query
    val res = remember(q, vm.sorted, vm.albums, vm.artists, vm.folders) { vm.search(q) }
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Search")
        TextField(
            value = q, onValueChange = { vm.query = it },
            placeholder = { Text("Songs, artists, albums, folders", color = Brand.Muted) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Brand.Muted) },
            trailingIcon = { if (q.isNotEmpty()) IconButton(onClick = { vm.query = "" }) { Icon(Icons.Rounded.Close, "Clear", tint = Brand.Muted) } },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Brand.Surface, unfocusedContainerColor = Brand.Surface,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = Brand.Mint, unfocusedTextColor = Brand.Mint, cursorColor = Brand.Lime
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
        )
        if (q.isBlank()) { EmptyState("Search your music"); return }
        val none = res.songs.isEmpty() && res.albums.isEmpty() && res.artists.isEmpty() && res.folders.isEmpty()
        if (none) { EmptyState("No results for \"$q\""); return }
        LazyColumn(Modifier.fillMaxSize()) {
            items(res.artists, key = { "ar" + it.name }) { a ->
                ListRow(Icons.Rounded.Person, a.name, "Artist · ${a.songs.size} songs", { vm.detail = Detail(DetailKind.ARTIST, a.name, a.name) })
            }
            items(res.albums, key = { "al" + it.id }) { a ->
                ListRow(Icons.Rounded.Album, a.name, "Album · ${a.artist}", { vm.detail = Detail(DetailKind.ALBUM, a.id.toString(), a.name) })
            }
            items(res.folders, key = { "fo" + it.path }) { f ->
                ListRow(Icons.Rounded.Folder, f.name, "Folder · ${f.songs.size} songs", { vm.detail = Detail(DetailKind.FOLDER, f.path, f.name) })
            }
            itemsIndexed(res.songs, key = { _, s -> "so" + s.id }) { i, s ->
                SongRow(s, vm.nowId == s.id, { vm.play(res.songs, i) }, { vm.actionSong = s })
            }
        }
    }
}

// ---------------------------------------------------------------- settings

@Composable
fun SettingRow(title: String, subtitle: String?, onClick: (() -> Unit)?, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Brand.Mint, fontSize = 16.sp)
            if (subtitle != null) Text(subtitle, color = Brand.Muted, fontSize = 12.sp)
        }
        trailing?.invoke()
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val clock = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    LazyColumn(Modifier.fillMaxSize()) {
        item { ScreenTitle("Settings") }
        item {
            SettingRow("AMOLED black", "Pure black background to save battery on OLED screens", { vm.applyAmoled(!vm.amoled) }) {
                Switch(
                    checked = vm.amoled, onCheckedChange = { vm.applyAmoled(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = Brand.Lime, checkedThumbColor = Brand.Bg)
                )
            }
        }
        item { SettingRow("Equalizer & audio effects", "Equalizer, bass boost, extra volume", { vm.showEq = true }) }
        item { SettingRow("Playback speed", "${vm.speed}x", { vm.showSpeed = true }) }
        item {
            SettingRow(
                "Sleep timer",
                if (SleepTimer.endsAt > 0) "Stops at ${clock.format(Date(SleepTimer.endsAt))}" else "Off",
                { vm.showSleep = true }
            )
        }
        item { SettingRow("Rescan library", "Library also refreshes automatically", { vm.refresh() }) }
        item { SettingRow("Clear listening history", "Empties Recently played", { vm.clearHistory() }) }
        item { SettingRow("Vybe 1.0", "Offline player · no account · no ads · no internet permission", null) }
    }
}

// ---------------------------------------------------------------- dialogs / sheets

@Composable
fun SleepDialog(vm: MainViewModel) {
    AlertDialog(
        onDismissRequest = { vm.showSleep = false },
        title = { Text("Sleep timer") },
        text = {
            Column {
                listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "1 hour", 90 to "1.5 hours").forEach { (m, label) ->
                    Text(
                        label, color = Brand.Mint, fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth().clickable { SleepTimer.set(m); vm.showSleep = false }.padding(vertical = 12.dp)
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { vm.showSleep = false }) { Text("Close", color = Brand.Muted) } }
    )
}

@Composable
fun SpeedDialog(vm: MainViewModel) {
    AlertDialog(
        onDismissRequest = { vm.showSpeed = false },
        title = { Text("Playback speed") },
        text = {
            Column {
                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { v ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.changeSpeed(v); vm.showSpeed = false }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${v}x", color = if (v == vm.speed) Brand.Lime else Brand.Mint, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        if (v == vm.speed) Icon(Icons.Rounded.Check, null, tint = Brand.Lime)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { vm.showSpeed = false }) { Text("Close", color = Brand.Muted) } }
    )
}

@Composable
fun InfoDialog(s: Song, onDismiss: () -> Unit) {
    fun row(k: String, v: String) = k to v
    val rows = listOf(
        row("Title", s.title), row("Artist", s.artist), row("Album", s.album),
        row("Duration", com.vybe.app.data.fmtTime(s.durationMs)),
        row("Format", s.format.ifEmpty { "-" }),
        row("Size", String.format(Locale.ROOT, "%.1f MB", s.size / 1048576.0)),
        row("Path", s.path)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Song info") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { (k, v) ->
                    Column {
                        Text(k, color = Brand.Muted, fontSize = 11.sp)
                        Text(v, color = Brand.Mint, fontSize = 14.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Brand.Lime) } }
    )
}

@Composable
fun AddToPlaylistDialog(vm: MainViewModel, s: Song) {
    AlertDialog(
        onDismissRequest = { vm.playlistTarget = null },
        title = { Text("Add to playlist") },
        text = {
            LazyColumn(Modifier.heightIn(max = 320.dp)) {
                item {
                    Text(
                        "+ New playlist", color = Brand.Lime, fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.newPlaylistFor = s; vm.showNewPlaylist = true; vm.playlistTarget = null
                        }.padding(vertical = 12.dp)
                    )
                }
                items(vm.playlists, key = { it.id }) { p ->
                    Text(
                        p.name, color = Brand.Mint, fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth().clickable { vm.addToPlaylist(p.id, s); vm.playlistTarget = null }.padding(vertical = 12.dp)
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { vm.playlistTarget = null }) { Text("Cancel", color = Brand.Muted) } }
    )
}

@Composable
private fun SheetItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Brand.Emerald)
        Spacer(Modifier.width(16.dp))
        Text(label, color = Brand.Mint, fontSize = 16.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionSheet(vm: MainViewModel, s: Song) {
    val close = { vm.actionSong = null }
    ModalBottomSheet(
        onDismissRequest = { close() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Brand.Surface
    ) {
        Row(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(s, Modifier.size(52.dp), px = 128)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(s.title, color = Brand.Mint, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.artist, color = Brand.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        SheetItem(Icons.Rounded.PlayArrow, "Play next") { vm.playNext(s); close() }
        SheetItem(Icons.Rounded.QueueMusic, "Add to queue") { vm.addToQueue(s); close() }
        SheetItem(
            if (vm.isFav(s)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            if (vm.isFav(s)) "Remove from favorites" else "Add to favorites"
        ) { vm.toggleFav(s); close() }
        SheetItem(Icons.Rounded.PlaylistAdd, "Add to playlist") { vm.playlistTarget = s; close() }
        val d = vm.detail
        if (d != null && d.kind == DetailKind.PLAYLIST) {
            SheetItem(Icons.Rounded.Delete, "Remove from this playlist") {
                d.key.toLongOrNull()?.let { vm.removeFromPlaylist(it, s) }; close()
            }
        }
        SheetItem(Icons.Rounded.Info, "Song info") { vm.infoSong = s; close() }
        Spacer(Modifier.navigationBarsPadding().height(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(vm: MainViewModel) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(
        initialFirstVisibleItemIndex = vm.queueIndex.coerceAtLeast(0)
    )
    ModalBottomSheet(onDismissRequest = { vm.showQueue = false }, containerColor = Brand.Surface) {
        Text("Queue · ${vm.queue.size}", color = Brand.Mint, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        if (vm.queue.isEmpty()) EmptyState("Queue is empty")
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 480.dp), state = listState) {
            itemsIndexed(vm.queue) { i, s ->
                Row(
                    Modifier.fillMaxWidth().clickable { vm.skipTo(i) }.padding(start = 24.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Art(s, Modifier.size(40.dp), px = 96, corner = 8.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, color = if (i == vm.queueIndex) Brand.Lime else Brand.Mint, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(s.artist, color = Brand.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { vm.moveUp(i) }) { Icon(Icons.Rounded.ArrowUpward, "Move up", tint = Brand.Muted) }
                    IconButton(onClick = { vm.removeFromQueue(i) }) { Icon(Icons.Rounded.Close, "Remove", tint = Brand.Muted) }
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding().height(12.dp))
    }
}

@Composable
fun Dialogs(vm: MainViewModel) {
    if (vm.showQueue) QueueSheet(vm)
    vm.actionSong?.let { ActionSheet(vm, it) }
    vm.infoSong?.let { InfoDialog(it) { vm.infoSong = null } }
    vm.playlistTarget?.let { AddToPlaylistDialog(vm, it) }
    if (vm.showNewPlaylist) {
        NameDialog("New playlist", "", { vm.showNewPlaylist = false; vm.newPlaylistFor = null }) { name ->
            vm.createPlaylist(name, vm.newPlaylistFor)
            vm.showNewPlaylist = false
            vm.newPlaylistFor = null
        }
    }
    if (vm.showSleep) SleepDialog(vm)
    if (vm.showSpeed) SpeedDialog(vm)
}
