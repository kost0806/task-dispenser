package io.github.kost0806.taskdispenser.app.data

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await

/** 사람에게 그대로 보여 줄 오류. */
class UserMessage(message: String) : Exception(message)

/**
 * 구글 계정으로 로그인 (Credential Manager → Firebase Auth).
 * Firebase 콘솔에서 Google 로그인을 켜면 google-services.json 에 웹 클라이언트 ID 가 들어오고,
 * 빌드할 때 default_web_client_id 문자열이 생긴다.
 */
suspend fun signInWithGoogle(activity: Activity) {
    val resId = activity.resources.getIdentifier("default_web_client_id", "string", activity.packageName)
    if (resId == 0) {
        throw UserMessage("Firebase 콘솔에서 Google 로그인을 켜고 google-services.json 을 다시 받아 넣어 주세요.")
    }
    val option = GetSignInWithGoogleOption.Builder(activity.getString(resId)).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    val result = try {
        CredentialManager.create(activity).getCredential(activity, request)
    } catch (e: GetCredentialCancellationException) {
        throw UserMessage("로그인을 취소했어요.")
    } catch (e: NoCredentialException) {
        throw UserMessage("이 휴대폰에 구글 계정이 없어요. 설정에서 구글 계정을 추가해 주세요.")
    }
    val cred = result.credential
    if (cred !is CustomCredential || cred.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        throw UserMessage("구글 계정 정보를 받지 못했어요. 다시 해 주세요.")
    }
    val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
}
