package ru.targo.wms.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.targo.wms.core.data.mapper.toDomain
import ru.targo.wms.core.database.product.ProductDao
import ru.targo.wms.core.domain.model.Product
import ru.targo.wms.core.domain.repository.ProductRepository

class ProductRepositoryImpl(
    private val productDao: ProductDao
) : ProductRepository {

    override suspend fun findBySku(sku: String): Product? =
        productDao.getBySku(sku)?.toDomain()

    override suspend fun findByBarcode(barcode: String): Product? =
        productDao.getByBarcode(barcode)?.toDomain()

    override fun observeAll(): Flow<List<Product>> =
        productDao.observeAll().map { entities -> entities.map { it.toDomain() } }
}
