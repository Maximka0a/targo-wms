package ru.targo.wms.core.domain.usecase

import ru.targo.wms.core.domain.model.DiscrepancyAct
import ru.targo.wms.core.domain.model.DiscrepancyType
import ru.targo.wms.core.domain.model.DocumentLine
import ru.targo.wms.core.domain.model.LineDiscrepancy

/**
 * Сравнивает план и факт по SKU и строит акт расхождений. Общая логика для двух сценариев:
 * для приёмки planned — это строки накладной, для свободной инвентаризации — снапшот
 * системных остатков на момент закрытия документа. Сама функция не знает, из какого
 * сценария вызвана — это только сравнение двух списков по SKU.
 */
class GenerateDiscrepancyActUseCase {

    operator fun invoke(
        documentId: String,
        planned: List<DocumentLine>,
        actual: List<DocumentLine>
    ): DiscrepancyAct {
        val plannedBySku = planned.associateBy { it.sku }
        val actualBySku = actual.associateBy { it.sku }
        val allSkus = plannedBySku.keys + actualBySku.keys

        val lines = allSkus.map { sku ->
            val planQty = plannedBySku[sku]?.planQty
            val factQty = actualBySku[sku]?.factQty ?: 0
            LineDiscrepancy(
                sku = sku,
                planQty = planQty,
                factQty = factQty,
                type = classify(planQty, factQty)
            )
        }

        return DiscrepancyAct(documentId = documentId, lines = lines)
    }

    private fun classify(planQty: Int?, factQty: Int): DiscrepancyType = when {
        planQty == null -> DiscrepancyType.UNPLANNED
        factQty == 0 && planQty > 0 -> DiscrepancyType.NOT_FOUND
        factQty < planQty -> DiscrepancyType.SHORTAGE
        factQty > planQty -> DiscrepancyType.SURPLUS
        else -> DiscrepancyType.OK
    }
}
