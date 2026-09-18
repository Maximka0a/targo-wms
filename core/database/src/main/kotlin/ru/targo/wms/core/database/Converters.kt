package ru.targo.wms.core.database

import androidx.room.TypeConverter
import ru.targo.wms.core.database.discrepancy.DiscrepancyType
import ru.targo.wms.core.database.document.DocumentStatus
import ru.targo.wms.core.database.document.DocumentType
import ru.targo.wms.core.database.outbox.OutboxEntityType
import ru.targo.wms.core.database.outbox.OutboxStatus
import java.time.Instant

class Converters {

    @TypeConverter
    fun fromInstant(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun fromDocumentType(value: DocumentType): String = value.name

    @TypeConverter
    fun toDocumentType(value: String): DocumentType = DocumentType.valueOf(value)

    @TypeConverter
    fun fromDocumentStatus(value: DocumentStatus): String = value.name

    @TypeConverter
    fun toDocumentStatus(value: String): DocumentStatus = DocumentStatus.valueOf(value)

    @TypeConverter
    fun fromOutboxEntityType(value: OutboxEntityType): String = value.name

    @TypeConverter
    fun toOutboxEntityType(value: String): OutboxEntityType = OutboxEntityType.valueOf(value)

    @TypeConverter
    fun fromOutboxStatus(value: OutboxStatus): String = value.name

    @TypeConverter
    fun toOutboxStatus(value: String): OutboxStatus = OutboxStatus.valueOf(value)

    @TypeConverter
    fun fromDiscrepancyType(value: DiscrepancyType): String = value.name

    @TypeConverter
    fun toDiscrepancyType(value: String): DiscrepancyType = DiscrepancyType.valueOf(value)
}
