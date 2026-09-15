package ru.targo.wms.core.database.outbox

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

enum class OutboxEntityType {
    DOCUMENT,
    DOCUMENT_LINE
}

enum class OutboxStatus {
    PENDING,
    IN_PROGRESS,
    SYNCED,
    FAILED
}

/**
 * Журнал локальных изменений на отправку в Firestore. operationId — стабильный UUID,
 * генерируется на клиенте при создании операции и используется на бэкенде для идемпотентной
 * записи (повторная отправка того же operationId после ретрая WorkManager не должна
 * задвоить изменение).
 */
@Entity(tableName = "sync_outbox")
data class OutboxEntity(
    @PrimaryKey val operationId: String,
    val entityType: OutboxEntityType,
    val entityId: String,
    val payload: String,
    val status: OutboxStatus,
    val createdAt: Instant
)
