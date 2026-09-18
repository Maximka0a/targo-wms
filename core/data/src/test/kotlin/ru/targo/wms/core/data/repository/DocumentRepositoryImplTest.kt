package ru.targo.wms.core.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.targo.wms.core.database.document.DocumentEntity
import ru.targo.wms.core.database.document.DocumentLineEntity
import ru.targo.wms.core.database.document.DocumentStatus as DbDocumentStatus
import ru.targo.wms.core.database.document.DocumentType as DbDocumentType
import ru.targo.wms.core.database.outbox.DocumentSyncPayload
import ru.targo.wms.core.database.outbox.OutboxEntityType
import ru.targo.wms.core.database.outbox.OutboxStatus
import ru.targo.wms.core.domain.model.DiscrepancyAct
import ru.targo.wms.core.domain.model.DiscrepancyType
import ru.targo.wms.core.domain.model.DocumentStatus
import ru.targo.wms.core.domain.model.LineDiscrepancy
import java.time.Instant

class DocumentRepositoryImplTest {

    private val documentDao = FakeDocumentDao()
    private val lineDao = FakeDocumentLineDao()
    private val outboxDao = FakeOutboxDao()
    private val discrepancyActLineDao = FakeDiscrepancyActLineDao()
    private val syncScheduler = FakeSyncScheduler()
    private val repository = DocumentRepositoryImpl(
        documentDao,
        lineDao,
        outboxDao,
        discrepancyActLineDao,
        FakeTransactionRunner(),
        syncScheduler
    )

    private val emptyAct = DiscrepancyAct(documentId = "doc-1", lines = emptyList())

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
    fun `updateLineFactQty does not enqueue an outbox entry`() = runTest {
        lineDao.setLines(listOf(sampleLine(id = 1, factQty = 3)))

        repository.updateLineFactQty(lineId = 1, delta = 2)

        assertTrue(outboxDao.all.isEmpty())
    }

    @Test
    fun `recordFreeScan creates a new line with null planQty when the SKU is not in the document`() = runTest {
        repository.recordFreeScan("doc-1", sku = "SKU-9", delta = 1)

        val line = lineDao.observeByDocument("doc-1").first().single()
        assertEquals("SKU-9", line.sku)
        assertEquals(null, line.planQty)
        assertEquals(1, line.factQty)
    }

    @Test
    fun `recordFreeScan increments the existing line instead of duplicating it`() = runTest {
        lineDao.setLines(listOf(sampleLine(id = 1, factQty = 3)))

        repository.recordFreeScan("doc-1", sku = "SKU-1", delta = 2)

        val lines = lineDao.observeByDocument("doc-1").first()
        assertEquals(1, lines.size)
        assertEquals(5, lines.single().factQty)
    }

    @Test
    fun `closeDocument maps domain status to entity status`() = runTest {
        documentDao.setDocument(sampleDocument())

        repository.closeDocument("doc-1", DocumentStatus.COMPLETED, emptyAct)

        val updated = documentDao.getById("doc-1")
        assertEquals(DbDocumentStatus.COMPLETED, updated?.status)
    }

    @Test
    fun `closeDocument enqueues an outbox entry with the final line snapshot`() = runTest {
        documentDao.setDocument(sampleDocument())
        lineDao.setLines(listOf(sampleLine(id = 1, factQty = 7)))

        repository.closeDocument("doc-1", DocumentStatus.COMPLETED_WITH_DISCREPANCY, emptyAct)

        val entry = outboxDao.all.single()
        assertEquals("doc-1", entry.entityId)
        assertEquals(OutboxEntityType.DOCUMENT, entry.entityType)
        assertEquals(OutboxStatus.PENDING, entry.status)

        val payload = DocumentSyncPayload.decode(entry.payload)
        assertEquals("COMPLETED_WITH_DISCREPANCY", payload.status)
        assertEquals(7, payload.lines.single().factQty)
        assertEquals("SKU-1", payload.lines.single().sku)
    }

    @Test
    fun `closeDocument does nothing when the document does not exist`() = runTest {
        repository.closeDocument("missing-doc", DocumentStatus.COMPLETED, emptyAct)

        assertTrue(outboxDao.all.isEmpty())
        assertEquals(0, syncScheduler.immediateSyncRequestCount)
    }

    @Test
    fun `closeDocument requests an immediate sync after enqueueing the outbox entry`() = runTest {
        documentDao.setDocument(sampleDocument())

        repository.closeDocument("doc-1", DocumentStatus.COMPLETED, emptyAct)

        assertEquals(1, syncScheduler.immediateSyncRequestCount)
    }

    @Test
    fun `closeDocument persists the discrepancy act lines`() = runTest {
        documentDao.setDocument(sampleDocument())
        val act = DiscrepancyAct(
            documentId = "doc-1",
            lines = listOf(
                LineDiscrepancy(sku = "SKU-1", planQty = 10, factQty = 7, type = DiscrepancyType.SHORTAGE),
                LineDiscrepancy(sku = "SKU-2", planQty = null, factQty = 1, type = DiscrepancyType.UNPLANNED)
            )
        )

        repository.closeDocument("doc-1", DocumentStatus.COMPLETED_WITH_DISCREPANCY, act)

        val persisted = repository.observeDiscrepancyAct("doc-1").first()
        assertEquals(2, persisted?.lines?.size)
        assertTrue(persisted?.hasDiscrepancies == true)
    }

    @Test
    fun `closeDocument does not persist an act row when there are no lines`() = runTest {
        documentDao.setDocument(sampleDocument())

        repository.closeDocument("doc-1", DocumentStatus.COMPLETED, emptyAct)

        assertTrue(discrepancyActLineDao.all.isEmpty())
    }

    @Test
    fun `observeDiscrepancyAct returns null before the document is closed`() = runTest {
        assertNull(repository.observeDiscrepancyAct("doc-1").first())
    }

    @Test
    fun `reviewInventoryDocument approves the document`() = runTest {
        documentDao.setDocument(sampleDocument(status = DbDocumentStatus.PENDING_REVIEW))

        repository.reviewInventoryDocument("doc-1", approved = true)

        assertEquals(DbDocumentStatus.APPROVED, documentDao.getById("doc-1")?.status)
    }

    @Test
    fun `reviewInventoryDocument rejects the document`() = runTest {
        documentDao.setDocument(sampleDocument(status = DbDocumentStatus.PENDING_REVIEW))

        repository.reviewInventoryDocument("doc-1", approved = false)

        assertEquals(DbDocumentStatus.REJECTED, documentDao.getById("doc-1")?.status)
    }

    private fun sampleDocument(status: DbDocumentStatus = DbDocumentStatus.NEW) = DocumentEntity(
        id = "doc-1",
        type = DbDocumentType.RECEIVING,
        status = status,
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
