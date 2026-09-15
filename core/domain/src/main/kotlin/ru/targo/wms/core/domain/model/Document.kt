package ru.targo.wms.core.domain.model

import java.time.Instant

enum class DocumentType {
    RECEIVING,
    INVENTORY
}

enum class DocumentStatus {
    NEW,
    IN_PROGRESS,
    COMPLETED,
    COMPLETED_WITH_DISCREPANCY,
    PENDING_REVIEW,
    APPROVED,
    REJECTED
}

data class Document(
    val id: String,
    val type: DocumentType,
    val status: DocumentStatus,
    val title: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val lines: List<DocumentLine>
)

/**
 * planQty = null — свободная инвентаризация без заранее заданного плана (сравнение со
 * снапшотом системных остатков происходит отдельно, на момент закрытия документа).
 */
data class DocumentLine(
    val id: Long,
    val documentId: String,
    val sku: String,
    val cellCode: String?,
    val planQty: Int?,
    val factQty: Int
)
