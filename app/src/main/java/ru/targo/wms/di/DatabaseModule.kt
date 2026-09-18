package ru.targo.wms.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ru.targo.wms.core.database.RoomTransactionRunner
import ru.targo.wms.core.database.TargoDatabase
import ru.targo.wms.core.database.TransactionRunner
import ru.targo.wms.core.database.discrepancy.DiscrepancyActLineDao
import ru.targo.wms.core.database.document.DocumentDao
import ru.targo.wms.core.database.document.DocumentLineDao
import ru.targo.wms.core.database.outbox.OutboxDao
import ru.targo.wms.core.database.product.ProductDao
import javax.inject.Singleton

private const val DATABASE_NAME = "targo-wms.db"

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TargoDatabase =
        Room.databaseBuilder(context, TargoDatabase::class.java, DATABASE_NAME)
            // У приложения ещё нет ни одной реальной инсталляции за пределами разработки —
            // DevDataSeeder всё равно пересоздаёт демо-данные с нуля, поэтому до первого релиза
            // деструктивная миграция дешевле, чем writeMigration на каждое изменение схемы.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideProductDao(database: TargoDatabase): ProductDao = database.productDao()

    @Provides
    fun provideDocumentDao(database: TargoDatabase): DocumentDao = database.documentDao()

    @Provides
    fun provideDocumentLineDao(database: TargoDatabase): DocumentLineDao = database.documentLineDao()

    @Provides
    fun provideOutboxDao(database: TargoDatabase): OutboxDao = database.outboxDao()

    @Provides
    fun provideDiscrepancyActLineDao(database: TargoDatabase): DiscrepancyActLineDao =
        database.discrepancyActLineDao()

    @Provides
    fun provideTransactionRunner(database: TargoDatabase): TransactionRunner =
        RoomTransactionRunner(database)
}
