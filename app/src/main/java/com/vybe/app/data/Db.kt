package com.vybe.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class FavoriteEntity(@PrimaryKey val songId: Long, val addedAt: Long)

@Entity(tableName = "playlists")
data class PlaylistEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(tableName = "playlist_songs", primaryKeys = ["playlistId", "songId"])
data class PlaylistSongEntity(val playlistId: Long, val songId: Long, val addedAt: Long)

@Entity(tableName = "history")
data class HistoryEntity(@PrimaryKey val songId: Long, val playedAt: Long)

@Dao
interface VybeDao {
    @Query("SELECT songId FROM favorites ORDER BY addedAt DESC")
    fun favorites(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(f: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE songId = :id")
    suspend fun removeFavorite(id: Long)

    @Query("SELECT * FROM playlists ORDER BY name COLLATE NOCASE")
    fun playlists(): Flow<List<PlaylistEntity>>

    @Insert
    suspend fun insertPlaylist(p: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :id")
    suspend fun clearPlaylist(id: Long)

    @Query("SELECT * FROM playlist_songs ORDER BY addedAt")
    fun allPlaylistSongs(): Flow<List<PlaylistSongEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addToPlaylist(e: PlaylistSongEntity)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :pid AND songId = :sid")
    suspend fun removeFromPlaylist(pid: Long, sid: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(h: HistoryEntity)

    @Query("SELECT songId FROM history ORDER BY playedAt DESC LIMIT 100")
    fun history(): Flow<List<Long>>

    @Query("DELETE FROM history")
    suspend fun clearHistory()
}

@Database(
    entities = [FavoriteEntity::class, PlaylistEntity::class, PlaylistSongEntity::class, HistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VybeDb : RoomDatabase() {
    abstract fun dao(): VybeDao

    companion object {
        fun build(ctx: Context): VybeDb =
            Room.databaseBuilder(ctx.applicationContext, VybeDb::class.java, "vybe.db").build()
    }
}
