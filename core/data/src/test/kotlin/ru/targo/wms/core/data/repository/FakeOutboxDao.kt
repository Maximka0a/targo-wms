package ru.targo.wms.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import ru.targo.wms.core.database.outbox.OutboxDao
import ru.targo.wms.core.database.outbox.OutboxEntity
import ru.targo.wms.core.database.outbox.OutboxStatus

class FakeOutboxDao : OutboxDao {

    private val entries = MutableStateFlow<List<OutboxEntity>>(emptyList())

    val all: List<OutboxEntity> get() = entries.value

    override suspend fun getByStatus(status: OutboxStatus): List<OutboxEntity> =
        entries.value.filter { it.status == status }

    override suspend fun getByStatuses(statuses: List<OutboxStatus>): List<OutboxEntity> =
        entries.value.filter { it.status in statuses }

    override fun observeAll(): Flow<List<OutboxEntity>> = entries

    override suspend fun insert(entity: OutboxEntity) {
        entries.value = entries.value + entity
    }

    override suspend fun update(entity: OutboxEntity) {
        entries.value = entries.value.map { if (it.operationId == entity.operationId) entity else it }
    }

    override suspend fun delete(operationId: String) {
        entries.value = entries.value.filterNot { it.operationId == operationId }
    }
}
