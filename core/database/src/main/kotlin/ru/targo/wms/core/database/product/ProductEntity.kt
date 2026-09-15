package ru.targo.wms.core.database.product

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Товарная позиция каталога. Сейчас у SKU один основной штрихкод — сценарий "один SKU,
 * несколько штрихкодов для разных единиц измерения" (штука/короб/паллета) этой схемой
 * не покрыт и потребует отдельной таблицы-маппинга, когда до этого дойдёт дело.
 */
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val sku: String,
    val name: String,
    val unit: String,
    val barcode: String
)
