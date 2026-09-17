package ru.targo.wms

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import ru.targo.wms.core.sync.SyncScheduling
import ru.targo.wms.debug.DevDataSeeder
import ru.targo.wms.di.ApplicationScope
import javax.inject.Inject

@HiltAndroidApp
class TargoApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var devDataSeeder: DevDataSeeder

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Inject
    lateinit var hiltWorkerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(hiltWorkerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch { devDataSeeder.seedIfEmpty() }
        SyncScheduling.enqueuePeriodicSync(WorkManager.getInstance(this))
    }
}
