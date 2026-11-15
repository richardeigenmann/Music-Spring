package org.richinet.musicandroid

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue

data class DownloadTask(
    val trackId: Long,
    val fileId: Long,
    val fileName: String,
    val trackTitle: String = "",
    val artist: String = ""
)

class DownloadQueueManager : DownloadQueueStatus {
    private val queue = ConcurrentLinkedQueue<DownloadTask>()
    private val _enqueuedIds = MutableStateFlow<Set<Long>>(emptySet())
    val enqueuedIds = _enqueuedIds.asStateFlow()

    private val _activeCount = MutableStateFlow(0)
    override val activeCount = _activeCount.asStateFlow()

    private val _totalCount = MutableStateFlow(0)
    override val totalCount = _totalCount.asStateFlow()

    private val activeTasksMap = java.util.concurrent.ConcurrentHashMap<Long, DownloadTask>()
    private val _activeTasks = MutableStateFlow<Map<Long, DownloadTask>>(emptyMap())
    val activeTasks = _activeTasks.asStateFlow()

    private val _queuedTasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val queuedTasks = _queuedTasks.asStateFlow()

    fun enqueue(tracks: List<Track>) {
        val tasks = tracks.mapNotNull { track ->
            val file = track.files.firstOrNull() ?: return@mapNotNull null
            DownloadTask(
                trackId = track.trackId,
                fileId = file.fileId,
                fileName = file.fileName,
                trackTitle = track.trackName,
                artist = track.getArtist()
            )
        }
        queue.addAll(tasks)
        updateQueueState()
    }

    fun getQueuedTasks(): List<DownloadTask> {
        return queue.toList()
    }

    fun next(): DownloadTask? {
        val task = queue.poll()
        updateQueueState()
        return task
    }

    fun markActive(task: DownloadTask, active: Boolean) {
        if (active) {
            _activeCount.value++
            activeTasksMap[task.trackId] = task
        } else {
            _activeCount.value--
            activeTasksMap.remove(task.trackId)
        }
        _activeTasks.value = activeTasksMap.toMap()
        _totalCount.value = _activeCount.value + queue.size
    }

    fun clearAll() {
        queue.clear()
        updateQueueState()
    }

    private fun updateQueueState() {
        val list = queue.toList()
        _queuedTasks.value = list
        _enqueuedIds.value = list.map { it.trackId }.toSet()
        _totalCount.value = _activeCount.value + list.size
    }

    fun isEmpty() = queue.isEmpty()
}
