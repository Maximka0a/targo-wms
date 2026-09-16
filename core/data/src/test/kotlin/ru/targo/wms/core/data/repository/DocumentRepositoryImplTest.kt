package ru.targo.wms.core.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.targo.wms.core.database.document.DocumentEntity
import ru.targo.wms.core.database.document.DocumentLineEntity
import ru.targo.wms.core.database.document.DocumentStatus as DbDocumentStatus
import ru.targo.wms.core.database.document.DocumentType as DbDocumentType
import ru.targo.wms.core.domain.model.DocumentStatus
import java.time.Instant

class DocumentRepositoryImplTest {

    private val documentDao = FakeDocumentDao()
    private val lineDao = FakeDocumentLineDao()
    private val repository = DocumentRepositoryImpl(documentDao, lineDao)

    @Test
    fun `observeDocument combines document with its lines`() = runTest {
        documentDao.setDocument(sampleDocument())
        lineDao.setLines(listOf(sampleLine(id = 1, factQty = 3)))

        val document = repository.observeDocument("doc-1").first()

        assertEquals(1, document?.lines?.size)
        assertEquals(3, document?.lines?.first()?.factQty)
    }

    @Test
    fun `observeAll does not load lines for the list view`() = runTest {
        documentDao.setDocument(sampleDocument())
        lineDao.setLines(listOf(sampleLine(id = 1, factQty = 3)))

        val documents = repository.observeAll().first()

        assertEquals(0, documents.single().lines.size)
    }

    @Test
    fun `updateLineFactQty applies a delta, not an absolute value`() = runTest {
        lineDao.setLines(listOf(sampleLine(id = 1, factQty = 3)))

        repository.updateLineFactQty(lineId = 1, delta = 2)

        val line = lineDao.observeByDocument("doc-1").first().single()
        assertEquals(5, line.factQty)
    }

    @Test
    fun `closeDocument maps domain status to entity status`() = runTest {
        documentDao.setDocument(sampleDocument())

        repository.closeDocument("doc-1", DocumentStatus.COMPLETED)

        val updated = documentDao.getById("doc-1")
        assertEquals(DbDocumentStatus.COMPLETED, updated?.status)
    }

    private fun sampleDocument() = DocumentEntity(
        id = "doc-1",
        type = DbDocumentType.RECEIVING,
        status = DbDocumentStatus.NEW,
        title = "Test",
        createdAt = Instant.now(),
        updatedAt = Instant.now()
    )

    private fun sampleLine(id: Long, factQty: Int) = DocumentLineEntity(
        id = id,
        documentId = "doc-1",
        sku = "SKU-1",
        cellCode = null,
        planQty = 5,
        factQty = factQty
    )
}
