package ru.targo.wms.core.data.mapper

import ru.targo.wms.core.database.product.ProductEntity
import ru.targo.wms.core.domain.model.Product

fun ProductEntity.toDomain(): Product = Product(
    sku = sku,
    name = name,
    unit = unit,
    barcode = barcode
)
