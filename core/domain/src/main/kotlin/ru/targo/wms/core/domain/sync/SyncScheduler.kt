package ru.targo.wms.core.domain.sync

/**
 * Точка входа для запроса фоновой синхронизации из репозитория — сам репозиторий ничего не
 * знает про WorkManager, только просит "синхронизируй, когда сможешь". Не suspend: постановка
 * задачи в очередь — быстрая синхронная операция, не сетевой вызов.
 */
fun interface SyncScheduler {
    fun requestImmediateSync()
}
