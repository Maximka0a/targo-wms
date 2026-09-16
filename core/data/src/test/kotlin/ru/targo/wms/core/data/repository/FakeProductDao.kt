package ru.targo.wms.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import ru.targo.wms.core.database.product.ProductDao
import ru.targo.wms.core.database.product.ProductEntity

class FakeProductDao : ProductDao {

    private val products = MutableStateFlow<List<ProductEntity>>(emptyList())

    fun setProducts(value: List<ProductEntity>) {
        products.value = value
    }

    override suspend fun getBySku(sku: String): ProductEntity? =
        products.value.find { it.sku == sku }

    override suspend fun getByBarcode(barcode: String): ProductEntity? =
        products.value.find { it.barcode == barcode }

    override fun observeAll(): Flow<List<ProductEntity>> = products

    override suspend fun upsert(products: List<ProductEntity>) {
        this.products.value = this.products.value + products
    }
}
