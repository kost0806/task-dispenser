package io.github.kost0806.taskdispenser.app.sync

import io.github.kost0806.taskdispenser.app.data.ItemRepository
import io.github.kost0806.taskdispenser.app.data.SettingsStore
import io.github.kost0806.taskdispenser.core.api.toDto
import io.github.kost0806.taskdispenser.core.api.toItem
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZoneId

sealed interface SyncResult {
    data object NotConfigured : SyncResult
    data class Success(val pushed: Int, val pulled: Int) : SyncResult
    data class Failure(val message: String) : SyncResult
}

/**
 * 동기화 한 사이클: (1) 로컬 dirty 항목 push → (2) 서버 cursor 이후 변경분 pull → (3) LWW 로 반영.
 * 봇이 서버에 넣은 항목은 (2)에서 내려온다.
 */
class SyncManager(
    private val repository: ItemRepository,
    private val settings: SettingsStore,
    private val zone: ZoneId,
) {
    private val mutex = Mutex()

    suspend fun syncNow(): SyncResult = mutex.withLock {
        if (!settings.isSyncConfigured) return SyncResult.NotConfigured
        val client = SyncClient(settings.serverUrl, settings.token)
        try {
            val dirty = repository.dirtyItems()
            if (dirty.isNotEmpty()) {
                client.push(dirty.map { it.toDto(zone) })
                repository.markClean(dirty)
            }
            val pull = client.pull(settings.syncCursor)
            val applied = repository.applyRemote(pull.items.map { it.toItem() })
            settings.syncCursor = pull.cursor
            settings.lastSyncAtMillis = repository.now().toEpochMilli()
            SyncResult.Success(pushed = dirty.size, pulled = applied)
        } catch (e: Exception) {
            SyncResult.Failure(e.message ?: e::class.java.simpleName)
        }
    }
}
