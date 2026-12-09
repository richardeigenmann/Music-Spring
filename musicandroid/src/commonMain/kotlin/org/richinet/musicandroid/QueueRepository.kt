package org.richinet.musicandroid

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.richinet.musicandroid.db.MusicDatabase

data class PersistedQueueState(
    val tracks: List<Track>,
    val currentIndex: Int,
    val playlistName: String
)

class QueueRepository(
    private val database: MusicDatabase
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun loadQueue(): PersistedQueueState? {
        return try {
            val queries = database.musicDatabaseQueries
            val items = queries.selectAllQueueItems().executeAsList()
            if (items.isEmpty()) return null

            val tracks = items.mapNotNull { item ->
                runCatching { json.decodeFromString<Track>(item.trackJson) }.getOrNull()
            }
            if (tracks.isEmpty()) return null

            val metadata = queries.selectQueueMetadata().executeAsOneOrNull()
            val rawIndex = metadata?.currentIndex?.toInt() ?: 0
            val currentIndex = rawIndex.coerceIn(0, tracks.lastIndex)
            val playlistName = metadata?.playlistName ?: ""

            PersistedQueueState(
                tracks = tracks,
                currentIndex = currentIndex,
                playlistName = playlistName
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveQueue(tracks: List<Track>, currentIndex: Int, playlistName: String) {
        val queries = database.musicDatabaseQueries
        database.transaction {
            queries.clearQueueItems()
            tracks.forEachIndexed { index, track ->
                queries.insertQueueItem(
                    position = index.toLong(),
                    trackId = track.trackId,
                    trackJson = json.encodeToString(track)
                )
            }
            queries.upsertQueueMetadata(
                currentIndex = currentIndex.toLong(),
                playlistName = playlistName
            )
        }
    }
}
