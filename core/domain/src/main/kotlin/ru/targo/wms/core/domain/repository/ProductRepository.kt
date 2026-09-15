package ru.targo.wms.core.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.targo.wms.core.domain.model.Product

interface ProductRepository {

    suspend fun findBySku(sku: String): Product?

    suspend fun findByBarcode(barcode: String): Product?

    fun observeAll(): Flow<List<Product>>
}
