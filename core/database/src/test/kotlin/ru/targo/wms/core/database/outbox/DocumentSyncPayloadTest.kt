package ru.targo.wms.core.database.outbox

import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentSyncPayloadTest {

    @Test
    fun `payload round-trips through JSON without losing data`() {
        val original = DocumentSyncPayload(
            status = "COMPLETED_WITH_DISCREPANCY",
            lines = listOf(
                DocumentSyncPayload.LineSnapshot(sku = "SKU-1", factQty = 7),
                DocumentSyncPayload.LineSnapshot(sku = "SKU-2", factQty = 0)
            )
        )

        val decoded = DocumentSyncPayload.decode(original.encode())

        assertEquals(original, decoded)
    }

    @Test
    fun `payload with no lines encodes and decodes correctly`() {
        val original = DocumentSyncPayload(status = "COMPLETED", lines = emptyList())

        val decoded = DocumentSyncPayload.decode(original.encode())

        assertEquals(original, decoded)
    }
}
