package ru.targo.wms.feature.receiving

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.targo.wms.core.domain.model.DocumentLine

class WarehouseMapCanvasTest {

    @Test
    fun `targetCellCode returns the first line where fact has not reached plan`() {
        val lines = listOf(
            sampleLine(id = 1, cellCode = "A1-01", planQty = 10, factQty = 10),
            sampleLine(id = 2, cellCode = "A1-02", planQty = 10, factQty = 3),
            sampleLine(id = 3, cellCode = "A2-01", planQty = 5, factQty = 0)
        )

        assertEquals("A1-02", targetCellCode(lines))
    }

    @Test
    fun `targetCellCode returns null once every line has reached its plan`() {
        val lines = listOf(
            sampleLine(id = 1, cellCode = "A1-01", planQty = 10, factQty = 10),
            sampleLine(id = 2, cellCode = "A1-02", planQty = 5, factQty = 5)
        )

        assertNull(targetCellCode(lines))
    }

    @Test
    fun `targetCellCode returns null for an empty document`() {
        assertNull(targetCellCode(emptyList()))
    }

    private fun sampleLine(id: Long, cellCode: String?, planQty: Int?, factQty: Int) = DocumentLine(
        id = id,
        documentId = "doc-1",
        sku = "SKU-$id",
        cellCode = cellCode,
        planQty = planQty,
        factQty = factQty
    )
}
