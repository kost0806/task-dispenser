package io.github.kost0806.taskdispenser.server

import io.github.kost0806.taskdispenser.server.auth.AuthService
import io.github.kost0806.taskdispenser.server.auth.SessionStore
import io.github.kost0806.taskdispenser.server.store.FileItemStore
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty

fun main() {
    val config = ServerConfig.fromEnv()
    val store = FileItemStore(config.dataFile)
    val service = DispenserService(store, config.zone)
    val auth = AuthService(config, SessionStore.forConfig(config))
    println(
        "task-dispenser 서버 시작: port=${config.port}, data=${config.dataFile ?: "(memory)"}, tz=${config.zone}, " +
            "password=${if (config.password != null) "설정됨" else "없음"}, tokens=${config.tokens.values}, " +
            "publicUrl=${config.publicUrl ?: "-"}",
    )
    embeddedServer(Netty, port = config.port, host = "0.0.0.0") {
        dispenserModule(config, service, auth)
    }.start(wait = true)
}
