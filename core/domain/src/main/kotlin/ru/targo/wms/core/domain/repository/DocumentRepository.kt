package ru.targo.wms.core.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.targo.wms.core.domain.model.Document
import ru.targo.wms.core.domain.model.DocumentStatus

interface DocumentRepository {

    fun observeDocument(documentId: String): Flow<Document?>

    fun observeAll(): Flow<List<Document>>

    /** Атомарный дельта-инкремент факта по строке — не перезапись абсолютного значения. */
    suspend fun updateLineFactQty(lineId: Long, delta: Int)

    /**
     * Учёт скана без предустановленного плана (свободная инвентаризация): если строка для
     * этого SKU в документе уже есть — обычный дельта-инкремент факта, если нет — создаёт
     * новую строку на лету с planQty = null.
     */
    suspend fun recordFreeScan(documentId: String, sku: String, delta: Int)

    suspend fun closeDocument(documentId: String, status: DocumentStatus)
}
