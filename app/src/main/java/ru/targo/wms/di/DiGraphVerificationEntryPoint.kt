package ru.targo.wms.di

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.targo.wms.core.domain.repository.DocumentRepository
import ru.targo.wms.core.domain.repository.ProductRepository
import ru.targo.wms.core.feedback.api.FeedbackPlayer
import ru.targo.wms.core.network.datasource.DocumentNetworkDataSource
import ru.targo.wms.core.scanner.api.BarcodeScanner

/**
 * Без entry point, который реально запрашивает эти типы, Dagger не обязан резолвить их
 * цепочку зависимостей при компиляции — если бы, скажем, забыл предоставить DocumentLineDao,
 * сборка прошла бы "успешно" вхолостую. Этот интерфейс форсирует полную проверку графа.
 * Удалить, как только появятся настоящие ViewModel/экраны, которые будут запрашивать эти
 * типы сами.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface DiGraphVerificationEntryPoint {
    fun productRepository(): ProductRepository
    fun documentRepository(): DocumentRepository
    fun documentNetworkDataSource(): DocumentNetworkDataSource
    fun feedbackPlayer(): FeedbackPlayer
    fun barcodeScanner(): BarcodeScanner
}
