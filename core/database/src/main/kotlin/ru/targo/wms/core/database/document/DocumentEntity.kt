package ru.targo.wms.core.database.document

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

enum class DocumentType {
    RECEIVING,
    INVENTORY
}

/**
 * Общий набор статусов на оба сценария. Не все значения применимы к обоим типам документа
 * (PENDING_REVIEW/APPROVED/REJECTED — только для инвентаризации, COMPLETED_WITH_DISCREPANCY —
 * только для приёмки), но одно enum-поле проще для схемы, чем два статуса на тип документа.
 */
enum class DocumentStatus {
    NEW,
    IN_PROGRESS,
    COMPLETED,
    COMPLETED_WITH_DISCREPANCY,
    PENDING_REVIEW,
    APPROVED,
    REJECTED
}

/**
 * Id — строковый и совпадает с id документа в Firestore, а не автогенерируется локально:
 * документ приходит с сервера уже с идентификатором, и по нему же идёт синхронизация обратно.
 */
@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: String,
    val type: DocumentType,
    val status: DocumentStatus,
    val title: String,
    val createdAt: Instant,
    val updatedAt: Instant
)
