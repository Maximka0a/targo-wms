package ru.targo.wms.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import ru.targo.wms.core.database.discrepancy.DiscrepancyActLineDao
import ru.targo.wms.core.database.discrepancy.DiscrepancyActLineEntity

class FakeDiscrepancyActLineDao : DiscrepancyActLineDao {

    private val lines = MutableStateFlow<List<DiscrepancyActLineEntity>>(emptyList())

    val all: List<DiscrepancyActLineEntity> get() = lines.value

    override suspend fun insertAll(lines: List<DiscrepancyActLineEntity>) {
        this.lines.value = this.lines.value + lines
    }

    override suspend fun getByDocument(documentId: String): List<DiscrepancyActLineEntity> =
        lines.value.filter { it.documentId == documentId }

    override fun observeByDocument(documentId: String): Flow<List<DiscrepancyActLineEntity>> =
        lines.map { list -> list.filter { it.documentId == documentId } }
}
