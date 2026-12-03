package io.github.kost0806.taskdispenser.app.data

import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code

/**
 * 주인 확인(config/owner 읽고 쓰기)이 실패했을 때 사람에게 보여 줄 말.
 * "주인이 아니에요"와 섞이지 않게, 왜 확인을 못 했는지만 말한다.
 * 저장소의 규칙(firebase/firestore.rules)은 로그인한 사람에게 config/owner 읽기를 허락하므로,
 * 여기서 권한 거부가 나면 규칙이 아직 안 올라갔거나 예전 것이다.
 */
fun ownerCheckFailure(e: Throwable): String = when ((e as? FirebaseFirestoreException)?.code) {
    Code.PERMISSION_DENIED ->
        "Firestore 보안 규칙이 아직 올라가지 않았어요. 저장소에서 node scripts/deploy.mjs 를 돌린 뒤 다시 해 주세요."
    Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED ->
        "Firestore 에 닿지 못했어요. 인터넷 연결을 확인하고 다시 해 주세요."
    else -> "주인인지 확인하지 못했어요. 잠시 뒤 다시 해 주세요."
}
