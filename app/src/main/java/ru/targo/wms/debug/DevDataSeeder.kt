package ru.targo.wms.debug

import ru.targo.wms.core.database.document.DocumentDao
import ru.targo.wms.core.database.document.DocumentEntity
import ru.targo.wms.core.database.document.DocumentLineDao
import ru.targo.wms.core.database.document.DocumentLineEntity
import ru.targo.wms.core.database.document.DocumentStatus
import ru.targo.wms.core.database.document.DocumentType
import ru.targo.wms.core.database.product.ProductDao
import ru.targo.wms.core.database.product.ProductEntity
import java.time.Instant
import javax.inject.Inject

/**
 * Временный сид тестовых данных на время, пока нет реального Firebase-проекта и core:sync,
 * который приносил бы плановые документы с сервера. Наполняет пустую базу одной накладной на
 * приёмку, чтобы можно было руками пройти весь сценарий План/Факт на эмуляторе. Удалить, как
 * только появится реальная загрузка документов из Firestore.
 */
class DevDataSeeder @Inject constructor(
    private val productDao: ProductDao,
    private val documentDao: DocumentDao,
    private val documentLineDao: DocumentLineDao
) {

    suspend fun seedIfEmpty() {
        if (documentDao.getById(DEMO_DOCUMENT_ID) != null) return

        productDao.upsert(
            listOf(
                ProductEntity(sku = "SKU-001", name = "Болт М6", unit = "шт", barcode = "4600000000017"),
                ProductEntity(sku = "SKU-002", name = "Гайка М6", unit = "шт", barcode = "4600000000024"),
                ProductEntity(sku = "SKU-003", name = "Шайба 6мм", unit = "шт", barcode = "4600000000031"),
                // Не входит в план накладной ни одной строкой — демо-товар специально для
                // сценария незапланированного излишка при приёмке (см. ReceivingViewModel).
                ProductEntity(sku = "SKU-004", name = "Дюбель 6х40", unit = "шт", barcode = "4600000000048")
            )
        )

        documentDao.upsert(
            DocumentEntity(
                id = DEMO_DOCUMENT_ID,
                type = DocumentType.RECEIVING,
                status = DocumentStatus.NEW,
                title = "Накладная №1 от поставщика ООО «Крепёж»",
                createdAt = Instant.now(),
                updatedAt = Instant.now()
            )
        )

        // Коды ячеек соответствуют демо-топологии "Зоны А" — см. WAREHOUSE_ZONE_A_LAYOUT
        // в :feature:receiving, откуда схема склада берёт раскладку ряд/стеллаж для отрисовки.
        documentLineDao.insertAll(
            listOf(
                DocumentLineEntity(documentId = DEMO_DOCUMENT_ID, sku = "SKU-001", cellCode = "A1-01", planQty = 10, factQty = 0),
                DocumentLineEntity(documentId = DEMO_DOCUMENT_ID, sku = "SKU-002", cellCode = "A1-02", planQty = 10, factQty = 0),
                DocumentLineEntity(documentId = DEMO_DOCUMENT_ID, sku = "SKU-003", cellCode = "A2-01", planQty = 5, factQty = 0)
            )
        )

        // Без строк: свободная инвентаризация не имеет предустановленного плана — все строки
        // появляются на лету по мере сканирования (см. DocumentRepositoryImpl.recordFreeScan).
        documentDao.upsert(
            DocumentEntity(
                id = DEMO_INVENTORY_DOCUMENT_ID,
                type = DocumentType.INVENTORY,
                status = DocumentStatus.NEW,
                title = "Инвентаризация зоны А",
                createdAt = Instant.now(),
                updatedAt = Instant.now()
            )
        )
    }

    companion object {
        const val DEMO_DOCUMENT_ID = "demo-receiving-1"
        const val DEMO_INVENTORY_DOCUMENT_ID = "demo-inventory-1"
    }
}
