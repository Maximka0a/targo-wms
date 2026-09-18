package ru.targo.wms.core.data.mapper

import ru.targo.wms.core.database.discrepancy.DiscrepancyActLineEntity
import ru.targo.wms.core.database.discrepancy.DiscrepancyType as DbDiscrepancyType
import ru.targo.wms.core.domain.model.DiscrepancyAct
import ru.targo.wms.core.domain.model.DiscrepancyType
import ru.targo.wms.core.domain.model.LineDiscrepancy

// Явный when вместо DbDiscrepancyType.valueOf(name) — см. комментарий в DocumentMapper.kt.

fun DiscrepancyType.toEntity(): DbDiscrepancyType = when (this) {
    DiscrepancyType.OK -> DbDiscrepancyType.OK
    DiscrepancyType.SHORTAGE -> DbDiscrepancyType.SHORTAGE
    DiscrepancyType.SURPLUS -> DbDiscrepancyType.SURPLUS
    DiscrepancyType.UNPLANNED -> DbDiscrepancyType.UNPLANNED
    DiscrepancyType.NOT_FOUND -> DbDiscrepancyType.NOT_FOUND
}

fun DbDiscrepancyType.toDomain(): DiscrepancyType = when (this) {
    DbDiscrepancyType.OK -> DiscrepancyType.OK
    DbDiscrepancyType.SHORTAGE -> DiscrepancyType.SHORTAGE
    DbDiscrepancyType.SURPLUS -> DiscrepancyType.SURPLUS
    DbDiscrepancyType.UNPLANNED -> DiscrepancyType.UNPLANNED
    DbDiscrepancyType.NOT_FOUND -> DiscrepancyType.NOT_FOUND
}

fun LineDiscrepancy.toEntity(documentId: String): DiscrepancyActLineEntity = DiscrepancyActLineEntity(
    documentId = documentId,
    sku = sku,
    planQty = planQty,
    factQty = factQty,
    type = type.toEntity()
)

fun DiscrepancyActLineEntity.toDomain(): LineDiscrepancy = LineDiscrepancy(
    sku = sku,
    planQty = planQty,
    factQty = factQty,
    type = type.toDomain()
)

fun List<DiscrepancyActLineEntity>.toDomain(documentId: String): DiscrepancyAct =
    DiscrepancyAct(documentId = documentId, lines = map { it.toDomain() })
