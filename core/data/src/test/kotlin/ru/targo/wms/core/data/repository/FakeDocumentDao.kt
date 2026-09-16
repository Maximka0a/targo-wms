package ru.targo.wms.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import ru.targo.wms.core.database.document.DocumentDao
import ru.targo.wms.core.database.document.DocumentEntity

class FakeDocumentDao : DocumentDao {

    private val documents = MutableStateFlow<Map<String, DocumentEntity>>(emptyMap())

    fun setDocument(entity: DocumentEntity) {
        documents.value = documents.value + (entity.id to entity)
    }

    override fun observeById(id: String): Flow<DocumentEntity?> = documents.map { it[id] }

    override suspend fun getById(id: String): DocumentEntity? = documents.value[id]

    override fun observeAll(): Flow<List<DocumentEntity>> = documents.map { it.values.toList() }

    override suspend fun upsert(document: DocumentEntity) {
        setDocument(document)
    }

    override suspend fun update(document: DocumentEntity) {
        setDocument(document)
    }
}
