package ru.targo.wms.core.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.targo.wms.core.domain.model.Document
import ru.targo.wms.core.domain.model.DocumentStatus

interface DocumentRepository {

    fun observeDocument(documentId: String): Flow<Document?>

    fun observeAll(): Flow<List<Document>>

    /** Атомарный дельта-инкремент факта по строке — не перезапись абсолютного значения. */
    suspend fun updateLineFactQty(lineId: Long, delta: Int)

    suspend fun closeDocument(documentId: String, status: DocumentStatus)
}
