package com.vybe.app.data

import android.content.Context
import android.provider.MediaStore

class MediaRepository(private val ctx: Context) {

    private fun clean(s: String?, fallback: String): String =
        if (s.isNullOrBlank() || s == "<unknown>") fallback else s.trim()

    /** Reads audio from MediaStore only — restricted/inaccessible folders are never touched. */
    fun load(): List<Song> {
        val out = ArrayList<Song>()
        val A = MediaStore.Audio.Media
        val proj = arrayOf(
            A._ID, A.TITLE, A.ARTIST, A.ALBUM, A.ALBUM_ID, A.DURATION, A.DATE_ADDED, A.DATA, A.SIZE
        )
        val sel = "${A.IS_MUSIC} != 0 AND ${A.DURATION} >= 10000"
        try {
            ctx.contentResolver.query(A.EXTERNAL_CONTENT_URI, proj, sel, null, null)?.use { c ->
                val iId = c.getColumnIndexOrThrow(A._ID)
                val iTitle = c.getColumnIndexOrThrow(A.TITLE)
                val iArtist = c.getColumnIndexOrThrow(A.ARTIST)
                val iAlbum = c.getColumnIndexOrThrow(A.ALBUM)
                val iAlbumId = c.getColumnIndexOrThrow(A.ALBUM_ID)
                val iDur = c.getColumnIndexOrThrow(A.DURATION)
                val iAdded = c.getColumnIndexOrThrow(A.DATE_ADDED)
                val iData = c.getColumnIndexOrThrow(A.DATA)
                val iSize = c.getColumnIndexOrThrow(A.SIZE)
                while (c.moveToNext()) {
                    val path = c.getString(iData) ?: ""
                    val fileName = path.substringAfterLast('/').substringBeforeLast('.')
                    out.add(
                        Song(
                            id = c.getLong(iId),
                            title = clean(c.getString(iTitle), fileName.ifBlank { "Unknown" }),
                            artist = clean(c.getString(iArtist), "Unknown artist"),
                            album = clean(c.getString(iAlbum), "Unknown album"),
                            albumId = c.getLong(iAlbumId),
                            durationMs = c.getLong(iDur),
                            dateAdded = c.getLong(iAdded),
                            path = path,
                            size = c.getLong(iSize)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // permission revoked or provider error: return what we have
        }
        return out
    }
}
