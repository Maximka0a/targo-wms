package ru.targo.wms.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import ru.targo.wms.core.database.document.DocumentLineDao
import ru.targo.wms.core.database.document.DocumentLineEntity

class FakeDocumentLineDao : DocumentLineDao {

    private val lines = MutableStateFlow<List<DocumentLineEntity>>(emptyList())

    fun setLines(value: List<DocumentLineEntity>) {
        lines.value = value
    }

    override fun observeByDocument(documentId: String): Flow<List<DocumentLineEntity>> =
        lines.map { list -> list.filter { it.documentId == documentId } }

    override suspend fun getByDocument(documentId: String): List<DocumentLineEntity> =
        lines.value.filter { it.documentId == documentId }

    override suspend fun insert(line: DocumentLineEntity): Long {
        lines.value = lines.value + line
        return line.id
    }

    override suspend fun insertAll(lines: List<DocumentLineEntity>) {
        this.lines.value = this.lines.value + lines
    }

    override suspend fun update(line: DocumentLineEntity) {
        lines.value = lines.value.map { if (it.id == line.id) line else it }
    }

    override suspend fun incrementFactQty(lineId: Long, delta: Int) {
        lines.value = lines.value.map {
            if (it.id == lineId) it.copy(factQty = it.factQty + delta) else it
        }
    }
}
