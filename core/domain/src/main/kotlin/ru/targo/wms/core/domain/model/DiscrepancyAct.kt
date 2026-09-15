package ru.targo.wms.core.domain.model

enum class DiscrepancyType {
    OK,
    SHORTAGE,
    SURPLUS,
    UNPLANNED,
    NOT_FOUND
}

data class LineDiscrepancy(
    val sku: String,
    val planQty: Int?,
    val factQty: Int,
    val type: DiscrepancyType
)

data class DiscrepancyAct(
    val documentId: String,
    val lines: List<LineDiscrepancy>
) {
    val hasDiscrepancies: Boolean
        get() = lines.any { it.type != DiscrepancyType.OK }
}
