package ru.targo.wms.core.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.targo.wms.core.database.product.ProductEntity

class ProductRepositoryImplTest {

    private val dao = FakeProductDao()
    private val repository = ProductRepositoryImpl(dao)

    @Test
    fun `findBySku maps entity to domain model`() = runTest {
        dao.setProducts(listOf(ProductEntity(sku = "SKU-1", name = "Bolt", unit = "pcs", barcode = "111")))

        val product = repository.findBySku("SKU-1")

        assertEquals("Bolt", product?.name)
    }

    @Test
    fun `findBySku returns null when not found`() = runTest {
        val product = repository.findBySku("missing")

        assertNull(product)
    }

    @Test
    fun `findByBarcode looks up by barcode, not sku`() = runTest {
        dao.setProducts(listOf(ProductEntity(sku = "SKU-1", name = "Bolt", unit = "pcs", barcode = "111")))

        val product = repository.findByBarcode("111")

        assertEquals("SKU-1", product?.sku)
    }

    @Test
    fun `observeAll emits mapped domain list`() = runTest {
        dao.setProducts(listOf(ProductEntity(sku = "SKU-1", name = "Bolt", unit = "pcs", barcode = "111")))

        val products = repository.observeAll().first()

        assertEquals(1, products.size)
        assertEquals("SKU-1", products.first().sku)
    }
}
