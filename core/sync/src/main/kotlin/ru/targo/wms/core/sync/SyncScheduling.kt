package ru.targo.wms.core.sync

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import ru.targo.wms.core.domain.sync.SyncScheduler
import java.util.concurrent.TimeUnit
import javax.inject.Inject

private const val IMMEDIATE_SYNC_WORK_NAME = "outbox-immediate-sync"
private const val PERIODIC_SYNC_WORK_NAME = "outbox-periodic-sync"
private const val PERIODIC_SYNC_INTERVAL_MINUTES = 15L

/**
 * И немедленный, и периодический запрос ограничены Constraints(CONNECTED) — это и есть
 * "системный триггер по сети" в WorkManager: пока сети нет, задача просто ждёт, и запускается
 * сама, как только устройство снова онлайн, без отдельного ConnectivityManager-слушателя.
 */
private fun networkConstraints(): Constraints =
    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

class WorkManagerSyncScheduler @Inject constructor(
    private val workManager: WorkManager
) : SyncScheduler {

    override fun requestImmediateSync() {
        val request = OneTimeWorkRequestBuilder<OutboxSyncWorker>()
            .setConstraints(networkConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
            .build()

        // KEEP: если синк уже стоит в очереди, повторный запрос ничего не добавляет — когда он
        // выполнится, заберёт все PENDING/FAILED-строки разом, включая ту, что вызвала этот вызов.
        workManager.enqueueUniqueWork(IMMEDIATE_SYNC_WORK_NAME, ExistingWorkPolicy.KEEP, request)
    }
}

/** Подстраховка на случай, если немедленный запрос никогда не пришёл (например, приложение
 * убили сразу после записи в outbox, до вызова requestImmediateSync). */
object SyncScheduling {

    fun enqueuePeriodicSync(workManager: WorkManager) {
        val request = PeriodicWorkRequestBuilder<OutboxSyncWorker>(PERIODIC_SYNC_INTERVAL_MINUTES, TimeUnit.MINUTES)
            .setConstraints(networkConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
