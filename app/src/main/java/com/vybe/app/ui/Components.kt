package com.vybe.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vybe.app.data.*
import com.vybe.app.ui.theme.Brand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private val artCache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}
private val artMissing: MutableSet<String> = ConcurrentHashMap.newKeySet()

suspend fun loadArt(ctx: Context, s: Song, px: Int): Bitmap? = withContext(Dispatchers.IO) {
    val key = if (s.albumId > 0) "a${s.albumId}_$px" else "s${s.id}_$px"
    val hit = artCache.get(key)
    if (hit != null) return@withContext hit
    if (key in artMissing) return@withContext null
    val bm: Bitmap? = try {
        if (Build.VERSION.SDK_INT >= 29) ctx.contentResolver.loadThumbnail(s.uri, Size(px, px), null)
        else ctx.contentResolver.openInputStream(s.artUri)?.use { BitmapFactory.decodeStream(it) }
    } catch (e: Throwable) {
        null
    }
    if (bm != null) artCache.put(key, bm) else artMissing.add(key)
    bm
}

@Composable
fun Art(song: Song?, modifier: Modifier = Modifier, px: Int = 256, corner: Dp = 10.dp) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, song?.id, px) {
        value = if (song == null) null else loadArt(ctx, song, px)
    }
    Box(
        modifier.clip(RoundedCornerShape(corner)).background(Brand.Surface),
        contentAlignment = Alignment.Center
    ) {
        val b = bmp
        if (b != null) {
            Image(
                bitmap = b.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Rounded.MusicNote, null, tint = Brand.Emerald.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun SongRow(song: Song, current: Boolean, onClick: () -> Unit, onMore: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Art(song, Modifier.size(48.dp), px = 128)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                color = if (current) Brand.Lime else MaterialTheme.colorScheme.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontSize = 15.sp, fontWeight = FontWeight.Medium
            )
            Text(
                "${song.artist} · ${fmtTime(song.durationMs)}",
                color = Brand.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp
            )
        }
        IconButton(onClick = onMore) { Icon(Icons.Rounded.MoreVert, "More", tint = Brand.Muted) }
    }
}

@Composable
fun AlphaRail(
    letters: List<String>,
    active: String?,
    enabled: Set<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var h by remember { mutableIntStateOf(1) }
    val sel by rememberUpdatedState(onSelect)
    fun pick(y: Float) {
        val i = (y / h * letters.size).toInt().coerceIn(0, letters.lastIndex)
        sel(letters[i])
    }
    Column(
        modifier
            .width(22.dp)
            .fillMaxHeight()
            .onSizeChanged { h = it.height.coerceAtLeast(1) }
            .pointerInput(letters) { detectTapGestures(onTap = { pick(it.y) }) }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { pick(it.y) },
                    onVerticalDrag = { change, _ -> change.consume(); pick(change.position.y) }
                )
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        letters.forEach { l ->
            Text(
                l, fontSize = 10.sp, lineHeight = 10.sp,
                fontWeight = if (l == active) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    l == active -> Brand.Lime
                    l in enabled -> Brand.Muted
                    else -> Brand.Muted.copy(alpha = 0.3f)
                }
            )
        }
    }
}

/** Song list with optional A–Z rail (tap or drag to jump / fast-scroll). */
@Composable
fun SongList(
    vm: MainViewModel,
    songs: List<Song>,
    modifier: Modifier = Modifier,
    rail: Boolean = false,
    header: (@Composable () -> Unit)? = null
) {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val headerCount = if (header != null) 1 else 0
    val index = remember(songs, rail) {
        val m = HashMap<String, Int>()
        if (rail) songs.forEachIndexed { i, s ->
            val b = bucketOf(s.title)
            if (!m.containsKey(b)) m[b] = i
        }
        m
    }
    val active by remember(songs) {
        derivedStateOf {
            songs.getOrNull((state.firstVisibleItemIndex - headerCount).coerceAtLeast(0))
                ?.let { bucketOf(it.title) }
        }
    }
    Row(modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f).fillMaxHeight(), state = state) {
            if (header != null) item { header() }
            itemsIndexed(songs, key = { _, s -> s.id }) { i, s ->
                SongRow(
                    song = s,
                    current = vm.nowId == s.id,
                    onClick = { vm.play(songs, i) },
                    onMore = { vm.actionSong = s }
                )
            }
        }
        if (rail && index.isNotEmpty()) {
            AlphaRail(
                letters = ALPHA_INDEX,
                active = active,
                enabled = index.keys,
                onSelect = { letter ->
                    val start = ALPHA_INDEX.indexOf(letter)
                    val target = (start until ALPHA_INDEX.size).firstNotNullOfOrNull { index[ALPHA_INDEX[it]] }
                    if (target != null) scope.launch { state.scrollToItem(target + headerCount) }
                }
            )
        }
    }
}
