package com.vybe.app.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.vybe.app.VybeApp
import com.vybe.app.data.*
import com.vybe.app.playback.PlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx: Context = app
    private val repo = MediaRepository(app)
    private val dao = (app as VybeApp).db.dao()
    private var byId by mutableStateOf<Map<Long, Song>>(emptyMap())

    // ---------- library ----------
    var songs by mutableStateOf<List<Song>>(emptyList()); private set
    var loading by mutableStateOf(true); private set
    var sortKey by mutableStateOf(runCatching { SortKey.valueOf(Prefs.sortKey) }.getOrDefault(SortKey.TITLE)); private set
    var sortAsc by mutableStateOf(Prefs.sortAsc); private set
    var sorted by mutableStateOf<List<Song>>(emptyList()); private set
    var albums by mutableStateOf<List<Album>>(emptyList()); private set
    var artists by mutableStateOf<List<Artist>>(emptyList()); private set
    var folders by mutableStateOf<List<Folder>>(emptyList()); private set
    var recentAdded by mutableStateOf<List<Song>>(emptyList()); private set
    var favIds by mutableStateOf<List<Long>>(emptyList()); private set
    var playlists by mutableStateOf<List<PlaylistEntity>>(emptyList()); private set
    var playlistMap by mutableStateOf<Map<Long, List<Long>>>(emptyMap()); private set
    var historyIds by mutableStateOf<List<Long>>(emptyList()); private set

    val favSongs: List<Song> get() = favIds.mapNotNull { byId[it] }
    val recentPlayed: List<Song> get() = historyIds.mapNotNull { byId[it] }
    fun isFav(s: Song) = s.id in favIds

    // ---------- ui state ----------
    var tab by mutableIntStateOf(Prefs.lastTab)
    var libTab by mutableIntStateOf(Prefs.libTab)
    var amoled by mutableStateOf(Prefs.amoled)
    var detail by mutableStateOf<Detail?>(null)
    var showNow by mutableStateOf(false)
    var showEq by mutableStateOf(false)
    var showQueue by mutableStateOf(false)
    var showSleep by mutableStateOf(false)
    var showSpeed by mutableStateOf(false)
    var actionSong by mutableStateOf<Song?>(null)
    var infoSong by mutableStateOf<Song?>(null)
    var playlistTarget by mutableStateOf<Song?>(null)
    var showNewPlaylist by mutableStateOf(false)
    var newPlaylistFor by mutableStateOf<Song?>(null)
    var query by mutableStateOf("")
    var uiActive = true

    // ---------- player state ----------
    private var controller: MediaController? = null
    var nowId by mutableStateOf<Long?>(null); private set
    var isPlaying by mutableStateOf(false); private set
    var positionMs by mutableStateOf(0L); private set
    var durationMs by mutableStateOf(0L); private set
    var shuffle by mutableStateOf(false); private set
    var repeat by mutableIntStateOf(Player.REPEAT_MODE_OFF); private set
    var speed by mutableStateOf(1f); private set
    var queue by mutableStateOf<List<Song>>(emptyList()); private set
    var queueIndex by mutableIntStateOf(0); private set
    var lyrics by mutableStateOf<List<LrcLine>>(emptyList()); private set
    val currentSong: Song? get() = nowId?.let { byId[it] }

    private var restored = false
    private var lastLogged: Long? = null
    private var errStreak = 0
    private var debounce: Job? = null
    private var tickCount = 0

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            sync(player)
            if (events.contains(Player.EVENT_TIMELINE_CHANGED) ||
                events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)
            ) {
                refreshQueue(player)
                persist(player)
            }
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) {
                if (player.isPlaying) {
                    errStreak = 0
                    logHistory()
                } else persist(player)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            // Missing / corrupt file: skip it instead of getting stuck.
            val c = controller ?: return
            if (errStreak++ < 5 && c.hasNextMediaItem()) {
                c.seekToNextMediaItem()
                c.prepare()
                c.play()
            }
        }
    }

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            debounce?.cancel()
            debounce = viewModelScope.launch {
                delay(1500)
                refresh()
            }
        }
    }

    init {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                sync(c)
                refreshQueue(c)
                restoreIfNeeded()
            } catch (e: Exception) {
            }
        }, ContextCompat.getMainExecutor(app))

        ctx.contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)

        viewModelScope.launch { dao.favorites().collect { favIds = it } }
        viewModelScope.launch { dao.playlists().collect { playlists = it } }
        viewModelScope.launch {
            dao.allPlaylistSongs().collect { l -> playlistMap = l.groupBy({ it.playlistId }, { it.songId }) }
        }
        viewModelScope.launch { dao.history().collect { historyIds = it } }

        // position ticker: only while the UI is visible and music is playing
        viewModelScope.launch {
            while (true) {
                delay(500)
                val c = controller ?: continue
                if (uiActive && c.isPlaying) {
                    positionMs = c.currentPosition.coerceAtLeast(0)
                    if (++tickCount % 10 == 0) persistPos(c)
                }
            }
        }
    }

    // ---------- library ----------
    fun refresh() {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { repo.load() }
            songs = list
            rebuild()
            loading = false
            restoreIfNeeded()
        }
    }

    private fun titleCmp() = compareBy<Song>({ rankOf(it.title) }, { it.title.lowercase() })

    private fun sortSongs(list: List<Song>, key: SortKey, asc: Boolean): List<Song> {
        val t = titleCmp()
        val cmp: Comparator<Song> = when (key) {
            SortKey.TITLE -> t
            SortKey.ARTIST -> compareBy<Song> { it.artist.lowercase() }.then(t)
            SortKey.ALBUM -> compareBy<Song> { it.album.lowercase() }.then(t)
            SortKey.DURATION -> compareBy<Song> { it.durationMs }.then(t)
            SortKey.DATE -> compareBy<Song> { it.dateAdded }.then(t)
        }
        val s = list.sortedWith(cmp)
        return if (asc) s else s.reversed()
    }

    private fun rebuild() {
        byId = songs.associateBy { it.id }
        sorted = sortSongs(songs, sortKey, sortAsc)
        val t = titleCmp()
        albums = songs.groupBy { it.albumId }.map { (id, l) ->
            val f = l.first()
            Album(id, f.album, f.artist, l.sortedWith(t))
        }.sortedBy { it.name.lowercase() }
        artists = songs.groupBy { it.artist }.map { (n, l) -> Artist(n, l.sortedWith(t)) }
            .sortedBy { it.name.lowercase() }
        folders = songs.groupBy { it.folderPath }.map { (p, l) -> Folder(p, l.sortedWith(t)) }
            .sortedBy { it.name.lowercase() }
        recentAdded = songs.sortedByDescending { it.dateAdded }.take(100)
    }

    fun setSort(k: SortKey) {
        sortKey = k
        sortAsc = k != SortKey.DATE
        Prefs.sortKey = k.name
        Prefs.sortAsc = sortAsc
        sorted = sortSongs(songs, sortKey, sortAsc)
    }

    fun toggleSortDir() {
        sortAsc = !sortAsc
        Prefs.sortAsc = sortAsc
        sorted = sortSongs(songs, sortKey, sortAsc)
    }

    fun detailSongs(d: Detail): List<Song> = when (d.kind) {
        DetailKind.ALBUM -> albums.firstOrNull { it.id.toString() == d.key }?.songs.orEmpty()
        DetailKind.ARTIST -> artists.firstOrNull { it.name == d.key }?.songs.orEmpty()
        DetailKind.FOLDER -> folders.firstOrNull { it.path == d.key }?.songs.orEmpty()
        DetailKind.PLAYLIST -> playlistMap[d.key.toLongOrNull()].orEmpty().mapNotNull { byId[it] }
        DetailKind.RECENT_PLAYED -> recentPlayed
        DetailKind.RECENT_ADDED -> recentAdded
        DetailKind.FAVORITES -> favSongs
    }

    fun search(q: String): SearchResult {
        if (q.isBlank()) return SearchResult(emptyList(), emptyList(), emptyList(), emptyList())
        val l = q.trim().lowercase()
        return SearchResult(
            songs = sorted.filter {
                it.title.lowercase().contains(l) || it.artist.lowercase().contains(l) ||
                    it.album.lowercase().contains(l) || it.folderName.lowercase().contains(l)
            }.take(300),
            albums = albums.filter { it.name.lowercase().contains(l) }.take(10),
            artists = artists.filter { it.name.lowercase().contains(l) }.take(10),
            folders = folders.filter { it.name.lowercase().contains(l) }.take(10)
        )
    }

    fun selectTab(i: Int) { tab = i; Prefs.lastTab = i }
    fun selectLibTab(i: Int) { libTab = i; Prefs.libTab = i }
    fun applyAmoled(v: Boolean) { amoled = v; Prefs.amoled = v }

    // ---------- player sync ----------
    private fun sync(p: Player) {
        val newId = p.currentMediaItem?.mediaId?.toLongOrNull()
        if (newId != nowId) {
            nowId = newId
            loadLyrics(newId?.let { byId[it] })
        }
        isPlaying = p.isPlaying
        shuffle = p.shuffleModeEnabled
        repeat = p.repeatMode
        speed = p.playbackParameters.speed
        val d = p.duration
        durationMs = if (d > 0) d else currentSong?.durationMs ?: 0L
        positionMs = p.currentPosition.coerceAtLeast(0)
        queueIndex = p.currentMediaItemIndex
    }

    private fun refreshQueue(p: Player) {
        queue = (0 until p.mediaItemCount).mapNotNull { i ->
            p.getMediaItemAt(i).mediaId.toLongOrNull()?.let { byId[it] }
        }
    }

    private fun persist(p: Player) {
        if (p.mediaItemCount == 0) return
        Prefs.queue = (0 until p.mediaItemCount).joinToString(",") { p.getMediaItemAt(it).mediaId }
        persistPos(p)
    }

    private fun persistPos(p: Player) {
        Prefs.queueIndex = p.currentMediaItemIndex
        Prefs.queuePos = p.currentPosition.coerceAtLeast(0)
    }

    fun onUiStop() {
        uiActive = false
        controller?.let { persist(it) }
    }

    fun onUiStart() {
        uiActive = true
        controller?.let { sync(it) }
    }

    private fun logHistory() {
        val id = nowId ?: return
        if (id == lastLogged) return
        lastLogged = id
        viewModelScope.launch { dao.upsertHistory(HistoryEntity(id, System.currentTimeMillis())) }
    }

    private fun restoreIfNeeded() {
        val c = controller ?: return
        if (restored || songs.isEmpty()) return
        restored = true
        if (c.mediaItemCount > 0) return
        val ids = Prefs.queue.split(',').mapNotNull { it.toLongOrNull() }
        val list = ids.mapNotNull { byId[it] }
        if (list.isEmpty()) return
        val savedId = ids.getOrNull(Prefs.queueIndex)
        val idx = savedId?.let { sid -> list.indexOfFirst { it.id == sid } }?.takeIf { it >= 0 } ?: 0
        c.shuffleModeEnabled = Prefs.shuffle
        c.repeatMode = Prefs.repeat
        c.setPlaybackSpeed(Prefs.speed)
        c.setMediaItems(list.map { it.toMediaItem() }, idx, Prefs.queuePos)
        c.prepare()
    }

    // ---------- playback actions ----------
    fun play(list: List<Song>, index: Int, forceShuffle: Boolean = false) {
        val c = controller ?: return
        if (list.isEmpty()) return
        val i = index.coerceIn(0, list.lastIndex)
        // keep the queue to a sane size for very large libraries
        val start = (i - 200).coerceAtLeast(0)
        val end = (start + 1000).coerceAtMost(list.size)
        val sub = list.subList(start, end)
        if (forceShuffle) { c.shuffleModeEnabled = true; Prefs.shuffle = true }
        c.setMediaItems(sub.map { it.toMediaItem() }, i - start, 0L)
        c.prepare()
        c.play()
    }

    fun shuffleAll(list: List<Song>) {
        if (list.isEmpty()) return
        play(list, list.indices.random(), forceShuffle = true)
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            if (c.playbackState == Player.STATE_ENDED) c.seekTo(0)
            c.play()
        }
    }

    fun next() { controller?.seekToNext() }
    fun prev() { controller?.seekToPrevious() }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        positionMs = ms
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
        Prefs.shuffle = c.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val c = controller ?: return
        val n = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        c.repeatMode = n
        Prefs.repeat = n
    }

    fun changeSpeed(v: Float) {
        controller?.setPlaybackSpeed(v)
        speed = v
        Prefs.speed = v
    }

    fun playNext(s: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) play(listOf(s), 0)
        else c.addMediaItem(c.currentMediaItemIndex + 1, s.toMediaItem())
    }

    fun addToQueue(s: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) play(listOf(s), 0) else c.addMediaItem(s.toMediaItem())
    }

    fun skipTo(i: Int) {
        val c = controller ?: return
        c.seekToDefaultPosition(i)
        c.play()
    }

    fun removeFromQueue(i: Int) { controller?.removeMediaItem(i) }
    fun moveUp(i: Int) { if (i > 0) controller?.moveMediaItem(i, i - 1) }

    // ---------- favorites / playlists ----------
    fun toggleFav(s: Song) {
        viewModelScope.launch {
            if (s.id in favIds) dao.removeFavorite(s.id)
            else dao.addFavorite(FavoriteEntity(s.id, System.currentTimeMillis()))
        }
    }

    fun createPlaylist(name: String, andAdd: Song?) {
        val n = name.trim()
        if (n.isEmpty()) return
        viewModelScope.launch {
            val id = dao.insertPlaylist(PlaylistEntity(name = n))
            andAdd?.let { dao.addToPlaylist(PlaylistSongEntity(id, it.id, System.currentTimeMillis())) }
        }
    }

    fun renamePlaylist(id: Long, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { dao.renamePlaylist(id, name.trim()) }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            dao.clearPlaylist(id)
            dao.deletePlaylist(id)
        }
    }

    fun addToPlaylist(pid: Long, s: Song) {
        viewModelScope.launch { dao.addToPlaylist(PlaylistSongEntity(pid, s.id, System.currentTimeMillis())) }
    }

    fun removeFromPlaylist(pid: Long, s: Song) {
        viewModelScope.launch { dao.removeFromPlaylist(pid, s.id) }
    }

    fun clearHistory() {
        viewModelScope.launch { dao.clearHistory() }
    }

    // ---------- lyrics (.lrc) ----------
    private fun loadLyrics(s: Song?) {
        viewModelScope.launch {
            lyrics = if (s == null) emptyList() else withContext(Dispatchers.IO) { readLyrics(s) }
        }
    }

    private fun readLyrics(s: Song): List<LrcLine> {
        val own = File(ctx.filesDir, "lyrics/${s.id}.lrc")
        val side = File(s.path.substringBeforeLast('.', s.path) + ".lrc")
        val f = listOf(own, side).firstOrNull {
            runCatching { it.isFile && it.canRead() }.getOrDefault(false)
        } ?: return emptyList()
        return runCatching { Lrc.parse(f.readText()) }.getOrDefault(emptyList())
    }

    fun importLyrics(uri: Uri) {
        val s = currentSong ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    if (text != null) {
                        val dir = File(ctx.filesDir, "lyrics")
                        dir.mkdirs()
                        File(dir, "${s.id}.lrc").writeText(text)
                    }
                }
            }
            loadLyrics(currentSong)
        }
    }

    override fun onCleared() {
        ctx.contentResolver.unregisterContentObserver(observer)
        controller?.let {
            it.removeListener(listener)
            it.release()
        }
        controller = null
        super.onCleared()
    }
}
