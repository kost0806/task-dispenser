package io.github.kost0806.taskdispenser.server.store

import io.github.kost0806.taskdispenser.core.api.ApiJson
import io.github.kost0806.taskdispenser.core.api.ItemDto
import io.github.kost0806.taskdispenser.core.api.toDto
import io.github.kost0806.taskdispenser.core.api.toItem
import io.github.kost0806.taskdispenser.core.model.Item
import kotlinx.serialization.Serializable
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.ZoneOffset

/**
 * 항목 저장소. 변경될 때마다 단조 증가하는 revision을 붙여서 "since 이후 변경분" 동기화를 지원한다.
 * 삭제는 tombstone(deleted=true)으로 남긴다.
 */
interface ItemStore {
    val revision: Long
    fun get(id: String): Item?
    fun all(): List<Item>
    fun put(item: Item): Long
    fun changesSince(revision: Long): List<Item>
}

/**
 * 1인용 초안 저장소: 메모리 + JSON 파일 하나.
 * 수천 개 수준까지는 충분하다. 규모가 커지면 SQLite/Postgres 구현체로 교체 (PLANNING.md 로드맵).
 *
 * @param file null이면 메모리에만 저장(테스트용).
 */
class FileItemStore(private val file: Path?) : ItemStore {
    @Serializable
    private data class Entry(val rev: Long, val item: ItemDto)

    @Serializable
    private data class Snapshot(val revision: Long, val entries: List<Entry>)

    private val entries = LinkedHashMap<String, Pair<Item, Long>>()

    @Volatile
    override var revision: Long = 0
        private set

    init {
        if (file != null && Files.exists(file)) {
            val snap = ApiJson.decodeFromString(Snapshot.serializer(), Files.readString(file))
            snap.entries.forEach { entries[it.item.id] = it.item.toItem() to it.rev }
            revision = snap.revision
        }
    }

    @Synchronized
    override fun get(id: String): Item? = entries[id]?.first

    @Synchronized
    override fun all(): List<Item> = entries.values.map { it.first }

    @Synchronized
    override fun put(item: Item): Long {
        revision += 1
        entries[item.id] = item to revision
        persist()
        return revision
    }

    @Synchronized
    override fun changesSince(revision: Long): List<Item> =
        entries.values.filter { it.second > revision }.sortedBy { it.second }.map { it.first }

    private fun persist() {
        if (file == null) return
        val snap = Snapshot(revision, entries.values.map { (item, rev) -> Entry(rev, item.toDto(ZoneOffset.UTC)) })
        file.toAbsolutePath().parent?.let { Files.createDirectories(it) }
        val tmp = file.resolveSibling(file.fileName.toString() + ".tmp")
        Files.writeString(tmp, ApiJson.encodeToString(Snapshot.serializer(), snap))
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }
}
