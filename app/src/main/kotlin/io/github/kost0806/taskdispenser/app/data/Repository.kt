package io.github.kost0806.taskdispenser.app.data

import com.google.firebase.firestore.FirebaseFirestore
import io.github.kost0806.taskdispenser.core.dispense.DrawState
import io.github.kost0806.taskdispenser.core.dispense.Gacha
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.store.DeviceDoc
import io.github.kost0806.taskdispenser.core.store.ItemDoc
import io.github.kost0806.taskdispenser.core.store.TdJson
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.datetime.Clock
import java.security.SecureRandom

/** 연결된 기기 한 줄. */
data class Device(val uid: String, val name: String, val code: String, val createdAt: Long, val lastUsedAt: Long?)

/** 방금 만든 연결 코드. */
data class PairCode(val code: String, val expiresAt: Long)

/**
 * Firestore 읽고 쓰기 (주인 계정). 경로·문서 모양은 core 의 store/Docs.kt, 권한은 firebase/firestore.rules.
 * 오프라인이어도 Firestore 캐시로 읽고 쓰고, 연결되면 맞춘다(뽑기 트랜잭션만 온라인 필요).
 */
class Repository(private val db: FirebaseFirestore, private val owner: String) {
    private val itemsCol = db.collection("users").document(owner).collection("items")
    private val drawRef = db.collection("users").document(owner).collection("state").document("draw")
    private val devicesCol = db.collection("users").document(owner).collection("devices")
    private val gacha = Gacha()
    private val random = SecureRandom()

    fun items(): Flow<List<Item>> = callbackFlow {
        val reg = itemsCol.addSnapshotListener { snap, e ->
            if (e != null) {
                close(e)
                return@addSnapshotListener
            }
            trySend(snap?.documents.orEmpty().map { ItemDoc.fromMap(it.id, it.data.orEmpty()).toItem() })
        }
        awaitClose { reg.remove() }
    }

    fun drawState(): Flow<DrawState?> = callbackFlow {
        val reg = drawRef.addSnapshotListener { snap, e ->
            if (e != null) {
                close(e)
                return@addSnapshotListener
            }
            trySend(snap?.data?.let(::decodeDraw))
        }
        awaitClose { reg.remove() }
    }

    fun devices(): Flow<List<Device>> = callbackFlow {
        val reg = devicesCol.addSnapshotListener { snap, e ->
            if (e != null) {
                close(e)
                return@addSnapshotListener
            }
            trySend(
                snap?.documents.orEmpty().map { d ->
                    val doc = TdJson.decodeFromJsonElement(DeviceDoc.serializer(), d.data.orEmpty().toJsonElement())
                    Device(d.id, doc.name, doc.code, doc.createdAt, doc.lastUsedAt)
                }.sortedByDescending { it.lastUsedAt ?: it.createdAt },
            )
        }
        awaitClose { reg.remove() }
    }

    fun newId(): String = itemsCol.document().id

    /**
     * 항목을 통째로 쓴다(만들기·고치기·완료·미루기). 서버 응답을 기다리지 않는다:
     * 오프라인이어도 캐시에 바로 쓰여 화면이 바뀌고, 연결되면 올라간다. 거절되면 onError.
     */
    fun put(item: Item, onError: (Exception) -> Unit) {
        itemsCol.document(item.id).set(ItemDoc.of(item).toMap()).addOnFailureListener(onError)
    }

    fun delete(id: String, onError: (Exception) -> Unit) {
        itemsCol.document(id).delete().addOnFailureListener(onError)
    }

    /**
     * 뽑기 / 다시 뽑기. 상태 문서를 트랜잭션으로 써서 봇 웹과 동시에 눌러도 하나만 남는다.
     * 뽑을 게 없거나 다시 뽑기를 다 썼으면 null.
     */
    suspend fun draw(items: List<Item>, reroll: Boolean): DrawState? =
        db.runTransaction { tx ->
            val snap = tx.get(drawRef)
            val state = snap.data?.let(::decodeDraw)
            val now = Clock.System.now()
            val rand = random.nextDouble()
            val outcome = if (reroll) {
                state?.let { gacha.reroll(items, it, now, rand, by = "app") }
            } else {
                gacha.draw(items, now, rand, previous = state, by = "app")
            }
            if (outcome != null) tx.set(drawRef, encodeDraw(outcome.state))
            outcome?.state
        }.await()

    /** 연결 코드 8자리 만들기(5분, 한 번). 드물게 같은 코드가 이미 있으면 다른 코드로 다시. */
    suspend fun createPairCode(deviceName: String = "pickle"): PairCode {
        repeat(3) {
            val code = (0 until 8).joinToString("") { random.nextInt(10).toString() }
            val expiresAt = Clock.System.now().toEpochMilliseconds() + 5 * 60 * 1000 - 5_000
            val ok = runCatching {
                db.collection("pairCodes").document(code)
                    .set(mapOf("owner" to owner, "device" to deviceName, "expires_at" to expiresAt)).await()
            }.isSuccess
            if (ok) return PairCode(code, expiresAt)
        }
        error("연결 코드를 만들지 못했어요. 인터넷 연결을 확인하고 다시 해 주세요.")
    }

    /** 지난 연결 코드 정리(앱을 열 때). 실패해도 상관없다. */
    suspend fun cleanupPairCodes() {
        runCatching {
            val now = Clock.System.now().toEpochMilliseconds()
            val snap = db.collection("pairCodes").whereEqualTo("owner", owner).get().await()
            snap.documents.filter { (it.getLong("expires_at") ?: 0) < now || it.contains("claimed_by") }
                .forEach { it.reference.delete() }
        }
    }

    suspend fun removeDevice(uid: String) {
        devicesCol.document(uid).delete().await()
    }

    private fun decodeDraw(map: Map<String, Any?>): DrawState? =
        runCatching { TdJson.decodeFromJsonElement(DrawState.serializer(), map.toJsonElement()) }.getOrNull()

    private fun encodeDraw(state: DrawState): Map<String, Any?> =
        @Suppress("UNCHECKED_CAST")
        (TdJson.encodeToJsonElement(DrawState.serializer(), state).toFirestore() as Map<String, Any?>)

    companion object {
        /** 처음 로그인한 구글 계정이 주인이 된다. 이미 다른 주인이 있으면 false. */
        suspend fun claimOwner(db: FirebaseFirestore, uid: String): Boolean {
            val ref = db.collection("config").document("owner")
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(mapOf("uid" to uid, "created_at" to Clock.System.now().toEpochMilliseconds())).await()
                return true
            }
            return snap.getString("uid") == uid
        }
    }
}
