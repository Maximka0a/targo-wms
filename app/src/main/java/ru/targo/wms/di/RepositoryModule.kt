package ru.targo.wms.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.targo.wms.core.data.repository.DocumentRepositoryImpl
import ru.targo.wms.core.data.repository.ProductRepositoryImpl
import ru.targo.wms.core.database.TransactionRunner
import ru.targo.wms.core.database.discrepancy.DiscrepancyActLineDao
import ru.targo.wms.core.database.document.DocumentDao
import ru.targo.wms.core.database.document.DocumentLineDao
import ru.targo.wms.core.database.outbox.OutboxDao
import ru.targo.wms.core.database.product.ProductDao
import ru.targo.wms.core.domain.repository.DocumentRepository
import ru.targo.wms.core.domain.repository.ProductRepository
import ru.targo.wms.core.domain.sync.SyncScheduler

/**
 * @Provides, а не @Binds + @Inject-конструктор на самих impl-классах: core:data остаётся
 * полностью независимым от DI-фреймворка, вся связка с Hilt — только здесь, в :app.
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    fun provideProductRepository(productDao: ProductDao): ProductRepository =
        ProductRepositoryImpl(productDao)

    @Provides
    fun provideDocumentRepository(
        documentDao: DocumentDao,
        documentLineDao: DocumentLineDao,
        outboxDao: OutboxDao,
        discrepancyActLineDao: DiscrepancyActLineDao,
        transactionRunner: TransactionRunner,
        syncScheduler: SyncScheduler
    ): DocumentRepository = DocumentRepositoryImpl(
        documentDao,
        documentLineDao,
        outboxDao,
        discrepancyActLineDao,
        transactionRunner,
        syncScheduler
    )
}
