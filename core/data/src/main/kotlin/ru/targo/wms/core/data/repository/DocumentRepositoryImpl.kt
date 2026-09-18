package ru.targo.wms.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.targo.wms.core.data.mapper.toDomain
import ru.targo.wms.core.data.mapper.toEntity
import ru.targo.wms.core.database.TransactionRunner
import ru.targo.wms.core.database.discrepancy.DiscrepancyActLineDao
import ru.targo.wms.core.database.document.DocumentDao
import ru.targo.wms.core.database.document.DocumentLineDao
import ru.targo.wms.core.database.document.DocumentLineEntity
import ru.targo.wms.core.database.outbox.DocumentSyncPayload
import ru.targo.wms.core.database.outbox.OutboxDao
import ru.targo.wms.core.database.outbox.OutboxEntity
import ru.targo.wms.core.database.outbox.OutboxEntityType
import ru.targo.wms.core.database.outbox.OutboxStatus
import ru.targo.wms.core.domain.model.Document
import ru.targo.wms.core.domain.model.DiscrepancyAct
import ru.targo.wms.core.domain.model.DocumentStatus
import ru.targo.wms.core.domain.repository.DocumentRepository
import ru.targo.wms.core.domain.sync.SyncScheduler
import java.time.Instant
import java.util.UUID

class DocumentRepositoryImpl(
    private val documentDao: DocumentDao,
    private val documentLineDao: DocumentLineDao,
    private val outboxDao: OutboxDao,
    private val discrepancyActLineDao: DiscrepancyActLineDao,
    private val transactionRunner: TransactionRunner,
    private val syncScheduler: SyncScheduler
) : DocumentRepository {

    override fun observeDocument(documentId: String): Flow<Document?> =
        combine(
            documentDao.observeById(documentId),
            documentLineDao.observeByDocument(documentId)
        ) { documentEntity, lineEntities ->
            documentEntity?.toDomain(lineEntities.map { it.toDomain() })
        }

    /** Список для экрана документов — строки сюда намеренно не подгружаются, только шапки. */
    override fun observeAll(): Flow<List<Document>> =
        documentDao.observeAll().map { documents ->
            documents.map { it.toDomain(lines = emptyList()) }
        }

    /**
     * Только локальный инкремент — outbox не трогаем на каждом скане. Дизайн синка (см.
     * core:network.DocumentNetworkDataSource.sendDocumentResult) шлёт итог по документу одним
     * батчем при закрытии, а не поштучно на каждое изменение факта.
     */
    override suspend fun updateLineFactQty(lineId: Long, delta: Int) {
        documentLineDao.incrementFactQty(lineId, delta)
    }

    /**
     * Транзакция нужна здесь, в отличие от updateLineFactQty: там инкремент атомарен уже на
     * уровне самого SQL-запроса по известному id, а тут решение "обновить или вставить" сперва
     * читает текущие строки — без транзакции два скана нового SKU подряд могли бы оба не
     * увидеть чужую вставку и создать две строки вместо одной.
     */
    override suspend fun recordFreeScan(documentId: String, sku: String, delta: Int) {
        transactionRunner.run {
            val existing = documentLineDao.getByDocument(documentId).find { it.sku == sku }
            if (existing != null) {
                documentLineDao.incrementFactQty(existing.id, delta)
            } else {
                documentLineDao.insert(
                    DocumentLineEntity(
                        documentId = documentId,
                        sku = sku,
                        cellCode = null,
                        planQty = null,
                        factQty = delta
                    )
                )
            }
        }
    }

    /**
     * Обновление статуса документа, сохранение построчного акта расхождений и постановка в
     * очередь на отправку — одна атомарная транзакция. Если бы это были отдельные запросы,
     * падение приложения между ними оставило бы документ закрытым локально, но без акта и без
     * записи в outbox о том, что результат вообще нужно отправить на сервер.
     */
    override suspend fun closeDocument(
        documentId: String,
        status: DocumentStatus,
        discrepancyAct: DiscrepancyAct
    ) {
        val wasClosed = transactionRunner.run {
            val document = documentDao.getById(documentId) ?: return@run false
            val lines = documentLineDao.getByDocument(documentId)

            val payload = DocumentSyncPayload(
                status = status.toEntity().name,
                lines = lines.map { DocumentSyncPayload.LineSnapshot(sku = it.sku, factQty = it.factQty) }
            )

            outboxDao.insert(
                OutboxEntity(
                    operationId = UUID.randomUUID().toString(),
                    entityType = OutboxEntityType.DOCUMENT,
                    entityId = documentId,
                    payload = payload.encode(),
                    status = OutboxStatus.PENDING,
                    createdAt = Instant.now()
                )
            )

            if (discrepancyAct.lines.isNotEmpty()) {
                discrepancyActLineDao.insertAll(discrepancyAct.lines.map { it.toEntity(documentId) })
            }

            documentDao.update(document.copy(status = status.toEntity(), updatedAt = Instant.now()))
            true
        }

        // Вне транзакции: постановка задачи в очередь WorkManager — не операция с БД, и не
        // должна блокировать/откатываться вместе с ней.
        if (wasClosed) {
            syncScheduler.requestImmediateSync()
        }
    }

    override fun observeDiscrepancyAct(documentId: String): Flow<DiscrepancyAct?> =
        discrepancyActLineDao.observeByDocument(documentId).map { lines ->
            if (lines.isEmpty()) null else lines.toDomain(documentId)
        }

    /**
     * Только статус — акт сам уже лежит в Room с момента закрытия документа (см.
     * closeDocument). Отдельной записи в outbox тут нет: применение решения супервайзера к
     * "официальным остаткам" в системе не предусмотрено (в проекте нет источника системных
     * остатков вообще, см. TECHNICAL_SPEC.md), поэтому решение остаётся локальным статусом.
     */
    override suspend fun reviewInventoryDocument(documentId: String, approved: Boolean) {
        val document = documentDao.getById(documentId) ?: return
        val status = if (approved) DocumentStatus.APPROVED else DocumentStatus.REJECTED
        documentDao.update(document.copy(status = status.toEntity(), updatedAt = Instant.now()))
    }
}
