package io.github.kost0806.taskdispenser.app.sync

import io.github.kost0806.taskdispenser.core.api.ApiJson
import io.github.kost0806.taskdispenser.core.api.ItemDto
import io.github.kost0806.taskdispenser.core.api.SyncPullResponse
import io.github.kost0806.taskdispenser.core.api.SyncPushRequest
import io.github.kost0806.taskdispenser.core.api.SyncPushResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 서버 /v1/sync 호출. 의존성을 줄이려고 HttpURLConnection 으로 구현. */
class SyncClient(private val baseUrl: String, private val token: String) {

    suspend fun pull(since: Long): SyncPullResponse =
        ApiJson.decodeFromString(SyncPullResponse.serializer(), request("GET", "/v1/sync?since=$since", null))

    suspend fun push(items: List<ItemDto>): SyncPushResponse {
        val body = ApiJson.encodeToString(SyncPushRequest.serializer(), SyncPushRequest(items))
        return ApiJson.decodeFromString(SyncPushResponse.serializer(), request("POST", "/v1/sync", body))
    }

    private suspend fun request(method: String, path: String, body: String?): String = withContext(Dispatchers.IO) {
        val conn = URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 10_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Accept", "application/json")
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IOException("HTTP $code ${text.take(200)}")
            text
        } finally {
            conn.disconnect()
        }
    }
}
