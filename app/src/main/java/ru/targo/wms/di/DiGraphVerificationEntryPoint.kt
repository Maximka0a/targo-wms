package ru.targo.wms.di

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.targo.wms.core.network.datasource.DocumentNetworkDataSource
import ru.targo.wms.core.scanner.api.BarcodeScanner

/**
 * Без entry point, который реально запрашивает эти типы, Dagger не обязан резолвить их
 * цепочку зависимостей при компиляции — если бы, скажем, забыл предоставить DocumentLineDao,
 * сборка прошла бы "успешно" вхолостую. Этот интерфейс форсирует полную проверку графа для
 * того, что пока не запрашивает ни один реальный компонент.
 *
 * ProductRepository и FeedbackPlayer отсюда уже убраны — их теперь реально запрашивает
 * ReceivingViewModel. Как только появятся потребители network/scanner, эти строки тоже уйдут.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface DiGraphVerificationEntryPoint {
    fun documentNetworkDataSource(): DocumentNetworkDataSource
    fun barcodeScanner(): BarcodeScanner
}
