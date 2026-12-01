package io.github.kost0806.taskdispenser.app

import android.app.Application
import android.content.Context
import io.github.kost0806.taskdispenser.app.data.ItemRepository
import io.github.kost0806.taskdispenser.app.data.SettingsStore
import io.github.kost0806.taskdispenser.app.data.local.AppDatabase
import io.github.kost0806.taskdispenser.app.sync.SyncManager
import io.github.kost0806.taskdispenser.app.sync.SyncWorker
import io.github.kost0806.taskdispenser.core.dispense.Dispenser
import java.time.ZoneId

class TaskDispenserApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        SyncWorker.schedulePeriodic(this)
    }
}

/** 초안이라 DI 프레임워크 없이 수동 주입. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val zone: ZoneId = ZoneId.systemDefault()
    val settings = SettingsStore(appContext)
    private val database = AppDatabase.create(appContext)

    val repository = ItemRepository(
        dao = database.itemDao(),
        onLocalChange = { if (settings.isSyncConfigured) SyncWorker.syncSoon(appContext) },
    )
    val syncManager = SyncManager(repository, settings, zone)
    val dispenser = Dispenser(zone = zone)
}
