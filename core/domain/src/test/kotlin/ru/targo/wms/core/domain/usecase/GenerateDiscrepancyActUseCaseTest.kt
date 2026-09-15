package ru.targo.wms.core.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.targo.wms.core.domain.model.DiscrepancyType
import ru.targo.wms.core.domain.model.DocumentLine

class GenerateDiscrepancyActUseCaseTest {

    private val useCase = GenerateDiscrepancyActUseCase()

    @Test
    fun `matching plan and fact is classified as OK`() {
        val planned = listOf(line(sku = "SKU-1", planQty = 5))
        val actual = listOf(line(sku = "SKU-1", factQty = 5))

        val act = useCase(documentId = "doc-1", planned = planned, actual = actual)

        assertEquals(DiscrepancyType.OK, act.lines.single().type)
        assertFalse(act.hasDiscrepancies)
    }

    @Test
    fun `fact below plan is classified as SHORTAGE`() {
        val planned = listOf(line(sku = "SKU-1", planQty = 5))
        val actual = listOf(line(sku = "SKU-1", factQty = 3))

        val act = useCase(documentId = "doc-1", planned = planned, actual = actual)

        assertEquals(DiscrepancyType.SHORTAGE, act.lines.single().type)
        assertTrue(act.hasDiscrepancies)
    }

    @Test
    fun `fact above plan is classified as SURPLUS`() {
        val planned = listOf(line(sku = "SKU-1", planQty = 5))
        val actual = listOf(line(sku = "SKU-1", factQty = 8))

        val act = useCase(documentId = "doc-1", planned = planned, actual = actual)

        assertEquals(DiscrepancyType.SURPLUS, act.lines.single().type)
    }

    @Test
    fun `sku with no plan line is classified as UNPLANNED`() {
        val actual = listOf(line(sku = "SKU-1", factQty = 2))

        val act = useCase(documentId = "doc-1", planned = emptyList(), actual = actual)

        assertEquals(DiscrepancyType.UNPLANNED, act.lines.single().type)
    }

    @Test
    fun `planned sku never scanned is classified as NOT_FOUND`() {
        val planned = listOf(line(sku = "SKU-1", planQty = 5))

        val act = useCase(documentId = "doc-1", planned = planned, actual = emptyList())

        assertEquals(DiscrepancyType.NOT_FOUND, act.lines.single().type)
    }

    private fun line(sku: String, planQty: Int? = null, factQty: Int = 0) = DocumentLine(
        id = 0,
        documentId = "doc-1",
        sku = sku,
        cellCode = null,
        planQty = planQty,
        factQty = factQty
    )
}
