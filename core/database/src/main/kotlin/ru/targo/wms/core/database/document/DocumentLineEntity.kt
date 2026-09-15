package ru.targo.wms.core.database.document

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Строка документа — используется и для приёмки (planQty известен заранее), и для свободной
 * инвентаризации (planQty = null, есть только факт). cellCode актуален для инвентаризации,
 * для приёмки обычно пустой.
 *
 * Классификация расхождений (OK/SHORTAGE/SURPLUS/...) в таблице не хранится — это производное
 * значение, которое считает домен-слой при закрытии документа, а не колонка БД.
 */
@Entity(
    tableName = "document_lines",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("documentId"), Index("sku")]
)
data class DocumentLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: String,
    val sku: String,
    val cellCode: String?,
    val planQty: Int?,
    val factQty: Int
)
