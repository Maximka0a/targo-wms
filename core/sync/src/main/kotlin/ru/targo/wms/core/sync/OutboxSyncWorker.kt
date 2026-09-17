package ru.targo.wms.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import ru.targo.wms.core.database.outbox.DocumentSyncPayload
import ru.targo.wms.core.database.outbox.OutboxDao
import ru.targo.wms.core.database.outbox.OutboxEntity
import ru.targo.wms.core.database.outbox.OutboxEntityType
import ru.targo.wms.core.database.outbox.OutboxStatus
import ru.targo.wms.core.network.datasource.DocumentNetworkDataSource
import ru.targo.wms.core.network.dto.DocumentLineDto
import ru.targo.wms.core.network.mapper.toDocumentStatus

/**
 * Вычитывает PENDING/FAILED записи из sync_outbox и отправляет каждую через
 * DocumentNetworkDataSource. FAILED — не терминальный статус: строка остаётся в очереди и
 * будет подхвачена следующим запуском воркера (по WorkManager backoff или по следующему
 * периодическому тику), пока не станет SYNCED. Ограничения на сеть и backoff настраиваются
 * на уровне WorkRequest в WorkManagerSyncScheduler/SyncScheduling, не здесь.
 */
@HiltWorker
class OutboxSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val outboxDao: OutboxDao,
    private val documentNetworkDataSource: DocumentNetworkDataSource
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val entries = outboxDao.getByStatuses(listOf(OutboxStatus.PENDING, OutboxStatus.FAILED))
        if (entries.isEmpty()) return Result.success()

        var anyFailed = false
        for (entry in entries) {
            if (!trySend(entry)) anyFailed = true
        }

        return if (anyFailed) Result.retry() else Result.success()
    }

    private suspend fun trySend(entry: OutboxEntity): Boolean {
        if (entry.entityType != OutboxEntityType.DOCUMENT) {
            // Пока core:sync умеет отправлять только результаты по документам — задел на
            // будущее, если у outbox появятся другие типы записей.
            return true
        }

        return try {
            val payload = DocumentSyncPayload.decode(entry.payload)
            val status = payload.status.toDocumentStatus()
                ?: return failEntry(entry)

            documentNetworkDataSource.sendDocumentResult(
                documentId = entry.entityId,
                status = status,
                lines = payload.lines.map {
                    DocumentLineDto(sku = it.sku, cellCode = null, planQty = null, factQty = it.factQty)
                }
            )

            outboxDao.update(entry.copy(status = OutboxStatus.SYNCED))
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failEntry(entry)
        }
    }

    private suspend fun failEntry(entry: OutboxEntity): Boolean {
        outboxDao.update(entry.copy(status = OutboxStatus.FAILED))
        return false
    }
}
