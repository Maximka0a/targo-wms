package ru.targo.wms

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import ru.targo.wms.debug.DevDataSeeder
import ru.targo.wms.di.ApplicationScope
import javax.inject.Inject

@HiltAndroidApp
class TargoApplication : Application() {

    @Inject
    lateinit var devDataSeeder: DevDataSeeder

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch { devDataSeeder.seedIfEmpty() }
    }
}
