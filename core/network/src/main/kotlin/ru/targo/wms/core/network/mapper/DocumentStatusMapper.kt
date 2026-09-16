package ru.targo.wms.core.network.mapper

import ru.targo.wms.core.domain.model.DocumentStatus
import ru.targo.wms.core.domain.model.DocumentType

// Явный when в обе стороны, как и в core:data: новое значение enum без пары здесь просто
// не скомпилируется (в обратную сторону — от строки — компилятор не спасёт, поэтому там null
// на неизвестное значение, а не exception: статус мог прийти от версии бэкенда, ещё не знающей
// про новое значение).

fun DocumentType.toWireValue(): String = when (this) {
    DocumentType.RECEIVING -> "RECEIVING"
    DocumentType.INVENTORY -> "INVENTORY"
}

fun String.toDocumentType(): DocumentType? = when (this) {
    "RECEIVING" -> DocumentType.RECEIVING
    "INVENTORY" -> DocumentType.INVENTORY
    else -> null
}

fun DocumentStatus.toWireValue(): String = when (this) {
    DocumentStatus.NEW -> "NEW"
    DocumentStatus.IN_PROGRESS -> "IN_PROGRESS"
    DocumentStatus.COMPLETED -> "COMPLETED"
    DocumentStatus.COMPLETED_WITH_DISCREPANCY -> "COMPLETED_WITH_DISCREPANCY"
    DocumentStatus.PENDING_REVIEW -> "PENDING_REVIEW"
    DocumentStatus.APPROVED -> "APPROVED"
    DocumentStatus.REJECTED -> "REJECTED"
}

fun String.toDocumentStatus(): DocumentStatus? = when (this) {
    "NEW" -> DocumentStatus.NEW
    "IN_PROGRESS" -> DocumentStatus.IN_PROGRESS
    "COMPLETED" -> DocumentStatus.COMPLETED
    "COMPLETED_WITH_DISCREPANCY" -> DocumentStatus.COMPLETED_WITH_DISCREPANCY
    "PENDING_REVIEW" -> DocumentStatus.PENDING_REVIEW
    "APPROVED" -> DocumentStatus.APPROVED
    "REJECTED" -> DocumentStatus.REJECTED
    else -> null
}
