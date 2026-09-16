package ru.targo.wms.core.data.mapper

import ru.targo.wms.core.database.document.DocumentEntity
import ru.targo.wms.core.database.document.DocumentLineEntity
import ru.targo.wms.core.database.document.DocumentStatus as DbDocumentStatus
import ru.targo.wms.core.database.document.DocumentType as DbDocumentType
import ru.targo.wms.core.domain.model.Document
import ru.targo.wms.core.domain.model.DocumentLine
import ru.targo.wms.core.domain.model.DocumentStatus
import ru.targo.wms.core.domain.model.DocumentType

// Явный when вместо DbDocumentType.valueOf(name): если кто-то добавит значение в одно enum-ы
// и забудет про второе, здесь будет ошибка компиляции, а не падение в рантайме.

fun DbDocumentType.toDomain(): DocumentType = when (this) {
    DbDocumentType.RECEIVING -> DocumentType.RECEIVING
    DbDocumentType.INVENTORY -> DocumentType.INVENTORY
}

fun DbDocumentStatus.toDomain(): DocumentStatus = when (this) {
    DbDocumentStatus.NEW -> DocumentStatus.NEW
    DbDocumentStatus.IN_PROGRESS -> DocumentStatus.IN_PROGRESS
    DbDocumentStatus.COMPLETED -> DocumentStatus.COMPLETED
    DbDocumentStatus.COMPLETED_WITH_DISCREPANCY -> DocumentStatus.COMPLETED_WITH_DISCREPANCY
    DbDocumentStatus.PENDING_REVIEW -> DocumentStatus.PENDING_REVIEW
    DbDocumentStatus.APPROVED -> DocumentStatus.APPROVED
    DbDocumentStatus.REJECTED -> DocumentStatus.REJECTED
}

fun DocumentStatus.toEntity(): DbDocumentStatus = when (this) {
    DocumentStatus.NEW -> DbDocumentStatus.NEW
    DocumentStatus.IN_PROGRESS -> DbDocumentStatus.IN_PROGRESS
    DocumentStatus.COMPLETED -> DbDocumentStatus.COMPLETED
    DocumentStatus.COMPLETED_WITH_DISCREPANCY -> DbDocumentStatus.COMPLETED_WITH_DISCREPANCY
    DocumentStatus.PENDING_REVIEW -> DbDocumentStatus.PENDING_REVIEW
    DocumentStatus.APPROVED -> DbDocumentStatus.APPROVED
    DocumentStatus.REJECTED -> DbDocumentStatus.REJECTED
}

fun DocumentLineEntity.toDomain(): DocumentLine = DocumentLine(
    id = id,
    documentId = documentId,
    sku = sku,
    cellCode = cellCode,
    planQty = planQty,
    factQty = factQty
)

fun DocumentEntity.toDomain(lines: List<DocumentLine>): Document = Document(
    id = id,
    type = type.toDomain(),
    status = status.toDomain(),
    title = title,
    createdAt = createdAt,
    updatedAt = updatedAt,
    lines = lines
)
