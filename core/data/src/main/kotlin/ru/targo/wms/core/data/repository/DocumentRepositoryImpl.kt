package ru.targo.wms.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.targo.wms.core.data.mapper.toDomain
import ru.targo.wms.core.data.mapper.toEntity
import ru.targo.wms.core.database.document.DocumentDao
import ru.targo.wms.core.database.document.DocumentLineDao
import ru.targo.wms.core.domain.model.Document
import ru.targo.wms.core.domain.model.DocumentStatus
import ru.targo.wms.core.domain.repository.DocumentRepository
import java.time.Instant

class DocumentRepositoryImpl(
    private val documentDao: DocumentDao,
    private val documentLineDao: DocumentLineDao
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

    override suspend fun updateLineFactQty(lineId: Long, delta: Int) {
        documentLineDao.incrementFactQty(lineId, delta)
    }

    override suspend fun closeDocument(documentId: String, status: DocumentStatus) {
        val document = documentDao.getById(documentId) ?: return
        documentDao.update(document.copy(status = status.toEntity(), updatedAt = Instant.now()))
    }
}
