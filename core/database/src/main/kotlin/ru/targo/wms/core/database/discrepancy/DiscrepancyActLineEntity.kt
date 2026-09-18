package ru.targo.wms.core.database.discrepancy

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.targo.wms.core.database.document.DocumentEntity

enum class DiscrepancyType {
    OK,
    SHORTAGE,
    SURPLUS,
    UNPLANNED,
    NOT_FOUND
}

/**
 * Построчный снапшот акта расхождений на момент закрытия документа — неизменяемая запись, а не
 * производное значение по требованию. До этой таблицы акт считался в ViewModel и тут же
 * выбрасывался: наружу уходил только итоговый статус документа, без самой раскладки по SKU.
 */
@Entity(
    tableName = "discrepancy_act_lines",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("documentId")]
)
data class DiscrepancyActLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: String,
    val sku: String,
    val planQty: Int?,
    val factQty: Int,
    val type: DiscrepancyType
)
