package ru.targo.wms.di

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.targo.wms.core.domain.repository.ProductRepository
import ru.targo.wms.core.feedback.api.FeedbackPlayer
import ru.targo.wms.core.network.datasource.DocumentNetworkDataSource
import ru.targo.wms.core.scanner.api.BarcodeScanner

/**
 * Без entry point, который реально запрашивает эти типы, Dagger не обязан резолвить их
 * цепочку зависимостей при компиляции — если бы, скажем, забыл предоставить DocumentLineDao,
 * сборка прошла бы "успешно" вхолостую. Этот интерфейс форсирует полную проверку графа для
 * того, что пока не запрашивает ни один реальный компонент.
 *
 * DocumentRepository отсюда уже убран — его теперь реально запрашивает DocumentsViewModel.
 * Как только появятся потребители остальных типов, соответствующие строки тоже уйдут отсюда.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface DiGraphVerificationEntryPoint {
    fun productRepository(): ProductRepository
    fun documentNetworkDataSource(): DocumentNetworkDataSource
    fun feedbackPlayer(): FeedbackPlayer
    fun barcodeScanner(): BarcodeScanner
}
