package ru.targo.wms.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import ru.targo.wms.core.database.document.DocumentDao
import ru.targo.wms.core.database.document.DocumentEntity
import ru.targo.wms.core.database.document.DocumentLineDao
import ru.targo.wms.core.database.document.DocumentLineEntity
import ru.targo.wms.core.database.outbox.OutboxDao
import ru.targo.wms.core.database.outbox.OutboxEntity
import ru.targo.wms.core.database.product.ProductDao
import ru.targo.wms.core.database.product.ProductEntity

@Database(
    entities = [
        ProductEntity::class,
        DocumentEntity::class,
        DocumentLineEntity::class,
        OutboxEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class TargoDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun documentDao(): DocumentDao
    abstract fun documentLineDao(): DocumentLineDao
    abstract fun outboxDao(): OutboxDao
}
