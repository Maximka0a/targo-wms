package ru.targo.wms.core.network.mapper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.targo.wms.core.domain.model.DocumentStatus
import ru.targo.wms.core.domain.model.DocumentType

class DocumentStatusMapperTest {

    @Test
    fun `every DocumentStatus round-trips through its wire value`() {
        DocumentStatus.entries.forEach { status ->
            assertEquals(status, status.toWireValue().toDocumentStatus())
        }
    }

    @Test
    fun `every DocumentType round-trips through its wire value`() {
        DocumentType.entries.forEach { type ->
            assertEquals(type, type.toWireValue().toDocumentType())
        }
    }

    @Test
    fun `unknown wire status maps to null instead of throwing`() {
        assertNull("SOME_FUTURE_STATUS".toDocumentStatus())
    }

    @Test
    fun `unknown wire type maps to null instead of throwing`() {
        assertNull("SOME_FUTURE_TYPE".toDocumentType())
    }
}
