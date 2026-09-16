package ru.targo.wms.core.network.dto

/**
 * Строка документа в Firestore, хранится в подколлекции "documents/{documentId}/lines".
 * Id документа Firestore для строки — sku: в рамках одного документа предполагается одна
 * строка на SKU, поэтому повторная запись того же SKU перезаписывает строку, а не дублирует.
 */
data class DocumentLineDto(
    val sku: String = "",
    val cellCode: String? = null,
    val planQty: Int? = null,
    val factQty: Int = 0
)
