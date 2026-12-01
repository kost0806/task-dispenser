package io.github.kost0806.taskdispenser.app.data

import android.content.Context
import com.google.firebase.FirebaseApp

/** Firebase 가 설정됐는지(app/google-services.json 을 넣고 빌드했는지). */
object Backend {
    fun isConfigured(context: Context): Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    /** 봇 웹 주소: Firebase Hosting 기본 주소 https://<프로젝트>.web.app */
    fun botWebUrl(): String {
        val project = runCatching { FirebaseApp.getInstance().options.projectId }.getOrNull() ?: "내-프로젝트"
        return "https://$project.web.app"
    }
}
