package io.github.kost0806.taskdispenser.app.data

import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertNotEquals

class OwnerCheckTest {
    private fun firestore(code: Code) = FirebaseFirestoreException("test", code)

    @Test
    fun `permission denied points to deploying the security rules`() {
        val text = ownerCheckFailure(firestore(Code.PERMISSION_DENIED))

        assertContains(text, "보안 규칙")
        assertContains(text, "deploy.mjs")
    }

    @Test
    fun `unreachable firestore points to the internet connection`() {
        val unavailable = ownerCheckFailure(firestore(Code.UNAVAILABLE))
        val timeout = ownerCheckFailure(firestore(Code.DEADLINE_EXCEEDED))

        assertContains(unavailable, "인터넷")
        assertContains(timeout, "인터넷")
    }

    @Test
    fun `other errors get a generic retry message, not a network or rules hint`() {
        val text = ownerCheckFailure(IllegalStateException("boom"))

        assertNotEquals(ownerCheckFailure(firestore(Code.PERMISSION_DENIED)), text)
        assertNotEquals(ownerCheckFailure(firestore(Code.UNAVAILABLE)), text)
        assertContains(text, "다시")
    }
}
